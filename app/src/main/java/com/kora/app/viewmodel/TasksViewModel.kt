package com.kora.app.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kora.app.data.model.*
import com.kora.app.data.repository.AuthRepository
import com.kora.app.data.repository.GruposRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class TasksUiState(
    val tareas: List<Tarea> = emptyList(),
    val deliveries: List<EntregaTarea> = emptyList(),
    val myDelivery: EntregaTarea? = null,
    val isLoading: Boolean = false,
    val isUploading: Boolean = false,
    val uploadSuccess: Boolean = false,
    val success: Boolean = false,
    val error: String? = null,
    val currentUser: Usuario? = null,
    val gradeSuccess: Boolean = false
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: GruposRepository,
    private val authRepository: AuthRepository,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()
    
    private var deliveriesJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.obtenerUsuarioActual().collectLatest { user ->
                _uiState.update { it.copy(currentUser = user) }
            }
        }
    }

    fun cargarTareas(groupId: String) {
        if (groupId.isBlank()) return
        db.collection("groups").document(groupId).collection("tasks")
            .orderBy("creadoEn", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(Tarea::class.java)?.copy(id = it.id) } ?: emptyList()
                _uiState.update { it.copy(tareas = list) }
            }
    }

    fun loadDeliveries(groupId: String, taskId: String) {
        viewModelScope.launch {
            repository.obtenerEntregas(groupId, taskId).collectLatest { list ->
                _uiState.update { it.copy(deliveries = list) }
            }
        }
    }

    fun gradeTask(groupId: String, taskId: String, alumnoUid: String, grade: Int, comment: String) {
        val tituloTarea = uiState.value.tareas.find { it.id == taskId }?.titulo ?: "Tarea"
        
        viewModelScope.launch {
            val oldDeliveries = _uiState.value.deliveries
            val currentDelivery = oldDeliveries.find { it.alumnoUid == alumnoUid }
            
            val updatedDeliveries = if (currentDelivery != null) {
                oldDeliveries.map { 
                    if (it.alumnoUid == alumnoUid) it.copy(calificacion = grade, estado = "calificado", comentarioMaestro = comment)
                    else it
                }
            } else {
                oldDeliveries + EntregaTarea(alumnoUid = alumnoUid, calificacion = grade, estado = "calificado", comentarioMaestro = comment)
            }
            
            _uiState.update { it.copy(deliveries = updatedDeliveries, gradeSuccess = false) }

            repository.calificarEntrega(groupId, taskId, alumnoUid, grade, comment, tituloTarea).onSuccess {
                _uiState.update { it.copy(gradeSuccess = true, error = null) }
            }.onFailure { e ->
                _uiState.update { it.copy(deliveries = oldDeliveries, error = e.message) }
            }
        }
    }

    fun enviarRecordatorioMasivo(groupId: String, taskId: String, pendientesIds: List<String>) {
        val tituloTarea = uiState.value.tareas.find { it.id == taskId }?.titulo ?: "Tarea"
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.enviarRecordatorioTarea(groupId, tituloTarea, pendientesIds)
            _uiState.update { it.copy(isLoading = false, gradeSuccess = true) }
        }
    }

    fun guardarTarea(titulo: String, descripcion: String, fechaEntrega: Timestamp, puntos: Int, groupId: String, groupName: String) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true) }
                val id = db.collection("groups").document(groupId).collection("tasks").document().id
                val tarea = hashMapOf(
                    "id" to id, 
                    "titulo" to titulo, 
                    "descripcion" to descripcion, 
                    "fechaEntrega" to fechaEntrega, 
                    "puntos" to puntos, 
                    "creadoEn" to Timestamp.now(), 
                    "creadoPor" to auth.currentUser?.uid
                )
                db.collection("groups").document(groupId).collection("tasks").document(id).set(tarea).await()
                
                // Notificar a los alumnos
                enviarNotificacionNuevaTarea(groupId, groupName, titulo)
                
                _uiState.update { it.copy(isLoading = false, success = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun editarTarea(taskId: String, titulo: String, descripcion: String, fechaEntrega: Timestamp, puntos: Int, groupId: String, notify: Boolean) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true) }
                val updateData = mapOf(
                    "titulo" to titulo,
                    "descripcion" to descripcion,
                    "fechaEntrega" to fechaEntrega,
                    "puntos" to puntos
                )
                db.collection("groups").document(groupId).collection("tasks").document(taskId).update(updateData).await()
                
                if (notify) {
                    val grupoDoc = db.collection("groups").document(groupId).get().await()
                    val groupName = grupoDoc.getString("nombre") ?: "Grupo"
                    enviarNotificacionTareaEditada(groupId, groupName, titulo)
                }
                
                _uiState.update { it.copy(isLoading = false, success = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    private suspend fun enviarNotificacionNuevaTarea(groupId: String, groupName: String, tituloTarea: String) {
        val groupDoc = db.collection("groups").document(groupId).get().await()
        @Suppress("UNCHECKED_CAST")
        val members = groupDoc.get("memberIds") as? List<String> ?: emptyList()
        val currentUid = auth.currentUser?.uid
        
        val batch = db.batch()
        members.filter { it != currentUid }.forEach { recipientId ->
            val notifRef = db.collection("notifications").document()
            batch.set(notifRef, hashMapOf(
                "groupId" to groupId,
                "groupName" to groupName,
                "tipo" to "tarea",
                "titulo" to "Nueva Tarea: $groupName",
                "mensaje" to "Se ha publicado: $tituloTarea",
                "timestamp" to Timestamp.now(),
                "leido" to false,
                "recipientId" to recipientId
            ))
        }
        batch.commit().await()
    }

    private suspend fun enviarNotificacionTareaEditada(groupId: String, groupName: String, tituloTarea: String) {
        val groupDoc = db.collection("groups").document(groupId).get().await()
        @Suppress("UNCHECKED_CAST")
        val members = groupDoc.get("memberIds") as? List<String> ?: emptyList()
        val currentUid = auth.currentUser?.uid
        
        val batch = db.batch()
        members.filter { it != currentUid }.forEach { recipientId ->
            val notifRef = db.collection("notifications").document()
            batch.set(notifRef, hashMapOf(
                "groupId" to groupId,
                "groupName" to groupName,
                "tipo" to "tarea",
                "titulo" to "Tarea Actualizada: $groupName",
                "mensaje" to "Hubo cambios en: $tituloTarea",
                "timestamp" to Timestamp.now(),
                "leido" to false,
                "recipientId" to recipientId
            ))
        }
        batch.commit().await()
    }

    fun loadMyDelivery(groupId: String, taskId: String) {
        viewModelScope.launch {
            repository.obtenerMiEntrega(groupId, taskId).collectLatest { d -> _uiState.update { it.copy(myDelivery = d) } }
        }
    }

    fun submitTask(groupId: String, taskId: String, uri: Uri, fileName: String) {
        val name = uiState.value.currentUser?.name ?: "Alumno"
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true, uploadSuccess = false) }
            repository.subirEntrega(groupId, taskId, uri, fileName, name).onSuccess {
                _uiState.update { it.copy(isUploading = false, uploadSuccess = true) }
            }
        }
    }

    fun resetSuccess() { _uiState.update { it.copy(success = false) } }
    fun resetGradeSuccess() { _uiState.update { it.copy(gradeSuccess = false) } }
    fun clearError() { _uiState.update { it.copy(error = null, uploadSuccess = false) } }
}
