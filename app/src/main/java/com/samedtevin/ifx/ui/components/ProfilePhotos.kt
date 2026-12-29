package com.samedtevin.ifx.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads a profile photo once and in a small size, so every screen can show it right away. */
object ProfilePhotos {
    private const val MIN_SIDE_PX = 384
    private val loaded = LruCache<String, ImageBitmap>(4)

    fun loadedOrNull(photoUri: String?): ImageBitmap? =
        if (photoUri.isNullOrBlank()) null else loaded.get(photoUri)

    suspend fun load(context: Context, photoUri: String?): ImageBitmap? {
        if (photoUri.isNullOrBlank()) return null
        return loadedOrNull(photoUri) ?: withContext(Dispatchers.IO) {
            runCatching { decode(context, Uri.parse(photoUri)) }.getOrNull()?.asImageBitmap()
        }?.also { loaded.put(photoUri, it) }
    }

    /** How many times smaller the photo can be read without its short side going under [MIN_SIDE_PX]. */
    internal fun sampleSize(width: Int, height: Int): Int = (minOf(width, height) / MIN_SIDE_PX).coerceAtLeast(1)

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // This one also turns photos that the camera saved sideways
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
            }
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight)
        options.inJustDecodeBounds = false
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}

/** The photo of [photoUri], or null while it loads and when there is none. */
@Composable
fun rememberProfilePhoto(photoUri: String?): ImageBitmap? {
    val context = LocalContext.current
    val photo by produceState(initialValue = ProfilePhotos.loadedOrNull(photoUri), key1 = photoUri) {
        value = ProfilePhotos.load(context, photoUri)
    }
    return photo
}
