package es.enylrad.luzhora.core.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.IconCompat
import es.enylrad.luzhora.core.designsystem.colorRes
import es.enylrad.luzhora.core.tariff.TariffPeriod
import kotlin.math.roundToInt

/**
 * Formats an hourly EUR/kWh price into a compact status-bar label in cents
 * (e.g. `0.144` -> `"14c"`, `0.089` -> `"9c"`, `1.052` -> `"105"`).
 */
internal fun formatPriceCentsLabel(priceEurPerKwh: Double): String {
    val cents = (priceEurPerKwh * CENTS_PER_EUR).roundToInt().coerceIn(0, MAX_DISPLAY_CENTS)
    return if (cents < THREE_DIGIT_CENTS) "${cents}c" else cents.toString()
}

/**
 * Renders a crisp monochrome status-bar icon showing the live price in cents (e.g. `14c`),
 * similar to weather temperature indicators.
 */
internal fun createPriceStatusIcon(priceEurPerKwh: Double): IconCompat {
    val label = formatPriceCentsLabel(priceEurPerKwh)
    val bitmap = Bitmap.createBitmap(STATUS_ICON_SIZE_PX, STATUS_ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        textSize = when (label.length) {
            1, 2 -> TWO_CHAR_TEXT_SIZE_PX
            else -> THREE_CHAR_TEXT_SIZE_PX
        }
    }

    val bounds = Rect()
    paint.getTextBounds(label, 0, label.length, bounds)
    val maxWidth = STATUS_ICON_SIZE_PX * MAX_TEXT_WIDTH_RATIO
    if (bounds.width() > maxWidth && bounds.width() > 0) {
        paint.textSize *= maxWidth / bounds.width().toFloat()
        paint.getTextBounds(label, 0, label.length, bounds)
    }

    val x = STATUS_ICON_SIZE_PX / 2f
    val y = STATUS_ICON_SIZE_PX / 2f - bounds.exactCenterY()
    canvas.drawText(label, x, y, paint)

    return IconCompat.createWithBitmap(bitmap)
}

/**
 * Renders a colored mini energy orb matching the active [TariffPeriod] (green / amber / red)
 * for the notification shade's large icon.
 */
internal fun createTariffOrbBitmap(context: Context, period: TariffPeriod): Bitmap {
    val size = LARGE_ICON_SIZE_PX
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val accent = ContextCompat.getColor(context, period.colorRes())
    val center = size / 2f

    // Soft outer halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(accent, HALO_ALPHA)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, center * HALO_RADIUS_RATIO, haloPaint)

    // Solid tariff core
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, center * CORE_RADIUS_RATIO, corePaint)

    // Crisp white lightning bolt
    val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    val boltPath = Path().apply {
        moveTo(size * 0.54f, size * 0.27f)
        lineTo(size * 0.36f, size * 0.54f)
        lineTo(size * 0.49f, size * 0.54f)
        lineTo(size * 0.45f, size * 0.73f)
        lineTo(size * 0.64f, size * 0.46f)
        lineTo(size * 0.51f, size * 0.46f)
        close()
    }
    canvas.drawPath(boltPath, boltPaint)

    return bitmap
}

private const val CENTS_PER_EUR = 100.0
private const val MAX_DISPLAY_CENTS = 999
private const val THREE_DIGIT_CENTS = 100
private const val STATUS_ICON_SIZE_PX = 96
private const val TWO_CHAR_TEXT_SIZE_PX = 76f
private const val THREE_CHAR_TEXT_SIZE_PX = 58f
private const val MAX_TEXT_WIDTH_RATIO = 0.94f
private const val LARGE_ICON_SIZE_PX = 128
private const val HALO_ALPHA = 72
private const val HALO_RADIUS_RATIO = 0.96f
private const val CORE_RADIUS_RATIO = 0.72f
