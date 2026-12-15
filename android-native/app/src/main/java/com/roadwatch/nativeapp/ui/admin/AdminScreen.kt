package com.roadwatch.nativeapp.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.ui.dashboard.ReportDetailSheet
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import com.roadwatch.nativeapp.utils.formatDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: AdminViewModel = hiltViewModel()
) {
    val reports by viewModel.reports.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isUpdating by viewModel.isUpdating.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var severityFilter by remember { mutableStateOf("all") }
    var pendingStatusChange by remember { mutableStateOf<Pair<Report, String>?>(null) }
    var inspectedReportId by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    val statusCounts = remember(reports) {
        mapOf(
            "all" to reports.size,
            "pending" to reports.count { it.status == "pending" },
            "in_progress" to reports.count { it.status == "in_progress" },
            "awaiting_approval" to reports.count { it.status == "awaiting_approval" },
            "resolved" to reports.count { it.status == "resolved" }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = RoadWatchTheme.colors.page
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Header
            Column(modifier = Modifier.padding(16.dp)) {
                Surface(
                    color = RoadWatchTheme.colors.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RoadWatchTheme.colors.primary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = RoadWatchTheme.colors.primary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Admin Control Panel",
                    style = MaterialTheme.typography.headlineLarge,
                    color = RoadWatchTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage, assign, and resolve civic reports with proof",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoadWatchTheme.colors.textSecondary
                )
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                singleLine = true,
                placeholder = { Text("Search title, area, reporter, ID...", color = RoadWatchTheme.colors.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoadWatchTheme.colors.textMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = RoadWatchTheme.colors.elevated,
                    focusedContainerColor = RoadWatchTheme.colors.elevated,
                )
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Status filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to "All",
                    "pending" to "Pending",
                    "in_progress" to "In Progress",
                    "awaiting_approval" to "Awaiting Approval",
                    "resolved" to "Resolved"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text("$label (${statusCounts[key] ?: 0})") }
                    )
                }
            }

            // Severity filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to "Any Severity",
                    "critical" to "Critical",
                    "moderate" to "Moderate",
                    "low" to "Low"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = severityFilter == key,
                        onClick = { severityFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoadWatchTheme.colors.primary)
                }
            } else {
                val filteredReports = reports.filter { report ->
                    val matchesStatus = statusFilter == "all" || report.status == statusFilter
                    val matchesSeverity = severityFilter == "all" || report.severity == severityFilter
                    val q = searchQuery.trim()
                    val matchesSearch = q.isEmpty() ||
                        report.id.contains(q, ignoreCase = true) ||
                        report.title.contains(q, ignoreCase = true) ||
                        report.area.contains(q, ignoreCase = true) ||
                        report.city.contains(q, ignoreCase = true) ||
                        report.reporter.contains(q, ignoreCase = true) ||
                        (report.assignedTo?.contains(q, ignoreCase = true) == true)
                    matchesStatus && matchesSeverity && matchesSearch
                }

                if (filteredReports.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No reports found.", color = RoadWatchTheme.colors.textMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredReports, key = { it.id }) { report ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .clickable { inspectedReportId = report.id },
                                color = RoadWatchTheme.colors.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, RoadWatchTheme.colors.border),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    // Row 1
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${report.id.take(8)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoadWatchTheme.colors.textMuted,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Spacer(modifier = Modifier.weight(1f))

                                        val sevColor = when (report.severity) {
                                            "critical" -> RoadWatchTheme.colors.danger
                                            "moderate", "medium", "high" -> RoadWatchTheme.colors.warning
                                            else -> RoadWatchTheme.colors.info
                                        }
                                        Surface(
                                            color = sevColor.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, sevColor)
                                        ) {
                                            Text(
                                                text = report.severity.uppercase(),
                                                color = sevColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatDate(report.createdAt.ifBlank { report.date }),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoadWatchTheme.colors.textMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Row 2
                                    Text(
                                        text = report.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = RoadWatchTheme.colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Row 3
                                    Text(
                                        text = "by ${report.reporter} | ${report.area.ifBlank { report.city }}" +
                                            (report.assignedTo?.takeIf { it.isNotBlank() }?.let { " | $it" } ?: "") +
                                            (if (report.status == "awaiting_approval") " | Waiting for ${report.reporter}" else ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoadWatchTheme.colors.textMuted
                                    )

                                    if (!report.resolutionImage.isNullOrBlank() || report.verifiedByReporter) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            if (!report.resolutionImage.isNullOrBlank()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.CameraAlt,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(13.dp),
                                                        tint = RoadWatchTheme.colors.success
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Proof attached",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RoadWatchTheme.colors.success
                                                    )
                                                }
                                            }
                                            if (report.verifiedByReporter) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Verified,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(13.dp),
                                                        tint = RoadWatchTheme.colors.success
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Verified by Citizen",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RoadWatchTheme.colors.success
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Row 4
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Status:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RoadWatchTheme.colors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))

                                        var expanded by remember { mutableStateOf(false) }
                                        val statusOptions = listOf(
                                            "pending" to "PENDING",
                                            "in_progress" to "IN PROGRESS",
                                            "awaiting_approval" to "RESOLVE (NEEDS APPROVAL)"
                                        )

                                        val statusBg = when (report.status) {
                                            "pending" -> RoadWatchTheme.colors.danger.copy(alpha = 0.1f)
                                            "in_progress" -> RoadWatchTheme.colors.warning.copy(alpha = 0.1f)
                                            "awaiting_approval" -> RoadWatchTheme.colors.info.copy(alpha = 0.1f)
                                            "resolved" -> RoadWatchTheme.colors.success.copy(alpha = 0.1f)
                                            else -> RoadWatchTheme.colors.surface
                                        }
                                        val statusText = when (report.status) {
                                            "pending" -> RoadWatchTheme.colors.danger
                                            "in_progress" -> RoadWatchTheme.colors.warning
                                            "awaiting_approval" -> RoadWatchTheme.colors.info
                                            "resolved" -> RoadWatchTheme.colors.success
                                            else -> RoadWatchTheme.colors.textPrimary
                                        }

                                        Box {
                                            Surface(
                                                modifier = Modifier.clickable { expanded = true },
                                                color = statusBg,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = report.status.replace("_", " ").uppercase(),
                                                    color = statusText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = expanded,
                                                onDismissRequest = { expanded = false }
                                            ) {
                                                statusOptions.forEach { (newStatus, label) ->
                                                    DropdownMenuItem(
                                                        text = { Text(label) },
                                                        onClick = {
                                                            expanded = false
                                                            if (newStatus != report.status) {
                                                                pendingStatusChange = report to newStatus
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.weight(1f))

                                        IconButton(
                                            onClick = { inspectedReportId = report.id },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Visibility,
                                                contentDescription = "Inspect report",
                                                tint = RoadWatchTheme.colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingStatusChange?.let { (targetReport, targetStatus) ->
        StatusUpdateSheet(
            report = targetReport,
            targetStatus = targetStatus,
            isUpdating = isUpdating,
            onDismiss = { pendingStatusChange = null },
            onConfirm = { note, assignedTo, proofUri ->
                viewModel.updateStatus(
                    context = context,
                    reportId = targetReport.id,
                    newStatus = targetStatus,
                    note = note,
                    assignedTo = assignedTo,
                    proofImageUri = proofUri,
                    onComplete = { pendingStatusChange = null }
                )
            }
        )
    }

    inspectedReportId?.let { id ->
        val report = reports.find { it.id == id }
        if (report != null) {
            ReportDetailSheet(
                report = report,
                currentUser = currentUser,
                onDismiss = { inspectedReportId = null }
            )
        }
    }
}
