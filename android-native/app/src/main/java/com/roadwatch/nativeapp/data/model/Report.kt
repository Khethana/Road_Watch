package com.roadwatch.nativeapp.data.model

data class StatusHistoryEntry(
    val status: String = "pending",
    val changedAt: String = "",
    val changedBy: String = "",
    val note: String? = null
)

data class Report(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val severity: String = "low", // critical, moderate, low (must match web app)
    val status: String = "pending", // pending, in_progress, awaiting_approval, resolved
    val state: String = "",
    val city: String = "",
    val area: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val date: String = "",
    val reporter: String = "",
    val reporterId: String = "",
    val image: String = "", // Base64 encoded string
    val upvotes: Int = 0,
    val ward: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
    val inProgressAt: String? = null,
    val awaitingApprovalAt: String? = null,
    val resolvedAt: String? = null,
    val resolvedBy: String? = null,
    val resolutionNote: String? = null,
    val resolutionImage: String? = null,
    val assignedTo: String? = null,
    val verifiedByReporter: Boolean = false,
    val verifiedAt: String? = null,
    val reopenReason: String? = null,
    val statusHistory: List<StatusHistoryEntry> = emptyList()
)

data class FilterState(
    val severities: List<String> = emptyList(),
    val statuses: List<String> = emptyList(),
    val area: String = ""
)
