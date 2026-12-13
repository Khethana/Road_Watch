package com.roadwatch.nativeapp.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.ui.components.EmptyState
import com.roadwatch.nativeapp.ui.components.ErrorState
import com.roadwatch.nativeapp.ui.components.SkeletonLoader
import com.roadwatch.nativeapp.ui.map.OSMMapView
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val reports by viewModel.reports.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val criticalCount by viewModel.criticalCount.collectAsState()
    val resolvedCount by viewModel.resolvedCount.collectAsState()
    val pendingCount by viewModel.pendingCount.collectAsState()
    val filters by viewModel.filters.collectAsState()

    var selectedReport by remember { mutableStateOf<Report?>(null) }
    var showFilters by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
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
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Stats row item
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatsWidget(
                            title = "Total Reports",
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
                Spacer(modifier = Modifier.height(24.dp))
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
                    text = "Showing ${reports.size} reports",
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
                        reports = reports,
                        onMarkerClick = { selectedReport = it }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Recent Reports section
            item {
                Text(
                    text = "Recent Reports",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoadWatchTheme.colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (isLoading && reports.isEmpty()) {
                items(3) {
                    SkeletonLoader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .padding(bottom = 12.dp)
                    )
                }
            } else if (reports.isEmpty()) {
                item {
                    EmptyState(
                        title = "No reports found",
                        description = "No reports found matching your criteria",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                items(reports) { report ->
                    ReportCard(
                        report = report,
                        onUpvote = { viewModel.upvoteReport(report.id) },
                        onClick = { selectedReport = report },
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
        selectedReport?.let { report ->
            ReportDetailSheet(
                report = report,
                onDismiss = { selectedReport = null }
            )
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
