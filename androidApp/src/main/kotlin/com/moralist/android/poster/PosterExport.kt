package com.moralist.android.poster

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object PosterDraft {
    val songs = mutableStateListOf<PosterSong>()

    fun add(song: PosterSong): Boolean {
        if (songs.any { it.id == song.id }) return true
        if (songs.size >= POSTER_MAX_SONGS) return false
        songs.add(song)
        return true
    }
}

object PosterExport {
    private const val MAX_PHOTO_SIDE = 2048

    suspend fun loadCover(url: String): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val upgraded = url.replace(Regex("=w\\d+-h\\d+[^&]*$"), "=w720-h720-l90-rj")
                val connection = URL(upgraded).openConnection() as HttpURLConnection
                connection.connectTimeout = 10000
                connection.readTimeout = 15000
                connection.inputStream.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }

    suspend fun loadPhoto(
        context: Context,
        uri: Uri,
    ): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_PHOTO_SIDE) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded =
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                        ?: return@runCatching null
                val orientation =
                    context.contentResolver.openInputStream(uri)?.use {
                        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    } ?: ExifInterface.ORIENTATION_NORMAL
                val matrix = Matrix()
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                    else -> Unit
                }
                if (matrix.isIdentity) decoded else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            }.getOrNull()
        }

    private fun max(
        a: Int,
        b: Int,
    ) = if (a > b) a else b

    suspend fun render(
        state: PosterState,
        scale: Float = 1f,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val width = (POSTER_WIDTH * scale).toInt()
            val height = (state.posterHeight * scale).toInt()
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            PosterRenderer.draw(canvas, POSTER_WIDTH, state.posterHeight, state)
            bitmap
        }

    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
    ): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val name = "Moralist_poster_${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values =
                        ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, name)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Moralist")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                    val written =
                        resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
                    if (written) {
                        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                    } else {
                        resolver.delete(uri, null, null)
                    }
                    written
                } else {
                    @Suppress("DEPRECATION")
                    val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Moralist")
                    directory.mkdirs()
                    val file = File(directory, name)
                    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    android.media.MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
                    true
                }
            }.getOrDefault(false)
        }

    suspend fun share(
        context: Context,
        bitmap: Bitmap,
        chooserTitle: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val directory = File(context.cacheDir, "images").apply { mkdirs() }
                val file = File(directory, "poster.png")
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                val chooser = Intent.createChooser(intent, chooserTitle).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
}
