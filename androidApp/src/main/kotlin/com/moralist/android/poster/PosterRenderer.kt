package com.moralist.android.poster

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val POSTER_WIDTH = 1080f
const val POSTER_MAX_SONGS = 5
const val POSTER_MAX_TEXTS = 6

data class PosterSong(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String?,
)

enum class PosterFormat(val ratioW: Int, val ratioH: Int) {
    SQUARE(1, 1),
    PORTRAIT(4, 5),
    STORY(9, 16),
    WIDE(16, 9),
}

enum class PosterArrangement { COLUMN, ROW, ONE_LARGE, STACK, ORBIT, COLLAGE }

enum class PosterBackground { BLURRED, GRADIENT, PLAIN, ORIGINAL }

enum class PosterGlass { CLEAR, MILK, SMOKED, DARK }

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

class PosterState {
    val songs = mutableStateListOf<PosterSong>()
    val covers = mutableStateMapOf<String, Bitmap>()
    val texts = mutableStateListOf<PosterText>()

    var format by mutableStateOf(PosterFormat.PORTRAIT)
    var arrangement by mutableStateOf(PosterArrangement.COLUMN)
    var background by mutableStateOf(PosterBackground.BLURRED)
    var glass by mutableStateOf(PosterGlass.CLEAR)
    var grade by mutableStateOf(PosterGrade.ORIGINAL)

    var photoUri by mutableStateOf<Uri?>(null)
    var photo by mutableStateOf<Bitmap?>(null)
    var photoFill by mutableStateOf(true)
    var photoMirror by mutableStateOf(false)
    var photoZoom by mutableFloatStateOf(1f)
    var photoShiftX by mutableFloatStateOf(0f)
    var photoShiftY by mutableFloatStateOf(0f)
    var photoDim by mutableFloatStateOf(0.2f)

    var cardSize by mutableFloatStateOf(1f)
    var cardShiftY by mutableFloatStateOf(0f)
    var cardCorner by mutableFloatStateOf(0.5f)
    var cardOpacity by mutableFloatStateOf(1f)
    var cardShadow by mutableFloatStateOf(0.6f)

    var vignette by mutableFloatStateOf(0.35f)
    var glow by mutableFloatStateOf(0f)

    var cutout by mutableStateOf<Bitmap?>(null)
    var cutoutOn by mutableStateOf(false)

    val posterHeight: Float get() = POSTER_WIDTH * format.ratioH / format.ratioW

    private var dominantSource: Bitmap? = null
    private var dominantValue: Int = 0

