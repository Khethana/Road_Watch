package com.roadwatch.nativeapp.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.roadwatch.nativeapp.data.model.FilterState
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.model.StatusHistoryEntry
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private fun currentIsoTimestamp(): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }

    private fun buildBaseHistory(report: Report): List<StatusHistoryEntry> {
        if (report.statusHistory.isNotEmpty()) return report.statusHistory
        val list = mutableListOf<StatusHistoryEntry>()
        if (report.createdAt.isNotBlank()) {
            list.add(
                StatusHistoryEntry(
                    status = "pending",
                    changedAt = report.createdAt,
                    changedBy = report.reporter.ifBlank { "Citizen" },
                    note = "Issue reported"
                )
            )
        }
        if (report.status != "pending" && report.updatedAt.isNotBlank()) {
            list.add(
                StatusHistoryEntry(
                    status = report.status,
                    changedAt = report.resolvedAt ?: report.updatedAt,
                    changedBy = report.resolvedBy ?: "Municipal Admin",
                    note = report.resolutionNote
                )
            )
        }
        return list
    }

    private fun historyEntryToMap(entry: StatusHistoryEntry): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "status" to entry.status,
            "changedAt" to entry.changedAt,
            "changedBy" to entry.changedBy
        )
        entry.note?.takeIf { it.isNotBlank() }?.let { map["note"] = it }
        return map
    }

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
                val normalizedSeverities = filters.severities.map { it.lowercase(Locale.US) }
                reports = reports.filter { it.severity.lowercase(Locale.US) in normalizedSeverities }
            }
            if (filters.statuses.isNotEmpty()) {
                val normalizedStatuses = filters.statuses.map { it.lowercase(Locale.US).replace(" ", "_") }
                reports = reports.filter { it.status.lowercase(Locale.US) in normalizedStatuses }
            }
            if (filters.area.isNotEmpty()) {
                reports = reports.filter { it.area == filters.area }
            }

            // Client-side sorting
            reports = reports.sortedByDescending { it.createdAt }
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
            val snapshot = firestore.collection("reports").get().await()
            val reports = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Report::class.java)?.copy(id = doc.id)
            }
            Result.success(reports)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(
        reportId: String,
        newStatus: String,
        note: String = "",
        assignedTo: String = "",
        resolutionImageBase64: String? = null,
        updatedBy: String = "Municipal Admin"
    ): Result<Report> {
        return try {
            val docRef = firestore.collection("reports").document(reportId)
            val existingSnap = docRef.get().await()
            val existing = existingSnap.toObject(Report::class.java)?.copy(id = existingSnap.id)
                ?: return Result.failure(Exception("Report not found"))

            val normalizedStatus = newStatus.lowercase(Locale.US)
            val effectiveStatus = if (normalizedStatus == "resolved" || normalizedStatus == "awaiting_approval") {
                "awaiting_approval"
            } else {
                normalizedStatus
            }
            val isoDate = currentIsoTimestamp()
            val trimmedNote = note.trim()
            val trimmedTeam = assignedTo.trim()
            val entryNote = trimmedNote.ifBlank {
                if (effectiveStatus == "awaiting_approval") "Submitted repair for reporter approval" else null
            }

            val history = buildBaseHistory(existing) + StatusHistoryEntry(
                status = effectiveStatus,
                changedAt = isoDate,
                changedBy = updatedBy,
                note = entryNote
            )

            val updates = mutableMapOf<String, Any>(
                "status" to effectiveStatus,
                "updatedAt" to isoDate,
                "statusHistory" to history.map(::historyEntryToMap),
                "verifiedByReporter" to false
            )

            when (effectiveStatus) {
                "in_progress" -> {
                    updates["inProgressAt"] = existing.inProgressAt ?: isoDate
                }
                "awaiting_approval" -> {
                    updates["awaitingApprovalAt"] = isoDate
                    updates["resolvedBy"] = updatedBy
                }
            }

            if (trimmedNote.isNotBlank()) {
                updates["resolutionNote"] = trimmedNote
            }
            if (trimmedTeam.isNotBlank()) {
                updates["assignedTo"] = trimmedTeam
            }
            if (!resolutionImageBase64.isNullOrBlank()) {
                updates["resolutionImage"] = resolutionImageBase64
            }

            docRef.update(updates).await()
            val updatedSnap = docRef.get().await()
            val updatedReport = updatedSnap.toObject(Report::class.java)?.copy(id = updatedSnap.id)
                ?: return Result.failure(Exception("Failed to reload report"))
            Result.success(updatedReport)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyResolution(reportId: String, verifiedBy: String): Result<Report> {
        return try {
            val docRef = firestore.collection("reports").document(reportId)
            val existingSnap = docRef.get().await()
            val existing = existingSnap.toObject(Report::class.java)?.copy(id = existingSnap.id)
                ?: return Result.failure(Exception("Report not found"))

            val currentStatus = existing.status.lowercase(Locale.US)
            if (currentStatus != "awaiting_approval" && currentStatus != "resolved") {
                return Result.failure(Exception("Only reports awaiting approval or resolved can be approved"))
            }

            val isoDate = currentIsoTimestamp()
            val history = buildBaseHistory(existing) + StatusHistoryEntry(
                status = "resolved",
                changedAt = isoDate,
                changedBy = verifiedBy,
                note = "Reporter approved the repair as fixed"
            )

            docRef.update(
                mapOf(
                    "status" to "resolved",
                    "verifiedByReporter" to true,
                    "verifiedAt" to isoDate,
                    "resolvedAt" to (existing.resolvedAt ?: isoDate),
                    "updatedAt" to isoDate,
                    "statusHistory" to history.map(::historyEntryToMap)
                )
            ).await()

            val updatedSnap = docRef.get().await()
            val updatedReport = updatedSnap.toObject(Report::class.java)?.copy(id = updatedSnap.id)
                ?: return Result.failure(Exception("Failed to reload report"))
            Result.success(updatedReport)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reopenReport(reportId: String, reason: String, reopenedBy: String): Result<Report> {
        return try {
            val docRef = firestore.collection("reports").document(reportId)
            val existingSnap = docRef.get().await()
            val existing = existingSnap.toObject(Report::class.java)?.copy(id = existingSnap.id)
                ?: return Result.failure(Exception("Report not found"))

            val isoDate = currentIsoTimestamp()
            val trimmedReason = reason.trim().ifBlank { "Issue still unresolved" }
            val history = buildBaseHistory(existing) + StatusHistoryEntry(
                status = "reopened",
                changedAt = isoDate,
                changedBy = reopenedBy,
                note = trimmedReason
            )

            docRef.update(
                mapOf(
                    "status" to "pending",
                    "verifiedByReporter" to false,
                    "reopenReason" to trimmedReason,
                    "updatedAt" to isoDate,
                    "statusHistory" to history.map(::historyEntryToMap)
                )
            ).await()

            val updatedSnap = docRef.get().await()
            val updatedReport = updatedSnap.toObject(Report::class.java)?.copy(id = updatedSnap.id)
                ?: return Result.failure(Exception("Failed to reload report"))
            Result.success(updatedReport)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
