package com.shixu.pickwords.ui.screens.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.shixu.pickwords.data.builtin.BuiltinBookInfo
import com.shixu.pickwords.data.importer.ImportFormat
import com.shixu.pickwords.data.importer.ImportIssue
import com.shixu.pickwords.data.importer.ImportPreview
import com.shixu.pickwords.data.importer.ImportResult
import com.shixu.pickwords.data.importer.TxtDelimiter
import com.shixu.pickwords.data.local.WordBookEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSheet(
    state: ImportUiState,
    books: List<WordBookEntity>,
    builtinState: BuiltinBooksUiState,
    onAddBuiltin: (BuiltinBookInfo) -> Unit,
    onRetryBuiltin: () -> Unit,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onChooseDelimiter: (TxtDelimiter) -> Unit,
    onTarget: (ImportTarget) -> Unit,
    onNewBookName: (String) -> Unit,
    onNewBookDescription: (String) -> Unit,
    onSelectBook: (Long) -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = {
            if (!state.loading && !state.importing) onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (state.result != null) "导入结果" else "添加词书",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (state.fileName.isNotBlank()) {
                        Text(
                            state.fileName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !state.loading && !state.importing
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭")
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.loading -> LoadingSheet()
                    state.result != null -> ImportResultContent(state.result, onDismiss)
                    state.needsDelimiter -> DelimiterContent(state, onChooseDelimiter)
                    state.preview != null -> PreviewContent(
                        preview = state.preview,
                        state = state,
                        books = books,
                        onPickFile = onPickFile,
                        onTarget = onTarget,
                        onNewBookName = onNewBookName,
                        onNewBookDescription = onNewBookDescription,
                        onSelectBook = onSelectBook,
                        onConfirm = onConfirm
                    )
                    else -> IntroContent(
                        state = state,
                        books = books,
                        builtinState = builtinState,
                        onAddBuiltin = onAddBuiltin,
                        onRetryBuiltin = onRetryBuiltin,
                        onPickFile = onPickFile,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingSheet() {
    Column(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(14.dp))
        Text("正在读取并解析文件…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun IntroContent(
    state: ImportUiState,
    books: List<WordBookEntity>,
    builtinState: BuiltinBooksUiState,
    onAddBuiltin: (BuiltinBookInfo) -> Unit,
    onRetryBuiltin: () -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        BuiltinBooksSection(
            state = builtinState,
            onAdd = onAddBuiltin,
            onRetry = onRetryBuiltin
        )
        Spacer(Modifier.height(22.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(18.dp))
        SectionHeading("从文件导入")
        Text(
            "支持 CSV、JSON 与 TXT。拾词会在本机解析文件，不上传任何内容。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        FormatInfoCard()
        if (books.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                "也可以先选择目标词书，再导入追加。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        state.error?.let {
            Spacer(Modifier.height(14.dp))
            ImportError(it)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onPickFile,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("选择 CSV / JSON / TXT 文件")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("取消")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FormatInfoCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            FormatLine("CSV", "term,meaning,phonetic,tags；支持引号、逗号与 UTF-8 BOM")
            FormatLine("JSON", "对象数组，支持 term/word、meaning/meaning_simple、phonetic/ipa、tags/pos")
            FormatLine("TXT", "自动识别 =、|、制表符或连续空格")
        }
    }
}

@Composable
private fun FormatLine(format: String, description: String) {
    Row {
        Text(
            format,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(48.dp)
        )
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DelimiterContent(
    state: ImportUiState,
    onChoose: (TxtDelimiter) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        SectionHeading("选择 TXT 分隔符")
        Text(
            "无法自动判断这个文件的分隔方式。请选择单词与释义之间的分隔符，再预览导入结果。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        val sample = state.rawText.orEmpty().lines().filter { it.isNotBlank() }.take(5)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                sample.forEach { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TxtDelimiter.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { delimiter ->
                        FilledTonalButton(
                            onClick = { onChoose(delimiter) },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text(delimiter.label)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        state.error?.let {
            Spacer(Modifier.height(14.dp))
            ImportError(it)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PreviewContent(
    preview: ImportPreview,
    state: ImportUiState,
    books: List<WordBookEntity>,
    onPickFile: () -> Unit,
    onTarget: (ImportTarget) -> Unit,
    onNewBookName: (String) -> Unit,
    onNewBookDescription: (String) -> Unit,
    onSelectBook: (Long) -> Unit,
    onConfirm: () -> Unit
) {
    var showAllValid by remember(preview) { mutableStateOf(false) }
    var showAllErrors by remember(preview) { mutableStateOf(false) }
    var showAllDuplicates by remember(preview) { mutableStateOf(false) }
    val isJson = preview.format == ImportFormat.JSON
    val rowUnit = if (isJson) "项" else "行"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        SectionHeading("解析预览")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreviewMetric("有效", preview.validRows.size, MaterialTheme.colorScheme.primary)
            PreviewMetric("重复", preview.duplicates.size, MaterialTheme.colorScheme.secondary)
            PreviewMetric("错误", preview.errors.size, MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${preview.format.name} · 共解析 ${preview.totalRows} ${if (isJson) "条记录" else "行"}" +
                (preview.txtDelimiter?.let { " · ${it.label}" } ?: ""),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        if (preview.validRows.isNotEmpty()) {
            Text("有效单词", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            val visibleRows = if (showAllValid) preview.validRows else preview.validRows.take(6)
            visibleRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        "第 ${row.sourceLine} $rowUnit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(58.dp)
                    )
                    Text(
                        row.term,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(0.38f)
                    )
                    Text(
                        row.meaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.62f)
                    )
                }
            }
            if (preview.validRows.size > 6) {
                TextButton(onClick = { showAllValid = !showAllValid }) {
                    Text(
                        if (showAllValid) "收起有效行"
                        else "查看全部 ${preview.validRows.size} 条有效行"
                    )
                }
            }
        }
        if (preview.errors.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("错误$rowUnit（不会导入）", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            val visibleErrors = if (showAllErrors) preview.errors else preview.errors.take(20)
            visibleErrors.forEach { IssueRow(it, isJson) }
            if (preview.errors.size > 20) {
                TextButton(onClick = { showAllErrors = !showAllErrors }) {
                    Text(
                        if (showAllErrors) "收起错误$rowUnit"
                        else "查看全部 ${preview.errors.size} 条错误$rowUnit"
                    )
                }
            }
        }
        if (preview.duplicates.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("重复$rowUnit（将跳过）", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            val visibleDuplicates = if (showAllDuplicates) preview.duplicates else preview.duplicates.take(20)
            visibleDuplicates.forEach { IssueRow(it, isJson) }
            if (preview.duplicates.size > 20) {
                TextButton(onClick = { showAllDuplicates = !showAllDuplicates }) {
                    Text(
                        if (showAllDuplicates) "收起重复$rowUnit"
                        else "查看全部 ${preview.duplicates.size} 条重复$rowUnit"
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("导入到", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.target == ImportTarget.NEW_BOOK,
                onClick = { onTarget(ImportTarget.NEW_BOOK) },
                label = { Text("新建词书") }
            )
            FilterChip(
                selected = state.target == ImportTarget.EXISTING_BOOK,
                onClick = { onTarget(ImportTarget.EXISTING_BOOK) },
                label = { Text("追加到已有词书") },
                enabled = books.isNotEmpty()
            )
        }
        if (state.target == ImportTarget.NEW_BOOK) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.newBookName,
                onValueChange = onNewBookName,
                label = { Text("新词书名称 *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.newBookDescription,
                onValueChange = onNewBookDescription,
                label = { Text("简介（可选）") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3
            )
        } else {
            Spacer(Modifier.height(10.dp))
            BookPicker(
                books = books,
                selectedBookId = state.selectedBookId,
                onSelectBook = onSelectBook
            )
        }
        state.error?.let {
            Spacer(Modifier.height(12.dp))
            ImportError(it)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onPickFile,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("重新选择文件")
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onConfirm,
            enabled = state.canImport && preview.validRows.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            if (state.importing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text("正在导入…")
            } else {
                Text(
                    if (preview.validRows.isEmpty()) "没有可导入的有效单词"
                    else "确认导入 ${preview.validRows.size} 个单词"
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BookPicker(
    books: List<WordBookEntity>,
    selectedBookId: Long?,
    onSelectBook: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = books.firstOrNull { it.id == selectedBookId }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            enabled = books.isNotEmpty()
        ) {
            Text(selected?.name ?: "选择词书", modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            books.forEach { book ->
                DropdownMenuItem(
                    text = { Text(book.name) },
                    onClick = {
                        expanded = false
                        onSelectBook(book.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun ImportResultContent(result: ImportResult, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.padding(18.dp).size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("导入完成", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            "已写入「${result.bookName}」",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ResultLine("成功导入", "${result.importedCount} 个单词")
                ResultLine("已存在跳过", "${result.skippedExisting} 个")
                ResultLine("文件内重复", "${result.skippedFileDuplicates} 个")
                ResultLine("解析错误", "${result.errorRows} 行")
            }
        }
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            Text("完成")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    Row {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PreviewMetric(label: String, count: Int, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.12f),
        contentColor = color
    ) {
        Text(
            "$label $count",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun IssueRow(issue: ImportIssue, isJson: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            "第 ${issue.line} ${if (isJson) "项" else "行"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.width(64.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(issue.reason, style = MaterialTheme.typography.bodySmall)
            if (issue.raw.isNotBlank()) {
                Text(
                    issue.raw,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun ImportError(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}