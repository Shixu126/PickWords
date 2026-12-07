package com.shixu.pickwords

import android.app.Application
import com.shixu.pickwords.di.AppContainer

class PickWordsApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
