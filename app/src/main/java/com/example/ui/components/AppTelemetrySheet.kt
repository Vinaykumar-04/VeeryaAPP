package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.VeeryaTheme

/**
 * Hidden 7-tap Easter egg sheet surfacing compact App Telemetry & Build Info.
 * Uses strictly VeeryaTheme.colors tokens with zero hardcoded hex literals.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTelemetrySheet(
    weightUnit: String,
    themeMode: String,
    quoteTone: String,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = vc.surfaceElevated,
        modifier = Modifier.testTag("app_telemetry_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "SYSTEM TELEMETRY",
                style = MaterialTheme.typography.labelSmall,
                color = vc.accent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "App Telemetry & Build Info",
                style = MaterialTheme.typography.titleLarge,
                color = vc.foreground,
                fontWeight = FontWeight.Bold
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(vc.background)
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryRow("Version Name", BuildConfig.VERSION_NAME)
                TelemetryRow("Version Code", BuildConfig.VERSION_CODE.toString())
                TelemetryRow("TrainDatabase Version", "1")
                TelemetryRow("VeeryaCoreDatabase Version", "1")
                TelemetryRow("Weight Unit", weightUnit.uppercase())
                TelemetryRow("Theme Mode", themeMode.replaceFirstChar { it.uppercase() })
                TelemetryRow("Quote Tone", quoteTone.replaceFirstChar { it.uppercase() })
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = vc.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = vc.foreground,
            fontWeight = FontWeight.SemiBold
        )
    }
}
