package com.moralist.android.poster

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.max
import kotlin.math.min

object PosterCardPainter {
    const val HEIGHT_FULL = 1.64f
    const val HEIGHT_COMPACT = 1.30f

    fun height(
        width: Float,
        controls: Boolean,
    ): Float = width * if (controls) HEIGHT_FULL else HEIGHT_COMPACT

    private fun mix(
        base: Int,
        tint: Int,
        amount: Float,
    ): Int =
        Color.rgb(
            (Color.red(base) * (1f - amount) + Color.red(tint) * amount).toInt(),
            (Color.green(base) * (1f - amount) + Color.green(tint) * amount).toInt(),
            (Color.blue(base) * (1f - amount) + Color.blue(tint) * amount).toInt(),
        )

    private fun formatTime(seconds: Int): String {
        val safe = max(0, seconds)
        return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
    }

    fun draw(
        canvas: Canvas,
        cw: Float,
        card: CardSettings,
        song: PosterSong,
        cover: Bitmap?,
        state: PosterState,
        fade: Float,
        highlight: Boolean,
    ) {
        val ch = height(cw, card.controls)
        val rect = RectF(-cw / 2f, -ch / 2f, cw / 2f, ch / 2f)
        val radius = cw * (0.04f + 0.1f * state.cardCorner.coerceIn(0f, 1f))
        val alpha = (state.cardOpacity.coerceIn(0f, 1f) * fade * 255f).toInt().coerceIn(0, 255)
        val tint = if (cover != null) state.dominant(cover) else Color.GRAY
        val light = state.glass == PosterGlass.MILK
        val textColor = if (light) Color.rgb(24, 24, 24) else Color.WHITE

        if (state.cardShadow > 0f) {
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 1..4) {
                val grow = i * cw * 0.012f
                shadow.color = Color.argb((state.cardShadow * 26f * alpha / 255f).toInt(), 0, 0, 0)
                canvas.drawRoundRect(
                    RectF(rect.left - grow, rect.top - grow + cw * 0.02f, rect.right + grow, rect.bottom + grow + cw * 0.03f),
                    radius + grow,
                    radius + grow,
                    shadow,
                )
            }
        }

