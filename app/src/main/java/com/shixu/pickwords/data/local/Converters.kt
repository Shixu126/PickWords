package com.shixu.pickwords.data.local

import androidx.room.TypeConverter
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus

class Converters {
    @TypeConverter
    fun fromWordStatus(value: WordStatus): String = value.name

    @TypeConverter
    fun toWordStatus(value: String): WordStatus = WordStatus.valueOf(value)

    @TypeConverter
    fun fromAnswerMode(value: AnswerMode): String = value.name

    @TypeConverter
    fun toAnswerMode(value: String): AnswerMode = AnswerMode.valueOf(value)
}
