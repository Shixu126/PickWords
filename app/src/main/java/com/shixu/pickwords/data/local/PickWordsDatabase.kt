package com.shixu.pickwords.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WordBookEntity::class,
        WordEntity::class,
        AnswerRecordEntity::class,
        DailyStatEntity::class,
        FavoriteWordEntity::class
    ],
    version = 4,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PickWordsDatabase : RoomDatabase() {

    abstract fun wordBookDao(): WordBookDao
    abstract fun wordDao(): WordDao
    abstract fun answerRecordDao(): AnswerRecordDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun favoriteWordDao(): FavoriteWordDao

    companion object {
        /**
         * Kept explicit even though version 1 was an internal pre-release schema.
         * Production installs are never wiped automatically; unsupported schema
         * upgrades fail loudly instead of destroying study data.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN firstLearnedAt INTEGER")
                db.execSQL(
                    "ALTER TABLE answer_records ADD COLUMN statusBefore TEXT NOT NULL DEFAULT 'NEW'"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favorite_words (
                        wordId INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(wordId),
                        FOREIGN KEY(wordId) REFERENCES words(id)
                            ON UPDATE CASCADE ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ZhongkaoMeaningFixes.entries.forEach { (term, meaning) ->
                    db.execSQL(
                        "UPDATE words SET meaning = ? WHERE term = ? AND meaning = '无'",
                        arrayOf(meaning, term)
                    )
                }
            }
        }

        fun build(context: Context): PickWordsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                PickWordsDatabase::class.java,
                "pickwords.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        // Re-assert constraints for databases created or
                        // restored by older builds.
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                })
                .build()
    }
}