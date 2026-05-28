package com.kora.app.data.repository

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.kora.app.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GruposRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage
) {
    private val currentUid get() = auth.currentUser?.uid ?: ""

    suspend fun crearGrupo(nombre: String): Result<String> = try {
        val uid = currentUid
        val codigo = (1..6).map { "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".random() }.joinToString("")
        val id = db.collection("groups").document().id
        val grupo = hashMapOf(
            "id" to id, 
            "nombre" to nombre, 
            "codigo" to codigo, 
            "teacherId" to uid, 
            "memberIds" to listOf(uid), 
            "createdAt" to Timestamp.now(),
            "activo" to true
        )
        db.collection("groups").document(id).set(grupo).await()
        val userDoc = db.collection("users").document(uid).get().await()
        val miembro = hashMapOf("userId" to uid, "name" to (userDoc.getString("name") ?: "Maestro"), "role" to "maestro", "joinedAt" to Timestamp.now())
        db.collection("groups").document(id).collection("members").document(uid).set(miembro).await()
        Result.success(codigo)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun unirseAGrupo(codigo: String): Result<Unit> = try {
        val snapshot = db.collection("groups").whereEqualTo("codigo", codigo.uppercase()).get().await()
        if (snapshot.isEmpty) throw Exception("Código inválido")
        val doc = snapshot.documents.first()
        val id = doc.id
        val activo = doc.getBoolean("activo") ?: true
        if (!activo) throw Exception("Este grupo está inactivo por el momento")
        
        val userDoc = db.collection("users").document(currentUid).get().await()
        val userName = userDoc.getString("name") ?: "Alumno"
        val miembro = mapOf("userId" to currentUid, "name" to userName, "joinedAt" to Timestamp.now())
        db.runBatch { batch ->
            batch.set(db.collection("groups").document(id).collection("members").document(currentUid), miembro)
            batch.update(db.collection("groups").document(id), "memberIds", FieldValue.arrayUnion(currentUid))
        }.await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    fun obtenerMisGrupos(isTeacher: Boolean): Flow<List<Grupo>> = callbackFlow {
        val uid = currentUid
        if (uid.isEmpty()) { trySend(emptyList()); return@callbackFlow }
        val query = if (isTeacher) db.collection("groups").whereEqualTo("teacherId", uid)
                    else db.collection("groups").whereArrayContains("memberIds", uid)
        
        val listener = query.addSnapshotListener { snapshot, _ ->
            val groups = snapshot?.documents?.mapNotNull { doc ->
                try {
                    val createdAt = doc.safeTimestamp("createdAt")
                    Grupo(
                        id = doc.id,
                        nombre = doc.getString("nombre") ?: "",
                        codigo = doc.getString("codigo") ?: "",
                        teacherId = doc.getString("teacherId") ?: "",
                        createdAt = createdAt,
                        memberIds = (doc.get("memberIds") as? List<String>) ?: emptyList(),
                        activo = doc.getBoolean("activo") ?: true
                    )
                } catch (e: Exception) {
                    null
                }
            } ?: emptyList()
            trySend(groups)
        }
        awaitClose { listener.remove() }
    }

    // --- ASISTENCIA INTELIGENTE ---

    suspend fun iniciarSesionAsistencia(groupId: String): Result<String> = try {
        val sessionId = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val token = UUID.randomUUID().toString().take(8).uppercase()
        val session = AsistenciaSesion(
            id = sessionId,
            codeToken = token,
            active = true,
            createdAt = Timestamp.now()
        )
        db.collection("groups").document(groupId).collection("attendance").document(sessionId)
            .set(session).await()
        Result.success(token)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun detenerSesionAsistencia(groupId: String): Result<Unit> = try {
        val sessionId = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        db.collection("groups").document(groupId).collection("attendance").document(sessionId)
            .update("active", false).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    fun escucharSesionAsistencia(groupId: String): Flow<AsistenciaSesion?> = callbackFlow {
        val sessionId = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val listener = db.collection("groups").document(groupId).collection("attendance").document(sessionId)
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.toObject(AsistenciaSesion::class.java))
            }
        awaitClose { listener.remove() }
    }

    fun obtenerRegistrosAsistencia(groupId: String, sessionId: String): Flow<List<RegistroAsistencia>> = callbackFlow {
        val listener = db.collection("groups").document(groupId).collection("attendance").document(sessionId)
            .collection("registros").orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(RegistroAsistencia::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun registrarAsistencia(groupId: String, token: String): Result<Unit> = try {
        val sessionId = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val sessionDoc = db.collection("groups").document(groupId).collection("attendance").document(sessionId).get().await()
        
        if (!sessionDoc.exists()) throw Exception("No hay sesión de asistencia activa para hoy")
        val session = sessionDoc.toObject(AsistenciaSesion::class.java)
        if (session?.active != true) throw Exception("La sesión de asistencia ya ha sido cerrada")
        if (session.codeToken != token) throw Exception("Código de asistencia inválido o expirado")

        val userDoc = db.collection("users").document(currentUid).get().await()
        val userName = userDoc.getString("name") ?: "Alumno"

        val registro = RegistroAsistencia(
            alumnoUid = currentUid,
            nombre = userName,
            timestamp = Timestamp.now()
        )

        db.collection("groups").document(groupId).collection("attendance").document(sessionId)
            .collection("registros").document(currentUid).set(registro).await()
            
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    fun obtenerHistorialAsistencias(groupId: String): Flow<List<AsistenciaSesion>> = callbackFlow {
        val listener = db.collection("groups").document(groupId).collection("attendance")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(AsistenciaSesion::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun obtenerDetalleSesion(groupId: String, sessionId: String): Result<AsistenciaSesion> = try {
        val doc = db.collection("groups").document(groupId).collection("attendance").document(sessionId).get().await()
        val sesion = doc.toObject(AsistenciaSesion::class.java) ?: throw Exception("Sesión no encontrada")
        Result.success(sesion)
    } catch (e: Exception) { Result.failure(e) }

    // --- FIN ASISTENCIA ---

    fun obtenerMensajes(groupId: String): Flow<List<MensajeGrupo>> = callbackFlow {
        val listener = db.collection("groups").document(groupId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING).limitToLast(100)
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.documents?.mapNotNull { doc ->
                    try {
                        MensajeGrupo(
                            id = doc.id,
                            senderId = doc.getString("senderId") ?: "",
                            senderName = doc.getString("senderName") ?: "",
                            texto = doc.getString("texto") ?: "",
                            timestamp = doc.safeTimestamp("timestamp")
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun enviarMensaje(groupId: String, texto: String, nombre: String) {
        val batch = db.batch()
        val msgRef = db.collection("groups").document(groupId).collection("messages").document()
        batch.set(msgRef, hashMapOf("senderId" to currentUid, "senderName" to nombre, "texto" to texto, "timestamp" to Timestamp.now()))
        val grupoDoc = db.collection("groups").document(groupId).get().await()
        val groupName = grupoDoc.getString("nombre") ?: ""
        @Suppress("UNCHECKED_CAST")
        val memberIds = grupoDoc.get("memberIds") as? List<String> ?: emptyList()
        memberIds.filter { it != currentUid }.forEach { recipientId ->
            val notifRef = db.collection("notifications").document()
            batch.set(notifRef, hashMapOf("groupId" to groupId, "groupName" to groupName, "tipo" to "mensaje", "titulo" to "Nuevo mensaje en $groupName", "mensaje" to "$nombre: $texto", "timestamp" to Timestamp.now(), "leido" to false, "recipientId" to recipientId))
        }
        batch.commit().await()
    }

    fun obtenerNotificaciones(): Flow<List<Notificacion>> = callbackFlow {
        val uid = currentUid
        if (uid.isEmpty()) { trySend(emptyList()); return@callbackFlow }
        val listener = db.collection("notifications").whereEqualTo("recipientId", uid)
            .orderBy("timestamp", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { snapshot, _ ->
                val notifs = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val timestamp = doc.safeTimestamp("timestamp")
                        Notificacion(
                            id = doc.id,
                            groupId = doc.getString("groupId") ?: "",
                            groupName = doc.getString("groupName") ?: "",
                            tipo = doc.getString("tipo") ?: "",
                            titulo = doc.getString("titulo") ?: "",
                            mensaje = doc.getString("mensaje") ?: "",
                            timestamp = timestamp,
                            leido = doc.getBoolean("leido") ?: false,
                            recipientId = doc.getString("recipientId") ?: ""
                        )
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()
                trySend(notifs)
            }
        awaitClose { listener.remove() }
    }

    suspend fun marcarComoLeida(notifId: String) {
        db.collection("notifications").document(notifId).update("leido", true).await()
    }
    
    suspend fun borrarTodasLasNotificaciones() {
        val uid = currentUid
        if (uid.isEmpty()) return
        val snapshot = db.collection("notifications").whereEqualTo("recipientId", uid).get().await()
        val batch = db.batch()
        snapshot.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }

    fun obtenerMiembrosConPresencia(groupId: String): Flow<List<Usuario>> = callbackFlow {
        val registration = db.collection("groups").document(groupId).addSnapshotListener { snapshot, _ ->
            @Suppress("UNCHECKED_CAST")
            val ids = snapshot?.get("memberIds") as? List<String> ?: emptyList()
            if (ids.isEmpty()) { trySend(emptyList()); return@addSnapshotListener }
            db.collection("users").whereIn("uid", ids).addSnapshotListener { usersSnap, _ ->
                trySend(usersSnap?.documents?.mapNotNull { it.toObject(Usuario::class.java) } ?: emptyList())
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun calificarEntrega(grupoId: String, tareaId: String, alumnoUid: String, grade: Int, coment: String, titulo: String): Result<Unit> = try {
        val batch = db.batch()
        val ref = db.collection("groups").document(grupoId).collection("tasks").document(tareaId).collection("entregas").document(alumnoUid)
        val data = hashMapOf("alumnoUid" to alumnoUid, "calificacion" to grade, "comentarioMaestro" to coment, "estado" to "calificado", "ultimaActualizacion" to Timestamp.now())
        batch.set(ref, data, SetOptions.merge())
        val notifRef = db.collection("notifications").document()
        batch.set(notifRef, mapOf("groupId" to grupoId, "groupName" to "Sistema Kora", "tipo" to "tarea", "titulo" to "Tarea Calificada ✓", "mensaje" to "Obtuviste $grade pts en: $titulo", "timestamp" to Timestamp.now(), "leido" to false, "recipientId" to alumnoUid))
        batch.commit().await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun enviarRecordatorioTarea(groupId: String, tituloTarea: String, pendientesIds: List<String>) {
        if (pendientesIds.isEmpty()) return
        val batch = db.batch()
        pendientesIds.forEach { uid ->
            val notifRef = db.collection("notifications").document()
            batch.set(notifRef, mapOf("groupId" to groupId, "groupName" to "Urgente", "tipo" to "tarea", "titulo" to "Recordatorio de Tarea \u26A0", "mensaje" to "Aún no has entregado: $tituloTarea", "timestamp" to Timestamp.now(), "leido" to false, "recipientId" to uid))
        }
        batch.commit().await()
    }

    fun obtenerEntregas(groupId: String, taskId: String): Flow<List<EntregaTarea>> = callbackFlow {
        val listener = db.collection("groups").document(groupId).collection("tasks").document(taskId).collection("entregas")
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.documents?.mapNotNull { doc ->
                    try {
                        EntregaTarea(
                            alumnoUid = doc.getString("alumnoUid") ?: "",
                            alumnoNombre = doc.getString("alumnoNombre") ?: "",
                            archivoUrl = doc.getString("archivoUrl") ?: "",
                            archivoNombre = doc.getString("archivoNombre") ?: "",
                            fechaEntrega = doc.safeTimestamp("fechaEntrega"),
                            calificacion = doc.getLong("calificacion")?.toInt(),
                            comentarioMaestro = doc.getString("comentarioMaestro"),
                            estado = doc.getString("estado") ?: "entregado"
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    fun obtenerMiEntrega(groupId: String, taskId: String): Flow<EntregaTarea?> = callbackFlow {
        val listener = db.collection("groups").document(groupId).collection("tasks").document(taskId).collection("entregas").document(currentUid)
            .addSnapshotListener { doc, _ -> 
                if (doc != null && doc.exists()) {
                    try {
                        val entrega = EntregaTarea(
                            alumnoUid = doc.getString("alumnoUid") ?: "",
                            alumnoNombre = doc.getString("alumnoNombre") ?: "",
                            archivoUrl = doc.getString("archivoUrl") ?: "",
                            archivoNombre = doc.getString("archivoNombre") ?: "",
                            fechaEntrega = doc.safeTimestamp("fechaEntrega"),
                            calificacion = doc.getLong("calificacion")?.toInt(),
                            comentarioMaestro = doc.getString("comentarioMaestro"),
                            estado = doc.getString("estado") ?: "entregado"
                        )
                        trySend(entrega)
                    } catch (e: Exception) { trySend(null) }
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun subirEntrega(groupId: String, taskId: String, uri: Uri, fileName: String, userName: String): Result<Unit> = try {
        val ref = storage.reference.child("groups/$groupId/tasks/$taskId/entregas/$currentUid/$fileName")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        val tareaDoc = db.collection("groups").document(groupId).collection("tasks").document(taskId).get().await()
        val deadline = tareaDoc.getTimestamp("fechaEntrega")?.toDate()?.time ?: 0L
        val entrega = EntregaTarea(alumnoUid = currentUid, alumnoNombre = userName, archivoUrl = url, archivoNombre = fileName, fechaEntrega = Timestamp.now(), estado = if (System.currentTimeMillis() > deadline) "tarde" else "entregado")
        db.collection("groups").document(groupId).collection("tasks").document(taskId).collection("entregas").document(currentUid).set(entrega).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }
    
    suspend fun eliminarRecurso(groupId: String, resId: String, url: String): Result<Unit> = try {
        storage.getReferenceFromUrl(url).delete().await()
        db.collection("groups").document(groupId).collection("resources").document(resId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    fun obtenerRecursos(groupId: String): Flow<List<RecursoGrupo>> = callbackFlow {
        val listener = db.collection("groups").document(groupId).collection("resources").orderBy("uploadedAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { snap, _ -> 
                trySend(snap?.documents?.mapNotNull { doc ->
                    try {
                        RecursoGrupo(
                            id = doc.id,
                            uploadedBy = doc.getString("uploadedBy") ?: "",
                            fileName = doc.getString("fileName") ?: "",
                            fileUrl = doc.getString("fileUrl") ?: "",
                            fileType = doc.getString("fileType") ?: "other",
                            uploadedAt = doc.safeTimestamp("uploadedAt")
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList()) 
            }
        awaitClose { listener.remove() }
    }

    suspend fun subirRecurso(groupId: String, uri: Uri, fileName: String): Result<Unit> = try {
        val ref = storage.reference.child("groups/$groupId/resources/${UUID.randomUUID()}")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        val recurso = hashMapOf("uploadedBy" to currentUid, "fileName" to fileName, "fileUrl" to url, "fileType" to "other", "uploadedAt" to Timestamp.now())
        db.collection("groups").document(groupId).collection("resources").add(recurso).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun eliminarAlumnoDeGrupo(groupId: String, uid: String): Result<Unit> = try {
        db.runBatch { batch ->
            batch.delete(db.collection("groups").document(groupId).collection("members").document(uid))
            batch.update(db.collection("groups").document(groupId), "memberIds", FieldValue.arrayRemove(uid))
        }.await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun editarNombreGrupo(groupId: String, nuevoNombre: String): Result<Unit> = try {
        db.collection("groups").document(groupId).update("nombre", nuevoNombre).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun eliminarGrupo(groupId: String): Result<Unit> = try {
        db.collection("groups").document(groupId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun abandonarGrupo(groupId: String): Result<Unit> = eliminarAlumnoDeGrupo(groupId, currentUid)

    suspend fun toggleGrupoActivo(groupId: String, activo: Boolean): Result<Unit> = try {
        db.collection("groups").document(groupId).update("activo", activo).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }
}

fun DocumentSnapshot.safeTimestamp(field: String): Timestamp {
    return try {
        getTimestamp(field) ?: Timestamp.now()
    } catch (e: Exception) {
        val seconds = getLong(field) ?: return Timestamp.now()
        Timestamp(seconds, 0)
    }
}
