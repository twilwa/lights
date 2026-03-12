// ABOUTME: Defines the shared Material 3 theme and reusable visual tokens for HouseLights.
// ABOUTME: Provides a coherent Compose look and feel for the app's demo and provider-backed screens.
package com.yikes.houselights.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

private val LightScheme = lightColorScheme(
    primary = Color(0xFF22577A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0ECFF),
    onPrimaryContainer = Color(0xFF001E2F),
    secondary = Color(0xFF5C6B73),
    onSecondary = Color.White,
    tertiary = Color(0xFFB8752B),
    onTertiary = Color.White,
    surface = Color(0xFFF8FAFC),
    background = Color(0xFFF2F5F7),
    error = Color(0xFFB3261E),
)

private val DarkLightScheme = darkColorScheme(
    primary = Color(0xFF8ED1FC),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF004B71),
    onPrimaryContainer = Color(0xFFD0ECFF),
    secondary = Color(0xFFC0CCD2),
    onSecondary = Color(0xFF2D373C),
    tertiary = Color(0xFFFFB86D),
    onTertiary = Color(0xFF5E3A00),
)

@Composable
fun HouseLightsTheme(
    content: @Composable () -> Unit,
) {
    val colorScheme = if (LocalInspectionMode.current) {
        LightScheme
    } else {
        LightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}

object HouseLightsSpacing {
    val screen = 20.dp
    val section = 16.dp
    val item = 12.dp
    val compact = 8.dp
}

@Composable
fun HouseLightsSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(HouseLightsSpacing.section),
            verticalArrangement = Arrangement.spacedBy(HouseLightsSpacing.item),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            content()
        }
    }
}

val HouseLightsScreenPadding = PaddingValues(HouseLightsSpacing.screen)
