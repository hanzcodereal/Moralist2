package com.moralist.android.poster

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object PosterVideo {
    private const val MOTION_SECONDS = 3
    private const val TIMEOUT_US = 10_000L

    private fun even16(value: Float): Int = max(16, (value / 16f).roundToInt() * 16)

    suspend fun encode(
        state: PosterState,
        seconds: Int,
        width: Int,
        fps: Int,
        target: File,
        audio: PosterAudio.Result?,
        onProgress: (Int) -> Unit,
    ): Boolean =
        withContext(Dispatchers.Default) {
            val videoWidth = even16(width.toFloat())
            val videoHeight = even16(width * state.posterHeight / POSTER_WIDTH)
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, videoWidth, videoHeight)
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            format.setInteger(MediaFormat.KEY_BIT_RATE, if (width >= 1000) 12_000_000 else 6_000_000)
            format.setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            var codecRef: MediaCodec? = null
            var muxerRef: MediaMuxer? = null
            var surfaceRef: android.view.Surface? = null
            var muxerStarted = false
            try {
                target.delete()
                val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                codecRef = codec
                codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                val surface = codec.createInputSurface()
                surfaceRef = surface
                codec.start()
                val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxerRef = muxer
                val info = MediaCodec.BufferInfo()
                var track = -1
                var audioTrack = -1
                var written = 0L

                fun drain(endOfStream: Boolean) {
                    while (true) {
                        val index = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                        when {
                            index == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) return
                            index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                track = muxer.addTrack(codec.outputFormat)
                                audioTrack = if (audio != null) muxer.addTrack(audio.format) else -1
                                muxer.start()
                                muxerStarted = true
                            }
                            index >= 0 -> {
                                val buffer = codec.getOutputBuffer(index)
                                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                                if (info.size > 0 && buffer != null && muxerStarted) {
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    info.presentationTimeUs = written * 1_000_000L / fps
                                    muxer.writeSampleData(track, buffer, info)
                                    written++
                                }
                                codec.releaseOutputBuffer(index, false)
                                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                            }
                        }
                    }
                }

                val total = seconds * fps
                val scaleX = videoWidth / POSTER_WIDTH
                val scaleY = videoHeight / state.posterHeight
                for (frame in 0 until total) {
                    val canvas = surface.lockHardwareCanvas()
                    try {
                        canvas.save()
                        canvas.scale(scaleX, scaleY)
                        PosterRenderer.draw(canvas, POSTER_WIDTH, state.posterHeight, state, frame / total.toFloat())
                        canvas.restore()
                    } finally {
                        surface.unlockCanvasAndPost(canvas)
                    }
                    drain(false)
                    onProgress(frame * 95 / total)
                }
                codec.signalEndOfInputStream()
                drain(true)
                if (audio != null && audioTrack >= 0 && muxerStarted) {
                    val audioInfo = MediaCodec.BufferInfo()
                    for (sample in audio.samples) {
                        audioInfo.set(0, sample.data.size, sample.presentationTimeUs, sample.flags)
                        muxer.writeSampleData(audioTrack, java.nio.ByteBuffer.wrap(sample.data), audioInfo)
                    }
                }
                onProgress(100)
                muxerStarted && written > 0
            } catch (error: Exception) {
                false
            } finally {
                runCatching { codecRef?.stop() }
                runCatching { codecRef?.release() }
                runCatching { surfaceRef?.release() }
                runCatching { if (muxerStarted) muxerRef?.stop() }
                runCatching { muxerRef?.release() }
            }
        }

    private fun xmp(videoLength: Int): ByteArray {
        val text =
            "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">" +
                "<rdf:Description rdf:about=\"\" xmlns:GCamera=\"http://ns.google.com/photos/1.0/camera/\" " +
                "xmlns:Container=\"http://ns.google.com/photos/1.0/container/\" " +
                "xmlns:Item=\"http://ns.google.com/photos/1.0/container/item/\" " +
                "GCamera:MotionPhoto=\"1\" GCamera:MotionPhotoVersion=\"1\" GCamera:MotionPhotoPresentationTimestampUs=\"0\">" +
                "<Container:Directory><rdf:Seq>" +
                "<rdf:li rdf:parseType=\"Resource\"><Container:Item Item:Mime=\"image/jpeg\" Item:Semantic=\"Primary\" Item:Length=\"0\" Item:Padding=\"0\"/></rdf:li>" +
                "<rdf:li rdf:parseType=\"Resource\"><Container:Item Item:Mime=\"video/mp4\" Item:Semantic=\"MotionPhoto\" Item:Length=\"$videoLength\" Item:Padding=\"0\"/></rdf:li>" +
                "</rdf:Seq></Container:Directory></rdf:Description></rdf:RDF></x:xmpmeta>"
        return text.toByteArray(Charsets.UTF_8)
    }

    private fun buildMotionPhoto(
        still: Bitmap,
        video: ByteArray,
    ): ByteArray {
        val jpegStream = ByteArrayOutputStream()
        still.compress(Bitmap.CompressFormat.JPEG, 95, jpegStream)
        val jpeg = jpegStream.toByteArray()
        val header = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.US_ASCII)
        val body = xmp(video.size)
        val segmentLength = 2 + header.size + body.size
        val out = ByteArrayOutputStream(jpeg.size + video.size + segmentLength + 4)
        out.write(jpeg, 0, 2)
        out.write(0xFF)
        out.write(0xE1)
        out.write(segmentLength shr 8)
        out.write(segmentLength and 0xFF)
        out.write(header)
        out.write(body)
        out.write(jpeg, 2, jpeg.size - 2)
        out.write(video)
        return out.toByteArray()
    }

    suspend fun makeMotionPhoto(
        context: Context,
        state: PosterState,
        width: Int,
        fps: Int,
        onProgress: (Int) -> Unit,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val temp = File(context.cacheDir, "motion_tmp.mp4")
            try {
                if (!encode(state, MOTION_SECONDS, width, fps, temp, null) { onProgress(it * 9 / 10) }) return@withContext false
                val still = PosterExport.render(state, width / POSTER_WIDTH)
                val data = buildMotionPhoto(still, temp.readBytes())
                val ok = saveBytes(context, data, "MVIMG_${System.currentTimeMillis()}.jpg", "image/jpeg", Environment.DIRECTORY_PICTURES)
                onProgress(100)
                ok
            } catch (error: Exception) {
                false
            } finally {
                temp.delete()
            }
        }

    suspend fun makeVideo(
        context: Context,
        state: PosterState,
        seconds: Int,
        width: Int,
        fps: Int,
        audio: PosterAudio.Result?,
        onProgress: (Int) -> Unit,
    ): File? =
        withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(directory, "poster.mp4")
            if (!encode(state, seconds, width, fps, file, audio, onProgress)) return@withContext null
            file
        }

    suspend fun saveVideo(
        context: Context,
        file: File,
    ): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                saveBytes(context, file.readBytes(), "Moralist_poster_${System.currentTimeMillis()}.mp4", "video/mp4", Environment.DIRECTORY_MOVIES)
            }.getOrDefault(false)
        }

    fun shareVideo(
        context: Context,
        file: File,
        chooserTitle: String,
    ): Boolean =
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            context.startActivity(Intent.createChooser(intent, chooserTitle).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            true
        }.getOrDefault(false)

    private fun saveBytes(
        context: Context,
        data: ByteArray,
        name: String,
        mime: String,
        directory: String,
    ): Boolean =
        runCatching {
            val isVideo = mime.startsWith("video")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection =
                    if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                val values =
                    ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                        put(MediaStore.MediaColumns.MIME_TYPE, mime)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "$directory/Moralist")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                val resolver = context.contentResolver
                val uri = resolver.insert(collection, values) ?: return@runCatching false
                val written = resolver.openOutputStream(uri)?.use { it.write(data); true } ?: false
                if (written) {
                    resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                } else {
                    resolver.delete(uri, null, null)
                }
                written
            } else {
                @Suppress("DEPRECATION")
                val folder = File(Environment.getExternalStoragePublicDirectory(directory), "Moralist")
                folder.mkdirs()
                val file = File(folder, name)
                file.writeBytes(data)
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
                true
            }
        }.getOrDefault(false)
}
