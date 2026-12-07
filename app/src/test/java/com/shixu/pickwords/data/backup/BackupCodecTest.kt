package com.shixu.pickwords.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.util.Base64
import org.junit.Test

class BackupCodecTest {

    private fun validBackup(): FullBackup = FullBackup(
        exportedAt = 1_700_000_000_000L,
        appVersion = "1.0.0",
        settings = BackupSettings(
            dailyNewLimit = 20,
            dailyReviewLimit = 15,
            optionCount = 4,
            themeMode = "DARK",
            dynamicColor = true,
            currentBookId = 7
        ),
        books = listOf(
            BackupBook(7, "核心词", "测试词书", 100, 200)
        ),
        words = listOf(
            BackupWord(
                id = 11,
                bookId = 7,
                term = "apple",
                meaning = "苹果",
                phonetic = "/ˈæpəl/",
                tags = "水果",
                status = "MASTERED",
                errorCount = 2,
                reviewCount = 3,
                correctCount = 5,
                correctStreak = 2,
                nextReviewAt = 300,
                lastReviewedAt = 250,
                firstLearnedAt = 150,
                createdAt = 120
            )
        ),
        answerRecords = listOf(
            BackupAnswerRecord(
                id = 21,
                wordId = 11,
                bookId = 7,
                isCorrect = true,
                answeredAt = 250,
                mode = "REVIEW",
                statusBefore = "REVIEW"
            )
        ),
        favoriteWordIds = listOf(11)
    )

    @Test
    fun fullBackupRoundTripsEveryCollection() {
        val backup = validBackup()
        val encoded = BackupCodec.encodeFull(backup)
        val decoded = BackupCodec.decodeFull(encoded)
        assertEquals(backup, decoded)
        assertEquals("苹果", decoded.words.first().meaning)
        assertEquals(1, decoded.answerRecords.size)
        assertEquals(listOf(11L), decoded.favoriteWordIds)
        assertEquals(backup.settings, decoded.settings)
        assertTrue(BackupValidator.validate(decoded).isEmpty())
    }

    @Test
    fun backupValidationRejectsUnsupportedDataVersion() {
        val bad = validBackup().copy(dataVersion = 99)
        val errors = BackupValidator.validate(bad)
        assertTrue(errors.any { it.contains("数据版本") })
    }

    @Test
    fun backupValidationRejectsDuplicateWordsAndInvalidIds() {
        val backup = validBackup()
        val duplicate = backup.copy(
            words = backup.words + backup.words.first().copy(id = 12)
        )
        assertTrue(BackupValidator.validate(duplicate).any { it.contains("重复") })

        val zeroId = backup.copy(books = listOf(backup.books.first().copy(id = 0)))
        assertTrue(BackupValidator.validate(zeroId).isNotEmpty())
    }

    @Test
    fun backupValidationRejectsOrphanedAnswerRecords() {
        val backup = validBackup()
        val broken = backup.copy(
            answerRecords = listOf(backup.answerRecords.first().copy(wordId = 999))
        )
        assertTrue(BackupValidator.validate(broken).any { it.contains("单词不存在") })
    }

    @Test
    fun backupValidationChecksSettingsAndWordStatus() {
        val badStatus = validBackup().let { backup ->
            backup.copy(words = listOf(backup.words.first().copy(status = "UNKNOWN")))
        }
        assertTrue(BackupValidator.validate(badStatus).any { it.contains("状态无效") })

        val badTheme = validBackup().let { backup ->
            backup.copy(settings = backup.settings.copy(themeMode = "NEON"))
        }
        assertTrue(BackupValidator.validate(badTheme).any { it.contains("主题") })

        val badOptions = validBackup().let { backup ->
            backup.copy(settings = backup.settings.copy(optionCount = 2))
        }
        assertTrue(BackupValidator.validate(badOptions).any { it.contains("选项") })
    }

    @Test
    fun colorStyleAndProfileRoundTrip() {
        val avatarBytes = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10
        )
        val backup = validBackup().let {
            it.copy(
                settings = it.settings.copy(colorStyle = "MONET_IRIS"),
                profile = BackupProfile(
                    nickname = "小拾",
                    avatarBase64 = Base64.getEncoder().encodeToString(avatarBytes),
                    avatarColor = 0xFF5F4B8B
                )
            )
        }
        val decoded = BackupCodec.decodeFull(BackupCodec.encodeFull(backup))
        assertEquals("MONET_IRIS", decoded.settings.colorStyle)
        assertEquals("小拾", decoded.profile?.nickname)
        assertEquals(backup.profile, decoded.profile)
        assertTrue(BackupValidator.validate(decoded).isEmpty())
    }

    @Test
    fun backupValidationRejectsUnknownColorStyleAndBadProfile() {
        val badStyle = validBackup().let {
            it.copy(settings = it.settings.copy(colorStyle = "NEON"))
        }
        assertTrue(BackupValidator.validate(badStyle).any { it.contains("取色") })

        val badAvatar = validBackup().copy(
            profile = BackupProfile("小拾", "not-base64!")
        )
        assertTrue(BackupValidator.validate(badAvatar).any { it.contains("头像") })

        val badNickname = validBackup().copy(
            profile = BackupProfile("这个昵称实在太长超过十二个字符限制了")
        )
        assertTrue(BackupValidator.validate(badNickname).any { it.contains("昵称") })
    }

    @Test
    fun backupValidationChecksFavoriteWordIds() {
        val duplicate = validBackup().copy(favoriteWordIds = listOf(11, 11))
        assertTrue(BackupValidator.validate(duplicate).any { it.contains("重点词书 ID 重复") })

        val orphan = validBackup().copy(favoriteWordIds = listOf(999))
        assertTrue(BackupValidator.validate(orphan).any { it.contains("重点词书包含不存在的单词") })
    }

    @Test
    fun bookExportRoundTripsWithoutAnswerHistory() {
        val backup = validBackup()
        val file = BookExportFile(
            exportedAt = backup.exportedAt,
            appVersion = backup.appVersion,
            books = backup.books,
            words = backup.words
        )
        val decoded = BackupCodec.decodeBooks(BackupCodec.encodeBooks(file))
        assertEquals(1, decoded.books.size)
        assertEquals(1, decoded.words.size)
        assertEquals(BOOK_EXPORT_FORMAT, decoded.format)
    }
}