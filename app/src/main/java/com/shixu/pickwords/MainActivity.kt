package com.shixu.pickwords

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.model.ColorStyle
import com.shixu.pickwords.model.ThemeMode
import com.shixu.pickwords.ui.components.BrandMark
import com.shixu.pickwords.ui.navigation.PickWordsApp
import com.shixu.pickwords.ui.screens.onboarding.OnboardingScreen
import com.shixu.pickwords.ui.theme.PickWordsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PickWordsApplication).container
        setContent {
            val settings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = null)
            val profile by container.profileRepository.profile
                .collectAsStateWithLifecycle(initialValue = null)
            val onboardingCompleted by container.profileRepository.onboardingCompleted
                .collectAsStateWithLifecycle(initialValue = null)
            PickWordsTheme(
                themeMode = settings?.themeMode ?: ThemeMode.SYSTEM,
                dynamicColor = settings?.dynamicColor ?: true,
                colorStyle = settings?.colorStyle ?: ColorStyle.FOREST
            ) {
                val readyProfile = profile
                val readyOnboarding = onboardingCompleted
                when {
                    readyProfile == null || readyOnboarding == null -> StartupPlaceholder()
                    readyOnboarding -> PickWordsApp(container)
                    else -> OnboardingScreen(
                        container = container,
                        onExit = { finishAffinity() }
                    )
                }
            }
        }
    }
}

@Composable
private fun StartupPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        BrandMark(size = 64.dp)
    }
}