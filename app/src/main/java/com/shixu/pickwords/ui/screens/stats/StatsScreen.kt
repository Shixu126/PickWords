package com.shixu.pickwords.ui.screens.stats

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.SummaryPeriod
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.HeatmapDay
import com.shixu.pickwords.model.DayActivity
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppCard
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.ErrorState
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.PageHeading
import com.shixu.pickwords.ui.components.SectionTitle
import com.shixu.pickwords.ui.components.StatusBadge
import com.shixu.pickwords.ui.components.formatPercent
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsRoute(
    container: AppContainer,
    onOpenWord: (Long) -> Unit,
    onOpenCalendar: (LocalDate?) -> Unit,
    onOpenBook: (Long) -> Unit
) {
    val viewModel: StatsViewModel = appViewModel { StatsViewModel(it) }
    val summaryViewModel: SummaryImageViewModel = appViewModel { SummaryImageViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summaryState by summaryViewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current
    val summaryPalette = currentSummaryPalette()
    var showSummarySheet by remember { mutableStateOf(false) }

    val saveSummary = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) summaryViewModel.saveImage(uri)
    }

    LaunchedEffect(Unit) {
        summaryViewModel.events.collect { event ->
            if (event is SummaryImageEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    when {
        state.loading -> Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) { androidx.compose.material3.CircularProgressIndicator() }
        state.error != null -> Box(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) { ErrorState(state.error.orEmpty()) }
        else -> StatsContent(
            state = state,
            onPeriod = viewModel::setPeriod,
            onOpenWord = onOpenWord,
            onOpenCalendar = onOpenCalendar,
            onOpenBook = onOpenBook,
            onOpenSummary = {
                showSummarySheet = true
                summaryViewModel.open(summaryPalette)
            }
        )
    }

    if (showSummarySheet) {
        LearningSummarySheet(
            state = summaryState,
            onDismiss = { showSummarySheet = false },
            onPeriod = { period -> summaryViewModel.selectPeriod(period, summaryPalette) },
            onRegenerate = { summaryViewModel.generate(summaryPalette) },
            onSave = {
                val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                saveSummary.launch("拾词-学习总结-${summaryState.period.label.replace(" ", "")}-$stamp.png")
            },
            onShare = {
                val file = summaryState.file
                if (file != null) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "分享学习总结"))
                }
            }
        )
    }
}

@Composable
private fun StatsContent(
    state: StatsUiState,
    onPeriod: (Int) -> Unit,
    onOpenWord: (Long) -> Unit,
    onOpenCalendar: (LocalDate?) -> Unit,
    onOpenBook: (Long) -> Unit,
    onOpenSummary: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            PageHeading("统计", "用真实记录，看见一点一滴的积累")
        }
        item { TodayHero(state) }
        item { SummaryActionCard(onOpenSummary) }
        item { StreakCard(state) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("学习趋势")
                PeriodSelector(period = state.periodDays, onPeriod = onPeriod)
                TrendCard(state)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    "学习日历",
                    actionLabel = "完整日历",
                    onAction = { onOpenCalendar(null) }
                )
                HeatmapCard(state, onOpenCalendar)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("词书进度")
                BookProgressCard(state.books, onOpenBook)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("错词排行 TOP 10")
                TopErrorsCard(state.topErrors, onOpenWord)
            }
        }
    }
}

