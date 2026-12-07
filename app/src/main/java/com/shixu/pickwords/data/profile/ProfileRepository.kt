package com.shixu.pickwords.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shixu.pickwords.data.backup.BackupProfile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Base64
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.profileDataStore by preferencesDataStore(name = "pickwords_profile")

data class UserProfile(
    val nickname: String = DEFAULT_NICKNAME,
    val avatarPath: String? = null,
    val avatarColor: Long? = null
) {
    val hasAvatar: Boolean get() = avatarPath != null || avatarColor != null

    companion object {
        const val DEFAULT_NICKNAME = "拾词者"
        const val MAX_NICKNAME_LENGTH = 12
    }
}

class ProfileRepository(private val context: Context) {

    private object Keys {
        val nickname = stringPreferencesKey("nickname")
        val avatarFile = stringPreferencesKey("avatar_file")
        val avatarColor = longPreferencesKey("avatar_color")
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val agreementAccepted = booleanPreferencesKey("agreement_accepted")
    }

    private val avatarDir: File
        get() = File(context.filesDir, "profile").apply { if (!exists()) mkdirs() }

    private val avatarMutex = Mutex()

    val profile: Flow<UserProfile> = context.profileDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map(::readProfile)

    suspend fun snapshot(): UserProfile = profile.first()

    private fun readProfile(preferences: androidx.datastore.preferences.core.Preferences): UserProfile {
        val nickname = preferences[Keys.nickname]
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: UserProfile.DEFAULT_NICKNAME
        val fileName = preferences[Keys.avatarFile]
        val avatar = fileName?.let { File(avatarDir, it) }?.takeIf { it.isFile }
        return UserProfile(
            nickname = nickname.take(UserProfile.MAX_NICKNAME_LENGTH),
            avatarPath = avatar?.absolutePath,
            avatarColor = preferences[Keys.avatarColor]
        )
    }

    val onboardingCompleted: Flow<Boolean> = context.profileDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map {
            (it[Keys.onboardingCompleted] == true) && (it[Keys.agreementAccepted] == true)
        }

    /**
     * Completes first-run onboarding atomically. A photo avatar wins when
     * [avatarColor] is null; otherwise the generated initial avatar is stored
     * and any previous photo is removed.
     */
    suspend fun completeOnboarding(
        nickname: String,
        avatarColor: Long?,
        agreementAccepted: Boolean
    ) {
        require(agreementAccepted) { "需要阅读并同意用户协议后才能进入拾词" }
        val cleanName = nickname.trim().take(UserProfile.MAX_NICKNAME_LENGTH)
        require(cleanName.isNotEmpty()) { "昵称不能为空" }
        val previous = snapshot()
        require(avatarColor != null || previous.avatarPath != null) { "请先设置头像" }
        val previousAvatar = previous.avatarPath
        context.profileDataStore.edit { prefs ->
            prefs[Keys.nickname] = cleanName
            prefs[Keys.onboardingCompleted] = true
            prefs[Keys.agreementAccepted] = true
            if (avatarColor != null) {
                prefs[Keys.avatarColor] = avatarColor
                prefs.remove(Keys.avatarFile)
            } else {
                prefs.remove(Keys.avatarColor)
            }
        }
        if (avatarColor != null) {
            previousAvatar?.let { runCatching { File(it).delete() } }
        }
    }

    suspend fun setNickname(value: String) {
        val nickname = value.trim().take(UserProfile.MAX_NICKNAME_LENGTH)
        require(nickname.isNotEmpty()) { "昵称不能为空" }
        context.profileDataStore.edit { it[Keys.nickname] = nickname }
    }

    suspend fun setAvatarColor(color: Long?) {
        context.profileDataStore.edit { prefs ->
            if (color != null) prefs[Keys.avatarColor] = color
            else prefs.remove(Keys.avatarColor)
        }
    }

