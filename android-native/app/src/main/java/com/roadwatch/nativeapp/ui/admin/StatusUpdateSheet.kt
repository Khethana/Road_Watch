package com.roadwatch.nativeapp.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

private val quickTeams = listOf(
    "Ward Maintenance Crew",
    "Riddhi Infra Ltd",
    "Metro Builders",
    "L&T Infrastructure",
    "Shiv Shakti Constructions",
    "Apex Roads Corp"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusUpdateSheet(
    report: Report,
    targetStatus: String,
    isUpdating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (note: String, assignedTo: String, proofImageUri: Uri?) -> Unit
) {
    var note by remember(report.id, targetStatus) { mutableStateOf("") }
    var assignedTo by remember(report.id, targetStatus) { mutableStateOf(report.assignedTo.orEmpty()) }
    var proofImageUri by remember(report.id, targetStatus) { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            proofImageUri = uri
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        containerColor = RoadWatchTheme.colors.page
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Update Report Status",
                style = MaterialTheme.typography.titleLarge,
                color = RoadWatchTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            // Summary card
            Surface(
                color = RoadWatchTheme.colors.elevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RoadWatchTheme.colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${report.id.take(8)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = RoadWatchTheme.colors.textMuted
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = report.status.replace("_", " ").uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoadWatchTheme.colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = RoadWatchTheme.colors.textMuted
                            )
                            Text(
                                text = targetStatus.replace("_", " ").uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoadWatchTheme.colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = report.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoadWatchTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${report.area.ifBlank { report.city }}, ${report.city} • by ${report.reporter}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoadWatchTheme.colors.textMuted
                    )
                }
            }

            if (targetStatus == "awaiting_approval" || targetStatus == "resolved") {
                Surface(
                    color = RoadWatchTheme.colors.info.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoadWatchTheme.colors.info.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Reporter approval required: Submitting this repair moves the ticket to Awaiting Approval. It will only be marked Resolved once ${report.reporter} approves the fix.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoadWatchTheme.colors.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Assigned team
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Assigned Team / Contractor (Optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = RoadWatchTheme.colors.textPrimary
                )
                OutlinedTextField(
                    value = assignedTo,
                    onValueChange = { assignedTo = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text("e.g., Ward K-West Maintenance Crew", color = RoadWatchTheme.colors.textMuted)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = RoadWatchTheme.colors.surface,
                        focusedContainerColor = RoadWatchTheme.colors.surface
                    )
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTeams.forEach { team ->
                        FilterChip(
                            selected = assignedTo == team,
                            onClick = { assignedTo = team },
                            label = { Text(team, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Resolution / progress note
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (targetStatus == "awaiting_approval" || targetStatus == "resolved") {
                        "Resolution Notes"
                    } else {
                        "Progress / Status Note"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = RoadWatchTheme.colors.textPrimary
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    placeholder = {
                        Text(
                            text = when (targetStatus) {
                                "awaiting_approval", "resolved" -> "e.g., Pothole filled with hot-mix asphalt. Submitting for reporter approval."
                                "in_progress" -> "e.g., Dispatched crew for inspection and patching..."
                                else -> "Reason for moving back to pending..."
                            },
                            color = RoadWatchTheme.colors.textMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = RoadWatchTheme.colors.surface,
                        focusedContainerColor = RoadWatchTheme.colors.surface
                    )
                )
            }

            // Repair proof photo (for in_progress / resolved)
            if (targetStatus != "pending") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Repair Proof (\"After\" Photo — Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoadWatchTheme.colors.textPrimary
                    )
                    if (proofImageUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RoadWatchTheme.colors.elevated)
                        ) {
                            AsyncImage(
                                model = proofImageUri,
                                contentDescription = "Repair proof preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = { proofImageUri = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(
                                        RoadWatchTheme.colors.surface.copy(alpha = 0.85f),
                                        RoundedCornerShape(50)
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove photo",
                                    tint = RoadWatchTheme.colors.textPrimary
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clickable(enabled = !isUpdating) { imagePicker.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            color = RoadWatchTheme.colors.surface,
                            border = BorderStroke(1.dp, RoadWatchTheme.colors.border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = RoadWatchTheme.colors.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap to attach repair proof photo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoadWatchTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isUpdating,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onConfirm(note, assignedTo, proofImageUri) },
                    enabled = !isUpdating,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.primary)
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = RoadWatchTheme.colors.surface
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (targetStatus == "awaiting_approval" || targetStatus == "resolved") {
                                "Submit for Approval"
                            } else {
                                "Confirm ${targetStatus.replace("_", " ").replaceFirstChar { it.uppercase() }}"
                            }
                        )
                    }
                }
            }
        }
    }
}
