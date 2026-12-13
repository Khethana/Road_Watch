package com.roadwatch.nativeapp.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.roadwatch.nativeapp.data.model.FilterState
import com.roadwatch.nativeapp.data.model.Report
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun getReports(
        filters: FilterState,
        limit: Long,
        lastDocument: DocumentSnapshot? = null
    ): Result<Pair<List<Report>, DocumentSnapshot?>> {
        return try {
            val snapshot = firestore.collection("reports").get().await()
            var reports = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Report::class.java)?.copy(id = doc.id)
            }

            // Client-side filtering to avoid Composite Index crashes
            if (filters.severities.isNotEmpty()) {
                reports = reports.filter { it.severity in filters.severities }
            }
            if (filters.statuses.isNotEmpty()) {
                reports = reports.filter { it.status in filters.statuses }
            }
            if (filters.area.isNotEmpty()) {
                reports = reports.filter { it.area == filters.area }
            }

            // Client-side sorting
            reports = reports.sortedByDescending { it.createdAt }

            // Client-side pagination (matching web app's .slice())
            // Note: Since we don't have page numbers in this method signature, 
            // and native lists handle massive data easily, we just take the first N.
            reports = reports.take(limit.toInt())

            Result.success(Pair(reports, null))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createReport(report: Report): Result<Unit> {
        return try {
            firestore.collection("reports").add(report).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upvoteReport(reportId: String): Result<Unit> {
        return try {
            val docRef = firestore.collection("reports").document(reportId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentUpvotes = snapshot.getLong("upvotes") ?: 0L
                transaction.update(docRef, "upvotes", currentUpvotes + 1)
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllReportsForAnalytics(): Result<List<Report>> {
        return try {
            // In a real prod scale, this would be aggregated via Cloud Functions.
            // For now, mirroring web capability (fetching all) to build real analytics.
            val snapshot = firestore.collection("reports").get().await()
            val reports = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Report::class.java)?.copy(id = doc.id)
            }
            Result.success(reports)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, newStatus: String): Result<Unit> {
        return try {
            val isoDate = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())

            firestore.collection("reports").document(reportId).update(
                mapOf(
                    "status" to newStatus.lowercase(),
                    "updatedAt" to isoDate
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
