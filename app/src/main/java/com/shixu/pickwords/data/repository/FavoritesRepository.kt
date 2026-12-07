package com.shixu.pickwords.data.repository

import androidx.room.withTransaction
import com.shixu.pickwords.data.local.FavoriteWordEntity
import com.shixu.pickwords.data.local.PickWordsDatabase
import com.shixu.pickwords.data.local.WordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FavoritesRepository(database: PickWordsDatabase) {
    private val db = database
    private val favoriteDao = database.favoriteWordDao()
    private val wordDao = database.wordDao()

    fun observeFavoriteIds(): Flow<Set<Long>> =
        favoriteDao.observeFavoriteIds().map { it.toSet() }

    fun observeFavoriteWords(): Flow<List<WordEntity>> = favoriteDao.observeFavoriteWords()

    fun observeCount(): Flow<Int> = favoriteDao.observeCount()

    suspend fun isFavorite(wordId: Long): Boolean = favoriteDao.isFavorite(wordId)

    suspend fun toggle(wordId: Long): Boolean = db.withTransaction {
        if (favoriteDao.isFavorite(wordId)) {
            favoriteDao.remove(wordId)
            false
        } else {
            if (wordDao.getWord(wordId) == null) {
                throw IllegalArgumentException("单词已不存在")
            }
            favoriteDao.insert(FavoriteWordEntity(wordId = wordId, addedAt = System.currentTimeMillis()))
            true
        }
    }

    suspend fun remove(wordId: Long) = favoriteDao.remove(wordId)

    suspend fun add(wordId: Long) {
        if (wordDao.getWord(wordId) == null) throw IllegalArgumentException("单词已不存在")
        favoriteDao.insert(FavoriteWordEntity(wordId = wordId, addedAt = System.currentTimeMillis()))
    }

    suspend fun getFavoriteWords(): List<WordEntity> = favoriteDao.getFavoriteWords()
}
