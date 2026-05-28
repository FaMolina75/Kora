package com.kora.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.kora.app.data.model.MensajeGrupo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {
    private val currentUid get() = auth.currentUser?.uid ?: ""

    fun obtenerMensajes(grupoId: String): Flow<List<MensajeGrupo>> = callbackFlow {
        val listener = db.collection("grupos").document(grupoId)
            .collection("mensajes")
            .orderBy("fecha", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(MensajeGrupo::class.java)?.copy(id = it.id) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun enviarMensaje(grupoId: String, texto: String): Result<Unit> = try {
        val userDoc = db.collection("usuarios").document(currentUid).get().await()
        val nombre = userDoc.getString("nombre") ?: "Usuario"
        
        val mensaje = hashMapOf(
            "grupoId" to grupoId,
            "remitenteUid" to currentUid,
            "remitenteNombre" to nombre,
            "texto" to texto,
            "fecha" to System.currentTimeMillis()
        )
        
        db.collection("grupos").document(grupoId).collection("mensajes").add(mensaje).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
