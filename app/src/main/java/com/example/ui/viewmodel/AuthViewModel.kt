package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserEntity
import com.example.data.model.AvatarConfig
import com.example.data.model.SupportedLanguage
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthUiStatus {
    data object Idle : AuthUiStatus
    data object Loading : AuthUiStatus
    data class Error(val message: String) : AuthUiStatus
    data class Info(val message: String) : AuthUiStatus
}

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentUser: StateFlow<UserEntity?> = authRepository.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val darkMode: StateFlow<Boolean> = authRepository.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _status = MutableStateFlow<AuthUiStatus>(AuthUiStatus.Idle)
    val status: StateFlow<AuthUiStatus> = _status.asStateFlow()

    private val _verificationCodePreview = MutableStateFlow<String?>(null)
    val verificationCodePreview: StateFlow<String?> = _verificationCodePreview.asStateFlow()

    private val _welcomeToast = MutableStateFlow<String?>(null)
    val welcomeToast: StateFlow<String?> = _welcomeToast.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.initializeSessionOnLaunch()
            _isInitialized.value = true
        }
    }

    fun clearStatus() {
        _status.value = AuthUiStatus.Idle
    }

    fun consumeWelcomeToast() {
        _welcomeToast.value = null
    }

    fun signUp(name: String, email: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _status.value = AuthUiStatus.Loading
            authRepository.signUp(name, email, password, rememberMe)
                .onSuccess { user ->
                    _verificationCodePreview.value = user.verificationCode
                    _welcomeToast.value = "Welcome to MindMitra, ${user.name.substringBefore(" ")}!"
                    _status.value = AuthUiStatus.Info(
                        "Account created! Verification code: ${user.verificationCode} (check Profile to verify email)."
                    )
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Could not create account.")
                }
        }
    }

    fun login(email: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _status.value = AuthUiStatus.Loading
            authRepository.login(email, password, rememberMe)
                .onSuccess { user ->
                    _welcomeToast.value = "Welcome back, ${user.name.substringBefore(" ")}."
                    _status.value = AuthUiStatus.Idle
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Sign in failed.")
                }
        }
    }

    fun requestPasswordReset(email: String) {
        viewModelScope.launch {
            _status.value = AuthUiStatus.Loading
            authRepository.requestPasswordReset(email)
                .onSuccess { code ->
                    _verificationCodePreview.value = code
                    _status.value = AuthUiStatus.Info(
                        "Password reset code generated: $code. Enter it below to set a new password."
                    )
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Could not request password reset.")
                }
        }
    }

    fun resetPassword(email: String, code: String, newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _status.value = AuthUiStatus.Loading
            authRepository.resetPassword(email, code, newPassword)
                .onSuccess {
                    _verificationCodePreview.value = null
                    _status.value = AuthUiStatus.Info("Password updated! You can now sign in.")
                    onSuccess()
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Password reset failed.")
                }
        }
    }

    fun verifyEmail(userId: Long, code: String) {
        viewModelScope.launch {
            _status.value = AuthUiStatus.Loading
            authRepository.verifyEmail(userId, code)
                .onSuccess {
                    _verificationCodePreview.value = null
                    _status.value = AuthUiStatus.Info("Your email is now verified.")
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Verification failed.")
                }
        }
    }

    fun resendVerificationCode(userId: Long) {
        viewModelScope.launch {
            authRepository.resendVerificationCode(userId)
                .onSuccess { code ->
                    _verificationCodePreview.value = code
                    _status.value = AuthUiStatus.Info("Verification code sent: $code")
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Could not send code.")
                }
        }
    }

    fun updateProfile(userId: Long, name: String, bio: String, memoryConsent: Boolean) {
        viewModelScope.launch {
            authRepository.updateProfile(userId, name, bio, memoryConsent)
                .onSuccess {
                    _status.value = AuthUiStatus.Info("Profile saved.")
                }
                .onFailure { err ->
                    _status.value = AuthUiStatus.Error(err.message ?: "Could not update profile.")
                }
        }
    }

    fun updatePreferredLanguage(userId: Long, language: SupportedLanguage) {
        viewModelScope.launch {
            authRepository.updatePreferredLanguage(userId, language)
            _status.value = AuthUiStatus.Info("Preferred language set to ${language.displayName}.")
        }
    }

    fun updateAvatarConfig(userId: Long, config: AvatarConfig) {
        viewModelScope.launch {
            authRepository.updateAvatarConfig(userId, config)
            _status.value = AuthUiStatus.Info("Companion avatar updated.")
        }
    }

    fun clearRememberedTopics(userId: Long) {
        viewModelScope.launch {
            authRepository.clearRememberedTopics(userId)
            _status.value = AuthUiStatus.Info("Companion memory cleared.")
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            authRepository.setDarkMode(enabled)
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _status.value = AuthUiStatus.Idle
        }
    }

    fun deleteAccount(userId: Long) {
        viewModelScope.launch {
            authRepository.deleteAccount(userId)
            _status.value = AuthUiStatus.Idle
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
