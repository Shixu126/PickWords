package com.shixu.pickwords.di

import android.content.Context
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.builtin.BuiltinBookRepository
import com.shixu.pickwords.data.importer.ImportService
import com.shixu.pickwords.data.profile.ProfileRepository
import com.shixu.pickwords.data.summary.SummaryImageGenerator
import com.shixu.pickwords.data.local.PickWordsDatabase
import com.shixu.pickwords.data.repository.FavoritesRepository
import com.shixu.pickwords.data.repository.StatsRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.data.transfer.DataTransferRepository
import com.shixu.pickwords.data.update.UpdateRepository

class AppContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    val database: PickWordsDatabase = PickWordsDatabase.build(applicationContext)
    val settingsRepository = SettingsRepository(applicationContext)
    val profileRepository = ProfileRepository(applicationContext)
    val wordRepository = WordRepository(database)
    val favoritesRepository = FavoritesRepository(database)
    val builtinBookRepository = BuiltinBookRepository(applicationContext, database)
    val statsRepository = StatsRepository(database)
    val importService = ImportService(applicationContext, wordRepository)
    val summaryImageGenerator = SummaryImageGenerator(applicationContext)
    val updateRepository = UpdateRepository()
    val dataTransferRepository = DataTransferRepository(
        context = applicationContext,
        database = database,
        settingsRepository = settingsRepository,
        profileRepository = profileRepository
    )
}