package com.shixu.pickwords.ui.screens.onboarding

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.data.profile.UserProfile
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.BrandMark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AvatarColorOptions = listOf(
    0xFF2E5B4EL,
    0xFFA5442DL,
    0xFF5F4B8BL,
    0xFF2F5D62L,
    0xFF8A601FL
)

@Composable
fun OnboardingScreen(
    container: AppContainer,
    onExit: () -> Unit
) {
    val viewModel: OnboardingViewModel = appViewModel { OnboardingViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableStateOf(0) }
    var nickname by rememberSaveable { mutableStateOf("") }
    var agreementAccepted by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.choosePhoto(uri)
    }

    BackHandler(enabled = step > 0 && !state.busy) { step -= 1 }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Crossfade(targetState = step, label = "onboardingStep") { current ->
            when (current) {
                0 -> WelcomeStep(onContinue = { step = 1 })
                1 -> ProfileSetupStep(
                    state = state,
                    nickname = nickname,
                    onNicknameChange = { nickname = it },
                    onBack = { step = 0 },
                    onPickPhoto = { picker.launch("image/*") },
                    onChooseColor = viewModel::chooseColor,
                    onContinue = { step = 2 }
                )
                else -> AgreementStep(
                    state = state,
                    nickname = nickname,
                    accepted = agreementAccepted,
                    onAcceptedChange = { agreementAccepted = it },
                    onBack = { step = 1 },
                    onAgree = { viewModel.finish(nickname, agreementAccepted = true) },
                    onExit = onExit
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("拾词", style = MaterialTheme.typography.titleLarge)
                Text(
                    "PickWords · 离线词汇",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StepPill(current = 1, total = 3)
        }
        Spacer(Modifier.height(46.dp))
        Text(
            "把遇见过的词，\n慢慢拾起来。",
            style = MaterialTheme.typography.headlineLarge,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            lineHeight = MaterialTheme.typography.headlineLarge.lineHeight
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "拾词是一款本地优先的单词学习应用。没有账号，没有广告，学习数据只留在这一台设备上。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(34.dp))
        IntroFeature(
            icon = Icons.Rounded.Lock,
            title = "安静地离线学习",
            description = "学习数据保存在本机；只有你开启更新检查或手动检查时，才会访问 GitHub。"
        )
        Spacer(Modifier.height(20.dp))
        IntroFeature(
            icon = Icons.Rounded.School,
            title = "新词与复习各按节奏",
            description = "今日新词、旧词复习和错词本互相独立，每天只学该学的量。"
        )
        Spacer(Modifier.height(20.dp))
        IntroFeature(
            icon = Icons.Rounded.Image,
            title = "把积累留成一张图",
            description = "在学习统计里生成今日或阶段总结图，带上自己的头像昵称。"
        )
        Spacer(Modifier.height(34.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 15.dp)
        ) {
            Text("开始设置头像与昵称")
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(5.dp))
            Text(
                "本地优先 · 学习数据不出设备",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun IntroFeature(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(10.dp).size(21.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(3.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileSetupStep(
    state: OnboardingUiState,
    nickname: String,
    onNicknameChange: (String) -> Unit,
    onBack: () -> Unit,
    onPickPhoto: () -> Unit,
    onChooseColor: (Long) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !state.busy) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回功能介绍")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                "认识一下你",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            StepPill(current = 2, total = 3)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))
            AvatarPreview(
                nickname = nickname,
                state = state,
                size = 118.dp,
                onClick = { if (!state.busy) onPickPhoto() }
            )
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarColorOptions.forEach { colorValue ->
                    val selected = state.selectedColor == colorValue
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(colorValue.toInt()))
                            .border(
                                width = if (selected) 3.dp else 2.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.surface,
                                shape = CircleShape
                            )
                            .clickable(enabled = !state.busy) { onChooseColor(colorValue) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "已选择此颜色",
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "也可以选择一个字母头像颜色",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onPickPhoto,
                enabled = !state.busy,
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (state.profile.avatarPath != null) "更换照片头像" else "从相册选择照片")
            }
            Spacer(Modifier.height(26.dp))
            OutlinedTextField(
                value = nickname,
                onValueChange = {
                    if (it.length <= UserProfile.MAX_NICKNAME_LENGTH) onNicknameChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("设置昵称") },
                placeholder = { Text("例如：小拾") },
                singleLine = true,
                supportingText = {
                    Text("最多 ${UserProfile.MAX_NICKNAME_LENGTH} 个字符，之后可在「我的」修改")
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onContinue() })
            )
            if (!state.hasAvatar) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "请选择一个头像颜色，或从相册上传照片",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            state.error?.let {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onContinue,
                enabled = state.hasAvatar && nickname.isNotBlank() && !state.busy,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 15.dp)
            ) {
                Text("下一步：用户协议")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "头像、昵称和全部学习记录都保存在本机。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun AgreementStep(
    state: OnboardingUiState,
    nickname: String,
    accepted: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onAgree: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !state.busy) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回设置头像昵称")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                "用户协议",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            StepPill(current = 3, total = 3)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                "请阅读并同意以下条款。同意后即可进入拾词，不同意将退出应用。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("拾词用户协议", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "版本 ${UserAgreement.VERSION} · 生效日期 ${UserAgreement.EFFECTIVE_DATE}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UserAgreement.sections.forEach { section ->
                        Spacer(Modifier.height(14.dp))
                        Text(
                            section.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            section.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !state.busy) { onAcceptedChange(!accepted) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = { onAcceptedChange(it) },
                    enabled = !state.busy
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "我已阅读并同意《拾词用户协议》",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (!accepted) {
                Text(
                    "勾选并同意后才能进入拾词。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp)
                )
            }
            state.error?.let {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAgree,
                enabled = accepted && state.hasAvatar && nickname.isNotBlank() && !state.busy,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 15.dp)
            ) {
                if (state.busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("正在进入…")
                } else {
                    Text("同意并进入拾词")
                }
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onExit,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("不同意并退出", color = MaterialTheme.colorScheme.error)
            }
            Text(
                "不同意本协议将退出应用，不会进入学习功能。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp)
            )
        }
    }
}

@Composable
private fun AvatarPreview(
    nickname: String,
    state: OnboardingUiState,
    size: Dp,
    onClick: () -> Unit
) {
    val photoActive = state.selectedColor == null && state.profile.avatarPath != null
    val image by produceState<ImageBitmap?>(initialValue = null, state.profile.avatarPath, photoActive) {
        value = if (photoActive) {
            withContext(Dispatchers.IO) {
                state.profile.avatarPath
                    ?.let { BitmapFactory.decodeFile(it) }
                    ?.asImageBitmap()
            }
        } else {
            null
        }
    }
    val chosenColor = state.selectedColor ?: state.profile.avatarColor
    val background = if (photoActive && image != null) {
        MaterialTheme.colorScheme.primaryContainer
    } else if (chosenColor != null) {
        Color(chosenColor.toInt())
    } else {
        MaterialTheme.colorScheme.primary
    }
    val initial = nickname.trim().take(1).ifBlank { "拾" }

    Box(
        modifier = Modifier
            .size(size)
            .clickable(enabled = !state.busy, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(background)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (photoActive && image != null) {
                Image(
                    bitmap = image!!,
                    contentDescription = "头像预览",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    initial,
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.displaySmall
                )
            }
            if (state.busy) {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.28f)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = Color.White
                    )
                }
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).size(30.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                Icons.Rounded.CameraAlt,
                contentDescription = "选择头像",
                modifier = Modifier.padding(7.dp).size(16.dp)
            )
        }
    }
}

@Composable
private fun StepPill(current: Int, total: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            "$current / $total",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}