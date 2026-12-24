package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialAndSafetyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun isOwnerOrAdmin(): Boolean =
        auth.currentUser?.email.equals("mmintukhan2003@gmail.com", ignoreCase = true)

    fun observeFollowing(uid: String): Flow<List<FollowRecord>> = flow {
        requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun toggleFollow(
        currentUser: UserAccount,
        target: DirectoryProfile,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (target.userId.isBlank() || target.userId == uid) {
            return Result.failure(IllegalArgumentException("Cannot follow yourself."))
        }
        val followDocId = "${uid}_${target.userId}"
        val followRef = db.collection("follows").document(followDocId)
        return try {
            if (currentlyFollowing) {
                followRef.delete().await()
                val nextCount = (currentUser.followingCount - 1L).coerceAtLeast(0L)
                db.collection("users").document(uid).update(
                    mapOf(
                        "followingCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("directory").document(uid).update(
                    mapOf(
                        "followingCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(false)
            } else {
                followRef.set(
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to target.userId,
                        "targetName" to target.displayName.take(60),
                        "targetDigitalId" to target.digitalId.take(24),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val nextCount = currentUser.followingCount + 1L
                db.collection("users").document(uid).update(
                    mapOf(
                        "followingCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("directory").document(uid).update(
                    mapOf(
                        "followingCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, followRef.path)
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUserRecord>> = flow {
        requireUserId()
        emitAll(
            db.collection("blockedUsers")
                .whereEqualTo("blockerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun blockUser(targetUid: String, targetName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (targetUid.isBlank() || targetUid == uid) {
            return Result.failure(IllegalArgumentException("Invalid target user."))
        }
        val docRef = db.collection("blockedUsers").document("${uid}_$targetUid")
        return try {
            docRef.set(
                mapOf(
                    "blockerUid" to uid,
                    "blockedUid" to targetUid,
                    "blockedName" to targetName.ifBlank { "Member" }.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("blockedUsers").document("${uid}_$targetUid")
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeReports(isAdmin: Boolean): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun submitReport(
        reporter: UserAccount,
        targetType: String,
        targetId: String,
        targetName: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("reports").document()
        return try {
            docRef.set(
                mapOf(
                    "reporterUid" to uid,
                    "reporterName" to reporter.displayName.ifBlank { "Member" }.take(60),
                    "targetType" to targetType.take(20),
                    "targetId" to targetId.take(128),
                    "targetName" to targetName.take(80),
                    "reason" to reason.take(32),
                    "details" to details.trim().take(300),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, resolve: Boolean): Result<Unit> {
        if (!isOwnerOrAdmin()) return Result.failure(SecurityException("Owner Admin only."))
        return try {
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to if (resolve) "RESOLVED" else "DISMISSED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun deleteMyAccount(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            // Delete private PII subcollection docs
            val privateDocs = db.collection("users").document(uid).collection("private").get().await()
            for (doc in privateDocs.documents) {
                doc.reference.delete().await()
            }
            // Delete public directory entry & main account profile
            try {
                db.collection("directory").document(uid).delete().await()
            } catch (_: Exception) {
            }
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
