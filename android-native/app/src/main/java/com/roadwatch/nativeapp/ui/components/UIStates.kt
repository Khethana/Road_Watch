package com.roadwatch.nativeapp.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme

/**
 * Empty state matching web app's EmptyState.tsx:
 * Centered icon + title + description + optional action button
 */
@Composable
fun EmptyState(
    icon: ImageVector = Icons.Outlined.Inbox,
    title: String = "No data found",
    description: String = "There's nothing to display here yet.",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = RoadWatchTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)
                .defaultMinSize(minHeight = 300.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = colors.elevated
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = colors.textMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, colors.primary)
                ) {
                    Text(actionLabel, color = colors.primary)
                }
            }
        }
    }
}

/**
 * Error state matching web app's ErrorState.tsx:
 * Red-tinted container with error icon + message + retry button
 */
@Composable
fun ErrorState(
    title: String = "Something went wrong",
    description: String = "An unexpected error occurred. Please try again.",
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = RoadWatchTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.danger.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)
                .defaultMinSize(minHeight = 300.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = colors.danger
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, colors.primary)
                ) {
                    Text("Try again", color = colors.primary)
                }
            }
        }
    }
}

/**
 * Shimmer skeleton loader matching web app's SkeletonLoader.tsx.
 * Uses the theme's elevated color for the shimmer gradient.
 */
@Composable
fun SkeletonLoader(modifier: Modifier = Modifier) {
    val colors = RoadWatchTheme.colors
    val shimmerColors = listOf(
        colors.elevated.copy(alpha = 0.6f),
        colors.elevated.copy(alpha = 0.2f),
        colors.elevated.copy(alpha = 0.6f),
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslation"
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset.Zero,
        end = Offset(x = translateAnim.value, y = translateAnim.value)
    )

    Spacer(
        modifier = modifier
            .background(brush = brush, shape = RoundedCornerShape(12.dp))
    )
}

/**
 * Stat skeleton placeholder for dashboard loading state.
 * Shows 4 shimmer cards in a 2x2 grid.
 */
@Composable
fun StatSkeletonRow(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonLoader(modifier = Modifier.weight(1f).height(100.dp))
            SkeletonLoader(modifier = Modifier.weight(1f).height(100.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonLoader(modifier = Modifier.weight(1f).height(100.dp))
            SkeletonLoader(modifier = Modifier.weight(1f).height(100.dp))
        }
    }
}
