package com.moralist.android.poster

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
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

    fun drawLogo(
        canvas: Canvas,
        logo: Bitmap,
        x: Float,
        centerY: Float,
        height: Float,
        color: Int,
        alpha: Int,
    ): Float {
        val width = height * logo.width / logo.height
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        paint.alpha = alpha
        canvas.drawBitmap(logo, null, RectF(x, centerY - height / 2f, x + width, centerY + height / 2f), paint)
        return width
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
        backdrop: Bitmap?,
        toPoster: Matrix,
        posterW: Float,
        posterH: Float,
        twinkle: Float,
        shine: Float,
    ) {
        val ch = height(cw, card.controls)
        val rect = RectF(-cw / 2f, -ch / 2f, cw / 2f, ch / 2f)
        val radius = cw * (0.06f + 0.1f * state.cardCorner.coerceIn(0f, 1f))
        val alpha = (state.cardOpacity.coerceIn(0f, 1f) * fade * 255f).toInt().coerceIn(0, 255)
        val tint = if (cover != null) state.dominant(cover) else Color.GRAY
        val light = state.glass == PosterGlass.MILK
        val liquid = state.glass == PosterGlass.LIQUID && backdrop != null
        val textColor = if (light) Color.rgb(24, 24, 24) else Color.WHITE

        if (state.cardShadow > 0f) {
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 1..4) {
                val grow = i * cw * 0.012f
                shadow.color = Color.argb((state.cardShadow * 22f * alpha / 255f).toInt(), 0, 0, 0)
                canvas.drawRoundRect(
                    RectF(rect.left - grow, rect.top - grow + cw * 0.02f, rect.right + grow, rect.bottom + grow + cw * 0.03f),
                    radius + grow,
                    radius + grow,
                    shadow,
                )
            }
        }

        if (liquid) {
            drawLiquid(canvas, rect, radius, cw, alpha, tint, backdrop!!, toPoster, posterW, posterH, shine)
        } else {
            val base: Int
            val baseAlpha: Int
            val amount: Float
            when (state.glass) {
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
                else -> {
                    base = Color.WHITE
                    baseAlpha = 95
                    amount = 0.45f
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
        }

        val pad = cw * 0.06f
        val left = rect.left + pad
        val right = rect.right - pad
        val top = rect.top
        val shadowColor = Color.argb(if (light) 0 else 80 * alpha / 255, 0, 0, 0)

        val ink = Paint(Paint.ANTI_ALIAS_FLAG)
        ink.color = textColor
        ink.alpha = alpha

        val headerY = top + cw * 0.1f
        val logo = state.logo
        run {
            var nameX = left
            if (logo != null) {
                nameX += drawLogo(canvas, logo, left, headerY, cw * 0.05f, textColor, (alpha * 0.9f).toInt()) + cw * 0.02f
            }
            if (state.appName.isNotBlank()) {
                val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
                namePaint.color = textColor
                namePaint.alpha = (alpha * 0.9f).toInt()
                namePaint.textSize = cw * 0.05f
                namePaint.typeface = state.fontSemi
                canvas.drawText(state.appName, nameX, headerY + cw * 0.018f, namePaint)
            }
        }
        for (i in 0..2) {
            canvas.drawCircle(right - i * cw * 0.03f, headerY, cw * 0.009f, ink)
        }

        val coverRect = RectF(left, top + cw * 0.16f, right, top + cw * 0.16f + (right - left))
        val coverRadius = max(4f, radius * 0.62f)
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
        titlePaint.typeface = state.fontSemi
        titlePaint.textSize = cw * 0.072f
        titlePaint.setShadowLayer(cw * 0.012f, 0f, cw * 0.004f, shadowColor)
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        artistPaint.color = textColor
        artistPaint.alpha = (alpha * 0.72f).toInt()
        artistPaint.typeface = state.fontRegular
        artistPaint.textSize = cw * 0.056f
        artistPaint.setShadowLayer(cw * 0.012f, 0f, cw * 0.004f, shadowColor)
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
                timePaint.typeface = state.fontRegular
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

            val volumeY = top + cw * 1.585f
            val trackLeft = left + cw * 0.075f
            val trackRight = right - cw * 0.085f
            val volume = card.volume.coerceIn(0f, 1f)
            line.strokeWidth = cw * 0.009f
            line.alpha = (alpha * 0.35f).toInt()
            canvas.drawLine(trackLeft, volumeY, trackRight, volumeY, line)
            line.alpha = (alpha * 0.9f).toInt()
            canvas.drawLine(trackLeft, volumeY, trackLeft + (trackRight - trackLeft) * volume, volumeY, line)
            drawSpeaker(canvas, left + cw * 0.022f, volumeY, cw * 0.017f, ink, false)
            drawSpeaker(canvas, right - cw * 0.05f, volumeY, cw * 0.017f, ink, true)
        }

        if (card.sparkle && alpha > 0) {
            drawSparkle(canvas, rect.right - radius * 0.3f, rect.top + radius * 0.3f, cw * 0.15f * twinkle, alpha)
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

    private fun drawLiquid(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        cw: Float,
        alpha: Int,
        tint: Int,
        backdrop: Bitmap,
        toPoster: Matrix,
        posterW: Float,
        posterH: Float,
        shine: Float,
    ) {
        val inverse = Matrix()
        if (toPoster.invert(inverse)) {
            val localPath = Path()
            localPath.addRoundRect(rect, radius, radius, Path.Direction.CW)
            val outline = Path(localPath)
            outline.transform(toPoster)
            val center = floatArrayOf(0f, 0f)
            toPoster.mapPoints(center)
            canvas.save()
            canvas.concat(inverse)
            canvas.clipPath(outline)
            canvas.scale(1.07f, 1.07f, center[0], center[1])
            val backdropPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val vibrance = ColorMatrix()
            vibrance.setSaturation(1.45f)
            backdropPaint.colorFilter = ColorMatrixColorFilter(vibrance)
            backdropPaint.alpha = alpha
            canvas.drawBitmap(backdrop, null, RectF(0f, 0f, posterW, posterH), backdropPaint)
            canvas.restore()
        }

        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.color = mix(Color.WHITE, tint, 0.3f)
        body.alpha = 46 * alpha / 255
        canvas.drawRoundRect(rect, radius, radius, body)

        val light = Paint(Paint.ANTI_ALIAS_FLAG)
        light.shader =
            LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb(115 * alpha / 255, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Color.argb(60 * alpha / 255, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.42f, 0.74f, 1f),
                Shader.TileMode.CLAMP,
            )
        canvas.drawRoundRect(rect, radius, radius, light)

        if (shine >= 0f) {
            val band = Paint(Paint.ANTI_ALIAS_FLAG)
            val startX = rect.left - cw * 0.9f + shine * cw * 2.2f
            band.shader =
                LinearGradient(
                    startX,
                    rect.top,
                    startX + cw * 0.9f,
                    rect.bottom,
                    intArrayOf(
                        Color.argb(0, 255, 255, 255),
                        Color.argb(0, 255, 255, 255),
                        Color.argb(80 * alpha / 255, 255, 255, 255),
                        Color.argb(0, 255, 255, 255),
                        Color.argb(0, 255, 255, 255),
                    ),
                    floatArrayOf(0f, 0.34f, 0.5f, 0.66f, 1f),
                    Shader.TileMode.CLAMP,
                )
            canvas.drawRoundRect(rect, radius, radius, band)
        }

        val rim = Paint(Paint.ANTI_ALIAS_FLAG)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = max(3f, cw * 0.013f)
        rim.shader =
            LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb(240 * alpha / 255, 255, 255, 255),
                    Color.argb(45 * alpha / 255, 255, 255, 255),
                    Color.argb(45 * alpha / 255, 255, 255, 255),
                    Color.argb(200 * alpha / 255, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.3f, 0.7f, 1f),
                Shader.TileMode.CLAMP,
            )
        canvas.drawRoundRect(rect, radius, radius, rim)

        val inner = Paint(Paint.ANTI_ALIAS_FLAG)
        inner.style = Paint.Style.STROKE
        inner.strokeWidth = max(2f, cw * 0.005f)
        inner.color = Color.argb(55 * alpha / 255, 255, 255, 255)
        val inset = cw * 0.014f
        canvas.drawRoundRect(RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset), radius - inset, radius - inset, inner)
    }

    private fun starPath(
        cx: Float,
        cy: Float,
        length: Float,
    ): Path {
        val k = length * 0.1f
        val path = Path()
        path.moveTo(cx, cy - length)
        path.quadTo(cx + k, cy - k, cx + length, cy)
        path.quadTo(cx + k, cy + k, cx, cy + length)
        path.quadTo(cx - k, cy + k, cx - length, cy)
        path.quadTo(cx - k, cy - k, cx, cy - length)
        path.close()
        return path
    }

    private fun drawSparkle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        length: Float,
        alpha: Int,
    ) {
        if (length <= 1f) return
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader =
            android.graphics.RadialGradient(
                cx,
                cy,
                length * 0.55f,
                Color.argb(110 * alpha / 255, 255, 255, 255),
                Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        canvas.drawCircle(cx, cy, length * 0.55f, glow)
        val star = Paint(Paint.ANTI_ALIAS_FLAG)
        star.color = Color.WHITE
        star.alpha = 240 * alpha / 255
        canvas.drawPath(starPath(cx, cy, length), star)
        canvas.save()
        canvas.rotate(45f, cx, cy)
        star.alpha = 170 * alpha / 255
        canvas.drawPath(starPath(cx, cy, length * 0.55f), star)
        canvas.restore()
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
        canvas.drawBitmap(bitmap, Rect(srcLeft, srcTop, srcLeft + side, srcTop + side), dest, paint)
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
        waves: Boolean,
    ) {
        canvas.drawRect(cx - s * 0.7f, cy - s * 0.35f, cx - s * 0.2f, cy + s * 0.35f, ink)
        triangle(canvas, cx - s * 0.2f, cy - s * 0.35f, cx - s * 0.2f, cy + s * 0.35f, cx + s * 0.6f, cy + s * 0.9f, ink)
        triangle(canvas, cx - s * 0.2f, cy - s * 0.35f, cx + s * 0.6f, cy - s * 0.9f, cx + s * 0.6f, cy + s * 0.9f, ink)
        if (waves) {
            val p = strokePaint(ink)
            p.strokeWidth = max(2f, s * 0.22f)
            canvas.drawArc(RectF(cx - s * 0.1f, cy - s * 0.7f, cx + s * 1.3f, cy + s * 0.7f), -50f, 100f, false, p)
            canvas.drawArc(RectF(cx - s * 0.1f, cy - s * 1.2f, cx + s * 1.9f, cy + s * 1.2f), -50f, 100f, false, p)
        }
    }
}
