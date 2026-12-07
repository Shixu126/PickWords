package com.shixu.pickwords.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteWordDao {
    @Query("SELECT wordId FROM favorite_words")
    fun observeFavoriteIds(): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_words WHERE wordId = :wordId)")
    suspend fun isFavorite(wordId: Long): Boolean

    @Query("SELECT COUNT(*) FROM favorite_words")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteWordEntity): Long

    @Query("DELETE FROM favorite_words WHERE wordId = :wordId")
    suspend fun remove(wordId: Long)

    @Query(
        """
        SELECT w.* FROM words w
        INNER JOIN favorite_words f ON w.id = f.wordId
        ORDER BY f.addedAt DESC
        """
    )
    fun observeFavoriteWords(): Flow<List<WordEntity>>

    @Query(
        """
        SELECT w.* FROM words w
        INNER JOIN favorite_words f ON w.id = f.wordId
        ORDER BY f.addedAt DESC
        """
    )
    suspend fun getFavoriteWords(): List<WordEntity>

    @Query("DELETE FROM favorite_words")
    suspend fun deleteAll()
}