@Composable
private fun TodayHero(state: StatsUiState) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "今日答题",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${state.today.answered}",
                        style = MaterialTheme.typography.displayMedium
                    )
                    Text(
                        "答对 ${state.today.correct} 道",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                }
                AccuracyGauge(state.today.correct, state.today.answered)
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f))
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                HeroMetric("今日新增", "${state.today.newLearned}", Modifier.weight(1f))
                HeroMetric("今日复习", "${state.today.reviewed}", Modifier.weight(1f))
                HeroMetric(
                    "正确率",
                    formatPercent(
                        if (state.today.answered == 0) 0f
                        else state.today.correct.toFloat() / state.today.answered
                    ),
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AccuracyGauge(correct: Int, answered: Int) {
    val accuracy = if (answered <= 0) 0f else (correct.toFloat() / answered).coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.13f)
        val progressColor = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2f + 2.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * accuracy,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatPercent(accuracy), style = MaterialTheme.typography.titleLarge)
            Text(
                "正确率",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun SummaryActionCard(onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            ) {
                Icon(
                    Icons.Rounded.Image,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp).size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("学习总结图", style = MaterialTheme.typography.titleMedium)
                Text(
                    "把今天或这段时间的学习，做成一张可分享的图片",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Rounded.Share,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun StreakCard(state: StatsUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(
                    Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp).size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("连续学习", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${state.currentStreak} 天", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.width(20.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.width(20.dp))
            Column {
                Text("历史最长", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${state.longestStreak} 天", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodSelector(period: Int, onPeriod: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = period == 7,
            onClick = { onPeriod(7) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            label = { Text("最近 7 天") }
        )
        SegmentedButton(
            selected = period == 30,
            onClick = { onPeriod(30) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            label = { Text("最近 30 天") }
        )
    }
}

@Composable
private fun TrendCard(state: StatsUiState) {
    AppCard(contentPadding = PaddingValues(18.dp)) {
        if (state.trend.all { it.answered == 0 }) {
            EmptyState(
                icon = Icons.Rounded.BarChart,
                title = "还没有答题数据",
                description = "开始学习后，这里会按天展示真实的学习量。"
            )
            return@AppCard
        }
        var selectedIndex by remember(state.periodDays) {
            mutableIntStateOf(state.trend.lastIndex.coerceAtLeast(0))
        }
        val selected = state.trend.getOrNull(selectedIndex)
        LaunchedEffect(state.trend) {
            selectedIndex = state.trend.lastIndex.coerceAtLeast(0)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    selected?.let { "${DateUtils.formatShortDate(it.date)} · ${it.answered} 题" } ?: "",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    selected?.let { "答对 ${it.correct} 道 · 正确率 ${formatPercent(if (it.answered == 0) 0f else it.correct.toFloat() / it.answered)}" } ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "最多 ${state.trend.maxOfOrNull { it.answered } ?: 0} 题",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(14.dp))
        StudyTrendChart(
            points = state.trend,
            selectedIndex = selectedIndex,
            onSelect = { selectedIndex = it }
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                state.trend.firstOrNull()?.let { DateUtils.formatShortDate(it.date) } ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                state.trend.lastOrNull()?.let { DateUtils.formatShortDate(it.date) } ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudyTrendChart(
    points: List<TrendPoint>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val selectedColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .pointerInput(points) {
                detectTapGestures { offset ->
                    if (points.isNotEmpty() && size.width > 0) {
                        val index = (offset.x / (size.width.toFloat() / points.size))
                            .toInt()
                            .coerceIn(0, points.lastIndex)
                        onSelect(index)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxValue = (points.maxOfOrNull { it.answered } ?: 1).coerceAtLeast(1)
            val bottom = size.height - 2.dp.toPx()
            val topPadding = 8.dp.toPx()
            val chartHeight = size.height - topPadding - 12.dp.toPx()
            // Quiet horizontal guides
            for (i in 0..3) {
                val y = topPadding + chartHeight * (i / 3f)
                drawLine(
                    color = track.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            val slot = size.width / points.size.coerceAtLeast(1)
            points.forEachIndexed { index, point ->
                val ratio = point.answered.toFloat() / maxValue.toFloat()
                val barHeight = (chartHeight * ratio).coerceAtLeast(if (point.answered > 0) 3.dp.toPx() else 0f)
                val barWidth = (slot * 0.58f).coerceAtLeast(2.dp.toPx())
                val left = index * slot + (slot - barWidth) / 2f
                val top = bottom - barHeight
                drawRoundRect(
                    color = if (index == selectedIndex) selectedColor else primary.copy(alpha = 0.35f),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}

@Composable
private fun HeatmapCard(state: StatsUiState, onOpenCalendar: (LocalDate?) -> Unit) {
    AppCard(contentPadding = PaddingValues(18.dp)) {
        val weeks = state.heatmapDays.chunked(7)
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.padding(top = 0.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(7) { index ->
                    Text(
                        when (index) {
                            0 -> "一"
                            2 -> "三"
                            4 -> "五"
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weeks.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { day ->
                            HeatCell(day, onClick = { onOpenCalendar(day.date) })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "最近 12 周 · 颜色越深答题越多",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text("少", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            (0..4).forEach { level ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 1.dp)
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(heatColor(level))
                )
            }
            Spacer(Modifier.width(4.dp))
            Text("多", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.heatmapDays.all { it.answered == 0 }) {
            Spacer(Modifier.height(8.dp))
            Text(
                "还没有学习记录。完成答题后，这里会亮起。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun heatColor(level: Int): Color {
    return when (level) {
        0 -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
        1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.66f)
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
private fun HeatCell(day: HeatmapDay, onClick: () -> Unit) {
    val modifier = Modifier
        .size(14.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(if (day.isFuture) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f) else heatColor(day.level))
        .then(
            if (!day.isFuture) {
                Modifier
                    .clickable(onClick = onClick)
                    .semantics {
                        contentDescription = "${DateUtils.formatShortDate(day.date)}，答题 ${day.answered} 题"
                    }
            } else Modifier
        )
    Box(modifier = modifier)
}

@Composable
private fun BookProgressCard(books: List<BookSummary>, onOpenBook: (Long) -> Unit) {
    if (books.isEmpty()) {
        AppCard {
            EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "还没有词书",
                description = "创建词书并开始学习后，这里会显示每本词书的学习进度。"
            )
        }
        return
    }
    AppCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
        books.forEachIndexed { index, book ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBook(book.bookId) }
                    .padding(vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(book.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(
                        formatPercent(book.progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "${book.learnedWords} / ${book.totalWords} 已学习 · ${book.masteredWords} 个完全学会",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(7.dp))
                LinearProgressIndicator(
                    progress = { book.progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {}
                )
            }
            if (index != books.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
private fun TopErrorsCard(words: List<com.shixu.pickwords.data.local.WordEntity>, onOpenWord: (Long) -> Unit) {
    if (words.isEmpty()) {
        AppCard {
            EmptyState(
                icon = Icons.Rounded.CheckCircle,
                title = "错词排行还是空的",
                description = "答错过的单词会按错误次数出现在这里。"
            )
        }
        return
    }
    AppCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
        words.forEachIndexed { index, word ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenWord(word.id) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (index < 3) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (index < 3) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        word.term,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        word.meaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(word.status)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${word.errorCount} 次",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (index != words.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                )
            }
        }
    }
}