    fun dominant(source: Bitmap): Int {
        if (dominantSource !== source) {
            dominantValue = Bitmap.createScaledBitmap(source, 1, 1, true).getPixel(0, 0)
            dominantSource = source
        }
        return dominantValue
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

private class Placement(
    val cx: Float,
    val cy: Float,
    val width: Float,
    val rotation: Float,
    val strip: Boolean,
)

private fun tileHeight(width: Float) = width * 1.3f

private fun stripHeight(width: Float) = width * 0.2f

private fun layoutCards(
    count: Int,
    arrangement: PosterArrangement,
    w: Float,
    h: Float,
    scale: Float,
    shiftY: Float,
): List<Placement> {
    if (count == 0) return emptyList()
    val result = ArrayList<Placement>()
    val dy = shiftY * h
    when (arrangement) {
        PosterArrangement.COLUMN -> {
            val cw = w * 0.86f * scale
            val ch = stripHeight(cw)
            val gap = ch * 0.18f
            val total = count * ch + (count - 1) * gap
            var top = h - total - h * 0.07f + dy
            repeat(count) {
                result += Placement(w / 2f, top + ch / 2f, cw, 0f, true)
                top += ch + gap
            }
        }
        PosterArrangement.ROW -> {
            val gap = w * 0.025f
            val cw = min((w * 0.92f - gap * (count - 1)) / count, w * 0.4f) * scale
            val total = count * cw + (count - 1) * gap
            var left = (w - total) / 2f
            val cy = h - tileHeight(cw) / 2f - h * 0.06f + dy
            repeat(count) {
                result += Placement(left + cw / 2f, cy, cw, 0f, false)
                left += cw + gap
            }
        }
        PosterArrangement.ONE_LARGE -> {
            val big = w * 0.58f * scale
            val bigH = tileHeight(big)
            val rest = count - 1
            val smallW = if (rest > 0) min(w * 0.2f, (w * 0.9f - w * 0.02f * (rest - 1)) / rest) * scale else 0f
            val smallH = tileHeight(smallW)
            val total = bigH + if (rest > 0) smallH + w * 0.03f else 0f
            val top = h - total - h * 0.06f + dy
            result += Placement(w / 2f, top + bigH / 2f, big, 0f, false)
            if (rest > 0) {
                val gap = w * 0.02f
                val rowW = rest * smallW + (rest - 1) * gap
                var left = (w - rowW) / 2f
                repeat(rest) {
                    result += Placement(left + smallW / 2f, top + bigH + w * 0.03f + smallH / 2f, smallW, 0f, false)
                    left += smallW + gap
                }
            }
        }
        PosterArrangement.STACK -> {
            val cw = w * 0.5f * scale
            val ch = tileHeight(cw)
            val cy = h - ch / 2f - h * 0.08f + dy
            val spread = if (count == 1) 0f else 1f
            for (i in 0 until count) {
                val t = if (count == 1) 0f else (i / (count - 1f)) * 2f - 1f
                result += Placement(w / 2f + t * w * 0.22f * spread, cy + kotlin.math.abs(t) * ch * 0.06f, cw, t * 14f, false)
            }
        }
        PosterArrangement.ORBIT -> {
            val cw = w * 0.3f * scale
            val cx = w / 2f
            val cy = h * 0.5f + dy
            val rx = w * 0.34f
            val ry = h * 0.3f
            for (i in 0 until count) {
                val angle = Math.toRadians(-90.0 + 360.0 * i / count)
                result += Placement(
                    cx + (cos(angle) * rx).toFloat(),
                    cy + (sin(angle) * ry).toFloat(),
                    cw,
                    ((i % 2) * 2 - 1) * 6f,
                    false,
                )
            }
        }
        PosterArrangement.COLLAGE -> {
            val cols = if (count <= 2) count else 2
            val gap = w * 0.03f
            val cw = min((w * 0.9f - gap * (cols - 1)) / cols, w * 0.4f) * scale
            val rows = (count + cols - 1) / cols
            val ch = tileHeight(cw)
            val totalH = rows * ch + (rows - 1) * gap
            val top = h - totalH - h * 0.06f + dy
            for (i in 0 until count) {
                val row = i / cols
                val col = i % cols
                val inRow = min(cols, count - row * cols)
                val rowW = inRow * cw + (inRow - 1) * gap
                val left = (w - rowW) / 2f
                result += Placement(
                    left + col * (cw + gap) + cw / 2f,
                    top + row * (ch + gap) + ch / 2f,
                    cw,
                    if ((i % 2) == 0) -3f else 3f,
                    false,
                )
            }
        }
    }
    return result
}

private fun gradeFilter(grade: PosterGrade): ColorMatrixColorFilter? =
    when (grade) {
        PosterGrade.ORIGINAL -> null
        PosterGrade.WARM ->
            ColorMatrixColorFilter(
                ColorMatrix(floatArrayOf(1.1f, 0f, 0f, 0f, 8f, 0f, 1.0f, 0f, 0f, 0f, 0f, 0f, 0.88f, 0f, -6f, 0f, 0f, 0f, 1f, 0f)),
            )
        PosterGrade.COOL ->
            ColorMatrixColorFilter(
                ColorMatrix(floatArrayOf(0.9f, 0f, 0f, 0f, -4f, 0f, 1.0f, 0f, 0f, 0f, 0f, 0f, 1.12f, 0f, 8f, 0f, 0f, 0f, 1f, 0f)),
            )
        PosterGrade.FILM ->
            ColorMatrixColorFilter(
                ColorMatrix().apply {
                    setSaturation(0.6f)
                    postConcat(ColorMatrix(floatArrayOf(1.15f, 0f, 0f, 0f, -12f, 0f, 1.15f, 0f, 0f, -12f, 0f, 0f, 1.15f, 0f, -12f, 0f, 0f, 0f, 1f, 0f)))
                },
            )
    }

private fun darken(color: Int, factor: Float): Int =
    Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )

private fun drawCropped(
    canvas: Canvas,
    bitmap: Bitmap,
    dest: RectF,
    paint: Paint,
) {
    val srcAspect = bitmap.width.toFloat() / bitmap.height
    val dstAspect = dest.width() / dest.height()
    val src =
        if (srcAspect > dstAspect) {
            val sw = bitmap.height * dstAspect
            val left = (bitmap.width - sw) / 2f
            android.graphics.Rect(left.toInt(), 0, (left + sw).toInt(), bitmap.height)
        } else {
            val sh = bitmap.width / dstAspect
            val top = (bitmap.height - sh) / 2f
            android.graphics.Rect(0, top.toInt(), bitmap.width, (top + sh).toInt())
        }
    canvas.drawBitmap(bitmap, src, dest, paint)
}

object PosterRenderer {
    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
        t: Float = -1f,
    ) {
        canvas.save()
        canvas.clipRect(0f, 0f, w, h)
        drawBackground(canvas, w, h, state)
        val photo = state.photo
        val cut = if (state.cutoutOn) state.cutout else null
        if (photo != null && (cut == null || state.background == PosterBackground.ORIGINAL)) {
            drawPhotoLayer(canvas, w, h, state, photo, t, true)
        }
        drawVignette(canvas, w, h, state)
        drawCards(canvas, w, h, state, t)
        if (cut != null) drawPhotoLayer(canvas, w, h, state, cut, t, false)
        drawTexts(canvas, w, h, state)
        canvas.restore()
    }

