package com.eventnote.app.data

import androidx.annotation.StringRes
import com.eventnote.app.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

sealed interface AuthResult {
    data class Success(val user: User, val firebaseUid: String) : AuthResult
    data class Failure(@StringRes val message: Int) : AuthResult
}

class EventRepository(db: AppDatabase) {

    private val userDao = db.userDao()
    private val eventDao = db.eventDao()
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    // ---------- Autentikasi (Firebase) ----------

    suspend fun register(name: String, email: String, password: String): AuthResult {
        val cleanName = name.trim()
        val mail = email.trim().lowercase()
        return try {
            val result = auth.createUserWithEmailAndPassword(mail, password).await()
            val firebaseUser = result.user ?: return AuthResult.Failure(R.string.error_generic)
            firebaseUser.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
            ).await()
            syncUserProfile(firebaseUser, cleanName)
        } catch (e: Exception) {
            AuthResult.Failure(mapAuthError(e))
        }
    }

    suspend fun login(email: String, password: String): AuthResult {
        val mail = email.trim().lowercase()
        return try {
            val result = auth.signInWithEmailAndPassword(mail, password).await()
            val firebaseUser = result.user ?: return AuthResult.Failure(R.string.error_invalid_credentials)
            syncUserProfile(firebaseUser, firebaseUser.displayName.orEmpty())
        } catch (e: Exception) {
            AuthResult.Failure(mapAuthError(e))
        }
    }

    suspend fun loginWithGoogle(idToken: String): AuthResult {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val firebaseUser = result.user ?: return AuthResult.Failure(R.string.error_google_failed)
            syncUserProfile(firebaseUser, firebaseUser.displayName.orEmpty())
        } catch (e: Exception) {
            AuthResult.Failure(mapAuthError(e))
        }
    }

    private suspend fun syncUserProfile(firebaseUser: FirebaseUser, fallbackName: String): AuthResult.Success {
        val email = firebaseUser.email.orEmpty().trim().lowercase()
        val name = fallbackName.ifBlank {
            firebaseUser.displayName.orEmpty().ifBlank { email.substringBefore("@").ifBlank { "Pengguna" } }
        }

        // Simpan profil ke Firestore (tanpa memblokir login jika offline sementara)
        runCatching {
            val profile = mapOf(
                "uid" to firebaseUser.uid,
                "name" to name,
                "email" to email,
                "updatedAt" to System.currentTimeMillis()
            )
            firestore.collection("users").document(firebaseUser.uid)
                .set(profile, SetOptions.merge())
                .await()
        }

        // Sinkronkan ke Room tanpa menyimpan password agar data Event lokal tetap terhubung
        val existing = userDao.findByEmail(email)
        val localUser = if (existing != null) {
            existing
        } else {
            val newUser = User(name = name, email = email, passwordHash = "", salt = "")
            newUser.copy(id = userDao.insert(newUser))
        }
        return AuthResult.Success(localUser, firebaseUser.uid)
    }

    @StringRes
    private fun mapAuthError(e: Exception): Int = when (e) {
        is FirebaseAuthWeakPasswordException -> R.string.error_weak_password
        is FirebaseAuthUserCollisionException -> {
            if (e.errorCode == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL") {
                R.string.error_account_exists_different_credential
            } else {
                R.string.error_email_taken
            }
        }
        is FirebaseAuthInvalidUserException -> {
            if (e.errorCode == "ERROR_USER_DISABLED") R.string.error_user_disabled
            else R.string.error_invalid_credentials
        }
        is FirebaseAuthInvalidCredentialsException -> R.string.error_invalid_credentials
        is FirebaseNetworkException -> R.string.error_network
        else -> R.string.error_generic
    }

    // ---------- Event (CRUD) ----------

    fun observeEvents(userId: Long, query: String, category: String): Flow<List<Event>> =
        eventDao.observe(userId, escapeLike(query.trim()), category)

    fun observeEvent(id: Long): Flow<Event?> = eventDao.observeById(id)

    suspend fun getEvent(id: Long): Event? = eventDao.getById(id)

    /** Insert jika id == 0, selain itu update. Mengembalikan id event. */
    suspend fun save(event: Event): Long =
        if (event.id == 0L) {
            eventDao.insert(event)
        } else {
            eventDao.update(event)
            event.id
        }

    suspend fun delete(event: Event) = eventDao.delete(event)

    fun observeAllEvents(userId: Long): Flow<List<Event>> =
        eventDao.observeAllByUser(userId)

    fun observeHistory(userId: Long, query: String, status: String): Flow<List<Event>> =
        eventDao.observeHistory(userId, escapeLike(query.trim()), status)

    suspend fun updateEventStatus(eventId: Long, status: String) =
        eventDao.updateStatus(eventId, status)

    suspend fun markMissedEvents(userId: Long) =
        eventDao.markMissedEvents(userId, System.currentTimeMillis())

    private fun escapeLike(q: String) =
        q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
