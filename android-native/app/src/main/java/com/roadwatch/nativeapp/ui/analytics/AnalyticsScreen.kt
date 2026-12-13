package com.roadwatch.nativeapp.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadwatch.nativeapp.ui.dashboard.StatsWidget
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val data by viewModel.analyticsData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RoadWatchTheme.colors.primary)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RoadWatchTheme.colors.page)
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        item {
            Text(
                "City Analytics",
                style = MaterialTheme.typography.headlineLarge,
                color = RoadWatchTheme.colors.textPrimary
            )
            Text(
                "Deep dive into civic data and spending",
                style = MaterialTheme.typography.bodyMedium,
                color = RoadWatchTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                StatsWidget(
                    title = "Total Reports",
                    value = data.totalReports.toString(),
                    icon = Icons.Filled.LocationOn,
                    iconTint = RoadWatchTheme.colors.primary,
                    modifier = Modifier.weight(1f)
                )
                StatsWidget(
                    title = "Resolved",
                    value = data.resolvedReports.toString(),
                    icon = Icons.Filled.CheckCircle,
                    iconTint = RoadWatchTheme.colors.success,
                    modifier = Modifier.weight(1f)
                )
                StatsWidget(
                    title = "Pending",
                    value = data.pendingIssues.toString(),
                    icon = Icons.Filled.Schedule,
                    iconTint = RoadWatchTheme.colors.warning,
                    modifier = Modifier.weight(1f)
                )
                StatsWidget(
                    title = "Avg Resolution",
                    value = "${data.avgResolutionDays} Days",
                    icon = Icons.Filled.Timer,
                    iconTint = RoadWatchTheme.colors.info,
                    modifier = Modifier.weight(1f)
                )
                StatsWidget(
                    title = "Budget Utilized",
                    value = "${data.budgetUtilizedPercent}%",
                    icon = Icons.Filled.AccountBalance,
                    iconTint = RoadWatchTheme.colors.primary,
                    modifier = Modifier.weight(1f)
                )
                StatsWidget(
                    title = "Contractors",
                    value = "${data.activeContractors} Teams",
                    icon = Icons.Filled.Groups,
                    iconTint = RoadWatchTheme.colors.info,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            // Chart 1: Complaint Trends
            ChartCard(
                title = "Complaint Trends (Yearly)",
                subtitle = "Reported vs Resolved issues over time"
            ) {
                ComplaintTrendsChart(data.complaintTrendReported, data.complaintTrendResolved)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            // Chart 2: Budget Utilization
            ChartCard(
                title = "Budget Utilization",
                subtitle = "Allocated vs Spent budget by month"
            ) {
                BudgetUtilizationChart(data.budgetData)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            // Chart 3: Issues by City
            ChartCard(
                title = "Issues by City",
                subtitle = "Distribution of reports by area"
            ) {
                IssuesByCityChart(data.areaDamage)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            // Chart 4: Resolution Rate
            ChartCard(
                title = "Resolution Rate",
                subtitle = "Overall resolution percentage over time"
            ) {
                ResolutionRateChart(data.complaintTrendReported, data.complaintTrendResolved)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            // Key Insights
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = RoadWatchTheme.colors.primary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                color = RoadWatchTheme.colors.primary.copy(alpha = 0.05f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Key Insights",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoadWatchTheme.colors.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        InsightItem("Average Resolution Time", "${data.avgResolutionDays} Days")
                        InsightItem("Budget Efficiency", "${data.budgetUtilizedPercent}% Utilized")
                        InsightItem("Active Contractors", "${data.activeContractors} Teams")
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ChartCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = RoadWatchTheme.colors.surface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = RoadWatchTheme.colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textSecondary)
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun InsightItem(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = RoadWatchTheme.colors.textSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = RoadWatchTheme.colors.textPrimary)
    }
}

@Composable
fun ComplaintTrendsChart(reported: Map<String, Int>, resolved: Map<String, Int>) {
    val months = reported.keys.toList()
    if (months.isEmpty()) return

    val maxVal = (reported.values + resolved.values).maxOrNull()?.toFloat() ?: 1f
    
    Canvas(modifier = Modifier
        .fillMaxWidth()
        .height(200.dp)) {
        val w = size.width
        val h = size.height
        val stepX = w / (months.size - 1).coerceAtLeast(1)
        
        val redColor = Color(0xFFEF4444)
        val greenColor = Color(0xFF22C55E)

        val reportPath = Path()
        val resolvePath = Path()

        months.forEachIndexed { i, month ->
            val x = i * stepX
            val rY = h - (reported[month] ?: 0) * h / maxVal
            val sY = h - (resolved[month] ?: 0) * h / maxVal

            if (i == 0) {
                reportPath.moveTo(x, rY)
                resolvePath.moveTo(x, sY)
            } else {
                reportPath.lineTo(x, rY)
                resolvePath.lineTo(x, sY)
            }
            
            drawCircle(color = redColor, radius = 6f, center = Offset(x, rY))
            drawCircle(color = greenColor, radius = 6f, center = Offset(x, sY))
        }

        drawPath(path = reportPath, color = redColor, style = Stroke(width = 4f))
        drawPath(path = resolvePath, color = greenColor, style = Stroke(width = 4f))
    }
}

@Composable
fun BudgetUtilizationChart(budgetData: List<com.roadwatch.nativeapp.data.model.SpendingRecord>) {
    if (budgetData.isEmpty()) return

    val maxVal = budgetData.maxOfOrNull { maxOf(it.allocated, it.spent) }?.toFloat() ?: 1f

    Canvas(modifier = Modifier
        .fillMaxWidth()
        .height(200.dp)) {
        val w = size.width
        val h = size.height
        val stepX = w / budgetData.size
        
        val blueColor = Color(0xFF3B82F6)
        val orangeColor = Color(0xFFF97316)

        budgetData.forEachIndexed { i, record ->
            val x = i * stepX + (stepX * 0.2f)
            
            val allocatedHeight = (record.allocated.toFloat() / maxVal) * h
            val spentHeight = (record.spent.toFloat() / maxVal) * h
            
            val barWidth = stepX * 0.3f
            
            drawRoundRect(
                color = blueColor,
                topLeft = Offset(x, h - allocatedHeight),
                size = Size(barWidth, allocatedHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )
            
            drawRoundRect(
                color = orangeColor,
                topLeft = Offset(x + barWidth + 4f, h - spentHeight),
                size = Size(barWidth, spentHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }
}

@Composable
fun IssuesByCityChart(areaDamage: Map<String, Int>) {
    val total = areaDamage.values.sum().toFloat()
    if (total == 0f) return

    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(150.dp)) {
            var startAngle = 0f
            val colors = listOf(
                Color(0xFFF97316),
                Color(0xFF3B82F6),
                Color(0xFF22C55E),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899),
                Color(0xFFEAB308)
            )
            
            val paddingAngle = 2f

            areaDamage.entries.forEachIndexed { i, entry ->
                val sweepAngle = (entry.value / total) * 360f - paddingAngle
                if (sweepAngle > 0) {
                    drawArc(
                        color = colors[i % colors.size],
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = 60f, cap = StrokeCap.Butt)
                    )
                }
                startAngle += sweepAngle + paddingAngle
            }
        }
    }
}

@Composable
fun ResolutionRateChart(reported: Map<String, Int>, resolved: Map<String, Int>) {
    val months = reported.keys.toList()
    if (months.isEmpty()) return

    Canvas(modifier = Modifier
        .fillMaxWidth()
        .height(200.dp)) {
        val w = size.width
        val h = size.height
        val stepX = w / (months.size - 1).coerceAtLeast(1)
        
        val greenColor = Color(0xFF22C55E)
        
        val linePath = Path()
        val fillPath = Path()

        months.forEachIndexed { i, month ->
            val x = i * stepX
            val rep = reported[month] ?: 1
            val res = resolved[month] ?: 0
            val rate = if (rep > 0) res.toFloat() / rep.toFloat() else 0f
            
            // map 0-1 to h-0
            val y = h - (rate * h)
            
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            
            if (i == months.size - 1) {
                fillPath.lineTo(x, h)
                fillPath.close()
            }
        }

        val gradient = Brush.verticalGradient(
            colors = listOf(greenColor.copy(alpha = 0.5f), Color.Transparent),
            startY = 0f,
            endY = h
        )

        drawPath(path = fillPath, brush = gradient)
        drawPath(path = linePath, color = greenColor, style = Stroke(width = 4f))
    }
}
