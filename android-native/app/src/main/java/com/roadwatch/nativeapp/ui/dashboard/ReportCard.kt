package com.roadwatch.nativeapp.ui.dashboard

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import com.roadwatch.nativeapp.utils.formatRelativeTime

@Composable
fun ReportCard(
    report: Report,
    onUpvote: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOwnReport: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = RoadWatchTheme.colors.surface,
        border = BorderStroke(1.dp, RoadWatchTheme.colors.border)
    ) {
        Column {
            // Top: Image section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(RoadWatchTheme.colors.elevated)
            ) {
                if (report.image.startsWith("http") || report.image.startsWith("data:image")) {
                    if (report.image.startsWith("data:image")) {
                        val base64String = report.image.substringAfter(",")
                        val bitmap = try {
                            val imageBytes = Base64.decode(base64String, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                        } catch (e: Exception) {
                            null
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Report Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        AsyncImage(
                            model = report.image,
                            contentDescription = "Report Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "No Photo",
                            modifier = Modifier.size(32.dp),
                            tint = RoadWatchTheme.colors.textMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Photo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoadWatchTheme.colors.textMuted
                        )
                    }
                }

                // Absolute overlay at top-start
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val severityColor = when (report.severity.lowercase()) {
                        "critical" -> RoadWatchTheme.colors.danger
                        "moderate" -> RoadWatchTheme.colors.warning
                        "low" -> RoadWatchTheme.colors.success
                        else -> RoadWatchTheme.colors.danger
                    }
                    SeverityBadge(text = report.severity, color = severityColor)

                    val statusColor = when (report.status.lowercase()) {
                        "pending" -> RoadWatchTheme.colors.danger
                        "in_progress" -> RoadWatchTheme.colors.warning
                        "awaiting_approval" -> RoadWatchTheme.colors.info
                        "resolved" -> RoadWatchTheme.colors.success
                        else -> RoadWatchTheme.colors.danger
                    }
                    SeverityBadge(text = report.status.replace("_", " "), color = statusColor)

                    if (report.verifiedByReporter) {
                        SeverityBadge(text = "Verified", color = RoadWatchTheme.colors.success)
                    }
                }

                if (!report.resolutionImage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "Repair Proof",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Body
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoadWatchTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text(
                    text = report.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = RoadWatchTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Meta rows
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "Location",
                        modifier = Modifier.size(14.dp),
                        tint = RoadWatchTheme.colors.textMuted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${report.area}, ${report.city}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoadWatchTheme.colors.textMuted
                    )
                }

                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Date",
                        modifier = Modifier.size(14.dp),
                        tint = RoadWatchTheme.colors.textMuted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatRelativeTime(report.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = RoadWatchTheme.colors.textMuted
                    )
                }
            }

            // Footer
            HorizontalDivider(color = RoadWatchTheme.colors.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(RoadWatchTheme.colors.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Reporter",
                            modifier = Modifier.size(12.dp),
                            tint = RoadWatchTheme.colors.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = report.reporter,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoadWatchTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isOwnReport) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = RoadWatchTheme.colors.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "You",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoadWatchTheme.colors.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Right
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUpvote,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ThumbUp,
                            contentDescription = "Upvote",
                            modifier = Modifier.size(14.dp),
                            tint = RoadWatchTheme.colors.textMuted
                        )
                    }
                    Text(
                        text = "${report.upvotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoadWatchTheme.colors.textMuted,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SeverityBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Text(
            text = text.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
