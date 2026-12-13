package com.roadwatch.nativeapp.ui.dashboard

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import com.roadwatch.nativeapp.utils.formatDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailSheet(
    report: Report,
    onDismiss: () -> Unit
) {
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
                text = report.title,
                style = MaterialTheme.typography.titleLarge,
                color = RoadWatchTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val severityColor = when (report.severity.lowercase(Locale.ROOT)) {
                    "critical" -> RoadWatchTheme.colors.danger
                    "moderate" -> RoadWatchTheme.colors.warning
                    "low" -> RoadWatchTheme.colors.success
                    else -> RoadWatchTheme.colors.info
                }
                StatusBadge(text = report.severity.uppercase(Locale.ROOT), backgroundColor = severityColor, textColor = severityColor)
                
                val statusColor = when (report.status.lowercase(Locale.ROOT)) {
                    "pending" -> RoadWatchTheme.colors.danger
                    "in_progress" -> RoadWatchTheme.colors.warning
                    "resolved" -> RoadWatchTheme.colors.success
                    else -> RoadWatchTheme.colors.info
                }
                StatusBadge(text = report.status.uppercase(Locale.ROOT), backgroundColor = statusColor, textColor = statusColor)
            }
            
            if (report.image.isNotEmpty()) {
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                } else {
                    AsyncImage(
                        model = report.image,
                        contentDescription = "Report Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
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
                    modifier = Modifier.padding(16.dp)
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