    suspend fun updateAvatar(uri: Uri): UserProfile = avatarMutex.withLock {
        withContext(Dispatchers.IO) {
            val bitmap = decodeAvatar(uri)
                ?: throw IllegalArgumentException("无法读取所选图片")
            val square = centerCropSquare(bitmap)
            val scaled = if (square.width > 640) {
                Bitmap.createScaledBitmap(square, 640, 640, true)
            } else {
                square
            }
            if (scaled !== square && square !== bitmap) square.recycle()
            if (scaled !== bitmap) bitmap.recycle()

            val previous = snapshot()
            val fileName = "avatar_${System.currentTimeMillis()}.jpg"
            val temp = File(avatarDir, "$fileName.tmp")
            val finalFile = File(avatarDir, fileName)
            try {
                FileOutputStream(temp).use { output ->
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                        throw IllegalArgumentException("头像保存失败")
                    }
                }
                if (!temp.renameTo(finalFile)) {
                    temp.copyTo(finalFile, overwrite = true)
                    temp.delete()
                }
                context.profileDataStore.edit { it[Keys.avatarFile] = fileName }
                scaled.recycle()
                previous.avatarPath?.let { old -> runCatching { File(old).delete() } }
                snapshot()
            } catch (error: Exception) {
                temp.delete()
                finalFile.delete()
                if (!scaled.isRecycled) scaled.recycle()
                throw error
            }
        }
    }

    suspend fun removeAvatar() = avatarMutex.withLock {
        withContext(Dispatchers.IO) {
            val previous = snapshot()
            context.profileDataStore.edit { it.remove(Keys.avatarFile) }
            previous.avatarPath?.let { runCatching { File(it).delete() } }
        }
    }

    suspend fun loadAvatarBitmap(): Bitmap? = withContext(Dispatchers.IO) {
        val path = snapshot().avatarPath ?: return@withContext null
        BitmapFactory.decodeFile(path)
    }

    suspend fun validateBackupProfile(profile: BackupProfile) = withContext(Dispatchers.IO) {
        require(profile.nickname.isNotBlank()) { "昵称不能为空" }
        require(profile.nickname.trim().length <= UserProfile.MAX_NICKNAME_LENGTH) { "昵称过长" }
        profile.avatarBase64?.let { encoded ->
            val bytes = try {
                Base64.getDecoder().decode(encoded)
            } catch (error: Exception) {
                throw IllegalArgumentException("头像数据格式无效")
            }
            if (bytes.size > MAX_AVATAR_BYTES) throw IllegalArgumentException("头像文件过大")
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalArgumentException("头像图片无法读取")
            bitmap.recycle()
        }
    }

    suspend fun backupProfile(): BackupProfile {
        val current = snapshot()
        val bytes = current.avatarPath
            ?.let { File(it) }
            ?.takeIf { it.isFile }
            ?.let { file ->
                if (file.length() > MAX_AVATAR_BYTES) {
                    throw IllegalArgumentException("头像文件过大，无法写入备份")
                }
                file.readBytes()
            }
        return BackupProfile(
            nickname = current.nickname,
            avatarBase64 = bytes?.let { Base64.getEncoder().encodeToString(it) },
            avatarColor = current.avatarColor
        )
    }

    suspend fun restoreProfile(backup: BackupProfile) = avatarMutex.withLock {
        withContext(Dispatchers.IO) {
            val nickname = backup.nickname.trim().take(UserProfile.MAX_NICKNAME_LENGTH)
                .ifBlank { UserProfile.DEFAULT_NICKNAME }
            val avatarBytes = backup.avatarBase64?.let { encoded ->
                try {
                    Base64.getDecoder().decode(encoded)
                } catch (error: Exception) {
                    throw IllegalArgumentException("备份中的头像数据无效")
                }
            }
            if (avatarBytes != null && avatarBytes.size > MAX_AVATAR_BYTES) {
                throw IllegalArgumentException("备份中的头像文件过大")
            }
            // Validate the decoded bytes before changing the stored profile.
            if (avatarBytes != null) {
                val check = BitmapFactory.decodeByteArray(avatarBytes, 0, avatarBytes.size)
                    ?: throw IllegalArgumentException("备份中的头像无法读取")
                check.recycle()
            }
            val previous = snapshot()
            val fileName = if (avatarBytes != null) {
                val name = "avatar_${System.currentTimeMillis()}.jpg"
                val target = File(avatarDir, name)
                try {
                    target.writeBytes(avatarBytes)
                } catch (error: Exception) {
                    target.delete()
                    throw error
                }
                name
            } else {
                null
            }
            try {
                context.profileDataStore.edit { prefs ->
                    prefs[Keys.nickname] = nickname
                    if (fileName != null) prefs[Keys.avatarFile] = fileName
                    else prefs.remove(Keys.avatarFile)
                    if (backup.avatarColor != null) prefs[Keys.avatarColor] = backup.avatarColor
                    else prefs.remove(Keys.avatarColor)
                    prefs[Keys.onboardingCompleted] = true
                    prefs[Keys.agreementAccepted] = true
                }
            } catch (error: Exception) {
                fileName?.let { File(avatarDir, it).delete() }
                throw error
            }
            previous.avatarPath?.let { old -> runCatching { File(old).delete() } }
        }
    }

    private fun decodeAvatar(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val maxSide = max(width, height)
                if (maxSide > 1600) {
                    val scale = 1600f / maxSide.toFloat()
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }
    }

    private fun centerCropSquare(bitmap: Bitmap): Bitmap {
        val side = min(bitmap.width, bitmap.height)
        if (bitmap.width == side && bitmap.height == side) return bitmap
        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        return Bitmap.createBitmap(bitmap, left, top, side, side)
    }

    companion object {
        private const val MAX_AVATAR_BYTES = 2 * 1024 * 1024
    }
}