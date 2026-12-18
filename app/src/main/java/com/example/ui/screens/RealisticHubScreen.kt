package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfileEntity
import com.example.data.RealisticProgressEntity
import com.example.domain.HeliosSystem
import com.example.domain.RealisticBodyId
import com.example.ui.components.InstrumentCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StarRow
import com.example.ui.components.TelemetryTag
import com.example.ui.theme.ApolloBone
import com.example.ui.theme.InternationalOrange
import com.example.ui.theme.MutedTelemetry
import com.example.ui.theme.NominalMint
import com.example.ui.theme.PanelCharcoal
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VoidSlate
import com.example.ui.theme.VoidSlateDeep

@Composable
fun RealisticHubScreen(
    profile: PlayerProfileEntity,
    progress: List<RealisticProgressEntity>,
    onBack: () -> Unit,
    onStartContract: (Int) -> Unit,
    onStartSandbox: (RealisticBodyId, Boolean, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedSandboxBody by remember { mutableStateOf(RealisticBodyId.TERRA) }
    var spawnInOrbit by remember { mutableStateOf(true) }
    var infiniteFuel by remember { mutableStateOf(false) }

    val progressMap = remember(progress) { progress.associateBy { it.contractId } }
    val clearedCount = progress.count { it.completed }
    val totalStars = progress.sumOf { it.bestStars }
    val sandboxBodies = remember {
        listOf(
            RealisticBodyId.TERRA,
            RealisticBodyId.LUNA,
            RealisticBodyId.ARES,
            RealisticBodyId.PHOBOS,
            RealisticBodyId.VESTA
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidSlateDeep, VoidSlate, Color(0xFF0E1A2C))))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp)
                .align(Alignment.TopCenter)
        ) {
            ScreenHeader(
                code = "HELIOS-4 // N-BODY",
                title = "REALISTIC ORBIT",
                credits = profile.credits,
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Free-Flight Sandbox Card
                item {
                    InstrumentCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = TelemetryCyan.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Public, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(20.dp))
                                    Text("FREE-FLIGHT SANDBOX", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ApolloBone)
                                }
                                TelemetryTag("OPEN SYSTEM", NominalMint)
                            }
                            Text(
                                "Experiment freely with full 6-body Newtonian gravity, orbiting moons, 1×–50× time warp, and Prograde/Retrograde SAS.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedTelemetry
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(sandboxBodies) { bid ->
                                    val sel = selectedSandboxBody == bid
                                    FilterChip(
                                        selected = sel,
                                        onClick = { selectedSandboxBody = bid },
                                        label = { Text(bid.displayName, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = VoidSlate,
                                            labelColor = MutedTelemetry,
                                            selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
                                            selectedLabelColor = ApolloBone
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Start in Orbit", style = MaterialTheme.typography.titleMedium, color = ApolloBone)
                                    Text("Off = start landed on surface pad", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                                }
                                Switch(
                                    checked = spawnInOrbit,
                                    onCheckedChange = { spawnInOrbit = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = TelemetryCyan)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Infinite Fuel", style = MaterialTheme.typography.titleMedium, color = ApolloBone)
                                    Text("Practice transfers & gravity assists freely", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                                }
                                Switch(
                                    checked = infiniteFuel,
                                    onCheckedChange = { infiniteFuel = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = NominalMint)
                                )
                            }
                            Button(
                                onClick = { onStartSandbox(selectedSandboxBody, spawnInOrbit, infiniteFuel) },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("launch_sandbox_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan, contentColor = VoidSlateDeep)
                            ) {
                                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("LAUNCH SANDBOX", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Contracts Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ORBITAL CONTRACTS", style = MaterialTheme.typography.labelMedium, color = SignalAmber)
                        TelemetryTag("$clearedCount / 8 • $totalStars ★", SignalAmber)
                    }
                }

                items(HeliosSystem.contracts) { contract ->
                    val prog = progressMap[contract.id]
                    val unlocked = prog?.unlocked ?: (contract.id == 1)
                    val stars = prog?.bestStars ?: 0

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = unlocked) { onStartContract(contract.id) }
                            .testTag("realistic_contract_${contract.id}"),
                        color = if (unlocked) PanelCharcoal else VoidSlate.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                !unlocked -> PanelOutline.copy(alpha = 0.45f)
                                stars == 3 -> SignalAmber.copy(alpha = 0.6f)
                                prog?.completed == true -> NominalMint.copy(alpha = 0.5f)
                                else -> TelemetryCyan.copy(alpha = 0.4f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TelemetryTag(contract.code, if (unlocked) TelemetryCyan else MutedTelemetry)
                                    TelemetryTag(
                                        contract.difficultyLabel,
                                        when (contract.difficultyLabel) {
                                            "CADET" -> NominalMint
                                            "PILOT" -> TelemetryCyan
                                            "VETERAN" -> SignalAmber
                                            else -> InternationalOrange
                                        }
                                    )
                                }
                                if (!unlocked) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedTelemetry.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                                } else {
                                    StarRow(earned = stars, starSize = 16)
                                }
                            }
                            Text(
                                text = contract.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) ApolloBone else MutedTelemetry.copy(alpha = 0.5f)
                            )
                            Text(
                                text = contract.briefing,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedTelemetry.copy(alpha = if (unlocked) 1f else 0.45f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TARGET: ${contract.targetBodyId.displayName.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) NominalMint else MutedTelemetry.copy(alpha = 0.4f)
                                )
                                Text(
                                    text = "+${contract.creditReward} CR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (unlocked) SignalAmber else MutedTelemetry.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }
}
