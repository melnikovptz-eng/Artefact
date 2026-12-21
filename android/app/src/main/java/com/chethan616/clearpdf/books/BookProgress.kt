package com.chethan616.clearpdf.books

import android.content.Context
import org.json.JSONObject
import java.security.MessageDigest
import kotlin.math.roundToInt

/** Reads the last persisted reading progression for EPUB and FB2 list rows. */
object BookProgress {
    fun percent(context: Context, uri: String): Int? {
        val key = stableKey(uri)
        val epubRaw = context.getSharedPreferences("epub_reader", Context.MODE_PRIVATE)
            .getString("locator_$key", null)
            ?: context.getSharedPreferences("epub_reader", Context.MODE_PRIVATE)
                .getString("locator_${uri.hashCode()}", null)
        val epubProgress = runCatching {
            epubRaw?.let { JSONObject(it).optJSONObject("locations")?.optDouble("totalProgression", Double.NaN) }
                ?.takeIf { it.isFinite() }
                ?.toFloat()
        }.getOrNull()
        val fb2Progress = context.getSharedPreferences("fb2_reader", Context.MODE_PRIVATE)
            .getFloat("progress_$key", Float.NaN)
            .takeIf { it.isFinite() }
        val value = epubProgress ?: fb2Progress ?: return null
        return (value.coerceIn(0f, 1f) * 100f).roundToInt()
    }

    fun stableKey(uri: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(uri.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
