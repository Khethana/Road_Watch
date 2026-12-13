package com.roadwatch.nativeapp.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import com.roadwatch.nativeapp.utils.formatDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: AdminViewModel = hiltViewModel()
) {
    val reports by viewModel.reports.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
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
                    text = "Manage and update civic reports",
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
                placeholder = { Text("Search reports...", color = RoadWatchTheme.colors.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RoadWatchTheme.colors.textMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = RoadWatchTheme.colors.elevated,
                    focusedContainerColor = RoadWatchTheme.colors.elevated,
                )
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoadWatchTheme.colors.primary)
                }
            } else {
                val filteredReports = reports.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                    it.area.contains(searchQuery, ignoreCase = true) ||
                    it.reporter.contains(searchQuery, ignoreCase = true)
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
                        items(filteredReports) { report ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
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
                                        
                                        // Severity badge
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
                                            text = formatDate(report.date),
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
                                        text = "by ${report.reporter} | ${report.area}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoadWatchTheme.colors.textMuted
                                    )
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
                                        val statuses = listOf("pending", "in_progress", "resolved")
                                        
                                        val statusBg = when (report.status) {
                                            "pending" -> RoadWatchTheme.colors.danger.copy(alpha = 0.1f)
                                            "in_progress" -> RoadWatchTheme.colors.warning.copy(alpha = 0.1f)
                                            "resolved" -> RoadWatchTheme.colors.success.copy(alpha = 0.1f)
                                            else -> RoadWatchTheme.colors.surface
                                        }
                                        val statusText = when (report.status) {
                                            "pending" -> RoadWatchTheme.colors.danger
                                            "in_progress" -> RoadWatchTheme.colors.warning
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
                                                statuses.forEach { newStatus ->
                                                    DropdownMenuItem(
                                                        text = { Text(newStatus.replace("_", " ").uppercase()) },
                                                        onClick = {
                                                            viewModel.updateStatus(report.id, newStatus)
                                                            expanded = false
                                                        }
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
        }
    }
}
