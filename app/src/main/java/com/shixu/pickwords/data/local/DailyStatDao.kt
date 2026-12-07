package com.shixu.pickwords.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DailyStatDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: DailyStatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stats: List<DailyStatEntity>)

    @Query("SELECT * FROM daily_stats WHERE date = :date")
    suspend fun getByDate(date: String): DailyStatEntity?

    @Query("SELECT * FROM daily_stats ORDER BY date ASC")
    suspend fun getAll(): List<DailyStatEntity>

    @Query("DELETE FROM daily_stats")
    suspend fun deleteAll()
}
