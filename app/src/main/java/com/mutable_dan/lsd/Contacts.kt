package com.mutable_dan.lsd

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * One starred contact shown as a tile. [key] is the contact's lookup key, used to remember the order; [id] is
 * its row id, used to recognize it when Android has changed its lookup key (see [ContactsRepository.repairOrder]).
 */
data class FavoriteContact(
    val id: Long,
    val key: String,
    val name: String,
    val number: String?,
    val photo: ImageBitmap?,
)

object ContactsRepository {

    /**
     * A cheap summary of the starred contacts: which ones, and when any of them last changed. If it matches the
     * last load's, nothing worth reloading has changed (starring, unstarring, edited names, numbers or photos
     * all change it).
     */
    fun fingerprint(context: Context): String {
        var count = 0
        var idHash = 0L
        var latest = 0L
        context.contentResolver.query(
            Contacts.CONTENT_URI,
            arrayOf(Contacts._ID, Contacts.CONTACT_LAST_UPDATED_TIMESTAMP),
            "${Contacts.STARRED} = 1",
            null,
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                count++
                idHash += c.getLong(0) * 31 + 17
                latest = maxOf(latest, c.getLong(1))
            }
        }
        return "$count:$idHash:$latest"
    }

    /**
     * Loads all contacts that are starred (favorites) in the phone's Contacts app.
     * Photos are decoded no larger than needed for a tile whose short side is [photoPx] pixels.
     */
    fun loadFavorites(context: Context, photoPx: Int): List<FavoriteContact> {
        val cr = context.contentResolver
        data class Row(val id: Long, val key: String, val name: String, val hasPhone: Boolean)

        val rows = mutableListOf<Row>()
        val projection = arrayOf(
            Contacts._ID,
            Contacts.LOOKUP_KEY,
            Contacts.DISPLAY_NAME_PRIMARY,
            Contacts.HAS_PHONE_NUMBER,
        )
        cr.query(Contacts.CONTENT_URI, projection, "${Contacts.STARRED} = 1", null, null)?.use { c ->
            while (c.moveToNext()) {
                val key = c.getString(1) ?: continue
                rows += Row(c.getLong(0), key, c.getString(2) ?: "(no name)", c.getInt(3) > 0)
            }
        }
        val numbers = bestNumbers(cr, rows.filter { it.hasPhone }.map { it.id })
        return rows.map { r ->
            FavoriteContact(r.id, r.key, r.name, numbers[r.id], loadPhoto(cr, r.id, photoPx)?.asImageBitmap())
        }
    }

    /**
     * Lookup keys can change without the user doing anything (a sync, linking or unlinking contacts, a copy
     * added by another app's account), which would drop that contact out of the saved order and move it to the
     * end. Finds the saved keys that no longer match any of [favorites], asks Android which contact each one
     * belongs to now, and swaps in that contact's current key. Returns the repaired order, or null if nothing
     * changed. Keys that can't be matched (unstarred or deleted contacts) are kept, as before.
     */
    fun repairOrder(context: Context, favorites: List<FavoriteContact>, savedOrder: List<String>): List<String>? {
        val currentKeys = favorites.mapTo(HashSet()) { it.key }
        if (savedOrder.all { it in currentKeys }) return null
        val byId = favorites.associateBy { it.id }
        val cr = context.contentResolver
        var changed = false
        val repaired = mutableListOf<String>()
        for (key in savedOrder) {
            if (key in currentKeys) {
                repaired += key
                continue
            }
            val newKey = try {
                Contacts.lookupContact(cr, Uri.withAppendedPath(Contacts.CONTENT_LOOKUP_URI, key))
                    ?.let { byId[ContentUris.parseId(it)]?.key }
            } catch (e: Exception) {
                null
            }
            when {
                newKey == null -> repaired += key
                // Already in the order under its new key (moved after the key changed): drop the old one.
                newKey in savedOrder || newKey in repaired -> changed = true
                else -> {
                    repaired += newKey
                    changed = true
                }
            }
        }
        return if (changed) repaired else null
    }

    /**
     * Each contact's default number if one is set, otherwise its first number, from a single query
     * (instead of one query per contact).
     */
    private fun bestNumbers(cr: ContentResolver, contactIds: List<Long>): Map<Long, String> {
        if (contactIds.isEmpty()) return emptyMap()
        val result = HashMap<Long, String>()
        val placeholders = contactIds.joinToString(",") { "?" }
        cr.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.CONTACT_ID, Phone.NUMBER),
            "${Phone.CONTACT_ID} IN ($placeholders)",
            contactIds.map { it.toString() }.toTypedArray(),
            // Per contact: the "default" number first, then primary, then the first one added.
            "${Phone.CONTACT_ID}, ${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC, ${Phone._ID}",
        )?.use { c ->
            while (c.moveToNext()) {
                val number = c.getString(1) ?: continue
                result.putIfAbsent(c.getLong(0), number)
            }
        }
        return result
    }

    private fun loadPhoto(cr: ContentResolver, contactId: Long, photoPx: Int): Bitmap? = try {
        val uri = ContentUris.withAppendedId(Contacts.CONTENT_URI, contactId)
        // true = prefer the high-res photo
        Contacts.openContactPhotoInputStream(cr, uri, true)?.use { stream ->
            decodeAtLeast(stream.readBytes(), photoPx)
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Decodes [bytes] shrunk by the largest power of two that keeps the short side at least [minPx], so the
     * image is never smaller than the tile it fills (no quality loss) but isn't decoded at full camera size.
     */
    private fun decodeAtLeast(bytes: ByteArray, minPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val shortSide = minOf(bounds.outWidth, bounds.outHeight)
        if (shortSide <= 0) return null
        var sample = 1
        while (shortSide / (sample * 2) >= minPx) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}

/**
 * How many pixels wide a tile's photo is with [columns] tiles per row in the current orientation. Photos are
 * decoded at least this big; if it later grows (fewer tiles per row, or landscape), they are reloaded.
 */
fun tilePhotoPx(context: Context, columns: Int): Int =
    context.resources.displayMetrics.widthPixels / columns.coerceAtLeast(1)

/** Puts contacts in the order the user arranged. New favorites go at the end, alphabetically. */
fun applySavedOrder(contacts: List<FavoriteContact>, savedOrder: List<String>): List<FavoriteContact> {
    val position = savedOrder.withIndex().associate { it.value to it.index }
    return contacts.sortedWith(
        compareBy<FavoriteContact>({ position[it.key] ?: Int.MAX_VALUE }, { it.name.lowercase() }),
    )
}

const val MIN_COLUMNS = 2
const val MAX_COLUMNS = 8
const val DEFAULT_COLUMNS = 3

/** Contact-name text size, in percent of the normal size. */
const val MIN_TEXT_SIZE = 70
const val MAX_TEXT_SIZE = 150
const val DEFAULT_TEXT_SIZE = 100
const val TEXT_SIZE_STEP = 10

/** Small settings store. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("lsd", Context.MODE_PRIVATE)

    var order: List<String>
        get() = (sp.getString("order", "") ?: "").split('\n').filter { it.isNotEmpty() }
        set(value) = sp.edit().putString("order", value.joinToString("\n")).apply()

    var askBeforeCall: Boolean
        get() = sp.getBoolean("ask_before_call", true)
        set(value) = sp.edit().putBoolean("ask_before_call", value).apply()

    var columns: Int
        // Older versions allowed 1 column; clamp anything out of range.
        get() = sp.getInt("columns", DEFAULT_COLUMNS).coerceIn(MIN_COLUMNS, MAX_COLUMNS)
        set(value) = sp.edit().putInt("columns", value.coerceIn(MIN_COLUMNS, MAX_COLUMNS)).apply()

    /** Keep the screen on while the app is in the foreground. Off lets the phone sleep as usual. */
    var keepScreenOn: Boolean
        get() = sp.getBoolean("keep_screen_on", false)
        set(value) = sp.edit().putBoolean("keep_screen_on", value).apply()

    /** Contact-name text size in percent (100 = normal). */
    var textSize: Int
        get() = sp.getInt("text_size", DEFAULT_TEXT_SIZE).coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)
        set(value) = sp.edit().putInt("text_size", value.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)).apply()
}
