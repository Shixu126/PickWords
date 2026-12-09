package com.shixu.pickwords.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.RecentAnswer
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppCard
import com.shixu.pickwords.ui.components.BrandMark
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.ErrorState
import com.shixu.pickwords.ui.components.MetricCell
import com.shixu.pickwords.ui.components.SectionTitle
import com.shixu.pickwords.ui.components.formatAccuracy
import com.shixu.pickwords.ui.components.label
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeRoute(
    container: AppContainer,
    onStartLearn: () -> Unit,
    onStartReview: () -> Unit,
    onOpenWrongBook: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenBooks: () -> Unit,
    onOpenBook: (Long) -> Unit
) {
    val viewModel: HomeViewModel = appViewModel { HomeViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showBookSheet by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LoadingHome()
            state.error != null -> ErrorState(
                message = state.error.orEmpty(),
                modifier = Modifier.statusBarsPadding()
            )
            !state.hasBooks -> HomeWithoutBooks(onOpenBooks)
            else -> HomeContent(
                state = state,
                onSwitchBook = { showBookSheet = true },
                onStartLearn = onStartLearn,
                onStartReview = onStartReview,
                onOpenWrongBook = onOpenWrongBook,
                onOpenCalendar = onOpenCalendar,
                onOpenWord = onOpenBook,
                onOpenBook = onOpenBook
            )
        }

        if (showBookSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBookSheet = false },
                sheetState = sheetState
            ) {
                BookSwitcherSheet(
                    books = state.allBooks,
                    currentBookId = state.currentBook?.bookId,
                    onSelect = { bookId ->
                        viewModel.selectBook(bookId)
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            showBookSheet = false
                        }
                    },
                    onManageBooks = {
                        showBookSheet = false
                        onOpenBooks()
                    }
                )
            }
        }
    }
}

@Composable
private fun LoadingHome() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(400.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}

@Composable
private fun HomeWithoutBooks(onOpenBooks: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
    ) {
        item { BrandLine() }
        item {
            Spacer(Modifier.height(56.dp))
            EmptyState(
                icon = Icons.Rounded.MenuBook,
                title = "先建一本自己的词书",
                description = "拾词的学习记录保存在本机。创建词书后，可以从 CSV、JSON 或 TXT 导入单词；只有开启更新检查时才会访问 GitHub。",
                actionLabel = "前往词书",
                onAction = onOpenBooks
            )
        }
    }
}