    private fun drawBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
    ) {
        val firstCover = state.songs.firstOrNull()?.let { state.covers[it.id] }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = gradeFilter(state.grade)
        canvas.drawColor(Color.BLACK)
        if (firstCover == null) return
        val dominant = state.dominant(firstCover)
        when (state.background) {
            PosterBackground.BLURRED -> {
                drawCropped(canvas, state.blurred(firstCover), RectF(0f, 0f, w, h), paint)
                canvas.drawColor(Color.argb(70, 0, 0, 0))
            }
            PosterBackground.GRADIENT -> {
                val p = Paint()
                p.shader = LinearGradient(0f, 0f, 0f, h, darken(dominant, 1.1f), darken(dominant, 0.25f), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, p)
            }
            PosterBackground.PLAIN -> canvas.drawColor(darken(dominant, 0.45f))
            PosterBackground.ORIGINAL -> Unit
        }
    }

    private fun drawPhotoLayer(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
        photo: Bitmap,
        t: Float,
        dim: Boolean,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = gradeFilter(state.grade)
        val aspect = photo.width.toFloat() / photo.height
        val frameAspect = w / h
        val fill = state.photoFill
        var dw: Float
        var dh: Float
        if ((aspect > frameAspect) == fill) {
            dh = h
            dw = h * aspect
        } else {
            dw = w
            dh = w / aspect
        }
        val motion = if (t >= 0f) 1f + 0.07f * (0.5f - 0.5f * cos(t * 2f * Math.PI.toFloat())) else 1f
        dw *= state.photoZoom * motion
        dh *= state.photoZoom * motion
        val cx = w / 2f + state.photoShiftX * w
        val cy = h / 2f + state.photoShiftY * h
        canvas.save()
        if (state.photoMirror) canvas.scale(-1f, 1f, w / 2f, h / 2f)
        canvas.drawBitmap(photo, null, RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f), paint)
        canvas.restore()
        if (dim && state.photoDim > 0f) canvas.drawColor(Color.argb((state.photoDim * 255).toInt(), 0, 0, 0))
    }

    private fun drawVignette(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
    ) {
        if (state.vignette > 0f) {
            val p = Paint()
            val radius = max(w, h) * 0.75f
            p.shader =
                RadialGradient(
                    w / 2f,
                    h / 2f,
                    radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((state.vignette * 230).toInt(), 0, 0, 0)),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            canvas.drawRect(0f, 0f, w, h, p)
        }
        if (state.glow > 0f) {
            val p = Paint()
            p.shader =
                LinearGradient(
                    0f,
                    h,
                    0f,
                    h * 0.5f,
                    Color.argb((state.glow * 160).toInt(), 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            canvas.drawRect(0f, 0f, w, h, p)
        }
    }

    private fun drawCards(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
        t: Float,
    ) {
        val placements = layoutCards(state.songs.size, state.arrangement, w, h, state.cardSize, state.cardShiftY)
        placements.forEachIndexed { index, base ->
            var placement = base
            var fade = 1f
            if (t >= 0f) {
                val intro = ((t * 12f) - index * 0.35f).coerceIn(0f, 1f)
                val bob = sin((t * 2f + index * 0.15f) * 2f * Math.PI.toFloat()) * h * 0.006f
                fade = intro
                placement = Placement(base.cx, base.cy + bob + (1f - intro) * h * 0.04f, base.width, base.rotation, base.strip)
            }
            drawCard(canvas, placement, state.songs[index], state.covers[state.songs[index].id], state, fade)
        }
    }

    private fun drawCard(
        canvas: Canvas,
        placement: Placement,
        song: PosterSong,
        cover: Bitmap?,
        state: PosterState,
        fade: Float,
    ) {
        val cw = placement.width
        val ch = if (placement.strip) stripHeight(cw) else tileHeight(cw)
        val radius = min(cw, ch) * 0.28f * state.cardCorner.coerceIn(0f, 1f) + 6f
        val rect = RectF(-cw / 2f, -ch / 2f, cw / 2f, ch / 2f)
        val light = state.glass == PosterGlass.MILK
        val fill =
            when (state.glass) {
                PosterGlass.CLEAR -> Color.argb(60, 255, 255, 255)
                PosterGlass.MILK -> Color.argb(190, 255, 255, 255)
                PosterGlass.SMOKED -> Color.argb(120, 0, 0, 0)
                PosterGlass.DARK -> Color.argb(215, 12, 12, 12)
            }
        val textColor = if (light) Color.rgb(24, 24, 24) else Color.WHITE
        val alpha = (state.cardOpacity.coerceIn(0f, 1f) * fade * 255).toInt()

        canvas.save()
        canvas.translate(placement.cx, placement.cy)
        canvas.rotate(placement.rotation)

        if (state.cardShadow > 0f) {
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 1..4) {
                val grow = i * cw * 0.012f
                shadow.color = Color.argb((state.cardShadow * 26 * alpha / 255f).toInt(), 0, 0, 0)
                canvas.drawRoundRect(
                    RectF(rect.left - grow, rect.top - grow + cw * 0.02f, rect.right + grow, rect.bottom + grow + cw * 0.03f),
                    radius + grow,
                    radius + grow,
                    shadow,
                )
            }
        }

        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.color = fill
        body.alpha = (Color.alpha(fill) * alpha / 255f).toInt()
        canvas.drawRoundRect(rect, radius, radius, body)
        val border = Paint(Paint.ANTI_ALIAS_FLAG)
        border.style = Paint.Style.STROKE
        border.strokeWidth = max(2f, cw * 0.006f)
        border.color = Color.argb((90 * alpha / 255f).toInt(), 255, 255, 255)
        canvas.drawRoundRect(rect, radius, radius, border)

        val pad = if (placement.strip) ch * 0.12f else cw * 0.06f
        val coverSize = if (placement.strip) ch - pad * 2f else cw - pad * 2f
        val coverRect = RectF(rect.left + pad, rect.top + pad, rect.left + pad + coverSize, rect.top + pad + coverSize)
        val coverRadius = max(4f, radius * 0.7f)
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        bitmapPaint.alpha = alpha
        canvas.save()
        val clip = Path()
        clip.addRoundRect(coverRect, coverRadius, coverRadius, Path.Direction.CW)
        canvas.clipPath(clip)
        if (cover != null) {
            drawCropped(canvas, cover, coverRect, bitmapPaint)
        } else {
            val placeholder = Paint()
            placeholder.color = Color.argb(120, 128, 128, 128)
            canvas.drawRect(coverRect, placeholder)
        }
        canvas.restore()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        titlePaint.color = textColor
        titlePaint.alpha = alpha
        titlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        artistPaint.color = textColor
        artistPaint.alpha = (alpha * 0.72f).toInt()
        if (placement.strip) {
            val textLeft = coverRect.right + pad * 1.6f
            val avail = rect.right - pad * 1.6f - textLeft
            titlePaint.textSize = ch * 0.27f
            artistPaint.textSize = ch * 0.2f
            val title = TextUtils.ellipsize(song.title, titlePaint, avail, TextUtils.TruncateAt.END).toString()
            val artist = TextUtils.ellipsize(song.artist, artistPaint, avail, TextUtils.TruncateAt.END).toString()
            canvas.drawText(title, textLeft, 0f - ch * 0.02f, titlePaint)
            canvas.drawText(artist, textLeft, ch * 0.24f, artistPaint)
        } else {
            val textLeft = rect.left + pad
            val avail = cw - pad * 2f
            titlePaint.textSize = cw * 0.075f
            artistPaint.textSize = cw * 0.057f
            val title = TextUtils.ellipsize(song.title, titlePaint, avail, TextUtils.TruncateAt.END).toString()
            val artist = TextUtils.ellipsize(song.artist, artistPaint, avail, TextUtils.TruncateAt.END).toString()
            val y0 = coverRect.bottom + cw * 0.095f
            canvas.drawText(title, textLeft, y0, titlePaint)
            canvas.drawText(artist, textLeft, y0 + cw * 0.075f, artistPaint)
        }
        canvas.restore()
    }

    private fun drawTexts(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
    ) {
        state.texts.forEach { item ->
            if (item.text.isBlank()) return@forEach
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
            paint.textSize = w * item.size
            paint.textAlign = Paint.Align.CENTER
            paint.color = item.color
            paint.typeface =
                when (item.style) {
                    PosterTextStyle.BOLD -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    PosterTextStyle.CLEAN -> Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    PosterTextStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    PosterTextStyle.OUTLINE -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            val x = item.x * w
            var y = item.y * h
            val lineHeight = paint.textSize * 1.15f
            item.text.split("\n").forEach { line ->
                if (item.style == PosterTextStyle.OUTLINE) {
                    val outline = TextPaint(paint)
                    outline.style = Paint.Style.STROKE
                    outline.strokeWidth = paint.textSize * 0.12f
                    outline.color = if (Color.luminance(item.color) > 0.5f) Color.BLACK else Color.WHITE
                    canvas.drawText(line, x, y, outline)
                }
                canvas.drawText(line, x, y, paint)
                y += lineHeight
            }
        }
    }
}
