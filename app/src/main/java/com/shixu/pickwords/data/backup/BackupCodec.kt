package com.shixu.pickwords.data.backup

import kotlinx.serialization.json.Json

object BackupCodec {

    val json: Json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = true
    }

    fun encodeFull(backup: FullBackup): String = json.encodeToString(FullBackup.serializer(), backup)

    fun decodeFull(text: String): FullBackup = json.decodeFromString(FullBackup.serializer(), text)

    fun encodeBooks(file: BookExportFile): String = json.encodeToString(BookExportFile.serializer(), file)

    fun decodeBooks(text: String): BookExportFile = json.decodeFromString(BookExportFile.serializer(), text)
}
