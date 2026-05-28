package com.kora.app.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kora.app.data.model.*
import com.kora.app.data.repository.AuthRepository
import com.kora.app.data.repository.GruposRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GruposUiState(
    val grupos: List<Grupo> = emptyList(),
    val mensajes: List<MensajeGrupo> = emptyList(),
    val recursos: List<RecursoGrupo> = emptyList(),
    val miembros: List<Usuario> = emptyList(),
    val notificaciones: List<Notificacion> = emptyList(),
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val uploadSuccess: Boolean = false,
    val error: String? = null,
    val usuarioActual: Usuario? = null,
    // Asistencia
    val asistenciaSesion: AsistenciaSesion? = null,
    val registrosAsistencia: List<RegistroAsistencia> = emptyList(),
    val historialAsistencias: List<AsistenciaSesion> = emptyList(),
    val attendanceSuccess: Boolean = false
)

@HiltViewModel
class GruposViewModel @Inject constructor(
    private val repository: GruposRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GruposUiState())
    val uiState: StateFlow<GruposUiState> = _uiState.asStateFlow()
    
    private var gruposJob: Job? = null
    private var miembrosJob: Job? = null
    private var notificacionesJob: Job? = null
    private var asistenciaJob: Job? = null
    private var registrosJob: Job? = null
    private var qrRefreshJob: Job? = null
    private var historialJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.obtenerUsuarioActual().collectLatest { usuario ->
                _uiState.update { it.copy(usuarioActual = usuario) }
                if (usuario != null) {
                    cargarMisGrupos(usuario.role == "maestro")
                    escucharNotificaciones()
                }
            }
        }
    }

    private fun cargarMisGrupos(isTeacher: Boolean) {
        gruposJob?.cancel()
        gruposJob = viewModelScope.launch {
            repository.obtenerMisGrupos(isTeacher).collectLatest { lista ->
                _uiState.update { it.copy(grupos = lista) }
            }
        }
    }

    fun crearGrupo(nombre: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.crearGrupo(nombre).onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun unirseAGrupo(codigo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.unirseAGrupo(codigo).onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun escucharGrupo(grupoId: String) {
        viewModelScope.launch {
            repository.obtenerMensajes(grupoId).collectLatest { msgs ->
                _uiState.update { it.copy(mensajes = msgs) }
            }
        }
        viewModelScope.launch {
            repository.obtenerRecursos(grupoId).collectLatest { recs ->
                _uiState.update { it.copy(recursos = recs) }
            }
        }
    }

    fun cargarMiembros(groupId: String) {
        if (groupId.isBlank()) return
        _uiState.update { it.copy(isLoading = true) }
        miembrosJob?.cancel()
        miembrosJob = viewModelScope.launch {
            repository.obtenerMiembrosConPresencia(groupId)
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collectLatest { list ->
                    _uiState.update { it.copy(miembros = list, isLoading = false) }
                }
        }
    }

    // --- ASISTENCIA ---

    fun iniciarAsistencia(groupId: String) {
        viewModelScope.launch {
            repository.iniciarSesionAsistencia(groupId).onSuccess {
                escucharAsistencia(groupId)
                iniciarRefrescoQR(groupId)
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun detenerAsistencia(groupId: String) {
        qrRefreshJob?.cancel()
        viewModelScope.launch {
            repository.detenerSesionAsistencia(groupId)
        }
    }

    fun escucharAsistencia(groupId: String) {
        asistenciaJob?.cancel()
        asistenciaJob = viewModelScope.launch {
            repository.escucharSesionAsistencia(groupId).collectLatest { sesion ->
                _uiState.update { it.copy(asistenciaSesion = sesion) }
                if (sesion != null) {
                    escucharRegistros(groupId, sesion.id)
                }
            }
        }
    }

    private fun escucharRegistros(groupId: String, sessionId: String) {
        registrosJob?.cancel()
        registrosJob = viewModelScope.launch {
            repository.obtenerRegistrosAsistencia(groupId, sessionId).collectLatest { list ->
                _uiState.update { it.copy(registrosAsistencia = list) }
            }
        }
    }

    private fun iniciarRefrescoQR(groupId: String) {
        qrRefreshJob?.cancel()
        qrRefreshJob = viewModelScope.launch {
            while (true) {
                delay(30000) // Cambia cada 30 segundos
                repository.iniciarSesionAsistencia(groupId)
            }
        }
    }

    fun registrarMiAsistencia(groupId: String, token: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.registrarAsistencia(groupId, token).onSuccess {
                _uiState.update { it.copy(isLoading = false, attendanceSuccess = true) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun cargarHistorialAsistencias(groupId: String) {
        historialJob?.cancel()
        historialJob = viewModelScope.launch {
            repository.obtenerHistorialAsistencias(groupId).collectLatest { lista ->
                _uiState.update { it.copy(historialAsistencias = lista) }
            }
        }
    }

    fun cargarDetalleSesion(groupId: String, sessionId: String) {
        viewModelScope.launch {
            repository.obtenerDetalleSesion(groupId, sessionId).onSuccess { sesion ->
                _uiState.update { it.copy(asistenciaSesion = sesion) }
                escucharRegistros(groupId, sessionId)
            }
        }
    }

    // --- FIN ASISTENCIA ---

    private fun escucharNotificaciones() {
        notificacionesJob?.cancel()
        notificacionesJob = viewModelScope.launch {
            repository.obtenerNotificaciones().collectLatest { list ->
                _uiState.update { it.copy(notificaciones = list) }
            }
        }
    }

    fun marcarNotificacionLeida(notifId: String) {
        viewModelScope.launch { repository.marcarComoLeida(notifId) }
    }
    
    fun borrarTodasLasNotificaciones() {
        viewModelScope.launch { repository.borrarTodasLasNotificaciones() }
    }

    fun enviarMensaje(groupId: String, texto: String) {
        val nombre = uiState.value.usuarioActual?.name ?: "Usuario"
        viewModelScope.launch { repository.enviarMensaje(groupId, texto, nombre) }
    }

    fun subirRecurso(groupId: String, uri: Uri, fileName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true, uploadSuccess = false) }
            val result = repository.subirRecurso(groupId, uri, fileName)
            if (result.isSuccess) {
                _uiState.update { it.copy(isUploading = false, uploadSuccess = true) }
            } else {
                _uiState.update { it.copy(isUploading = false, error = result.exceptionOrNull()?.message) }
            }
        }
    }

    fun eliminarRecurso(groupId: String, resourceId: String, fileUrl: String) {
        viewModelScope.launch { repository.eliminarRecurso(groupId, resourceId, fileUrl) }
    }

    fun eliminarAlumno(groupId: String, alumnoUid: String) {
        viewModelScope.launch { repository.eliminarAlumnoDeGrupo(groupId, alumnoUid) }
    }

    fun editarNombreGrupo(groupId: String, nuevoNombre: String) {
        viewModelScope.launch {
            repository.editarNombreGrupo(groupId, nuevoNombre).onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun eliminarGrupo(groupId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.eliminarGrupo(groupId).onSuccess {
                onSuccess()
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun abandonarGrupo(groupId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.abandonarGrupo(groupId).onSuccess {
                onSuccess()
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun toggleGrupoActivo(groupId: String, activo: Boolean) {
        viewModelScope.launch {
            repository.toggleGrupoActivo(groupId, activo).onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null, uploadSuccess = false, attendanceSuccess = false) }
    }
}
