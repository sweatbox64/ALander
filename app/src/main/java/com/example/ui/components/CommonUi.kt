package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.ApolloBone
import com.example.ui.theme.CriticalCoral
import com.example.ui.theme.InternationalOrange
import com.example.ui.theme.MutedTelemetry
import com.example.ui.theme.NominalMint
import com.example.ui.theme.PanelCharcoal
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VoidSlate

@Composable
fun InstrumentCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PanelCharcoal,
    borderColor: Color = PanelOutline,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun CreditsPill(credits: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.testTag("credits_pill"),
        color = PanelElevated,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Hexagon,
                contentDescription = stringResource(R.string.cd_credits),
                tint = SignalAmber,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = credits.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = ApolloBone
            )
        }
    }
}

@Composable
fun StarRow(earned: Int, total: Int = 3, starSize: Int = 16) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..total) {
            val isLit = i <= earned
            Icon(
                imageVector = if (isLit) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (isLit) SignalAmber else PanelOutline,
                modifier = Modifier.size(starSize.dp)
            )
        }
    }
}

@Composable
fun ScreenHeader(
    code: String,
    title: String,
    credits: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("header_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = ApolloBone
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = code,
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryCyan
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = ApolloBone
            )
        }
        CreditsPill(credits = credits)
    }
}

@Composable
fun TelemetryTag(
    label: String,
    color: Color = TelemetryCyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightManualSettingsSheet(
    profile: PlayerProfileEntity,
    onDismiss: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleTrajectory: (Boolean) -> Unit,
    onToggleLeftHanded: (Boolean) -> Unit,
    onResetProgress: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PanelCharcoal,
        contentColor = ApolloBone
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SYS // CONFIG",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryCyan
                    )
                    Text(
                        text = stringResource(R.string.label_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ApolloBone
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedTelemetry)
                }
            }

            HorizontalDivider(color = PanelOutline)

            SettingSwitchRow(
                title = "Flight Audio SFX",
                subtitle = "Synthesized thruster rumble & telemetry chimes",
                checked = profile.soundEnabled,
                onCheckedChange = onToggleSound,
                tag = "setting_sound"
            )
            SettingSwitchRow(
                title = "Haptic Feedback",
                subtitle = "Tactile ticks on pickup, scrapes, and touchdown",
                checked = profile.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                tag = "setting_haptics"
            )
            SettingSwitchRow(
                title = "Trajectory Arc",
                subtitle = "Projected gravity path ahead of craft",
                checked = profile.showTrajectory,
                onCheckedChange = onToggleTrajectory,
                tag = "setting_trajectory"
            )
            SettingSwitchRow(
                title = "Flip Control Deck",
                subtitle = "Place thrust on left, rotation on right",
                checked = profile.leftHandedControls,
                onCheckedChange = onToggleLeftHanded,
                tag = "setting_handedness"
            )

            HorizontalDivider(color = PanelOutline)

            // Quick Flight Manual reference
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidSlate, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("TOUCHDOWN CHECKLIST", style = MaterialTheme.typography.labelMedium, color = SignalAmber)
                Text(
                    "• Keep pad beacon CYAN (low speed + upright relative to pad normal).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTelemetry
                )
                Text(
                    "• On radial asteroids & moons, gravity pulls toward center—orbit gently.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTelemetry
                )
                Text(
                    "• Upgrade Hull & Auto-Level Assist in the Hangar for harsher sectors.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTelemetry
                )
            }

            Spacer(Modifier.height(4.dp))

            TextButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("reset_progress_button")
            ) {
                Text(
                    text = "RESET ALL LOCAL PROGRESS",
                    style = MaterialTheme.typography.labelLarge,
                    color = CriticalCoral
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = PanelElevated,
            title = { Text(stringResource(R.string.reset_confirm_title), color = ApolloBone) },
            text = { Text(stringResource(R.string.reset_confirm_body), color = MutedTelemetry) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CriticalCoral, contentColor = VoidSlate)
                ) {
                    Text("RESET", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("CANCEL", color = ApolloBone)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ApolloBone)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedTelemetry)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ApolloBone,
                checkedTrackColor = InternationalOrange,
                uncheckedThumbColor = MutedTelemetry,
                uncheckedTrackColor = VoidSlate
            )
        )
    }
}

@Composable
fun StatusDot(color: Color, sizeDp: Int = 8) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .background(color, CircleShape)
    )
}

@Composable
fun NominalPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = InternationalOrange
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = ApolloBone
        )
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
