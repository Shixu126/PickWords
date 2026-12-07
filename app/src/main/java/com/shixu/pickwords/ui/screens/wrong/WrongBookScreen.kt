package com.shixu.pickwords.ui.screens.wrong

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.WordStatus
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppSearchField
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.SelectionAction
import com.shixu.pickwords.ui.components.SelectionActionBar
import com.shixu.pickwords.ui.components.StatusBadge

private data class StatusFilter(val status: WordStatus?, val label: String)

private val statusFilters = listOf(
    StatusFilter(null, "全部状态"),
    StatusFilter(WordStatus.NEW, "未学习"),
    StatusFilter(WordStatus.LEARNING, "学习中"),
    StatusFilter(WordStatus.REVIEW, "待复习"),
    StatusFilter(WordStatus.MASTERED, "完全学会")
)

@Composable
fun WrongBookRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenWord: (Long) -> Unit
) {
    val viewModel: WrongBookViewModel = appViewModel { WrongBookViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is WrongBookEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = if (state.selectionMode) "已选择 ${state.selectedIds.size} 项" else "错词本",
            onBack = { if (state.selectionMode) viewModel.exitSelection() else onBack() },
            actions = {
                if (state.selectionMode) {
                    TextButton(onClick = viewModel::selectAllVisible) {
                        Text(if (state.allVisibleSelected) "取消全选" else "全选")
                    }
                } else {
                    TextButton(
                        onClick = viewModel::enterSelection,
                        enabled = state.words.isNotEmpty()
                    ) { Text("多选") }
                }
            }
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (state.selectionMode) Modifier else Modifier.navigationBarsPadding())
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("错过的词，也值得被认真拾起。", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "这里收录所有曾经答错的单词，包括已经完全学会的词。错词不会因为一次答对就消失。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "当前显示 ${state.words.size} 个错词",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
                item {
                    AppSearchField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        placeholder = "搜索英文或中文释义"
                    )
                }
                item {
                    BookFilterRow(
                        books = state.books,
                        selectedBookId = state.bookFilter,
                        onSelect = viewModel::setBookFilter
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        statusFilters.forEach { filter ->
                            FilterChip(
                                selected = state.statusFilter == filter.status,
                                onClick = { viewModel.setStatusFilter(filter.status) },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }
                if (state.loading) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentAlignment = Alignment.Center
                        ) { androidx.compose.material3.CircularProgressIndicator() }
                    }
                } else if (state.error != null) {
                    item { com.shixu.pickwords.ui.components.ErrorState(state.error.orEmpty()) }
                } else if (state.words.isEmpty()) {
                    item {
                        EmptyState(
                            icon = if (state.query.isBlank() && state.bookFilter == null && state.statusFilter == null)
                                Icons.Rounded.TaskAlt else Icons.Rounded.SearchOff,
                            title = if (state.query.isBlank() && state.bookFilter == null && state.statusFilter == null)
                                "还没有错词" else "没有符合条件的错词",
                            description = if (state.query.isBlank() && state.bookFilter == null && state.statusFilter == null)
                                "答错过的单词会自动出现在这里，方便集中巩固。"
                            else "调整关键词、词书或状态筛选再试试。"
                        )
                    }
                } else {
                    items(state.words, key = { it.id }) { word ->
                        WrongWordRow(
                            word = word,
                            selectionMode = state.selectionMode,
                            selected = word.id in state.selectedIds,
                            onClick = {
                                if (state.selectionMode) viewModel.toggleSelection(word.id)
                                else onOpenWord(word.id)
                            },
                            onLongClick = {
                                if (!state.selectionMode) viewModel.enterSelection()
                                viewModel.toggleSelection(word.id)
                            }
                        )
                    }
                }
            }
            if (state.selectionMode) {
                SelectionActionBar(
                    selectedCount = state.selectedIds.size,
                    actions = listOf(
                        SelectionAction(
                            label = "标记学会",
                            icon = Icons.Rounded.CheckCircle,
                            enabled = !state.busy && state.selectedIds.isNotEmpty(),
                            onClick = viewModel::markMastered
                        ),
                        SelectionAction(
                            label = "取消学会",
                            icon = Icons.Rounded.RemoveDone,
                            enabled = !state.busy && state.selectedIds.isNotEmpty(),
                            onClick = viewModel::unmarkMastered
                        ),
                        SelectionAction(
                            label = "加入复习",
                            icon = Icons.Rounded.History,
                            enabled = !state.busy && state.selectedIds.isNotEmpty(),
                            onClick = viewModel::addToReview
                        )
                    ),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun BookFilterRow(
    books: List<com.shixu.pickwords.data.local.WordBookEntity>,
    selectedBookId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = books.firstOrNull { it.id == selectedBookId }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = CircleShape
        ) {
            Text(selected?.name ?: "全部词书")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("全部词书") },
                onClick = {
                    expanded = false
                    onSelect(null)
                }
            )
            books.forEach { book ->
                DropdownMenuItem(
                    text = { Text(book.name) },
                    onClick = {
                        expanded = false
                        onSelect(book.id)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WrongWordRow(
    word: WordEntity,
    selectionMode: Boolean,
    selected: Boolean,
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
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            word.term,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium
                        )
                        if (word.phonetic.isNotBlank()) {
                            Text(
                                word.phonetic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Text(
                            "错 ${word.errorCount}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    word.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                StatusBadge(word.status)
            }
        }
    }
}