package io.appfactory.packstride.ui.screens.auth

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.platform.AccountAuthRepository
import io.appfactory.packstride.platform.AccountState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val isSuccess: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAccount: Boolean = true,
)

class AuthViewModel(
    private val accountAuthRepository: AccountAuthRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            AuthUiState(
                mode = restoreMode(savedStateHandle),
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isSuccess = accountAuthRepository.accountState.value is AccountState.SignedIn,
            ),
        )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun selectMode(mode: AuthMode) {
        savedStateHandle[KEY_AUTH_MODE] = mode.name
        _uiState.update { it.copy(mode = mode, errorMessage = null, statusMessage = null) }
    }

    fun signInWithGoogle(activity: Activity?) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val result = accountAuthRepository.signInWithGoogle(activity)
            result.fold(
                onSuccess = { signedIn ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSuccess = true,
                            statusMessage = "Welcome, ${signedIn.displayName}",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to complete Google sign-in.",
                        )
                    }
                },
            )
        }
    }

    fun submitEmailAuth(mode: AuthMode, displayName: String, email: String, password: String, confirmPassword: String) {
        if (_uiState.value.isLoading) return
        val cleanEmail = email.trim()
        val validationError =
            when {
                !cleanEmail.contains("@") || !cleanEmail.contains(".") -> "Enter a valid email address."
                password.length < MIN_PASSWORD_LENGTH ->
                    "Password must be at least $MIN_PASSWORD_LENGTH characters."
                mode == AuthMode.CREATE_ACCOUNT && password != confirmPassword ->
                    "Passwords do not match."
                else -> null
            }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val result =
                when (mode) {
                    AuthMode.SIGN_IN -> accountAuthRepository.signInWithEmail(cleanEmail, password)
                    AuthMode.CREATE_ACCOUNT ->
                        accountAuthRepository.createAccountWithEmail(
                            email = cleanEmail,
                            password = password,
                            displayName = displayName,
                        )
                }
            result.fold(
                onSuccess = { signedIn ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSuccess = true,
                            statusMessage = "Signed in as ${signedIn.displayName}",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to authenticate right now.",
                        )
                    }
                },
            )
        }
    }

    fun sendPasswordReset(email: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val result = accountAuthRepository.sendPasswordReset(email)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Password reset link sent if an account exists for $email.",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not send password reset email.",
                        )
                    }
                },
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    fun resetSuccessFlag() {
        _uiState.update { it.copy(isSuccess = false) }
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 6
        private const val KEY_AUTH_MODE = "auth_mode"

        private fun restoreMode(savedStateHandle: SavedStateHandle): AuthMode {
            val name = savedStateHandle.get<String>(KEY_AUTH_MODE) ?: return AuthMode.SIGN_IN
            return runCatching { AuthMode.valueOf(name) }.getOrDefault(AuthMode.SIGN_IN)
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = AuthViewModel(
                accountAuthRepository = container.accountAuthRepository,
                savedStateHandle = runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() },
            ) as T

            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                create(modelClass, CreationExtras.Empty)
        }
    }
}
