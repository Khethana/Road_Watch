package com.roadwatch.nativeapp.ui.dashboard

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.model.StatusHistoryEntry
import com.roadwatch.nativeapp.data.model.User
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import com.roadwatch.nativeapp.utils.formatDate
import com.roadwatch.nativeapp.utils.formatRelativeTime
import java.util.Locale

@Composable
private fun ReportImageBlock(
    imageSource: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (imageSource.startsWith("data:image")) {
        val base64String = imageSource.substringAfter(",")
        val bitmap = remember(imageSource) {
            try {
                val imageBytes = Base64.decode(base64String, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            } catch (_: Exception) {
                null
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }
    } else if (imageSource.startsWith("http")) {
        AsyncImage(
            model = imageSource,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier.background(RoadWatchTheme.colors.elevated),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = RoadWatchTheme.colors.textMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "No photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoadWatchTheme.colors.textMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailSheet(
    report: Report,
    currentUser: User? = null,
    onVerify: ((String) -> Unit)? = null,
    onReopen: ((String, String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showReopenForm by remember(report.id) { mutableStateOf(false) }
    var reopenReason by remember(report.id) { mutableStateOf("") }

    val stepIndex = when (report.status.lowercase(Locale.ROOT)) {
        "resolved" -> 3
        "awaiting_approval" -> 2
        "in_progress" -> 1
        else -> 0
    }
    val isReporter = currentUser != null && currentUser.id == report.reporterId
    val canVerifyOrReopen = isReporter &&
        (report.status.lowercase(Locale.ROOT) == "awaiting_approval" ||
            (report.status.lowercase(Locale.ROOT) == "resolved" && !report.verifiedByReporter)) &&
        (onVerify != null || onReopen != null)

    val history = remember(report) {
        if (report.statusHistory.isNotEmpty()) {
            report.statusHistory
        } else {
            buildList {
                if (report.createdAt.isNotBlank()) {
                    add(
                        StatusHistoryEntry(
                            status = "pending",
                            changedAt = report.createdAt,
                            changedBy = report.reporter.ifBlank { "Citizen" },
                            note = "Issue reported"
                        )
                    )
                }
                if (report.status != "pending") {
                    add(
                        StatusHistoryEntry(
                            status = report.status,
                            changedAt = report.resolvedAt ?: report.updatedAt,
                            changedBy = report.resolvedBy ?: "Municipal Admin",
                            note = report.resolutionNote
                        )
                    )
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RoadWatchTheme.colors.page
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = report.title,
                style = MaterialTheme.typography.titleLarge,
                color = RoadWatchTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val severityColor = when (report.severity.lowercase(Locale.ROOT)) {
                    "critical" -> RoadWatchTheme.colors.danger
                    "moderate" -> RoadWatchTheme.colors.warning
                    "low" -> RoadWatchTheme.colors.success
                    else -> RoadWatchTheme.colors.info
                }
                StatusBadge(
                    text = report.severity.uppercase(Locale.ROOT),
                    backgroundColor = severityColor,
                    textColor = severityColor
                )

                val statusColor = when (report.status.lowercase(Locale.ROOT)) {
                    "pending" -> RoadWatchTheme.colors.danger
                    "in_progress" -> RoadWatchTheme.colors.warning
                    "awaiting_approval" -> RoadWatchTheme.colors.info
                    "resolved" -> RoadWatchTheme.colors.success
                    else -> RoadWatchTheme.colors.info
                }
                StatusBadge(
                    text = report.status.replace("_", " ").uppercase(Locale.ROOT),
                    backgroundColor = statusColor,
                    textColor = statusColor
                )

                if (report.verifiedByReporter) {
                    StatusBadge(
                        text = "VERIFIED FIXED",
                        backgroundColor = RoadWatchTheme.colors.success,
                        textColor = RoadWatchTheme.colors.success
                    )
                }
            }

            // 4-Step Visual Progress Tracker
            Surface(
                color = RoadWatchTheme.colors.elevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RoadWatchTheme.colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val steps = listOf(
                        Triple("Reported", formatDate(report.createdAt), Icons.Default.Schedule),
                        Triple(
                            "In Progress",
                            report.inProgressAt?.let { formatDate(it) }
                                ?: if (stepIndex >= 1) formatDate(report.updatedAt) else "Awaiting",
                            Icons.Default.Build
                        ),
                        Triple(
                            "Approval",
                            report.awaitingApprovalAt?.let { formatDate(it) }
                                ?: if (stepIndex >= 2) formatDate(report.updatedAt) else "Pending",
                            Icons.Default.HowToReg
                        ),
                        Triple(
                            "Resolved",
                            report.resolvedAt?.let { formatDate(it) }
                                ?: if (stepIndex >= 3) formatDate(report.updatedAt) else "Needs OK",
                            Icons.Default.CheckCircle
                        )
                    )
                    steps.forEachIndexed { idx, (label, sub, icon) ->
                        val active = stepIndex >= idx
                        val tint = when {
                            active && idx == 3 -> RoadWatchTheme.colors.success
                            active && idx == 2 -> RoadWatchTheme.colors.info
                            active -> RoadWatchTheme.colors.primary
                            else -> RoadWatchTheme.colors.textMuted
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = if (active) 0.15f else 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = tint,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) RoadWatchTheme.colors.textPrimary else RoadWatchTheme.colors.textMuted
                            )
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoadWatchTheme.colors.textMuted
                            )
                        }
                    }
                }
            }

            // Before / After Photos
            val proofImage = report.resolutionImage
            if (!proofImage.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "BEFORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoadWatchTheme.colors.textMuted,
                            fontWeight = FontWeight.Bold
                        )
                        ReportImageBlock(
                            imageSource = report.image,
                            contentDescription = "Before repair",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "AFTER (PROOF)",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoadWatchTheme.colors.success,
                            fontWeight = FontWeight.Bold
                        )
                        ReportImageBlock(
                            imageSource = proofImage,
                            contentDescription = "Repair proof",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            } else if (report.image.isNotEmpty()) {
                ReportImageBlock(
                    imageSource = report.image,
                    contentDescription = "Report Image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            // Municipal Update Card
            if (!report.resolutionNote.isNullOrBlank() || !report.assignedTo.isNullOrBlank() || !report.resolvedBy.isNullOrBlank()) {
                Surface(
                    color = RoadWatchTheme.colors.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoadWatchTheme.colors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Municipal Update",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoadWatchTheme.colors.textPrimary
                            )
                            report.assignedTo?.takeIf { it.isNotBlank() }?.let { team ->
                                StatusBadge(
                                    text = team,
                                    backgroundColor = RoadWatchTheme.colors.primary,
                                    textColor = RoadWatchTheme.colors.primary
                                )
                            }
                        }
                        report.resolutionNote?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoadWatchTheme.colors.textSecondary
                            )
                        }
                        report.resolvedBy?.takeIf { it.isNotBlank() }?.let { by ->
                            val timePart = report.resolvedAt?.let { " • ${formatRelativeTime(it)}" }.orEmpty()
                            Text(
                                text = "Updated by $by$timePart",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoadWatchTheme.colors.textMuted
                            )
                        }
                    }
                }
            }

            // Reopen warning if reopened
            if (!report.reopenReason.isNullOrBlank() && report.status.lowercase(Locale.ROOT) == "pending") {
                Surface(
                    color = RoadWatchTheme.colors.warning.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoadWatchTheme.colors.warning.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = RoadWatchTheme.colors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Reopened by Reporter",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RoadWatchTheme.colors.textPrimary
                            )
                            Text(
                                text = report.reopenReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoadWatchTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Waiting for reporter banner for non-reporters / admins
            if (report.status.lowercase(Locale.ROOT) == "awaiting_approval" && !isReporter) {
                Surface(
                    color = RoadWatchTheme.colors.info.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoadWatchTheme.colors.info.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.HowToReg,
                            contentDescription = null,
                            tint = RoadWatchTheme.colors.info,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Awaiting Reporter Approval",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RoadWatchTheme.colors.textPrimary
                            )
                            Text(
                                text = "Repair submitted by ${report.resolvedBy ?: "Municipal Admin"}. It will be marked Resolved once ${report.reporter} approves the fix.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoadWatchTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Verified banner
            if (isReporter && report.status.lowercase(Locale.ROOT) == "resolved" && report.verifiedByReporter) {
                Surface(
                    color = RoadWatchTheme.colors.success.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoadWatchTheme.colors.success.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = RoadWatchTheme.colors.success
                        )
                        Text(
                            text = "You approved this repair as Resolved" +
                                (report.verifiedAt?.let { " on ${formatDate(it)}" }.orEmpty()),
                            style = MaterialTheme.typography.bodySmall,
                            color = RoadWatchTheme.colors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Citizen Verification Actions
            if (canVerifyOrReopen) {
                Surface(
                    color = RoadWatchTheme.colors.info.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoadWatchTheme.colors.info.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Approve this repair to mark Resolved?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = RoadWatchTheme.colors.textPrimary
                        )
                        Text(
                            text = "The municipality submitted this fix for your review. Approving marks it Resolved; rejecting returns it to Pending.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoadWatchTheme.colors.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            onVerify?.let { verify ->
                                Button(
                                    onClick = { verify(report.id) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.success)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Approve Fix")
                                }
                            }
                            onReopen?.let {
                                OutlinedButton(
                                    onClick = { showReopenForm = !showReopenForm },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reject / Reopen")
                                }
                            }
                        }

                        if (showReopenForm && onReopen != null) {
                            OutlinedTextField(
                                value = reopenReason,
                                onValueChange = { reopenReason = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                label = { Text("What is still broken?") },
                                placeholder = { Text("e.g., Pothole resurfaced after rain...") }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showReopenForm = false }) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (reopenReason.isNotBlank()) {
                                            onReopen(report.id, reopenReason.trim())
                                            showReopenForm = false
                                            reopenReason = ""
                                        }
                                    },
                                    enabled = reopenReason.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.danger)
                                ) {
                                    Text("Reopen Issue")
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = RoadWatchTheme.colors.elevated,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = report.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoadWatchTheme.colors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Location",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoadWatchTheme.colors.textMuted
                    )
                    Text(
                        text = "${report.area}, ${report.city}, ${report.state}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoadWatchTheme.colors.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Coordinates",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoadWatchTheme.colors.textMuted
                    )
                    Text(
                        text = String.format(Locale.ROOT, "%.4f, %.4f", report.lat, report.lng),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoadWatchTheme.colors.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = report.reporter,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoadWatchTheme.colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatDate(report.createdAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoadWatchTheme.colors.textSecondary
                )
            }

            // Activity Log
            if (history.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = RoadWatchTheme.colors.textMuted
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Activity Log",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = RoadWatchTheme.colors.textPrimary
                        )
                    }
                    history.forEach { entry ->
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(
                                text = "${entry.status.replace("_", " ").uppercase(Locale.ROOT)} • by ${entry.changedBy} • ${formatRelativeTime(entry.changedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = RoadWatchTheme.colors.textPrimary
                            )
                            entry.note?.takeIf { it.isNotBlank() }?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoadWatchTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.primary)
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
fun StatusBadge(text: String, backgroundColor: Color, textColor: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = backgroundColor.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, backgroundColor.copy(alpha = 0.2f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontWeight = FontWeight.Bold
        )
    }
}
