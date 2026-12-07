package com.shixu.pickwords.ui.screens.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.WordStatus
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppSearchField
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.LocalAppSnackbar

@Composable
fun FavoritesRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenWord: (Long) -> Unit
) {
    val viewModel: FavoritesViewModel = appViewModel { FavoritesViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is FavoritesEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("我的重点词书", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FavoritesHeader(state.totalCount)
            }
            item {
                AppSearchField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = "搜索重点单词或释义"
                )
            }
            when {
                state.loading -> item {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("正在读取…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                state.totalCount == 0 -> item {
                    EmptyState(
                        icon = Icons.Rounded.StarBorder,
                        title = "还没有重点单词",
                        description = "在背单词页左下角点一下星星，就能把当前单词收进这里。",
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
                state.words.isEmpty() -> item {
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "没有找到匹配的单词",
                        description = "换一个关键词试试。"
                    )
                }
                else -> items(state.words, key = { it.id }) { word ->
                    FavoriteWordRow(
                        term = word.term,
                        meaning = word.meaning,
                        status = word.status,
                        onOpen = { onOpenWord(word.id) },
                        onRemove = { viewModel.remove(word) }
                    )
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun FavoritesHeader(totalCount: Int) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("我的重点词书", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${totalCount} 个重点单词 · 跨词书记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "这里收藏的是单词本身，不复制词义，也不会影响原来的学习进度。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun FavoriteWordRow(
    term: String,
    meaning: String,
    status: WordStatus,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        term,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        status.label(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = "移出我的重点词书",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun WordStatus.label(): String = when (this) {
    WordStatus.NEW -> "未学习"
    WordStatus.LEARNING -> "学习中"
    WordStatus.REVIEW -> "待复习"
    WordStatus.MASTERED -> "已掌握"
}
