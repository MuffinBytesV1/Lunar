package com.example.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val email: String = "",
    val bio: String = "",
    val photoUrl: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

class UserAccountRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must sign in with Google or Gmail before accessing cloud account data.")
    }

    fun observeAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user account observation." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Ensures a Firestore account document exists at /users/{uid} after Google/Gmail login
     * and returns the synced account state.
     */
    suspend fun syncOnGoogleSignIn(
        user: FirebaseUser,
        fallbackDisplayName: String,
        fallbackHandle: String,
        fallbackBio: String,
    ): Result<UserAccount> {
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        return try {
            require(uid == requireUserId()) { "Signed-in user mismatch." }
            val snapshot = docRef.get().await()
            val googleEmail = (user.email ?: "").trim().take(120)
            val googleName = (user.displayName ?: "").trim().take(60)
            val googlePhoto = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotBlank() }?.take(500)

            if (!snapshot.exists()) {
                val resolvedName = (googleName.ifBlank { fallbackDisplayName.ifBlank { "Lunar Explorer" } }).take(60)
                val emailLocal = googleEmail.substringBefore("@").replace(Regex("[^a-zA-Z0-9_.]"), "")
                val resolvedHandle = when {
                    fallbackHandle.isNotBlank() && fallbackHandle != "@explorer" -> fallbackHandle
                    emailLocal.isNotBlank() -> "@${emailLocal.take(36)}"
                    else -> "@explorer"
                }.take(40)
                val resolvedBio = fallbackBio.trim().take(240)

                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to resolvedName,
                    "handle" to resolvedHandle,
                    "email" to googleEmail,
                    "bio" to resolvedBio.takeIf { it.isNotEmpty() },
                    "photoUrl" to googlePhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>

                docRef.set(createPayload).await()
                Result.success(
                    UserAccount(
                        id = uid,
                        userId = uid,
                        displayName = resolvedName,
                        handle = resolvedHandle,
                        email = googleEmail,
                        bio = resolvedBio,
                        photoUrl = googlePhoto,
                    )
                )
            } else {
                val existing = snapshot.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ) ?: UserAccount(id = uid, userId = uid)

                val patch = mutableMapOf<String, Any>()
                if (googleEmail.isNotBlank() && existing.email != googleEmail) {
                    patch["email"] = googleEmail
                }
                if (googlePhoto != null && existing.photoUrl != googlePhoto) {
                    patch["photoUrl"] = googlePhoto
                }
                if (patch.isNotEmpty()) {
                    patch["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(patch).await()
                }
                Result.success(
                    existing.copy(
                        email = googleEmail.ifBlank { existing.email },
                        photoUrl = googlePhoto ?: existing.photoUrl,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountProfile(
        displayName: String,
        handle: String,
        email: String,
        bio: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val cleanName = displayName.trim().ifBlank { "Lunar Explorer" }.take(60)
            val cleanHandle = handle.trim().let { raw ->
                val prefixed = if (raw.startsWith("@") || raw.isBlank()) raw else "@$raw"
                prefixed.ifBlank { "@explorer" }.take(40)
            }
            val cleanEmail = email.trim().take(120)
            val cleanBio = bio.trim().take(240)

            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "email" to cleanEmail,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