@Composable
private fun BrandLine() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BrandMark(size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text("拾词", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onSwitchBook: () -> Unit,
    onStartLearn: () -> Unit,
    onStartReview: () -> Unit,
    onOpenWrongBook: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWord: (Long) -> Unit,
    onOpenBook: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            HomeHeader(state, onSwitchBook, onOpenBook)
        }
        item {
            QuickActions(
                state = state,
                onOpenWrongBook = onOpenWrongBook,
                onOpenCalendar = onOpenCalendar
            )
        }
        item {
            StudyStartActions(
                state = state,
                onStartLearn = onStartLearn,
                onStartReview = onStartReview
            )
        }
        item {
            TodayOverview(state)
        }
        item {
            DailyProgress(state)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("最近学习")
                RecentLearning(state.recentAnswers, onOpenWord)
            }
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, onSwitchBook: () -> Unit, onOpenBook: (Long) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("拾词", style = MaterialTheme.typography.titleLarge)
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        DateUtils.formatFullDate(),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            DateUtils.greeting(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(16.dp))
        val book = state.currentBook
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onSwitchBook),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Icon(
                        Icons.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.padding(9.dp).size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "当前词书",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        book?.name ?: "未选择词书",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (book != null) {
                    TextButton(onClick = { onOpenBook(book.bookId) }) {
                        Text("查看")
                    }
                    Spacer(Modifier.width(2.dp))
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "切换词书",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TodayOverview(state: HomeUiState) {
    AppCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
        Text(
            "今天",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            MetricCell(
                label = "今日新词",
                value = "${state.today.newLearned}",
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "今日复习",
                value = "${state.today.reviewed}",
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "正确率",
                value = formatAccuracy(state.today.correct, state.today.answered),
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "连续学习",
                value = "${state.streakDays}天",
                modifier = Modifier.weight(1f),
                valueColor = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DailyProgress(state: HomeUiState) {
    AppCard(contentPadding = PaddingValues(20.dp)) {
        SectionTitle("今日学习进度")
        Spacer(Modifier.height(16.dp))
        ProgressLine(
            label = "新词",
            progressText = "${state.today.newLearned} / ${state.settings.dailyNewLimit}",
            progress = if (state.settings.dailyNewLimit <= 0) 0f
            else (state.today.newLearned.toFloat() / state.settings.dailyNewLimit).coerceIn(0f, 1f),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        ProgressLine(
            label = "复习",
            progressText = "${state.today.reviewed} / ${state.settings.dailyReviewLimit}",
            progress = if (state.settings.dailyReviewLimit <= 0) 0f
            else (state.today.reviewed.toFloat() / state.settings.dailyReviewLimit).coerceIn(0f, 1f),
            color = MaterialTheme.colorScheme.tertiary
        )
    }
}

@Composable
private fun ProgressLine(label: String, progressText: String, progress: Float, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            Text(
                progressText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun StudyStartActions(
    state: HomeUiState,
    onStartLearn: () -> Unit,
    onStartReview: () -> Unit
) {
    val book = state.currentBook ?: return
    val learnStatus = when {
        state.availableNewInBook > 0 -> "剩余 " + state.availableNewInBook + " 个新词"
        state.dueLearningNow > 0 -> state.dueLearningNow.toString() + " 个词待巩固"
        state.newRemaining <= 0 -> "今日新词已完成"
        else -> "暂无可学新词"
    }
    val reviewStatus = when {
        book.pendingReview <= 0 -> "暂无待复习"
        state.reviewRemaining <= 0 -> "今日复习已完成"
        else -> "待复习 " + book.pendingReview + " 个"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StartActionCard(
            modifier = Modifier.weight(1f),
            title = "开始学习",
            subtitle = learnStatus,
            icon = Icons.Rounded.School,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            accentColor = MaterialTheme.colorScheme.primary,
            accentContentColor = MaterialTheme.colorScheme.onPrimary,
            enabled = state.canStartLearn,
            onClick = onStartLearn
        )
        StartActionCard(
            modifier = Modifier.weight(1f),
            title = "开始复习",
            subtitle = reviewStatus,
            icon = Icons.Rounded.EditNote,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            accentColor = MaterialTheme.colorScheme.secondary,
            accentContentColor = MaterialTheme.colorScheme.onSecondary,
            enabled = state.canStartReview,
            onClick = onStartReview
        )
    }
}

@Composable
private fun StartActionCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    accentContentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(118.dp)
            .alpha(if (enabled) 1f else 0.58f)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    contentColor = accentContentColor
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.padding(7.dp).size(17.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = contentColor.copy(alpha = 0.65f)
                )
            }
        }
    }
}

@Composable
private fun LearnModeCard(state: HomeUiState, onStartLearn: () -> Unit) {
    val book = state.currentBook ?: return
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.padding(9.dp).size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("学习新词", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "认识今天的第一面",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ModeMetric("今日计划", "${state.settings.dailyNewLimit}")
                ModeMetric("已完成", "${state.today.newLearned}")
                ModeMetric("剩余", "${state.newRemaining}")
            }
            AnimatedVisibility(visible = state.dueLearningNow > 0) {
                Text(
                    "另有 ${state.dueLearningNow} 个单词等待巩固",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onStartLearn,
                enabled = state.canStartLearn,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(learnButtonText(state))
            }
        }
    }
}

private fun learnButtonText(state: HomeUiState): String {
    val book = state.currentBook ?: return "开始学习"
    return when {
        state.availableNewInBook > 0 -> "开始学习"
        state.dueLearningNow > 0 -> "继续巩固"
        state.newRemaining <= 0 -> "今日新词已完成"
        else -> "暂无可学新词"
    }
}

@Composable
private fun ReviewModeCard(state: HomeUiState, onStartReview: () -> Unit) {
    val book = state.currentBook ?: return
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(
                        Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.padding(9.dp).size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("复习旧词", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "把错过的词再拾起来",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ModeMetric("待复习", "${book.pendingReview}")
                ModeMetric("今日已复习", "${state.today.reviewed}")
                ModeMetric("高频错词", "${book.highErrorWords}")
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onStartReview,
                enabled = state.canStartReview,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        book.pendingReview <= 0 -> "暂无待复习"
                        state.reviewRemaining <= 0 -> "今日复习已完成"
                        else -> "开始复习"
                    }
                )
            }
        }
    }
}

@Composable
private fun RowScope.ModeMetric(label: String, value: String) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickActions(
    state: HomeUiState,
    onOpenWrongBook: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickAction(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.ErrorOutline,
            title = "错词本",
            subtitle = if (state.wrongWordCount > 0) "${state.wrongWordCount} 个词" else "还没有错词",
            onClick = onOpenWrongBook
        )
        QuickAction(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.CalendarMonth,
            title = "学习日历",
            subtitle = if (state.streakDays > 0) "连续 ${state.streakDays} 天" else "记录每一天",
            onClick = onOpenCalendar
        )
    }
}

@Composable
private fun QuickAction(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentLearning(recent: List<RecentAnswer>, onOpenWord: (Long) -> Unit) {
    if (recent.isEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            EmptyState(
                icon = Icons.Rounded.TaskAlt,
                title = "还没有学习记录",
                description = "完成第一道单词题后，最近的答题会出现在这里。"
            )
        }
        return
    }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column {
            recent.forEachIndexed { index, answer ->
                RecentRow(answer = answer, onClick = { onOpenWord(answer.wordId) })
                if (index != recent.lastIndex) {
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.padding(start = 56.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentRow(answer: RecentAnswer, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = if (answer.isCorrect) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer,
            contentColor = if (answer.isCorrect) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onErrorContainer
        ) {
            Icon(
                imageVector = if (answer.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = if (answer.isCorrect) "回答正确" else "回答错误",
                modifier = Modifier.padding(8.dp).size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    answer.term,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    DateUtils.formatRecent(answer.answeredAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                answer.meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${if (answer.isCorrect) "回答正确" else "回答错误"} · ${answer.mode.label()}",
                style = MaterialTheme.typography.labelSmall,
                color = if (answer.isCorrect) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookSwitcherSheet(
    books: List<BookSummary>,
    currentBookId: Long?,
    onSelect: (Long) -> Unit,
    onManageBooks: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        Text("切换词书", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "学习与复习都从当前词书开始",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(
            modifier = Modifier.heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(books, key = { it.bookId }) { book ->
                val selected = book.bookId == currentBookId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .clickable { onSelect(book.bookId) }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(book.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${book.learnedWords} / ${book.totalWords} 已学习",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "当前词书",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onManageBooks,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("管理词书")
        }
    }
}