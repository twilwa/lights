// ABOUTME: Provides shared app-level Compose widgets and view-state helpers used across HouseLights screens.
// ABOUTME: Centralizes status chips, empty states, and light summaries so feature files stay focused on behavior.
package com.yikes.houselights.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yikes.houselights.core.data.repository.ProviderStatus
import com.yikes.houselights.core.designsystem.HouseLightsSpacing
import com.yikes.houselights.core.model.ConnectivityStatus
import com.yikes.houselights.core.model.LightDevice

@Composable
fun ProviderAvailabilityPill(
    status: ProviderStatus?,
    modifier: Modifier = Modifier,
) {
    val label = when {
        status == null -> "Checking provider"
        status.availability.isOperational -> "Ready"
        status.availability.isConfigured -> "Needs attention"
        else -> "Not configured"
    }
    val containerColor = when {
        status == null -> MaterialTheme.colorScheme.secondaryContainer
        status.availability.isOperational -> Color(0xFFD5F2DF)
        else -> Color(0xFFFFE0D6)
    }
    val contentColor = when {
        status == null -> MaterialTheme.colorScheme.onSecondaryContainer
        status.availability.isOperational -> Color(0xFF134E2D)
        else -> Color(0xFF7A271A)
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun LightRow(
    light: LightDevice,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val clickableModifier = if (onClick == null) {
        modifier
    } else {
        modifier.clickable(onClick = onClick)
    }

    Card(
        modifier = clickableModifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HouseLightsSpacing.item),
            horizontalArrangement = Arrangement.spacedBy(HouseLightsSpacing.item),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(light.connectivityColor()),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = light.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildLightSummary(light),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier.padding(HouseLightsSpacing.section),
            verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.compact),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun buildLightSummary(light: LightDevice): String {
    val power = when (light.state.isOn) {
        true -> "On"
        false -> "Off"
        null -> "Unknown power"
    }
    val brightness = light.state.brightnessPercent?.let { "$it%" }
    val connectivity = when (light.state.connectivity) {
        ConnectivityStatus.ONLINE -> "Online"
        ConnectivityStatus.OFFLINE -> "Offline"
        ConnectivityStatus.DEGRADED -> "Degraded"
        ConnectivityStatus.UNKNOWN -> "Unknown"
    }

    return listOfNotNull(power, brightness, connectivity).joinToString(" • ")
}

private fun LightDevice.connectivityColor(): Color =
    when (state.connectivity) {
        ConnectivityStatus.ONLINE -> Color(0xFF2D8C4A)
        ConnectivityStatus.OFFLINE -> Color(0xFFB3261E)
        ConnectivityStatus.DEGRADED -> Color(0xFFC27A00)
        ConnectivityStatus.UNKNOWN -> Color(0xFF8A9199)
    }
