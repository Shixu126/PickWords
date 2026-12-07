package com.shixu.pickwords.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.domain.CalendarCell
import com.shixu.pickwords.domain.StatsCalculator
import com.shixu.pickwords.model.DayDetail
import com.shixu.pickwords.model.DayWord
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.ErrorState
import com.shixu.pickwords.ui.components.LoadingState
import com.shixu.pickwords.ui.components.StatusBadge
import com.shixu.pickwords.ui.components.formatPercent
import java.time.LocalDate
import java.time.YearMonth

private val weekDays = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun CalendarRoute(
    container: AppContainer,
    initialDate: String?,
    onBack: () -> Unit,
    onOpenWord: (Long) -> Unit
) {
    val viewModel: CalendarViewModel = appViewModel(key = "calendar") {
        CalendarViewModel(it, initialDate)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("学习日历", onBack)
        when {
            state.loading -> LoadingState(modifier = Modifier.weight(1f))
            state.error != null -> ErrorState(
                state.error.orEmpty(),
                modifier = Modifier.weight(1f)
            )
            else -> CalendarContent(
                state = state,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
                onToday = viewModel::goToToday,
                onSelectDate = viewModel::selectDate,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (state.selectedDate != null) {
        DayDetailSheet(
            date = state.selectedDate,
            loading = state.dayLoading,
            detail = state.dayDetail,
            error = state.dayError,
            onDismiss = viewModel::clearDay,
            onOpenWord = { wordId ->
                viewModel.clearDay()
                onOpenWord(wordId)
            }
        )
    }
}

@Composable
private fun CalendarContent(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "上个月")
                }
                Text(
                    DateUtils.formatMonth(state.month),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onNext,
                    enabled = state.month < YearMonth.from(state.today)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "下个月")
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "本月答题 ${state.monthAnswered} 道",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onToday) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("今天")
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { day ->
                    Text(
                        day,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cell ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (cell.date != null) {
                                    CalendarDayCell(
                                        cell = cell,
                                        selected = cell.date == state.selectedDate,
                                        onClick = { onSelectDate(cell.date!!) }
                                    )
                                } else {
                                    Spacer(Modifier.height(62.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "颜色越深，当天答题越多",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                (0..4).forEach { level ->
                    Box(
                        Modifier
                            .padding(horizontal = 1.5.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(calendarHeatColor(level))
                    )
                }
            }
        }
        if (state.monthAnswered == 0) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "这个月还没有学习记录",
                        description = "答题后，每一天都会留下真实的答题数量。"
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(cell: CalendarCell, selected: Boolean, onClick: () -> Unit) {
    val answered = cell.stat?.answered ?: 0
    val level = StatsCalculator.heatLevel(answered)
    val background = calendarHeatColor(level)
    val today = cell.isToday
    val contentColor = if (level >= 3) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = !cell.isFuture, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = if (cell.isFuture) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f) else background,
        contentColor = if (cell.isFuture) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else contentColor,
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, borderColor) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${cell.date?.dayOfMonth ?: ""}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (today) FontWeight.Bold else FontWeight.Normal
                )
                if (today) {
                    Spacer(Modifier.width(2.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (level >= 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "$answered 题",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (level >= 3) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun calendarHeatColor(level: Int): Color = when (level) {
    0 -> MaterialTheme.colorScheme.surfaceContainerLow
    1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
    3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
    else -> MaterialTheme.colorScheme.primary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayDetailSheet(
    date: LocalDate?,
    loading: Boolean,
    detail: DayDetail?,
    error: String?,
    onDismiss: () -> Unit,
    onOpenWord: (Long) -> Unit
) {
    if (date == null) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(DateUtils.formatFullDate(date), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "当天的真实答题记录",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            when {
                loading -> Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                error != null -> Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) { ErrorState(error) }
                detail == null || detail.answered == 0 -> EmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "这一天没有学习记录",
                    description = "没有答题记录的日期保持为空，不会生成虚构数据。",
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    DayMetrics(detail)
                    Spacer(Modifier.height(16.dp))
                    Text("当天学习过的单词", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(detail.words, key = { it.wordId }) { word ->
                            DayWordRow(word = word, onClick = { onOpenWord(word.wordId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayMetrics(detail: DayDetail) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                DayMetric("新增学习", "${detail.newLearned}", Modifier.weight(1f))
                DayMetric("复习", "${detail.reviewed}", Modifier.weight(1f))
                DayMetric("答题", "${detail.answered}", Modifier.weight(1f))
                DayMetric("正确率", formatPercent(detail.accuracy), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "答对 ${detail.correct} 道，共 ${detail.answered} 道",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DayMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayWordRow(word: DayWord, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        word.term,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(word.currentStatus)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    word.meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "当天作答 ${word.attempts} 次 · 答对 ${word.correct} 次" +
                        if (word.errorCount > 0) " · 累计错误 ${word.errorCount} 次" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}