package com.eventnote.app.ui.auth

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.R
import com.eventnote.app.data.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthState {
    object Idle : AuthState
    object Loading : AuthState
    object Success : AuthState
    data class Error(@StringRes val message: Int) : AuthState
}

class AuthViewModel(app: Application) : AndroidViewModel(app) {

    private val appRef = app as EventNoteApp
    private val repo = appRef.repository

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    fun login(email: String, password: String) = execute { repo.login(email, password) }

    fun register(name: String, email: String, password: String) =
        execute { repo.register(name, email, password) }

    fun loginWithGoogle(idToken: String) = execute { repo.loginWithGoogle(idToken) }

    fun setError(@StringRes message: Int) {
        _state.value = AuthState.Error(message)
    }

    private fun execute(block: suspend () -> AuthResult) {
        if (_state.value == AuthState.Loading) return
        _state.value = AuthState.Loading
        viewModelScope.launch {
            val next: AuthState = try {
                when (val result = block()) {
                    is AuthResult.Success -> {
                        appRef.session.save(result.user, result.firebaseUid)
                        AuthState.Success
                    }
                    is AuthResult.Failure -> AuthState.Error(result.message)
                }
            } catch (e: Exception) {
                AuthState.Error(R.string.error_generic)
            }
            _state.value = next
        }
    }
}
