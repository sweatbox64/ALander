package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RealisticProgressEntity
import com.example.domain.CampaignGenerator
import com.example.ui.components.CreditsPill
import com.example.ui.components.InstrumentCard
import com.example.ui.components.StatusDot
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
fun FlightDeckScreen(
    profile: PlayerProfileEntity,
    levels: List<LevelProgressEntity>,
    realisticProgress: List<RealisticProgressEntity> = emptyList(),
    onContinueMission: (Int) -> Unit,
    onOpenAtlas: () -> Unit,
    onOpenEndless: () -> Unit,
    onOpenRealistic: () -> Unit = {},
    onOpenHangar: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val realisticCleared = realisticProgress.count { it.completed }
    val completedCount = levels.count { it.primaryCompleted }
    val totalStars = levels.sumOf { it.bestStars }
    val nextLevelNum = levels
        .firstOrNull { it.unlocked && !it.primaryCompleted }?.levelNumber
        ?: profile.lastPlayedLevel.coerceIn(1, 50)
    val nextMissionPreview = CampaignGenerator.generateCampaignLevel(nextLevelNum)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VoidSlateDeep, VoidSlate, Color(0xFF10192A))
                )
            )
    ) {
        // Subtle top orbital hero artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .align(Alignment.TopCenter)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_orbital_1797609747556),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to VoidSlateDeep.copy(alpha = 0.55f),
                            0.55f to VoidSlate.copy(alpha = 0.25f),
                            1f to VoidSlate
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusDot(color = NominalMint)
                    Text(
                        text = "ORB-TELEMETRY // NOMINAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApolloBone.copy(alpha = 0.85f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreditsPill(credits = profile.credits)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = ApolloBone
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(104.dp))

            // Brand Title Block
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TelemetryTag(label = "MK-IV DESCENT PROGRAM • 50 MISSIONS", color = TelemetryCyan)
                Text(
                    text = "APOGEE\nLANDER",
                    style = MaterialTheme.typography.displayLarge,
                    color = ApolloBone
                )
                Text(
                    text = "Precision touchdown across asteroids, moons, and hostile worlds.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedTelemetry
                )
            }

            // Primary Continue CTA Card
            InstrumentCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = InternationalOrange.copy(alpha = 0.55f),
                containerColor = PanelCharcoal.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEXT SORTIE • ${nextMissionPreview.sector.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InternationalOrange
                            )
                            Text(
                                text = "M${nextLevelNum.toString().padStart(2, '0')} — ${nextMissionPreview.title}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ApolloBone
                            )
                            Text(
                                text = "${nextMissionPreview.sector.name} • ${nextMissionPreview.gravityLabel} • ${
                                    if (nextMissionPreview.mode.name == "RADIAL_BODY") "360° Radial" else "Terrain"
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedTelemetry
                            )
                        }
                    }

                    Button(
                        onClick = { onContinueMission(nextLevelNum) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_mission_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InternationalOrange,
                            contentColor = ApolloBone
                        )
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.label_continue),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Campaign Telemetry Strip
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("MISSIONS", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                            Text(
                                "$completedCount / 50",
                                style = MaterialTheme.typography.titleLarge,
                                color = ApolloBone
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("STARS", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                Text(
                                    "$totalStars / 150",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SignalAmber
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("BEST ENDLESS", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                            Text(
                                "DROP ${profile.bestEndlessStreak}",
                                style = MaterialTheme.typography.titleLarge,
                                color = TelemetryCyan
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (completedCount / 50f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = NominalMint,
                        trackColor = VoidSlate
                    )
                }
            }

            // Secondary Action Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeckNavTile(
                    icon = Icons.Filled.Explore,
                    code = "5 SECTORS",
                    title = stringResource(R.string.label_atlas),
                    subtitle = "50 missions & replays",
                    accent = TelemetryCyan,
                    modifier = Modifier.weight(1f).testTag("open_atlas_button"),
                    onClick = onOpenAtlas
                )
                DeckNavTile(
                    icon = Icons.Filled.AllInclusive,
                    code = "PROCEDURAL",
                    title = stringResource(R.string.label_endless),
                    subtitle = "Infinite streak runs",
                    accent = NominalMint,
                    modifier = Modifier.weight(1f).testTag("open_endless_button"),
                    onClick = onOpenEndless
                )
            }

            DeckNavBanner(
                icon = Icons.Filled.Public,
                title = "REALISTIC N-BODY ORBIT",
                subtitle = "Helios-4 system • 6 orbiting bodies • 1×–50× warp ($realisticCleared/8 contracts)",
                accent = TelemetryCyan,
                onClick = onOpenRealistic,
                modifier = Modifier.fillMaxWidth().testTag("open_realistic_button")
            )

            DeckNavBanner(
                icon = Icons.Filled.Build,
                title = stringResource(R.string.label_hangar),
                subtitle = "Upgrade thrusters, fuel tanks, landing struts, gyro & liveries",
                accent = SignalAmber,
                onClick = onOpenHangar,
                modifier = Modifier.fillMaxWidth().testTag("open_hangar_button")
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DeckNavTile(
    icon: ImageVector,
    code: String,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = PanelCharcoal,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PanelOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Text(code, style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ApolloBone
                )
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedTelemetry)
            }
        }
    }
}

@Composable
private fun DeckNavBanner(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = PanelElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ApolloBone
                )
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedTelemetry)
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent
            )
        }
    }
}
