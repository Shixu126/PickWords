package com.shixu.pickwords.ui.screens.books

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.WordStatus
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppSearchField
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.ConfirmDialog
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.SectionTitle
import com.shixu.pickwords.ui.components.SelectionAction
import com.shixu.pickwords.ui.components.SelectionActionBar
import com.shixu.pickwords.ui.components.StatusBadge
import com.shixu.pickwords.ui.components.formatPercent
import com.shixu.pickwords.ui.components.label

private data class FilterItem(val status: WordStatus?, val label: String)

private val filters = listOf(
    FilterItem(null, "全部"),
    FilterItem(WordStatus.NEW, "未学习"),
    FilterItem(WordStatus.LEARNING, "学习中"),
    FilterItem(WordStatus.REVIEW, "待复习"),
    FilterItem(WordStatus.MASTERED, "完全学会")
)

@Composable
fun BookDetailRoute(
    container: AppContainer,
    bookId: Long,
    onBack: () -> Unit,
    onOpenWord: (Long) -> Unit
) {
    val viewModel: BookDetailViewModel = appViewModel(key = "book-$bookId") {
        BookDetailViewModel(it, bookId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is BookDetailEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = if (state.selectionActive) "已选择 ${state.selectedIds.size} 项" else "词书详情",
            onBack = {
                if (state.selectionActive) viewModel.clearSelection() else onBack()
            },
            actions = {
                if (state.selectionActive) {
                    TextButton(onClick = viewModel::selectAllVisible) {
                        Text(if (state.allVisibleSelected) "取消全选" else "全选")
                    }
                }
            }
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (state.selectionActive) Modifier else Modifier.navigationBarsPadding())
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = if (state.selectionActive) 28.dp else 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    state.book?.let { BookHeader(it) }
                }
                item {
                    AppSearchField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        placeholder = "搜索英文或中文释义"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { item ->
                            FilterChip(
                                selected = state.statusFilter == item.status,
                                onClick = { viewModel.setStatusFilter(item.status) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "单词",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "长按可多选",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.error != null) {
                    item { com.shixu.pickwords.ui.components.ErrorState(state.error.orEmpty()) }
                } else if (state.words.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = if (state.query.isBlank() && state.statusFilter == null) "这本词书还没有单词"
                            else "没有符合条件的单词",
                            description = if (state.query.isBlank() && state.statusFilter == null) {
                                "回到词书页使用「导入词书」添加 CSV、JSON 或 TXT 单词。"
                            } else {
                                "试试清空搜索，或切换学习状态筛选。"
                            }
                        )
                    }
                } else {
                    items(state.words, key = { it.id }) { word ->
                        WordRow(
                            word = word,
                            selected = word.id in state.selectedIds,
                            selectionActive = state.selectionActive,
                            onClick = {
                                if (state.selectionActive) viewModel.toggleSelection(word.id)
                                else onOpenWord(word.id)
                            },
                            onLongClick = { viewModel.toggleSelection(word.id) }
                        )
                    }
                }
            }
            if (state.selectionActive) {
                SelectionActionBar(
                    selectedCount = state.selectedIds.size,
                    actions = listOf(
                        SelectionAction(
                            label = "学会",
                            icon = Icons.Rounded.CheckCircle,
                            enabled = !state.busy,
                            onClick = viewModel::markMastered
                        ),
                        SelectionAction(
                            label = "取消学会",
                            icon = Icons.Rounded.RemoveDone,
                            enabled = !state.busy,
                            onClick = viewModel::unmarkMastered
                        ),
                        SelectionAction(
                            label = "加入复习",
                            icon = Icons.Rounded.History,
                            enabled = !state.busy,
                            onClick = viewModel::addToReview
                        ),
                        SelectionAction(
                            label = "删除",
                            icon = Icons.Rounded.Delete,
                            enabled = !state.busy,
                            onClick = { showDeleteConfirm = true }
                        )
                    ),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "删除所选单词？",
            message = "将永久删除所选 ${state.selectedIds.size} 个单词及其全部答题记录，无法恢复。",
            confirmLabel = "删除",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteSelected()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun BookHeader(book: BookSummary) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(book.name, style = MaterialTheme.typography.headlineSmall)
            if (book.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    book.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
            Spacer(Modifier.height(18.dp))
            Row {
                HeaderMetric("总词数", "${book.totalWords}", Modifier.weight(1f))
                HeaderMetric("已学习", "${book.learnedWords}", Modifier.weight(1f))
                HeaderMetric("完全学会", "${book.masteredWords}", Modifier.weight(1f))
                HeaderMetric("待复习", "${book.pendingReview}", Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "学习进度",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formatPercent(book.progress),
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = { book.progress },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
private fun HeaderMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordRow(
    word: WordEntity,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionActive) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onClick() }
                )
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        word.term,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(word.status)
                }
                if (word.phonetic.isNotBlank()) {
                    Text(
                        word.phonetic,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    word.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (word.errorCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "累计错误 ${word.errorCount} 次",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}