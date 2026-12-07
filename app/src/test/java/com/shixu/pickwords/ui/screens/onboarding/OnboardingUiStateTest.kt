package com.shixu.pickwords.ui.screens.onboarding

import com.shixu.pickwords.data.profile.UserProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingUiStateTest {

    @Test
    fun onboardingRequiresBothNicknameAndAvatar() {
        assertFalse(OnboardingUiState().canFinish("小拾"))
        assertFalse(OnboardingUiState(selectedColor = 0xFF2E5B4E).canFinish(""))
        assertTrue(OnboardingUiState(selectedColor = 0xFF2E5B4E).canFinish("小拾"))
        assertTrue(
            OnboardingUiState(
                profile = UserProfile(avatarPath = "/tmp/avatar.jpg")
            ).canFinish("小拾")
        )
    }

    @Test
    fun onboardingCannotFinishWhileBusy() {
        assertFalse(
            OnboardingUiState(
                selectedColor = 0xFF2E5B4E,
                busy = true
            ).canFinish("小拾")
        )
    }
}
