package com.roadwatch.nativeapp.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadwatch.nativeapp.ui.components.EmptyState
import com.roadwatch.nativeapp.ui.components.SkeletonLoader
import com.roadwatch.nativeapp.ui.map.OSMMapView
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val allReports by viewModel.reports.collectAsState()
    val visibleReports by viewModel.visibleReports.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val scopeFilter by viewModel.scopeFilter.collectAsState()
    val quickStatusFilter by viewModel.quickStatusFilter.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val criticalCount by viewModel.criticalCount.collectAsState()
    val resolvedCount by viewModel.resolvedCount.collectAsState()
    val pendingCount by viewModel.pendingCount.collectAsState()
    val myReportsCount by viewModel.myReportsCount.collectAsState()
    val awaitingVerificationCount by viewModel.awaitingVerificationCount.collectAsState()
    val filters by viewModel.filters.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    var selectedReportId by remember { mutableStateOf<String?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = RoadWatchTheme.colors.page
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Dashboard",
                                style = MaterialTheme.typography.headlineLarge,
                                color = RoadWatchTheme.colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Overview of city road conditions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoadWatchTheme.colors.textSecondary
                            )
                        }
                        IconButton(onClick = { showFilters = true }) {
                            Icon(
                                imageVector = Icons.Outlined.FilterList,
                                contentDescription = "Filters",
                                tint = RoadWatchTheme.colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    // All Reports / My Reports scope toggle
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = scopeFilter == "all",
                            onClick = { viewModel.setScopeFilter("all") },
                            label = { Text("All Reports (${allReports.size})") }
                        )
                        FilterChip(
                            selected = scopeFilter == "mine",
                            onClick = { viewModel.setScopeFilter("mine") },
                            label = { Text("My Reports ($myReportsCount)") }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Pending Approval Callout Banner
                if (awaitingVerificationCount > 0) {
                    item {
                        Surface(
                            color = RoadWatchTheme.colors.info.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RoadWatchTheme.colors.info.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = RoadWatchTheme.colors.info
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$awaitingVerificationCount report(s) awaiting your approval",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoadWatchTheme.colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Review repair proof and approve to mark Resolved, or reject to return to Pending.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoadWatchTheme.colors.textSecondary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.setScopeFilter("mine")
                                        viewModel.setQuickStatusFilter("awaiting_approval")
                                    }
                                ) {
                                    Text("Review")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Stats row item
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatsWidget(
                                title = if (scopeFilter == "mine") "My Total Reports" else "Total Reports",
                                value = totalCount.toString(),
                                icon = Icons.Outlined.LocationOn,
                                iconTint = RoadWatchTheme.colors.primary,
                                modifier = Modifier.weight(1f)
                            )
                            StatsWidget(
                                title = "Critical Issues",
                                value = criticalCount.toString(),
                                icon = Icons.Outlined.Warning,
                                iconTint = RoadWatchTheme.colors.danger,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatsWidget(
                                title = "Resolved",
                                value = resolvedCount.toString(),
                                icon = Icons.Outlined.CheckCircle,
                                iconTint = RoadWatchTheme.colors.success,
                                modifier = Modifier.weight(1f)
                            )
                            StatsWidget(
                                title = "Pending Actions",
                                value = pendingCount.toString(),
                                icon = Icons.Outlined.Schedule,
                                iconTint = RoadWatchTheme.colors.warning,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick status filter chips
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "All Statuses",
                            "pending" to "Pending",
                            "in_progress" to "In Progress",
                            "awaiting_approval" to "Awaiting Approval",
                            "resolved" to "Resolved"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = quickStatusFilter == key,
                                onClick = { viewModel.setQuickStatusFilter(key) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Map section item
                item {
                    Text(
                        text = "Live Map",
                        style = MaterialTheme.typography.titleLarge,
                        color = RoadWatchTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Showing ${visibleReports.size} reports",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoadWatchTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, RoadWatchTheme.colors.border, RoundedCornerShape(12.dp))
                    ) {
                        OSMMapView(
                            modifier = Modifier.fillMaxSize(),
                            reports = visibleReports,
                            onMarkerClick = { selectedReportId = it.id }
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Recent Reports section
                item {
                    Text(
                        text = if (scopeFilter == "mine") "My Reports" else "Recent Reports",
                        style = MaterialTheme.typography.titleLarge,
                        color = RoadWatchTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (isLoading && allReports.isEmpty()) {
                    items(3) {
                        SkeletonLoader(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .padding(bottom = 12.dp)
                        )
                    }
                } else if (visibleReports.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No reports found",
                            description = if (scopeFilter == "mine")
                                "You have not submitted any reports matching this status yet."
                            else
                                "No reports found matching your criteria",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    items(visibleReports, key = { it.id }) { report ->
                        ReportCard(
                            report = report,
                            onUpvote = { viewModel.upvoteReport(report.id) },
                            onClick = { selectedReportId = report.id },
                            isOwnReport = currentUser != null && report.reporterId == currentUser?.id,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    item {
                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = RoadWatchTheme.colors.primary)
                            }
                        }
                    }
                }
            }

            // Bottom Sheets
            selectedReportId?.let { id ->
                val report = allReports.find { it.id == id }
                if (report != null) {
                    ReportDetailSheet(
                        report = report,
                        currentUser = currentUser,
                        onVerify = { viewModel.verifyResolution(it) },
                        onReopen = { rId, reason -> viewModel.reopenReport(rId, reason) },
                        onDismiss = { selectedReportId = null }
                    )
                }
            }

            if (showFilters) {
                FilterSheet(
                    currentFilters = filters,
                    onApply = { newFilters ->
                        viewModel.applyFilters(newFilters)
                        showFilters = false
                    },
                    onDismiss = { showFilters = false }
                )
            }
        }
    }
}
