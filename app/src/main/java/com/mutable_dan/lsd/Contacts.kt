package com.mutable_dan.lsd

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** One starred contact shown as a tile. [key] is the contact's lookup key, used to remember the order. */
data class FavoriteContact(
    val key: String,
    val name: String,
    val number: String?,
    val photo: ImageBitmap?,
)

object ContactsRepository {

    /** Loads all contacts that are starred (favorites) in the phone's Contacts app. */
    fun loadFavorites(context: Context): List<FavoriteContact> {
        val cr = context.contentResolver
        val result = mutableListOf<FavoriteContact>()
        val projection = arrayOf(
            Contacts._ID,
            Contacts.LOOKUP_KEY,
            Contacts.DISPLAY_NAME_PRIMARY,
            Contacts.HAS_PHONE_NUMBER,
        )
        cr.query(Contacts.CONTENT_URI, projection, "${Contacts.STARRED} = 1", null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val key = c.getString(1) ?: continue
                val name = c.getString(2) ?: "(no name)"
                val hasPhone = c.getInt(3) > 0
                result += FavoriteContact(
                    key = key,
                    name = name,
                    number = if (hasPhone) bestNumber(cr, id) else null,
                    photo = loadPhoto(cr, id),
                )
            }
        }
        return result
    }

    /** The contact's default number if one is set, otherwise the first number. */
    private fun bestNumber(cr: ContentResolver, contactId: Long): String? {
        cr.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.NUMBER),
            "${Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            "${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC",
        )?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }

    private fun loadPhoto(cr: ContentResolver, contactId: Long): ImageBitmap? = try {
        val uri = ContentUris.withAppendedId(Contacts.CONTENT_URI, contactId)
        // true = prefer the high-res photo
        Contacts.openContactPhotoInputStream(cr, uri, true)?.use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    } catch (e: Exception) {
        null
    }
}

/** Puts contacts in the order the user arranged. New favorites go at the end, alphabetically. */
fun applySavedOrder(contacts: List<FavoriteContact>, savedOrder: List<String>): List<FavoriteContact> {
    val position = savedOrder.withIndex().associate { it.value to it.index }
    return contacts.sortedWith(
        compareBy<FavoriteContact>({ position[it.key] ?: Int.MAX_VALUE }, { it.name.lowercase() })
    )
}

const val MIN_COLUMNS = 2
const val MAX_COLUMNS = 8
const val DEFAULT_COLUMNS = 3

/** Contact-name text size, in percent of the normal size. */
const val MIN_TEXT_SIZE = 80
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

    /** Contact-name text size in percent (100 = normal). */
    var textSize: Int
        get() = sp.getInt("text_size", DEFAULT_TEXT_SIZE).coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)
        set(value) = sp.edit().putInt("text_size", value.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)).apply()
}
