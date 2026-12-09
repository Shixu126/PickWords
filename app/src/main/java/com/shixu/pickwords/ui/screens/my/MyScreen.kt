package com.shixu.pickwords.ui.screens.my

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.data.profile.UserProfile
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.PageHeading
import com.shixu.pickwords.ui.components.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MyRoute(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdates: () -> Unit
) {
    val viewModel: MyViewModel = appViewModel { MyViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    var showNicknameEditor by rememberSaveable { mutableStateOf(false) }
    var nicknameDraft by rememberSaveable { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.setAvatar(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is MyEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item { PageHeading("我的", "把学习留给自己") }

        item {
            ProfileHero(
                profile = state.profile,
                busy = state.busy,
                onPickAvatar = { avatarPicker.launch("image/*") },
                onRemoveAvatar = viewModel::removeAvatar,
                onEditNickname = {
                    nicknameDraft = state.profile.nickname
                    showNicknameEditor = true
                }
            )
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.padding(11.dp).size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("只属于你的学习空间", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "头像、昵称与全部学习记录都保存在本机，可随时导出完整备份。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("更多")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MyActionCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Settings,
                        title = "设置",
                        subtitle = "学习与外观",
                        onClick = onOpenSettings
                    )
                    MyActionCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Info,
                        title = "关于",
                        subtitle = "版本与日志",
                        onClick = onOpenAbout
                    )
                    MyActionCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Refresh,
                        title = "更新",
                        subtitle = "检查更新",
                        onClick = onOpenUpdates
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("拾词 PickWords", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Copyright © SHIXU",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "以安静的方式，记住更多词。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showNicknameEditor) {
        NicknameDialog(
            initial = state.profile.nickname,
            onDismiss = { showNicknameEditor = false },
            onSave = { value ->
                viewModel.setNickname(value)
                showNicknameEditor = false
            }
        )
    }
}

@Composable
private fun ProfileHero(
    profile: UserProfile,
    busy: Boolean,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onEditNickname: () -> Unit
) {
    var avatarMenu by remember { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    ProfileAvatar(
                        nickname = profile.nickname,
                        avatarPath = profile.avatarPath,
                        avatarColor = profile.avatarColor,
                        size = 92.dp,
                        busy = busy,
                        onClick = { avatarMenu = true }
                    )
                    DropdownMenu(
                        expanded = avatarMenu,
                        onDismissRequest = { avatarMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("更换头像") },
                            leadingIcon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                            onClick = {
                                avatarMenu = false
                                onPickAvatar()
                            }
                        )
                        if (profile.avatarPath != null) {
                            DropdownMenuItem(
                                text = { Text("移除头像", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                onClick = {
                                    avatarMenu = false
                                    onRemoveAvatar()
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "我的昵称",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            profile.nickname,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(2.dp))
                        IconButton(onClick = onEditNickname, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "编辑昵称",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        "在拾词，安静地积累。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "本地优先 · 本机学习档案",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(
    nickname: String,
    avatarPath: String?,
    avatarColor: Long?,
    size: Dp,
    busy: Boolean,
    onClick: () -> Unit
) {
    val image by produceState<ImageBitmap?>(initialValue = null, avatarPath) {
        value = withContext(Dispatchers.IO) {
            avatarPath
                ?.let { path -> BitmapFactory.decodeFile(path) }
                ?.asImageBitmap()
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clickable(enabled = !busy, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(avatarColor?.let { Color(it.toInt()) } ?: MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            if (image != null) {
                Image(
                    bitmap = image!!,
                    contentDescription = "头像",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    nickname.take(1).ifBlank { "拾" },
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.displaySmall
                )
            }
            if (busy) {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(30.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                Icons.Rounded.CameraAlt,
                contentDescription = "设置头像",
                modifier = Modifier.padding(7.dp).size(16.dp)
            )
        }
    }
}

@Composable
private fun MyActionCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp).size(19.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NicknameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by rememberSaveable { mutableStateOf(initial) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑昵称") },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        if (it.length <= UserProfile.MAX_NICKNAME_LENGTH) {
                            value = it
                            error = null
                        }
                    },
                    label = { Text("昵称") },
                    supportingText = {
                        Text("最多 ${UserProfile.MAX_NICKNAME_LENGTH} 个字符")
                    },
                    singleLine = true,
                    isError = error != null
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (value.isBlank()) error = "昵称不能为空"
                    else onSave(value)
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}