package com.roadwatch.nativeapp.ui.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roadwatch.nativeapp.data.model.FilterState
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    currentFilters: FilterState,
    onApply: (FilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var state by remember { mutableStateOf(currentFilters) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RoadWatchTheme.colors.page
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Filter Reports",
                style = MaterialTheme.typography.titleLarge,
                color = RoadWatchTheme.colors.textPrimary
            )

            // Severity
            Text(
                text = "Severity",
                style = MaterialTheme.typography.labelLarge,
                color = RoadWatchTheme.colors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Critical", "Moderate", "Low").forEach { severity ->
                    FilterChip(
                        selected = state.severities.contains(severity),
                        onClick = {
                            val newSeverities = if (state.severities.contains(severity)) {
                                state.severities - severity
                            } else {
                                state.severities + severity
                            }
                            state = state.copy(severities = newSeverities)
                        },
                        label = { Text(severity) }
                    )
                }
            }

            // Status
            Text(
                text = "Status",
                style = MaterialTheme.typography.labelLarge,
                color = RoadWatchTheme.colors.textPrimary
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Pending", "In Progress", "Awaiting Approval", "Resolved").forEach { status ->
                    FilterChip(
                        selected = state.statuses.contains(status),
                        onClick = {
                            val newStatuses = if (state.statuses.contains(status)) {
                                state.statuses - status
                            } else {
                                state.statuses + status
                            }
                            state = state.copy(statuses = newStatuses)
                        },
                        label = { Text(status) }
                    )
                }
            }

            // Area
            OutlinedTextField(
                value = state.area,
                onValueChange = { state = state.copy(area = it) },
                label = { Text("Area") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = { state = FilterState() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear", color = RoadWatchTheme.colors.textPrimary)
                }
                Button(
                    onClick = { onApply(state) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.primary)
                ) {
                    Text("Apply")
                }
            }
        }
    }
}
