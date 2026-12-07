package com.shixu.pickwords.data.builtin

import android.content.Context
import androidx.room.withTransaction
import com.shixu.pickwords.data.local.PickWordsDatabase
import com.shixu.pickwords.data.local.WordBookEntity
import com.shixu.pickwords.data.local.WordEntity
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BuiltinBookInfo(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val wordCount: Int,
    val asset: String
)

data class BuiltinBookAddResult(
    val bookId: Long,
    val bookName: String,
    val importedCount: Int
)

class BuiltinBookAlreadyAddedException(name: String) :
    IllegalStateException("「${name}」已经在内置词书中添加过了")

class BuiltinBookRepository(
    private val context: Context,
    private val database: PickWordsDatabase
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var cachedCatalog: List<BuiltinBookInfo>? = null

    suspend fun catalog(): List<BuiltinBookInfo> = mutex.withLock {
        cachedCatalog ?: withContext(Dispatchers.IO) {
            val text = context.assets
                .open("builtin_books/index.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<List<BuiltinBookInfo>>(text)
                .also { cachedCatalog = it }
        }
    }

    suspend fun addBook(info: BuiltinBookInfo): BuiltinBookAddResult =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val bookDao = database.wordBookDao()
                val wordDao = database.wordDao()
                if (bookDao.findBookByName(info.name) != null) {
                    throw BuiltinBookAlreadyAddedException(info.name)
                }
                if (info.asset.contains("..") || info.asset.contains('/')) {
                    throw IllegalArgumentException("内置词书资源无效")
                }
                val now = System.currentTimeMillis()
                val bookId = bookDao.insertBook(
                    WordBookEntity(
                        name = info.name,
                        description = info.description.take(500),
                        createdAt = now,
                        updatedAt = now
                    )
                )
                var count = 0
                val batch = ArrayList<WordEntity>(BATCH_SIZE)
                try {
                    context.assets
                        .open("builtin_books/${info.asset}")
                        .bufferedReader(Charsets.UTF_8)
                        .use { reader ->
                            var line = reader.readLine()
                            while (line != null) {
                                val parts = line.split('\t', limit = 4)
                                if (parts.size >= 2) {
                                    val term = parts[0].trim().take(120)
                                    val meaning = parts[1].trim().take(500)
                                    if (term.isNotEmpty() && meaning.isNotEmpty()) {
                                        batch += WordEntity(
                                            bookId = bookId,
                                            term = term,
                                            meaning = meaning,
                                            phonetic = parts.getOrNull(2)?.trim()?.take(120).orEmpty(),
                                            tags = parts.getOrNull(3)?.trim()?.take(300).orEmpty(),
                                            createdAt = now + count
                                        )
                                        count++
                                        if (batch.size >= BATCH_SIZE) {
                                            wordDao.insertWords(batch)
                                            batch.clear()
                                        }
                                    }
                                }
                                line = reader.readLine()
                            }
                        }
                } catch (error: FileNotFoundException) {
                    throw IllegalStateException("内置词书文件缺失", error)
                }
                if (batch.isNotEmpty()) wordDao.insertWords(batch)
                if (count == 0) throw IllegalStateException("内置词书没有可导入的单词")
                BuiltinBookAddResult(
                    bookId = bookId,
                    bookName = info.name,
                    importedCount = count
                )
            }
        }

    private companion object {
        const val BATCH_SIZE = 1000
    }
}
