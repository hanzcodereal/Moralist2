package com.moralist.android.poster

import android.graphics.Bitmap
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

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

private fun darken(
    color: Int,
    factor: Float,
): Int =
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
            Rect(left.toInt(), 0, (left + sw).toInt(), bitmap.height)
        } else {
            val sh = bitmap.width / dstAspect
            val top = (bitmap.height - sh) / 2f
            Rect(0, top.toInt(), bitmap.width, (top + sh).toInt())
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
        selected: Int = -1,
    ) {
        canvas.save()
        canvas.clipRect(0f, 0f, w, h)
        val cut = if (state.cutoutOn) state.cutout else null
        drawScene(canvas, w, h, state, t, cut)
        val backdrop =
            if (state.glass == PosterGlass.LIQUID && state.songs.isNotEmpty()) buildBackdrop(w, h, state, t, cut) else null
        drawCards(canvas, w, h, state, t, selected, backdrop)
        if (cut != null) drawPhotoLayer(canvas, w, h, state, cut, t, false)
        drawTexts(canvas, w, h, state)
        drawWatermark(canvas, w, h, state)
        canvas.restore()
    }

    private fun drawScene(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
        t: Float,
        cut: Bitmap?,
    ) {
        drawBackground(canvas, w, h, state)
        val photo = state.photo
        if (photo != null && (cut == null || state.background == PosterBackground.ORIGINAL)) {
            drawPhotoLayer(canvas, w, h, state, photo, t, true)
        }
        drawVignette(canvas, w, h, state)
    }

    private fun buildBackdrop(
        w: Float,
        h: Float,
        state: PosterState,
        t: Float,
        cut: Bitmap?,
    ): Bitmap {
        val bw = max(64, (w / 6f).toInt())
        val bh = max(64, (h / 6f).toInt())
        val small = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val smallCanvas = Canvas(small)
        smallCanvas.scale(bw / w, bh / h)
        drawScene(smallCanvas, w, h, state, t, cut)
        val tiny = Bitmap.createScaledBitmap(small, max(8, bw / 4), max(8, bh / 4), true)
        val blurred = Bitmap.createScaledBitmap(tiny, bw, bh, true)
        small.recycle()
        if (tiny !== blurred) tiny.recycle()
        return blurred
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
        var dw: Float
        var dh: Float
        if ((aspect > frameAspect) == state.photoFill) {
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
            p.shader =
                RadialGradient(
                    w / 2f,
                    h / 2f,
                    max(w, h) * 0.75f,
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

    private fun tiltMatrix(
        card: CardSettings,
        cw: Float,
        wobbleX: Float,
        wobbleY: Float,
    ): Matrix {
        val matrix = Matrix()
        val tiltX = card.tiltX + wobbleX
        val tiltY = card.tiltY + wobbleY
        if (tiltX == 0f && tiltY == 0f) return matrix
        val camera = Camera()
        camera.save()
        camera.setLocation(0f, 0f, -(cw * 2.4f) / 72f)
        camera.rotateX(tiltX)
        camera.rotateY(tiltY)
        camera.getMatrix(matrix)
        camera.restore()
        return matrix
    }

    private fun drawCards(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
        t: Float,
        selected: Int,
        backdrop: Bitmap?,
    ) {
        state.songs.forEachIndexed { index, song ->
            val card = state.cardFor(index)
            val cw = card.size * w
            var cy = card.y * h
            var fade = 1f
            var wobbleX = 0f
            var wobbleY = 0f
            var twinkle = 1f
            var shine = -1f
            if (t >= 0f) {
                val intro = ((t * 12f) - index * 0.35f).coerceIn(0f, 1f)
                val phase = (t * 2f + index * 0.15f) * 2f * Math.PI.toFloat()
                cy += sin(phase) * h * 0.006f + (1f - intro) * h * 0.04f
                wobbleY = sin(phase + 1f) * 4f
                wobbleX = cos(phase) * 2f
                twinkle = 0.6f + 0.4f * sin((t * 6f + index * 0.7f) * 2f * Math.PI.toFloat())
                shine = (t * 2f + index * 0.22f) % 1f
                fade = intro
            }
            val full = Matrix()
            full.setTranslate(card.x * w, cy)
            full.preRotate(card.rotation)
            full.preConcat(tiltMatrix(card, cw, wobbleX, wobbleY))
            canvas.save()
            canvas.concat(full)
            PosterCardPainter.draw(canvas, cw, card, song, state.covers[song.id], state, fade, index == selected, backdrop, full, w, h, twinkle, shine)
            canvas.restore()
        }
    }

    private fun drawWatermark(
        canvas: Canvas,
        w: Float,
        h: Float,
        state: PosterState,
    ) {
        val logo = state.logo
        val name = state.appName
        if (logo == null && name.isBlank()) return
        val iconSize = w * state.watermarkSize * 1.15f
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        textPaint.color = Color.WHITE
        textPaint.alpha = 240
        textPaint.textSize = iconSize * 0.7f
        textPaint.typeface = state.fontRegular
        textPaint.setShadowLayer(iconSize * 0.08f, 0f, iconSize * 0.03f, Color.argb(110, 0, 0, 0))
        val gap = iconSize * 0.28f
        val textWidth = if (name.isBlank()) 0f else textPaint.measureText(name)
        val iconWidth = if (logo == null) 0f else iconSize
        val total = iconWidth + (if (logo != null && textWidth > 0f) gap else 0f) + textWidth
        var x = (w - total) / 2f
        val centerY = state.watermarkY * h
        if (logo != null) {
            val box = RectF(x, centerY - iconSize / 2f, x + iconSize, centerY + iconSize / 2f)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            boxPaint.color = Color.argb(245, 12, 12, 12)
            canvas.drawRoundRect(box, iconSize * 0.24f, iconSize * 0.24f, boxPaint)
            val edge = Paint(Paint.ANTI_ALIAS_FLAG)
            edge.style = Paint.Style.STROKE
            edge.strokeWidth = max(1.5f, iconSize * 0.02f)
            edge.color = Color.argb(60, 255, 255, 255)
            canvas.drawRoundRect(box, iconSize * 0.24f, iconSize * 0.24f, edge)
            val glyphWidth = iconSize * 0.7f
            val glyphHeight = glyphWidth * logo.height / logo.width
            PosterCardPainter.drawLogo(canvas, logo, box.left + (iconSize - glyphWidth) / 2f, centerY, glyphHeight, Color.WHITE, 250)
            x += iconSize + gap
        }
        if (textWidth > 0f) canvas.drawText(name, x, centerY + textPaint.textSize * 0.35f, textPaint)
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
                    PosterTextStyle.BOLD -> state.fontSemi
                    PosterTextStyle.CLEAN -> state.fontRegular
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