        val base: Int
        val baseAlpha: Int
        val amount: Float
        when (state.glass) {
            PosterGlass.CLEAR -> {
                base = Color.WHITE
                baseAlpha = 95
                amount = 0.45f
            }
            PosterGlass.MILK -> {
                base = Color.WHITE
                baseAlpha = 205
                amount = 0.15f
            }
            PosterGlass.SMOKED -> {
                base = Color.BLACK
                baseAlpha = 135
                amount = 0.3f
            }
            PosterGlass.DARK -> {
                base = Color.rgb(14, 14, 14)
                baseAlpha = 225
                amount = 0.2f
            }
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.color = mix(base, tint, amount)
        body.alpha = baseAlpha * alpha / 255
        canvas.drawRoundRect(rect, radius, radius, body)

        val frost = Paint(Paint.ANTI_ALIAS_FLAG)
        frost.shader =
            LinearGradient(
                0f,
                rect.top,
                0f,
                rect.bottom,
                Color.argb(55 * alpha / 255, 255, 255, 255),
                Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        canvas.drawRoundRect(rect, radius, radius, frost)

        val border = Paint(Paint.ANTI_ALIAS_FLAG)
        border.style = Paint.Style.STROKE
        border.strokeWidth = max(2f, cw * 0.006f)
        border.color = Color.argb(90 * alpha / 255, 255, 255, 255)
        canvas.drawRoundRect(rect, radius, radius, border)

        val pad = cw * 0.06f
        val left = rect.left + pad
        val right = rect.right - pad
        val top = rect.top

        val ink = Paint(Paint.ANTI_ALIAS_FLAG)
        ink.color = textColor
        ink.alpha = alpha

        val headerY = top + cw * 0.1f
        val logo = state.logo
        var nameX = left
        if (card.watermark && state.watermarkOn) {
            val logoSize = cw * 0.075f
            if (logo != null) {
                val logoRect = RectF(left, headerY - logoSize / 2f, left + logoSize, headerY + logoSize / 2f)
                val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                logoPaint.alpha = alpha
                canvas.save()
                val clip = Path()
                clip.addRoundRect(logoRect, logoSize * 0.28f, logoSize * 0.28f, Path.Direction.CW)
                canvas.clipPath(clip)
                canvas.drawBitmap(logo, null, logoRect, logoPaint)
                canvas.restore()
                nameX = left + logoSize + cw * 0.02f
            }
            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
            namePaint.color = textColor
            namePaint.alpha = (alpha * 0.85f).toInt()
            namePaint.textSize = cw * 0.05f
            namePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(state.appName, nameX, headerY + cw * 0.018f, namePaint)
        }
        for (i in 0..2) {
            canvas.drawCircle(right - i * cw * 0.03f, headerY, cw * 0.009f, ink)
        }

        val coverRect = RectF(left, top + cw * 0.16f, right, top + cw * 0.16f + (right - left))
        val coverRadius = max(4f, radius * 0.7f)
        val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        coverPaint.alpha = alpha
        canvas.save()
        val coverClip = Path()
        coverClip.addRoundRect(coverRect, coverRadius, coverRadius, Path.Direction.CW)
        canvas.clipPath(coverClip)
        if (cover != null) {
            drawCover(canvas, cover, coverRect, coverPaint)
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
        titlePaint.textSize = cw * 0.075f
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        artistPaint.color = textColor
        artistPaint.alpha = (alpha * 0.72f).toInt()
        artistPaint.textSize = cw * 0.057f
        val available = right - left - cw * 0.12f
        val titleY = coverRect.bottom + cw * 0.115f
        canvas.drawText(TextUtils.ellipsize(song.title, titlePaint, available, TextUtils.TruncateAt.END).toString(), left, titleY, titlePaint)
        canvas.drawText(TextUtils.ellipsize(song.artist, artistPaint, available, TextUtils.TruncateAt.END).toString(), left, titleY + cw * 0.075f, artistPaint)
        drawHeart(canvas, right - cw * 0.035f, titleY - cw * 0.02f, cw * 0.032f, ink)

        if (card.controls) {
            val lineY = top + cw * 1.34f
            val line = Paint(Paint.ANTI_ALIAS_FLAG)
            line.strokeWidth = cw * 0.012f
            line.strokeCap = Paint.Cap.ROUND
            line.color = textColor
            line.alpha = (alpha * 0.35f).toInt()
            canvas.drawLine(left, lineY, right, lineY, line)
            val progress = card.progress.coerceIn(0f, 1f)
            val thumbX = left + (right - left) * progress
            line.alpha = alpha
            canvas.drawLine(left, lineY, thumbX, lineY, line)
            canvas.drawCircle(thumbX, lineY, cw * 0.017f, ink)

            if (song.durationSec > 0) {
                val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
                timePaint.color = textColor
                timePaint.alpha = (alpha * 0.6f).toInt()
                timePaint.textSize = cw * 0.04f
                canvas.drawText(formatTime((song.durationSec * progress).toInt()), left, top + cw * 1.4f, timePaint)
                timePaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("-" + formatTime((song.durationSec * (1f - progress)).toInt()), right, top + cw * 1.4f, timePaint)
            }

            val buttonsY = top + cw * 1.48f
            val s = cw * 0.06f
            val mid = (left + right) / 2f
            drawRewind(canvas, mid - cw * 0.22f, buttonsY, s, ink)
            if (card.playing) drawPause(canvas, mid, buttonsY, s * 1.15f, ink) else drawPlay(canvas, mid, buttonsY, s * 1.15f, ink)
            drawForward(canvas, mid + cw * 0.22f, buttonsY, s, ink)

            val volumeY = top + cw * 1.58f
            line.strokeWidth = cw * 0.01f
            line.alpha = (alpha * 0.35f).toInt()
            canvas.drawLine(left + cw * 0.08f, volumeY, right - cw * 0.08f, volumeY, line)
            line.alpha = alpha
            canvas.drawLine(left + cw * 0.08f, volumeY, left + (right - left) * 0.65f, volumeY, line)
            drawSpeaker(canvas, left + cw * 0.025f, volumeY, cw * 0.02f, ink)
            drawSpeaker(canvas, right - cw * 0.05f, volumeY, cw * 0.028f, ink)
        }

        if (highlight) {
            val outline = Paint(Paint.ANTI_ALIAS_FLAG)
            outline.style = Paint.Style.STROKE
            outline.strokeWidth = max(3f, cw * 0.01f)
            outline.color = Color.WHITE
            outline.pathEffect = DashPathEffect(floatArrayOf(cw * 0.04f, cw * 0.03f), 0f)
            val grow = cw * 0.015f
            canvas.drawRoundRect(RectF(rect.left - grow, rect.top - grow, rect.right + grow, rect.bottom + grow), radius, radius, outline)
        }
    }

    private fun drawCover(
        canvas: Canvas,
        bitmap: Bitmap,
        dest: RectF,
        paint: Paint,
    ) {
        val side = min(bitmap.width, bitmap.height)
        val srcLeft = (bitmap.width - side) / 2
        val srcTop = (bitmap.height - side) / 2
        canvas.drawBitmap(bitmap, android.graphics.Rect(srcLeft, srcTop, srcLeft + side, srcTop + side), dest, paint)
    }

    private fun strokePaint(base: Paint): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = base.color
        p.alpha = base.alpha
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.strokeJoin = Paint.Join.ROUND
        p.strokeCap = Paint.Cap.ROUND
        return p
    }

    private fun drawHeart(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        ink: Paint,
    ) {
        val path = Path()
        path.moveTo(cx, cy + s * 0.9f)
        path.cubicTo(cx - s * 1.3f, cy - s * 0.1f, cx - s * 0.7f, cy - s * 1.0f, cx, cy - s * 0.35f)
        path.cubicTo(cx + s * 0.7f, cy - s * 1.0f, cx + s * 1.3f, cy - s * 0.1f, cx, cy + s * 0.9f)
        val p = strokePaint(ink)
        p.strokeWidth = max(2f, s * 0.2f)
        canvas.drawPath(path, p)
    }

    private fun triangle(
        canvas: Canvas,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
        cx: Float,
        cy: Float,
        paint: Paint,
    ) {
        val path = Path()
        path.moveTo(ax, ay)
        path.lineTo(bx, by)
        path.lineTo(cx, cy)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawPlay(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        ink: Paint,
    ) = triangle(canvas, cx - s * 0.45f, cy - s * 0.6f, cx - s * 0.45f, cy + s * 0.6f, cx + s * 0.65f, cy, ink)

    private fun drawPause(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        ink: Paint,
    ) {
        val w = s * 0.3f
        canvas.drawRoundRect(RectF(cx - s * 0.55f, cy - s * 0.6f, cx - s * 0.55f + w, cy + s * 0.6f), w * 0.3f, w * 0.3f, ink)
        canvas.drawRoundRect(RectF(cx + s * 0.25f, cy - s * 0.6f, cx + s * 0.25f + w, cy + s * 0.6f), w * 0.3f, w * 0.3f, ink)
    }

    private fun drawRewind(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        ink: Paint,
    ) {
        triangle(canvas, cx, cy, cx + s * 0.7f, cy - s * 0.55f, cx + s * 0.7f, cy + s * 0.55f, ink)
        triangle(canvas, cx - s * 0.7f, cy, cx, cy - s * 0.55f, cx, cy + s * 0.55f, ink)
    }

    private fun drawForward(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        ink: Paint,
    ) {
        triangle(canvas, cx, cy, cx - s * 0.7f, cy - s * 0.55f, cx - s * 0.7f, cy + s * 0.55f, ink)
        triangle(canvas, cx + s * 0.7f, cy, cx, cy - s * 0.55f, cx, cy + s * 0.55f, ink)
    }

    private fun drawSpeaker(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        ink: Paint,
    ) {
        canvas.drawRect(cx - s * 0.7f, cy - s * 0.35f, cx - s * 0.2f, cy + s * 0.35f, ink)
        triangle(canvas, cx - s * 0.2f, cy - s * 0.35f, cx - s * 0.2f, cy + s * 0.35f, cx + s * 0.6f, cy + s * 0.9f, ink)
        triangle(canvas, cx - s * 0.2f, cy - s * 0.35f, cx + s * 0.6f, cy - s * 0.9f, cx + s * 0.6f, cy + s * 0.9f, ink)
    }
}
