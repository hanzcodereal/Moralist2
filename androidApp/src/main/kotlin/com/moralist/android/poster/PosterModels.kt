package com.moralist.android.poster

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.min

const val POSTER_WIDTH = 1080f
const val POSTER_MAX_SONGS = 5
const val POSTER_MAX_TEXTS = 6

data class PosterSong(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String?,
    val durationSec: Int = 0,
)

enum class PosterFormat(val ratioW: Int, val ratioH: Int) {
    SQUARE(1, 1),
    PORTRAIT(4, 5),
    STORY(9, 16),
    WIDE(16, 9),
}

enum class PosterBackground { BLURRED, GRADIENT, PLAIN, ORIGINAL }

enum class PosterGlass { LIQUID, CLEAR, MILK, SMOKED, DARK }

enum class PosterGrade { ORIGINAL, WARM, COOL, FILM }

enum class PosterTextStyle { BOLD, CLEAN, SERIF, OUTLINE }

class PosterText(
    text: String,
    x: Float = 0.5f,
    y: Float = 0.12f,
    size: Float = 0.07f,
    color: Int = Color.WHITE,
    style: PosterTextStyle = PosterTextStyle.BOLD,
) {
    var text by mutableStateOf(text)
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
    var size by mutableFloatStateOf(size)
    var color by mutableIntStateOf(color)
    var style by mutableStateOf(style)
}

class CardSettings(
    x: Float,
    y: Float,
    size: Float,
    rotation: Float,
) {
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
    var size by mutableFloatStateOf(size)
    var rotation by mutableFloatStateOf(rotation)
    var sparkle by mutableStateOf(true)
    var controls by mutableStateOf(true)
    var playing by mutableStateOf(true)
    var progress by mutableFloatStateOf(0.45f)
    var volume by mutableFloatStateOf(0.7f)
    var tiltX by mutableFloatStateOf(0f)
    var tiltY by mutableFloatStateOf(0f)

    fun copyFrom(other: CardSettings) {
        x = other.x
        y = other.y
        size = other.size
        rotation = other.rotation
        sparkle = other.sparkle
        controls = other.controls
        playing = other.playing
        progress = other.progress
        volume = other.volume
        tiltX = other.tiltX
        tiltY = other.tiltY
    }
}

class PosterState {
    val songs = mutableStateListOf<PosterSong>()
    val covers = mutableStateMapOf<String, Bitmap>()
    val texts = mutableStateListOf<PosterText>()
    val cards = mutableStateMapOf<String, CardSettings>()

    var format by mutableStateOf(PosterFormat.PORTRAIT)
    var background by mutableStateOf(PosterBackground.BLURRED)
    var glass by mutableStateOf(PosterGlass.LIQUID)
    var grade by mutableStateOf(PosterGrade.ORIGINAL)

    var photoUri by mutableStateOf<Uri?>(null)
    var photo by mutableStateOf<Bitmap?>(null)
    var photoFill by mutableStateOf(true)
    var photoMirror by mutableStateOf(false)
    var photoZoom by mutableFloatStateOf(1f)
    var photoShiftX by mutableFloatStateOf(0f)
    var photoShiftY by mutableFloatStateOf(0f)
    var photoDim by mutableFloatStateOf(0.2f)

    var cardCorner by mutableFloatStateOf(0.5f)
    var cardOpacity by mutableFloatStateOf(1f)
    var cardShadow by mutableFloatStateOf(0.6f)

    var vignette by mutableFloatStateOf(0.35f)
    var glow by mutableFloatStateOf(0f)

    var cutout by mutableStateOf<Bitmap?>(null)
    var cutoutOn by mutableStateOf(false)

    var logo by mutableStateOf<Bitmap?>(null)
    var appName by mutableStateOf("")
    var fontRegular: Typeface = Typeface.DEFAULT
    var fontSemi: Typeface = Typeface.DEFAULT_BOLD
    var watermarkSize by mutableFloatStateOf(0.055f)
    var watermarkY by mutableFloatStateOf(0.94f)

    val posterHeight: Float get() = POSTER_WIDTH * format.ratioH / format.ratioW

    fun defaultCard(index: Int): CardSettings {
        val heightRatio = posterHeight / POSTER_WIDTH
        val size = min(0.42f, heightRatio / PosterCardPainter.HEIGHT_FULL * 0.62f)
        val even = index % 2 == 0
        return CardSettings(
            x = if (even) 0.3f else 0.7f,
            y = (0.3f + 0.16f * index).coerceAtMost(0.8f),
            size = size,
            rotation = if (even) -5f else 5f,
        ).also {
            it.progress = 0.15f + 0.17f * (index % 5)
            it.tiltY = if (even) 12f else -12f
            it.tiltX = 3f
        }
    }

    fun cardFor(index: Int): CardSettings {
        val song = songs.getOrNull(index) ?: return defaultCard(index)
        return cards[song.id] ?: defaultCard(index)
    }

    fun syncCards() {
        val ids = songs.map { it.id }.toSet()
        cards.keys.filter { it !in ids }.forEach { cards.remove(it) }
        songs.forEachIndexed { index, song ->
            if (cards[song.id] == null) cards[song.id] = defaultCard(index)
        }
    }

    private val dominantCache = HashMap<Bitmap, Int>()

    fun dominant(source: Bitmap): Int =
        dominantCache.getOrPut(source) {
            Bitmap.createScaledBitmap(source, 1, 1, true).getPixel(0, 0)
        }

    private var blurSource: Bitmap? = null
    private var blurResult: Bitmap? = null

    fun blurred(source: Bitmap): Bitmap {
        if (blurSource === source) blurResult?.let { return it }
        val small = Bitmap.createScaledBitmap(source, 24, 24, true)
        val tiny = Bitmap.createScaledBitmap(small, 12, 12, true)
        val result = Bitmap.createScaledBitmap(tiny, 96, 96, true)
        blurSource = source
        blurResult = result
        return result
    }
}
