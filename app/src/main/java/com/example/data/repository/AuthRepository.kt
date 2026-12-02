package com.example.data.repository

import com.example.data.local.AiMemoryDao
import com.example.data.local.PasswordHasher
import com.example.data.local.SessionPreferences
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.model.AvatarConfig
import com.example.data.model.SupportedLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class AuthRepository(
    private val userDao: UserDao,
    private val prefs: SessionPreferences,
    private val aiMemoryDao: AiMemoryDao? = null
) {
    val activeUserIdFlow: Flow<Long?> = prefs.activeUserIdFlow
    val darkModeFlow: Flow<Boolean> = prefs.darkModeFlow

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentUserFlow: Flow<UserEntity?> = prefs.activeUserIdFlow.flatMapLatest { userId ->
        if (userId == null) flowOf(null) else userDao.observeUserById(userId)
    }

    suspend fun initializeSessionOnLaunch() {
        prefs.clearVolatileSessionOnColdStart()
    }

    suspend fun signUp(
        name: String,
        email: String,
        password: String,
        rememberMe: Boolean
    ): Result<UserEntity> {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your name (at least 2 characters)."))
        }
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val existing = userDao.getUserByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalStateException("An account with this email already exists."))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val verificationCode = PasswordHasher.generateVerificationCode()

        val newUser = UserEntity(
            name = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = salt,
            isEmailVerified = false,
            verificationCode = verificationCode,
            bio = "Taking one gentle step at a time.",
            memoryConsent = true
        )
        val newId = userDao.insertUser(newUser)
        val saved = newUser.copy(id = newId)
        prefs.saveSession(newId, rememberMe)
        return Result.success(saved)
    }

    suspend fun login(
        email: String,
        password: String,
        rememberMe: Boolean
    ): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        val user = userDao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for that email address."))

        val valid = PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)
        if (!valid) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }

        prefs.saveSession(user.id, rememberMe)
        return Result.success(user)
    }

    suspend fun requestPasswordReset(email: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        val user = userDao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for that email address."))

        val resetCode = PasswordHasher.generateVerificationCode()
        userDao.updateUser(user.copy(verificationCode = resetCode))
        return Result.success(resetCode)
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        val user = userDao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("Account not found."))

        if (user.verificationCode.isBlank() || user.verificationCode != code.trim()) {
            return Result.failure(IllegalArgumentException("Invalid verification code. Please check and try again."))
        }

        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        userDao.updateUser(
            user.copy(
                passwordSalt = newSalt,
                passwordHash = newHash,
                verificationCode = PasswordHasher.generateVerificationCode()
            )
        )
        return Result.success(Unit)
    }

    suspend fun verifyEmail(userId: Long, code: String): Result<Unit> {
        val user = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found."))
        if (user.verificationCode != code.trim()) {
            return Result.failure(IllegalArgumentException("That verification code doesn't match."))
        }
        userDao.updateUser(user.copy(isEmailVerified = true))
        return Result.success(Unit)
    }

    suspend fun resendVerificationCode(userId: Long): Result<String> {
        val user = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found."))
        val code = PasswordHasher.generateVerificationCode()
        userDao.updateUser(user.copy(verificationCode = code))
        return Result.success(code)
    }

    suspend fun updateProfile(userId: Long, name: String, bio: String, memoryConsent: Boolean): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Name must be at least 2 characters."))
        }
        val user = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found."))
        userDao.updateUser(
            user.copy(
                name = cleanName,
                bio = bio.trim(),
                memoryConsent = memoryConsent
            )
        )
        return Result.success(Unit)
    }

    suspend fun updatePreferredLanguage(userId: Long, language: SupportedLanguage) {
        val user = userDao.getUserById(userId) ?: return
        userDao.updateUser(user.copy(preferredLanguage = language.code))
    }

    suspend fun updateAvatarConfig(userId: Long, config: AvatarConfig) {
        val user = userDao.getUserById(userId) ?: return
        userDao.updateUser(
            user.copy(
                avatarId = config.preset.id,
                avatarAccentHex = config.accent.id,
                avatarStyle = config.accessory.id
            )
        )
    }

    suspend fun clearRememberedTopics(userId: Long) {
        val user = userDao.getUserById(userId) ?: return
        userDao.updateUser(user.copy(rememberedTopics = ""))
        aiMemoryDao?.clearMemoriesForUser(userId)
    }

    suspend fun logout() {
        prefs.clearSession()
    }

    suspend fun deleteAccount(userId: Long) {
        prefs.clearSession()
        userDao.deleteUserById(userId)
    }

    suspend fun setDarkMode(enabled: Boolean) {
        prefs.setDarkMode(enabled)
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
}
