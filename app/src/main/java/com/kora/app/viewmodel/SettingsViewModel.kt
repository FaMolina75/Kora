package com.kora.app.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kora.app.data.model.Usuario
import com.kora.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val usuarioActual: StateFlow<Usuario?> = authRepository.obtenerUsuarioActual()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun logout() {
        authRepository.cerrarSesion()
    }

    fun subirFotoPerfil(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.actualizarFotoPerfil(uri).onSuccess {
                _uiState.update { it.copy(isLoading = false, successMessage = "Foto actualizada") }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun actualizarPerfil(nombre: String, materia: String? = null, carrera: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val data = mutableMapOf<String, Any?>(
                "name" to nombre
            )
            materia?.let { data["materia"] = it }
            carrera?.let { data["carrera"] = it }
            
            authRepository.actualizarDatosPerfil(data).onSuccess {
                _uiState.update { it.copy(isLoading = false, successMessage = "Perfil actualizado correctamente") }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun cambiarPassword(actual: String, nueva: String) {
        if (nueva.length < 8) {
            _uiState.update { it.copy(error = "La contraseña debe tener al menos 8 caracteres") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.cambiarPassword(actual, nueva).onSuccess {
                _uiState.update { it.copy(isLoading = false, successMessage = "Contraseña actualizada correctamente") }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = if (e.message?.contains("password") == true) "Contraseña incorrecta" else e.message) }
            }
        }
    }

    fun actualizarNotificaciones(mensajes: Boolean, recursos: Boolean) {
        viewModelScope.launch {
            authRepository.actualizarNotificaciones(mensajes, recursos)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
