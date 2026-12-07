package com.shixu.pickwords.ui.screens.word

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.data.local.AnswerRecordEntity
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.ConfirmDialog
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.ErrorState
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.LoadingState
import com.shixu.pickwords.ui.components.SectionTitle
import com.shixu.pickwords.ui.components.StatusBadge
import com.shixu.pickwords.ui.components.TagPill
import com.shixu.pickwords.ui.components.label
import com.shixu.pickwords.ui.components.splitTags

@Composable
fun WordDetailRoute(
    container: AppContainer,
    wordId: Long,
    onBack: () -> Unit
) {
    val viewModel: WordDetailViewModel = appViewModel(key = "word-$wordId") {
        WordDetailViewModel(it, wordId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is WordDetailEvent.Message -> snackbar.showSnackbar(event.text)
                WordDetailEvent.Saved -> showEdit = false
                WordDetailEvent.Deleted -> {
                    snackbar.showSnackbar("单词已删除")
                    onBack()
                }
            }
        }
    }

    when {
        state.loading -> Column(Modifier.fillMaxSize()) {
            AppTopBar("单词详情", onBack)
            LoadingState(modifier = Modifier.weight(1f))
        }
        state.missing -> Column(Modifier.fillMaxSize()) {
            AppTopBar("单词详情", onBack)
            ErrorState(
                message = "这个单词已被删除或不存在",
                modifier = Modifier.weight(1f)
            )
        }
        state.error != null && state.word == null -> Column(Modifier.fillMaxSize()) {
            AppTopBar("单词详情", onBack)
            ErrorState(state.error.orEmpty(), Modifier.weight(1f))
        }
        else -> {
            val word = state.word ?: return
            Column(modifier = Modifier.fillMaxSize()) {
                AppTopBar(
                    title = "单词详情",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { showEdit = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "编辑单词")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "删除单词",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        WordHero(
                            term = word.term,
                            phonetic = word.phonetic,
                            meaning = word.meaning,
                            status = word.status,
                            bookName = state.bookName,
                            tags = splitTags(word.tags)
                        )
                    }
                    item {
                        LearningInfoCard(
                            word = word,
                            onToggleMastered = viewModel::toggleMastered,
                            onAddToReview = viewModel::addToReview,
                            busy = state.busy
                        )
                    }
                    item {
                        SectionTitle("答题记录")
                        Spacer(Modifier.height(10.dp))
                        HistoryTimeline(state.records)
                    }
                }
            }

            if (showEdit) {
                EditWordDialog(
                    initialTerm = word.term,
                    initialMeaning = word.meaning,
                    initialPhonetic = word.phonetic,
                    initialTags = word.tags,
                    busy = state.busy,
                    onDismiss = { showEdit = false },
                    onSave = { term, meaning, phonetic, tags ->
                        viewModel.saveWord(term, meaning, phonetic, tags)
                    }
                )
            }

            if (showDeleteConfirm) {
                ConfirmDialog(
                    title = "删除这个单词？",
                    message = "「${word.term}」及其全部答题记录将被永久删除，无法恢复。这个操作不会影响词书中的其他单词。",
                    confirmLabel = "删除",
                    destructive = true,
                    onConfirm = {
                        showDeleteConfirm = false
                        viewModel.deleteWord()
                    },
                    onDismiss = { showDeleteConfirm = false }
                )
            }
        }
    }
}

