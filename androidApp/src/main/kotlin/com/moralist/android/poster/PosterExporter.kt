package com.moralist.android.poster

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class PosterOutput { VIDEO, MOTION, PICTURE }

class ExportOptions {
    var output by mutableStateOf(PosterOutput.VIDEO)
    var seconds by mutableIntStateOf(10)
    var withSound by mutableStateOf(true)
    var soundIndex by mutableIntStateOf(0)
    var startSec by mutableIntStateOf(0)
    var quality by mutableIntStateOf(1080)
    var fps by mutableIntStateOf(30)
    var enhance by mutableStateOf(true)

    fun videoHeight(state: PosterState): Int = even16(quality * state.posterHeight / POSTER_WIDTH)

    fun pictureHeight(state: PosterState): Int = (quality * state.posterHeight / POSTER_WIDTH).toInt()

    private fun even16(value: Float): Int = maxOf(16, Math.round(value / 16f) * 16)
}

class ExportResult(
    val ok: Boolean,
    val output: PosterOutput,
    val shared: Boolean,
    val audioFailed: Boolean,
    val enhanceFailed: Boolean = false,
)

object PosterExporter {
    suspend fun export(
        context: Context,
        state: PosterState,
        options: ExportOptions,
        share: Boolean,
        chooserTitle: String,
        onProgress: (Int) -> Unit,
    ): ExportResult {
        val originalPhoto = state.photo
        val originalCutout = state.cutout
        var swapped = false
        var enhanceFailed = false
        var offset = 0
        try {
            if (options.enhance && originalPhoto != null && maxOf(originalPhoto.width, originalPhoto.height) < ENHANCE_LIMIT) {
                offset = 30
                val enhanced = PosterAi.enhance(context, originalPhoto) { onProgress(it * offset / 100) }
                if (enhanced != null) {
                    state.photo = enhanced
                    if (state.cutoutOn && originalCutout != null) state.cutout = PosterAi.combine(enhanced, originalCutout)
                    swapped = true
                } else {
                    enhanceFailed = true
                    offset = 0
                }
            }
            val progress: (Int) -> Unit = { onProgress(offset + it * (100 - offset) / 100) }
            val result = render(context, state, options, share, chooserTitle, progress)
            return ExportResult(result.ok, result.output, result.shared, result.audioFailed, enhanceFailed)
        } finally {
            if (swapped) {
                state.photo = originalPhoto
                state.cutout = originalCutout
            }
        }
    }

    private const val ENHANCE_LIMIT = 1400

    private suspend fun render(
        context: Context,
        state: PosterState,
        options: ExportOptions,
        share: Boolean,
        chooserTitle: String,
        onProgress: (Int) -> Unit,
    ): ExportResult {
        val width = options.quality
        return when (options.output) {
            PosterOutput.PICTURE -> {
                val bitmap = PosterExport.render(state, width / POSTER_WIDTH)
                onProgress(80)
                val ok = if (share) PosterExport.share(context, bitmap, chooserTitle) else PosterExport.saveToGallery(context, bitmap)
                ExportResult(ok, PosterOutput.PICTURE, share, false)
            }
            PosterOutput.MOTION -> {
                val ok = PosterVideo.makeMotionPhoto(context, state, width, options.fps, onProgress)
                ExportResult(ok, PosterOutput.MOTION, false, false)
            }
            PosterOutput.VIDEO -> {
                var audio: PosterAudio.Result? = null
                var audioFailed = false
                val song = state.songs.getOrNull(options.soundIndex)
                if (options.withSound && song != null) {
                    audio =
                        PosterAudio.prepare(
                            song.id,
                            options.startSec * 1_000_000L,
                            options.seconds * 1_000_000L,
                        ) { onProgress(it * 15 / 100) }
                    if (audio == null) audioFailed = true
                }
                val base = if (options.withSound) 15 else 0
                val file =
                    PosterVideo.makeVideo(context, state, options.seconds, width, options.fps, audio) {
                        onProgress(base + it * (100 - base) / 100)
                    }
                if (file == null) {
                    ExportResult(false, PosterOutput.VIDEO, share, audioFailed)
                } else {
                    val ok = if (share) PosterVideo.shareVideo(context, file, chooserTitle) else PosterVideo.saveVideo(context, file)
                    ExportResult(ok, PosterOutput.VIDEO, share, audioFailed)
                }
            }
        }
    }
}
