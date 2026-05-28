package com.kora.app.data.repository

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import com.kora.app.data.model.Usuario
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage
) {
    private val currentUid get() = auth.currentUser?.uid ?: ""

    suspend fun sincronizarTokenFCM() {
        val uid = currentUid
        if (uid.isNotEmpty()) {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                db.collection("users").document(uid).collection("tokens").document(token)
                    .set(mapOf(
                        "token" to token, 
                        "lastUpdate" to Timestamp.now(),
                        "platform" to "android"
                    )).await()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    suspend fun registrar(
        email: String, 
        pass: String, 
        nombre: String, 
        rol: String,
        extraData: Map<String, Any>
    ): Result<Usuario> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, pass).await()
            val uid = result.user?.uid ?: throw Exception("No se pudo obtener el UID")
            
            val usuario = Usuario(
                uid = uid, name = nombre, email = email, role = rol,
                createdAt = Timestamp.now(),
                materia = extraData["materia"] as? String ?: "",
                numEmpleado = extraData["numEmpleado"] as? String ?: "",
                carrera = extraData["carrera"] as? String ?: "",
                semestre = (extraData["semestre"] as? Number)?.toInt() ?: 0,
                numControl = extraData["numControl"] as? String ?: "",
                notifMensajes = true, notifRecursos = true, online = true, lastSeen = Timestamp.now()
            )
            
            db.collection("users").document(uid).set(usuario.toMap()).await()
            sincronizarTokenFCM()
            Result.success(usuario)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun iniciarSesion(email: String, pass: String): Result<Usuario> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, pass).await()
            val uid = result.user?.uid ?: throw Exception("Credenciales inválidas")
            actualizarPresencia(true)
            sincronizarTokenFCM()
            
            val doc = db.collection("users").document(uid).get().await()
            if (doc.exists()) {
                val usuario = doc.toObject(Usuario::class.java) ?: throw Exception("Error al mapear usuario")
                Result.success(usuario)
            } else { throw Exception("Cuenta incompleta") }
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun resetPassword(email: String): Result<Unit> = try {
        auth.sendPasswordResetEmail(email).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun actualizarPresencia(online: Boolean) {
        val uid = currentUid
        if (uid.isNotEmpty()) {
            db.collection("users").document(uid).update(
                mapOf("online" to online, "lastSeen" to Timestamp.now())
            ).await()
        }
    }

    fun cerrarSesion() {
        val uid = currentUid
        if (uid.isNotEmpty()) {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                db.collection("users").document(uid).collection("tokens").document(token).delete()
            }
            db.collection("users").document(uid).update(mapOf("online" to false))
        }
        auth.signOut()
    }

    fun obtenerUsuarioActual(): Flow<Usuario?> = callbackFlow {
        var firestoreListener: ListenerRegistration? = null
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            firestoreListener?.remove()
            if (uid == null) { trySend(null) }
            else {
                firestoreListener = db.collection("users").document(uid)
                    .addSnapshotListener { snapshot, _ -> trySend(snapshot?.toObject(Usuario::class.java)) }
            }
        }
        auth.addAuthStateListener(authListener)
        awaitClose { 
            auth.removeAuthStateListener(authListener)
            firestoreListener?.remove()
        }
    }

    suspend fun actualizarFotoPerfil(uri: Uri): Result<String> = try {
        val uid = currentUid
        val ref = storage.reference.child("users/$uid/profile.jpg")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        db.collection("users").document(uid).update("photoUrl", url).await()
        Result.success(url)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun cambiarPassword(actual: String, nueva: String): Result<Unit> = try {
        val user = auth.currentUser ?: throw Exception("No autenticado")
        val credential = EmailAuthProvider.getCredential(user.email!!, actual)
        user.reauthenticate(credential).await()
        user.updatePassword(nueva).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun actualizarNotificaciones(mensajes: Boolean, recursos: Boolean): Result<Unit> = try {
        db.collection("users").document(currentUid).update(
            mapOf("notifMensajes" to mensajes, "notifRecursos" to recursos)
        ).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    suspend fun actualizarDatosPerfil(data: Map<String, Any?>): Result<Unit> = try {
        db.collection("users").document(currentUid).update(data).await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }
}
