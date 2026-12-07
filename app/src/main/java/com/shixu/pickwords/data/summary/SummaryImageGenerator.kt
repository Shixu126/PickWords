package com.shixu.pickwords.data.summary

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.shixu.pickwords.R
import com.shixu.pickwords.data.profile.UserProfile
import com.shixu.pickwords.model.HeatmapDay
import com.shixu.pickwords.model.PeriodSummary
import com.shixu.pickwords.model.SummaryPeriod
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SummaryPalette(
    val background: Int,
    val surface: Int,
    val surfaceHigh: Int,
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondary: Int,
    val tertiary: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outline: Int
)

data class GeneratedSummary(
    val file: File,
    val bitmap: Bitmap
)

class SummaryImageGenerator(private val context: Context) {

    private val appIcon: Bitmap? by lazy {
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_foreground)
    }

    suspend fun generate(
        summary: PeriodSummary,
        calendar: List<HeatmapDay>,
        profile: UserProfile,
        avatar: Bitmap?,
        palette: SummaryPalette
    ): GeneratedSummary = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawSummary(canvas, summary, calendar, profile, avatar, palette)
        val dir = File(context.cacheDir, "summary").apply { mkdirs() }
        val file = File(dir, "learning_summary.png")
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IllegalStateException("学习总结图片保存失败")
            }
        }
        GeneratedSummary(file, bitmap)
    }

    private fun drawSummary(
        canvas: Canvas,
        summary: PeriodSummary,
        calendar: List<HeatmapDay>,
        profile: UserProfile,
        avatar: Bitmap?,
        p: SummaryPalette
    ) {
        drawBackground(canvas, p)
        drawBrandHeader(canvas, summary, p)
        drawHeadline(canvas, summary, p)
        drawHero(canvas, summary, p)
        drawMetricStrip(canvas, summary, p)
        if (summary.period == SummaryPeriod.LAST_30_DAYS) {
            drawCalendarCard(canvas, calendar, p)
        } else {
            drawShortContentCard(canvas, summary, p)
        }
        drawFooter(canvas, summary, profile, avatar, p)
    }

    private fun drawBackground(canvas: Canvas, p: SummaryPalette) {
        canvas.drawColor(p.background)
        canvas.drawCircle(1040f, 20f, 330f, fill(withAlpha(p.secondary, 10)))
        canvas.drawCircle(10f, 860f, 300f, fill(withAlpha(p.tertiary, 8)))
    }

    private fun drawBrandHeader(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        val icon = appIcon
        if (icon != null) {
            canvas.drawBitmap(icon, null, Rect(64, 56, 152, 144), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawRoundRect(RectF(68f, 60f, 148f, 140f), 20f, 20f, fill(p.primary))
            drawCentered(canvas, "拾", 108f, 118f, textPaint(34f, p.onPrimary, bold = true))
        }
        canvas.drawText("拾词  PickWords", 172f, 110f, textPaint(32f, p.onSurface, bold = true))
        canvas.drawText(
            "LEARNING SUMMARY",
            172f,
            140f,
            textPaint(15f, p.onSurfaceVariant, bold = true).apply { letterSpacing = 0.12f }
        )
        drawRightFitted(
            canvas = canvas,
            text = dateRange(summary),
            right = 1008f,
            baseline = 112f,
            maxWidth = 390f,
            paint = textPaint(22f, p.onSurfaceVariant)
        )
    }

    private fun drawHeadline(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        val title = when {
            summary.period.days == 1 && summary.answered > 0 -> "今天，也拾起了几个词"
            summary.period.days == 1 -> "今天，先从几个词开始"
            else -> "最近 " + summary.period.days + " 天，慢慢积累"
        }
        drawFittedText(
            canvas = canvas,
            text = title,
            x = 72f,
            baseline = 232f,
            maxWidth = 936f,
            paint = textPaint(52f, p.onSurface, bold = true, serif = true)
        )
        canvas.drawText(
            dateRange(summary) + " · 学习总结",
            72f,
            274f,
            textPaint(23f, p.onSurfaceVariant)
        )
    }

    private fun drawHero(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        val card = RectF(72f, 306f, 1008f, 536f)
        canvas.drawRoundRect(card, 36f, 36f, fill(p.surfaceHigh))
        drawBorder(canvas, card, 36f, withAlpha(p.outline, 42), 1.4f)

        canvas.drawRoundRect(RectF(104f, 338f, 110f, 492f), 3f, 3f, fill(p.primary))
        canvas.drawText("答题总数", 130f, 350f, textPaint(23f, p.onSurfaceVariant))
        drawFittedText(
            canvas = canvas,
            text = summary.answered.toString(),
            x = 126f,
            baseline = 458f,
            maxWidth = 430f,
            paint = textPaint(94f, p.primary, bold = true, serif = true)
        )
        canvas.drawText(
            "答对 " + summary.correct + " 道",
            130f,
            514f,
            textPaint(23f, p.onSurfaceVariant)
        )

        canvas.drawLine(
            692f,
            350f,
            692f,
            505f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(p.outline, 42)
                strokeWidth = 1.4f
            }
        )

        val cx = 838f
        val cy = 420f
        val radius = 66f
        canvas.drawCircle(
            cx,
            cy,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 13f
                strokeCap = Paint.Cap.ROUND
                color = withAlpha(p.primary, 32)
            }
        )
        canvas.drawArc(
            RectF(cx - radius, cy - radius, cx + radius, cy + radius),
            -90f,
            360f * summary.accuracy.coerceIn(0f, 1f),
            false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 13f
                strokeCap = Paint.Cap.ROUND
                color = p.primary
            }
        )
        drawCentered(canvas, (summary.accuracy * 100).roundToInt().toString() + "%", cx, cy + 12f, textPaint(39f, p.primary, bold = true))
        drawCentered(canvas, "正确率", cx, cy + 46f, textPaint(20f, p.onSurfaceVariant))
    }

    private fun drawMetricStrip(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        val card = RectF(72f, 558f, 1008f, 712f)
        canvas.drawRoundRect(card, 32f, 32f, fill(p.surface))
        drawBorder(canvas, card, 32f, withAlpha(p.outline, 38), 1.2f)
        val labels = listOf("新学单词", "复习次数", "学习天数")
        val values = listOf(
            summary.newLearned.toString(),
            summary.reviewed.toString(),
            summary.studyDays.toString()
        )
        val starts = listOf(104f, 416f, 728f)
        labels.forEachIndexed { index, label ->
            val x = starts[index]
            canvas.drawText(label, x, 608f, textPaint(20f, p.onSurfaceVariant))
            drawFittedText(
                canvas = canvas,
                text = values[index],
                x = x,
                baseline = 668f,
                maxWidth = 230f,
                paint = textPaint(40f, p.onSurface, bold = true)
            )
            if (index < 2) {
                canvas.drawLine(
                    x + 280f,
                    584f,
                    x + 280f,
                    686f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = withAlpha(p.outline, 38)
                        strokeWidth = 1.2f
                    }
                )
            }
        }
    }

    private fun drawCalendarCard(canvas: Canvas, calendar: List<HeatmapDay>, p: SummaryPalette) {
        val card = RectF(72f, 734f, 1008f, 1134f)
        canvas.drawRoundRect(card, 34f, 34f, fill(p.surfaceHigh))
        drawBorder(canvas, card, 34f, withAlpha(p.outline, 38), 1.2f)

        val studyDays = calendar.count { !it.isFuture && it.answered > 0 }
        canvas.drawText("学习日历", 104f, 794f, textPaint(29f, p.onSurface, bold = true, serif = true))
        drawRightFitted(
            canvas = canvas,
            text = "最近 12 周 · 学习 " + studyDays + " 天",
            right = 976f,
            baseline = 794f,
            maxWidth = 430f,
            paint = textPaint(19f, p.onSurfaceVariant)
        )

        val weeks = calendar.chunked(7)
        val cellWidth = 58f
        val cellHeight = 30f
        val gapX = 8f
        val gapY = 7f
        val gridLeft = 148f
        val gridTop = 832f
        val weekLabels = listOf("一", "", "三", "", "五", "", "日")
        weekLabels.forEachIndexed { row, label ->
            if (label.isNotEmpty()) {
                canvas.drawText(
                    label,
                    112f,
                    gridTop + row * (cellHeight + gapY) + 21f,
                    textPaint(17f, p.onSurfaceVariant)
                )
            }
        }
        weeks.take(12).forEachIndexed { weekIndex, days ->
            days.take(7).forEachIndexed { row, day ->
                val x = gridLeft + weekIndex * (cellWidth + gapX)
                val y = gridTop + row * (cellHeight + gapY)
                val color = when {
                    day.isFuture -> withAlpha(p.outline, 18)
                    day.answered <= 0 -> withAlpha(p.onSurfaceVariant, 20)
                    day.level <= 1 -> withAlpha(p.primary, 64)
                    day.level == 2 -> withAlpha(p.primary, 112)
                    day.level == 3 -> withAlpha(p.primary, 170)
                    else -> p.primary
                }
                canvas.drawRoundRect(
                    RectF(x, y, x + cellWidth, y + cellHeight),
                    7f,
                    7f,
                    fill(color)
                )
            }
        }
        canvas.drawText("颜色越深，答题越多", 104f, 1112f, textPaint(18f, p.onSurfaceVariant))
        drawRightFitted(
            canvas = canvas,
            text = "按自然周排列",
            right = 976f,
            baseline = 1112f,
            maxWidth = 300f,
            paint = textPaint(18f, p.onSurfaceVariant)
        )
    }

    private fun drawShortContentCard(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        val card = RectF(72f, 734f, 1008f, 1134f)
        canvas.drawRoundRect(card, 34f, 34f, fill(p.surfaceHigh))
        drawBorder(canvas, card, 34f, withAlpha(p.outline, 38), 1.2f)
        if (summary.period.days > 1) {
            drawDailyChart(canvas, summary, p)
        } else {
            drawTodayNote(canvas, summary, p)
        }
    }

    private fun drawDailyChart(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        canvas.drawText("每日答题", 104f, 794f, textPaint(29f, p.onSurface, bold = true, serif = true))
        drawRightFitted(
            canvas = canvas,
            text = "共 " + summary.answered + " 道",
            right = 976f,
            baseline = 794f,
            maxWidth = 260f,
            paint = textPaint(19f, p.onSurfaceVariant)
        )
        val left = 112f
        val right = 968f
        val top = 844f
        val bottom = 1012f
        canvas.drawLine(
            left,
            bottom,
            right,
            bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(p.outline, 90)
                strokeWidth = 1.5f
            }
        )
        for (i in 1..2) {
            val y = top + (bottom - top) * (i / 3f)
            canvas.drawLine(
                left,
                y,
                right,
                y,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(p.outline, 32)
                    strokeWidth = 1f
                }
            )
        }
        val maxValue = max(1, summary.daily.maxOfOrNull { it.answered } ?: 0)
        val slot = (right - left) / summary.daily.size.coerceAtLeast(1).toFloat()
        val barWidth = min(46f, slot * 0.48f)
        summary.daily.forEachIndexed { index, day ->
            if (day.answered <= 0) return@forEachIndexed
            val height = (bottom - top) * (day.answered.toFloat() / maxValue.toFloat())
            val x = left + index * slot + (slot - barWidth) / 2f
            val color = if (index == summary.daily.lastIndex) p.primary else withAlpha(p.primary, 130)
            canvas.drawRoundRect(
                RectF(x, bottom - height, x + barWidth, bottom),
                barWidth / 2f,
                barWidth / 2f,
                fill(color)
            )
        }
        if (summary.daily.all { it.answered <= 0 }) {
            drawCentered(canvas, "还没有答题记录", (left + right) / 2f, 940f, textPaint(22f, p.onSurfaceVariant))
        }
        canvas.drawText(shortDate(summary.startDate), left, 1052f, textPaint(18f, p.onSurfaceVariant))
        drawRight(canvas, shortDate(summary.endDate), right, 1052f, textPaint(18f, p.onSurfaceVariant))
        canvas.drawText(
            "学习 " + summary.studyDays + " 天 · 答对 " + summary.correct + " 道",
            104f,
            1108f,
            textPaint(18f, p.primary, bold = true)
        )
    }

    private fun drawTodayNote(canvas: Canvas, summary: PeriodSummary, p: SummaryPalette) {
        canvas.drawText("今天的小结", 104f, 794f, textPaint(29f, p.onSurface, bold = true, serif = true))
        drawWrapped(
            canvas = canvas,
            text = insightFor(summary),
            x = 104f,
            y = 846f,
            maxWidth = 820f,
            textSize = 26f,
            lineHeight = 40f,
            color = p.onSurfaceVariant,
            maxLines = 3
        )
        canvas.drawText(
            if (summary.answered > 0) {
                "今天答题 " + summary.answered + " 道 · 答对 " + summary.correct + " 道"
            } else {
                "今天还没有答题记录"
            },
            104f,
            1044f,
            textPaint(25f, p.primary, bold = true)
        )
        canvas.drawLine(
            104f,
            1082f,
            976f,
            1082f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(p.outline, 30)
                strokeWidth = 1f
            }
        )
        canvas.drawText(
            "打开拾词，从第一个词开始。",
            104f,
            1114f,
            textPaint(18f, p.onSurfaceVariant)
        )
    }

    private fun drawFooter(
        canvas: Canvas,
        summary: PeriodSummary,
        profile: UserProfile,
        avatar: Bitmap?,
        p: SummaryPalette
    ) {
        canvas.drawLine(
            72f,
            1168f,
            1008f,
            1168f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(p.outline, 55)
                strokeWidth = 1.2f
            }
        )
        canvas.drawText(
            "SHIXU · PICKWORDS",
            72f,
            1215f,
            textPaint(19f, p.onSurfaceVariant, bold = true).apply { letterSpacing = 0.08f }
        )
        drawWrapped(
            canvas = canvas,
            text = "把每天拾起的词，留成一张图。",
            x = 72f,
            y = 1258f,
            maxWidth = 430f,
            textSize = 24f,
            lineHeight = 34f,
            color = p.onSurfaceVariant,
            maxLines = 2
        )
        canvas.drawText(
            "完全离线 · 数据留在本机",
            72f,
            1360f,
            textPaint(18f, withAlpha(p.onSurfaceVariant, 175))
        )

        val chip = RectF(540f, 1190f, 1008f, 1330f)
        canvas.drawRoundRect(chip, 44f, 44f, fill(p.surfaceHigh))
        drawBorder(canvas, chip, 44f, withAlpha(p.outline, 32), 1.2f)
        val avatarCenterX = 608f
        val avatarCenterY = 1259f
        drawAvatar(canvas, profile, avatar, avatarCenterX, avatarCenterY, 42f, p)
        drawFittedText(
            canvas = canvas,
            text = profile.nickname.ifBlank { UserProfile.DEFAULT_NICKNAME },
            x = 676f,
            baseline = 1251f,
            maxWidth = 300f,
            paint = textPaint(28f, p.onSurface, bold = true)
        )
        canvas.drawText(
            "拾词 · 学习记录",
            676f,
            1291f,
            textPaint(19f, p.onSurfaceVariant)
        )
    }

    private fun drawAvatar(
        canvas: Canvas,
        profile: UserProfile,
        avatar: Bitmap?,
        cx: Float,
        cy: Float,
        radius: Float,
        p: SummaryPalette
    ) {
        val circle = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(circle)
        if (avatar != null) {
            val side = min(avatar.width, avatar.height).toFloat()
            val left = (avatar.width - side) / 2f
            val top = (avatar.height - side) / 2f
            val src = Rect(left.toInt(), top.toInt(), (left + side).toInt(), (top + side).toInt())
            val dst = Rect(
                (cx - radius).toInt(),
                (cy - radius).toInt(),
                (cx + radius).toInt(),
                (cy + radius).toInt()
            )
            canvas.drawBitmap(avatar, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val customColor = profile.avatarColor?.toInt()
            canvas.drawCircle(cx, cy, radius, fill(customColor ?: p.primaryContainer))
            drawCentered(
                canvas,
                profile.nickname.take(1).ifBlank { "拾" },
                cx,
                cy + 13f,
                textPaint(36f, if (customColor != null) Color.WHITE else p.onPrimaryContainer, bold = true)
            )
        }
        canvas.restore()
        canvas.drawCircle(
            cx,
            cy,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = withAlpha(p.primary, 90)
            }
        )
    }

    private fun insightFor(summary: PeriodSummary): String {
        if (summary.answered <= 0) {
            return "这段时间还没有答题记录。打开拾词，从第一个词开始。"
        }
        return when {
            summary.accuracy >= 0.85f -> "正确率很稳，节奏也很好。记得给错词留一点复习时间。"
            summary.reviewed > 0 -> "错词正在被重新拾起，慢慢来，记忆会更牢。"
            else -> "每天几个词，时间会替你把它们连起来。"
        }
    }

    private fun drawBorder(canvas: Canvas, rect: RectF, radius: Float, color: Int, width: Float) {
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = width
                this.color = color
            }
        )
    }

    private fun textPaint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        serif: Boolean = false
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(
            if (serif) "serif" else "sans-serif",
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
    }

    private fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    private fun drawCentered(canvas: Canvas, text: String, cx: Float, baseline: Float, paint: Paint) {
        canvas.drawText(text, cx - paint.measureText(text) / 2f, baseline, paint)
    }

    private fun drawRight(canvas: Canvas, text: String, right: Float, baseline: Float, paint: Paint) {
        canvas.drawText(text, right - paint.measureText(text), baseline, paint)
    }

    private fun drawRightFitted(
        canvas: Canvas,
        text: String,
        right: Float,
        baseline: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        val original = paint.textSize
        while (paint.measureText(text) > maxWidth && paint.textSize > 16f) {
            paint.textSize -= 1f
        }
        drawRight(canvas, text, right, baseline, paint)
        paint.textSize = original
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        val original = paint.textSize
        while (paint.measureText(text) > maxWidth && paint.textSize > 20f) {
            paint.textSize -= 1f
        }
        canvas.drawText(text, x, baseline, paint)
        paint.textSize = original
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        textSize: Float,
        lineHeight: Float,
        color: Int,
        maxLines: Int = 4
    ) {
        val paint = textPaint(textSize, color)
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        for (char in text) {
            if (paint.measureText(current.toString() + char) > maxWidth && current.isNotEmpty()) {
                lines += current.toString()
                current.clear()
                if (lines.size >= maxLines) break
            }
            current.append(char)
        }
        if (current.isNotEmpty() && lines.size < maxLines) lines += current.toString()
        lines.forEachIndexed { index, line ->
            canvas.drawText(line, x, y + index * lineHeight, paint)
        }
    }

    private fun dateRange(summary: PeriodSummary): String {
        val formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.SIMPLIFIED_CHINESE)
        return if (summary.startDate == summary.endDate) {
            summary.startDate.format(formatter)
        } else {
            summary.startDate.format(formatter) + " — " + summary.endDate.format(formatter)
        }
    }

    private fun shortDate(date: LocalDate): String =
        date.monthValue.toString() + "月" + date.dayOfMonth + "日"
}