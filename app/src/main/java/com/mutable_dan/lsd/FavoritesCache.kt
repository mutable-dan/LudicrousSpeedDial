package com.mutable_dan.lsd

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** What was saved after the last load: the contacts, the [fingerprint] they matched, and their photo size. */
data class CachedFavorites(val fingerprint: String, val photoPx: Int, val contacts: List<FavoriteContact>)

/**
 * A copy of the last loaded favorites (names, numbers and tile-sized photos), so the grid can appear instantly
 * when Android has closed the app in the background; a fresh load then runs behind it.
 *
 * Kept in the app's cache folder: private to the app, left out of Android's cloud backup, deleted with the app's
 * data, and Android may clear it when storage runs low (the next start is just slower).
 */
object FavoritesCache {
    private const val DIR = "favorites"
    private const val INDEX = "index.json"

    fun read(context: Context): CachedFavorites? = try {
        val dir = File(context.cacheDir, DIR)
        val json = JSONObject(File(dir, INDEX).readText())
        val items = json.getJSONArray("contacts")
        val contacts = (0 until items.length()).map { i ->
            val o = items.getJSONObject(i)
            val photo = o.optString("photo").takeIf { it.isNotEmpty() }?.let { name ->
                BitmapFactory.decodeFile(File(dir, name).path)?.asImageBitmap()
            }
            FavoriteContact(
                id = o.getLong("id"),
                key = o.getString("key"),
                name = o.getString("name"),
                number = if (o.isNull("number")) null else o.getString("number"),
                photo = photo,
            )
        }
        CachedFavorites(json.getString("fingerprint"), json.getInt("photoPx"), contacts)
    } catch (e: Exception) {
        null // Missing or unreadable: just load normally.
    }

    /** Replaces the saved copy. Written to a temporary folder first, so a half-written copy is never read. */
    fun write(context: Context, saved: CachedFavorites) {
        try {
            val tmp = File(context.cacheDir, "$DIR.tmp")
            tmp.deleteRecursively()
            tmp.mkdirs()
            val items = JSONArray()
            saved.contacts.forEachIndexed { i, c ->
                val photoName = c.photo?.let { image ->
                    val name = "p$i.jpg"
                    File(tmp, name).outputStream().use { out ->
                        image.asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    name
                }
                items.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("key", c.key)
                        .put("name", c.name)
                        .put("number", c.number ?: JSONObject.NULL)
                        .put("photo", photoName ?: ""),
                )
            }
            val json = JSONObject()
                .put("fingerprint", saved.fingerprint)
                .put("photoPx", saved.photoPx)
                .put("contacts", items)
            File(tmp, INDEX).writeText(json.toString())

            val dir = File(context.cacheDir, DIR)
            dir.deleteRecursively()
            tmp.renameTo(dir)
        } catch (e: Exception) {
            // Not critical: the next start just loads from Contacts.
        }
    }
}
