package io.appfactory.packstride.ui.screens.auth

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.R
import io.appfactory.packstride.platform.AccountAuthRepository
import io.appfactory.packstride.platform.AccountState
import io.appfactory.packstride.ui.common.UiText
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
    val errorMessage: UiText? = null,
    val statusMessage: UiText? = null,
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
                            statusMessage = UiText.Resource(R.string.auth_status_welcome, signedIn.displayName),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message?.let { msg -> UiText.Plain(msg) }
                                ?: UiText.Resource(R.string.auth_error_google_signin),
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
                !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                    UiText.Resource(R.string.auth_error_invalid_email)
                password.length < MIN_PASSWORD_LENGTH ->
                    UiText.Resource(R.string.auth_error_password_length, MIN_PASSWORD_LENGTH)
                mode == AuthMode.CREATE_ACCOUNT && password != confirmPassword ->
                    UiText.Resource(R.string.auth_error_password_mismatch)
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
                            statusMessage = UiText.Resource(R.string.auth_status_signed_in_as, signedIn.displayName),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message?.let { msg -> UiText.Plain(msg) }
                                ?: UiText.Resource(R.string.auth_error_generic),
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
                            statusMessage = UiText.Resource(R.string.auth_status_reset_sent, email),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message?.let { msg -> UiText.Plain(msg) }
                                ?: UiText.Resource(R.string.auth_error_reset_failed),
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

            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(modelClass, CreationExtras.Empty)
        }
    }
}