@Composable
private fun WordHero(
    term: String,
    phonetic: String,
    meaning: String,
    status: WordStatus,
    bookName: String,
    tags: List<String>
) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        StatusBadge(status)
        Spacer(Modifier.height(12.dp))
        Text(
            term,
            style = MaterialTheme.typography.displayLarge,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Medium,
            fontSize = if (term.length > 18) 42.sp else 54.sp
        )
        if (phonetic.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                phonetic,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            meaning,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Text(
                bookName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            TagRows(tags)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagRows(tags: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.forEach { TagPill(it) }
    }
}

@Composable
private fun LearningInfoCard(
    word: com.shixu.pickwords.data.local.WordEntity,
    onToggleMastered: () -> Unit,
    onAddToReview: () -> Unit,
    busy: Boolean
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("学习信息", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            InfoRow(
                "当前状态" to word.status.label(),
                "错误次数" to "${word.errorCount} 次"
            )
            InfoRow(
                "正确次数" to "${word.correctCount} 次",
                "连续正确" to "${word.correctStreak} 次"
            )
            InfoRow(
                "复习次数" to "${word.reviewCount} 次",
                "首次学习" to (word.firstLearnedAt?.let(DateUtils::formatDateTime) ?: "—")
            )
            InfoRow(
                "最后答题" to (word.lastReviewedAt?.let(DateUtils::formatDateTime) ?: "—"),
                "下次复习" to if (word.status == WordStatus.MASTERED) "已暂停复习"
                else (word.nextReviewAt?.let(DateUtils::formatDateTime) ?: "—")
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onToggleMastered,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        if (word.status == WordStatus.MASTERED) Icons.Rounded.History else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (word.status == WordStatus.MASTERED) "取消完全学会" else "标记为完全学会",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onAddToReview,
                enabled = !busy && word.status != WordStatus.MASTERED,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("加入复习")
            }
            if (word.status == WordStatus.MASTERED) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "完全学会的单词不参与学习与复习；取消标记后会按原有错误记录恢复状态。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoRow(left: Pair<String, String>, right: Pair<String, String>) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        InfoCell(left.first, left.second, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        InfoCell(right.first, right.second, Modifier.weight(1f))
    }
}

@Composable
private fun InfoCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun HistoryTimeline(records: List<AnswerRecordEntity>) {
    if (records.isEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            EmptyState(
                icon = Icons.Rounded.History,
                title = "还没有答题记录",
                description = "学习或复习这个单词后，每一次作答都会按时间记录在这里。"
            )
        }
        return
    }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            records.forEachIndexed { index, record ->
                TimelineEntry(
                    record = record,
                    isFirst = index == 0,
                    isLast = index == records.lastIndex
                )
            }
        }
    }
}

@Composable
private fun TimelineEntry(record: AnswerRecordEntity, isFirst: Boolean, isLast: Boolean) {
    val dotColor = if (record.isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width / 2f
                val dotY = 24.dp.toPx()
                if (!isFirst) {
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.22f),
                        start = Offset(x, 0f),
                        end = Offset(x, dotY - 6.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.22f),
                        start = Offset(x, dotY + 6.dp.toPx()),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
                drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = Offset(x, dotY))
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, top = 10.dp, bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (record.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = dotColor
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (record.isCorrect) "回答正确" else "回答错误",
                    style = MaterialTheme.typography.labelLarge,
                    color = dotColor
                )
                Spacer(Modifier.weight(1f))
                Text(
                    DateUtils.formatDateTime(record.answeredAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${record.mode.label()}模式 · 作答前状态：${record.statusBefore.label()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditWordDialog(
    initialTerm: String,
    initialMeaning: String,
    initialPhonetic: String,
    initialTags: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var term by rememberSaveable { mutableStateOf(initialTerm) }
    var meaning by rememberSaveable { mutableStateOf(initialMeaning) }
    var phonetic by rememberSaveable { mutableStateOf(initialPhonetic) }
    var tags by rememberSaveable { mutableStateOf(initialTags) }
    var validation by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑单词") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = term,
                    onValueChange = { term = it },
                    label = { Text("英文单词 *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("中文释义 *") }
                )
                OutlinedTextField(
                    value = phonetic,
                    onValueChange = { phonetic = it },
                    label = { Text("音标") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("标签") },
                    supportingText = { Text("多个标签用逗号分隔") }
                )
                validation?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (term.isBlank()) {
                        validation = "英文单词不能为空"
                    } else if (meaning.isBlank()) {
                        validation = "中文释义不能为空"
                    } else {
                        validation = null
                        onSave(term, meaning, phonetic, tags)
                    }
                },
                enabled = !busy
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
