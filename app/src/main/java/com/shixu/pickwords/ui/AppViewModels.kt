package com.shixu.pickwords.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shixu.pickwords.PickWordsApplication
import com.shixu.pickwords.di.AppContainer

@Composable
inline fun <reified T : ViewModel> appViewModel(
    key: String? = null,
    crossinline creator: (AppContainer) -> T
): T {
    val context = LocalContext.current
    val container = (context.applicationContext as PickWordsApplication).container
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator(container) as VM
    }
    return viewModel(key = key, factory = factory)
}
