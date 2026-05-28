package com.kora.app.data.model

import com.google.firebase.Timestamp

data class Usuario(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "", // "maestro" | "alumno"
    val photoUrl: String = "",
    val createdAt: Timestamp? = null,
    val materia: String = "",
    val numEmpleado: String = "",
    val carrera: String = "",
    val semestre: Int = 0,
    val numControl: String = "",
    val notifMensajes: Boolean = true,
    val notifRecursos: Boolean = true,
    val online: Boolean = false,
    val lastSeen: Timestamp? = null
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "uid" to uid,
        "name" to name,
        "email" to email,
        "role" to role,
        "photoUrl" to photoUrl,
        "createdAt" to createdAt,
        "materia" to materia,
        "numEmpleado" to numEmpleado,
        "carrera" to carrera,
        "semestre" to semestre,
        "numControl" to numControl,
        "notifMensajes" to notifMensajes,
        "notifRecursos" to notifRecursos,
        "online" to online,
        "lastSeen" to lastSeen
    )
}

data class Grupo(
    val id: String = "",
    val nombre: String = "",
    val codigo: String = "",
    val teacherId: String = "",
    val memberIds: List<String> = emptyList(),
    val createdAt: Timestamp = Timestamp.now(),
    val activo: Boolean = true
)

data class AsistenciaSesion(
    val id: String = "", // Usualmente la fecha yyyy-MM-dd
    val codeToken: String = "", // El token dinamico para el QR
    val active: Boolean = false,
    val createdAt: Timestamp = Timestamp.now(),
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class RegistroAsistencia(
    val alumnoUid: String = "",
    val nombre: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class MiembroGrupo(
    val userId: String = "",
    val name: String = "",
    val role: String = "",
    val joinedAt: Timestamp = Timestamp.now()
)

data class MensajeGrupo(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val texto: String = "",
    val timestamp: Timestamp = Timestamp.now()
)

data class RecursoGrupo(
    val id: String = "",
    val uploadedBy: String = "",
    val fileName: String = "",
    val fileUrl: String = "",
    val fileType: String = "other",
    val uploadedAt: Timestamp = Timestamp.now()
)

data class Notificacion(
    val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val tipo: String = "", // "recurso" | "mensaje" | "tarea" | "asistencia"
    val titulo: String = "",
    val mensaje: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val leido: Boolean = false,
    val recipientId: String = "" // Para filtrar por usuario
)

data class Tarea(
    val id: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val fechaEntrega: Timestamp? = null,
    val creadoPor: String = "",
    val creadoEn: Timestamp? = null,
    val puntos: Int = 100
)

data class EntregaTarea(
    val alumnoUid: String = "",
    val alumnoNombre: String = "",
    val archivoUrl: String = "",
    val archivoNombre: String = "",
    val fechaEntrega: Timestamp? = null,
    val calificacion: Int? = null,
    val comentarioMaestro: String? = null,
    val estado: String = "entregado" // "entregado" | "calificado" | "tarde"
)
