package com.kora.app.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kora.app.data.model.Usuario
import com.kora.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val usuario: Usuario) : AuthUiState()
    object ResetSent : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val usuarioActual: StateFlow<Usuario?> = repository.obtenerUsuarioActual()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            repository.iniciarSesion(email, pass)
                .onSuccess { _uiState.value = AuthUiState.Success(it) }
                .onFailure { _uiState.value = AuthUiState.Error(it.message ?: "Error desconocido") }
        }
    }

    fun register(
        email: String, 
        pass: String, 
        nombre: String, 
        rol: String, 
        extraData: Map<String, Any>,
        imageUri: Uri? = null
    ) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            repository.registrar(email, pass, nombre, rol, extraData)
                .onSuccess { usuario ->
                    if (imageUri != null) {
                        repository.actualizarFotoPerfil(imageUri)
                            .onSuccess { _uiState.value = AuthUiState.Success(usuario) }
                            .onFailure { _uiState.value = AuthUiState.Error("Usuario creado pero error al subir foto: ${it.message}") }
                    } else {
                        _uiState.value = AuthUiState.Success(usuario)
                    }
                }
                .onFailure { _uiState.value = AuthUiState.Error(it.message ?: "Error desconocido") }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            repository.resetPassword(email)
                .onSuccess { _uiState.value = AuthUiState.ResetSent }
                .onFailure { _uiState.value = AuthUiState.Error(it.message ?: "Error al enviar correo") }
        }
    }

    fun logout() {
        repository.cerrarSesion()
        _uiState.value = AuthUiState.Idle
    }
    
    fun clearState() {
        _uiState.value = AuthUiState.Idle
    }
}
