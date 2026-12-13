package com.roadwatch.nativeapp.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.roadwatch.nativeapp.data.model.SpendingRecord
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpendingRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun getAllSpending(): Result<List<SpendingRecord>> {
        return try {
            val snapshot = firestore.collection("spending").get().await()
            val records = snapshot.documents.mapNotNull { doc ->
                doc.toObject(SpendingRecord::class.java)?.copy(id = doc.id)
            }
            Result.success(records)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
