package com.shixu.pickwords.ui.screens.books

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppSearchField
import com.shixu.pickwords.ui.components.ConfirmDialog
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.ErrorState
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.PageHeading
import com.shixu.pickwords.ui.components.formatPercent

@Composable
fun BooksRoute(
    container: AppContainer,
    onOpenBook: (Long) -> Unit,
    onOpenFavorites: () -> Unit
) {
    val viewModel: BooksViewModel = appViewModel { BooksViewModel(it) }
    val importViewModel: ImportViewModel = appViewModel(key = "booksImport") { ImportViewModel(it) }
    val builtinViewModel: BuiltinBooksViewModel = appViewModel(key = "builtinBooks") {
        BuiltinBooksViewModel(it)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val builtinState by builtinViewModel.uiState.collectAsStateWithLifecycle()
    val importState by importViewModel.uiState.collectAsStateWithLifecycle()
    val importBooks by importViewModel.books.collectAsStateWithLifecycle()
    val pendingExport by viewModel.pendingExport.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current

    var showCreate by rememberSaveable { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<BookSummary?>(null) }
    var deletingBook by remember { mutableStateOf<BookSummary?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importViewModel.onFileSelected(uri)
    }
    val exportCreator = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) viewModel.cancelExport() else viewModel.completeExport(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is BooksEvent.Message) snackbar.showSnackbar(event.text)
        }
    }
    LaunchedEffect(pendingExport) {
        pendingExport?.let { exportCreator.launch(it.suggestedName) }
    }
    LaunchedEffect(Unit) {
        builtinViewModel.events.collect { event ->
            if (event is BuiltinBooksEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    BooksContent(
        state = state,
        onCreate = { showCreate = true },
        onImport = { importViewModel.open() },
        onQueryChange = viewModel::setQuery,
        onOpenBook = onOpenBook,
        onOpenFavorites = onOpenFavorites,
        onEdit = { editingBook = it },
        onExport = viewModel::beginExportBook,
        onDelete = { deletingBook = it },
        onExportAll = viewModel::beginExportAll
    )

    if (showCreate) {
        BookEditorDialog(
            title = "新建词书",
            initialName = "",
            initialDescription = "",
            confirmLabel = "创建",
            onDismiss = { showCreate = false },
            onSave = { name, description ->
                viewModel.createBook(name, description)
                showCreate = false
            }
        )
    }

    editingBook?.let { book ->
        BookEditorDialog(
            title = "编辑词书",
            initialName = book.name,
            initialDescription = book.description,
            confirmLabel = "保存",
            onDismiss = { editingBook = null },
            onSave = { name, description ->
                viewModel.updateBook(book.bookId, name, description)
                editingBook = null
            }
        )
    }

    deletingBook?.let { book ->
        ConfirmDialog(
            title = "删除词书？",
            message = "「${book.name}」中的 ${book.totalWords} 个单词及其全部答题记录会被永久删除，无法恢复。此操作不会影响其他词书。",
            confirmLabel = "删除词书",
            destructive = true,
            onConfirm = {
                viewModel.deleteBook(book.bookId)
                deletingBook = null
            },
            onDismiss = { deletingBook = null }
        )
    }

    if (importState.visible) {
        ImportSheet(
            state = importState,
            books = importBooks,
            builtinState = builtinState,
            onAddBuiltin = builtinViewModel::add,
            onRetryBuiltin = builtinViewModel::loadCatalog,
            onDismiss = importViewModel::close,
            onPickFile = { filePicker.launch(arrayOf("*/*")) },
            onChooseDelimiter = importViewModel::chooseDelimiter,
            onTarget = importViewModel::setTarget,
            onNewBookName = importViewModel::setNewBookName,
            onNewBookDescription = importViewModel::setNewBookDescription,
            onSelectBook = importViewModel::selectBook,
            onConfirm = importViewModel::confirmImport
        )
    }
}

@Composable
private fun BooksContent(
    state: BooksUiState,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenBook: (Long) -> Unit,
    onOpenFavorites: () -> Unit,
    onEdit: (BookSummary) -> Unit,
    onExport: (BookSummary) -> Unit,
    onDelete: (BookSummary) -> Unit,
    onExportAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PageHeading(
                title = "词书",
                subtitle = "所有单词与学习记录都留在本机"
            )
        }
        item {
            AppSearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = "搜索词书名称或简介"
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onCreate,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("新建词书")
                }
                OutlinedButton(
                    onClick = onImport,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("导入词书")
                }
            }
        }
        item {
            BooksQuickEntry(
                icon = Icons.Rounded.Star,
                title = "我的重点词书",
                subtitle = if (state.favoriteCount > 0) {
                    "${state.favoriteCount} 个重点单词 · 跨词书收藏"
                } else {
                    "在背单词页点星星，收藏当前单词"
                },
                onClick = onOpenFavorites
            )
        }
        if (state.books.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "共 ${state.books.size} 本词书",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onExportAll) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("导出全部")
                    }
                }
            }
        }
        when {
            state.loading -> item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            state.error != null -> item {
                ErrorState(message = state.error.orEmpty())
            }
            state.books.isEmpty() && state.query.isNotBlank() -> item {
                EmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "没有找到匹配的词书",
                    description = "换一个关键词试试，或清空搜索查看全部词书。"
                )
            }
            state.books.isEmpty() -> item {
                EmptyState(
                    icon = Icons.Rounded.LibraryBooks,
                    title = "还没有词书",
                    description = "创建一本词书，或从 CSV、JSON、TXT 文件导入现成的词表。导入前会先预览有效行与错误行。"
                )
            }
            else -> items(state.books, key = { it.bookId }) { book ->
                BookCard(
                    book = book,
                    onOpen = { onOpenBook(book.bookId) },
                    onEdit = { onEdit(book) },
                    onExport = { onExport(book) },
                    onDelete = { onDelete(book) }
                )
            }
        }
    }
}

@Composable
private fun BooksQuickEntry(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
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
                    icon,
                    contentDescription = null,
                    modifier = Modifier.padding(9.dp).size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "打开",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BookCard(
    book: BookSummary,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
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
                    Text(book.name, style = MaterialTheme.typography.titleLarge)
                    if (book.description.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            book.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "词书操作")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("编辑词书") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("导出词书") },
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onExport()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("删除词书", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                BookMetric("总词数", "${book.totalWords}", Modifier.weight(1f))
                BookMetric("已学习", "${book.learnedWords}", Modifier.weight(1f))
                BookMetric("完全学会", "${book.masteredWords}", Modifier.weight(1f))
                BookMetric("待复习", "${book.pendingReview}", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "学习进度",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formatPercent(book.progress),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = { book.progress },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {}
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${book.learnedWords} 个单词已开始学习",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "查看词书",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BookMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BookEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("词书名称 *") },
                    singleLine = true,
                    isError = error != null
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("简介") },
                    minLines = 2,
                    maxLines = 4
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) error = "词书名称不能为空"
                    else onSave(name, description)
                }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}