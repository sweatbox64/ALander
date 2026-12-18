package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EndlessRunEntity
import com.example.data.PlayerProfileEntity
import com.example.ui.components.InstrumentCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.TelemetryTag
import com.example.ui.theme.ApolloBone
import com.example.ui.theme.InternationalOrange
import com.example.ui.theme.MutedTelemetry
import com.example.ui.theme.NominalMint
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VoidSlate
import com.example.ui.theme.VoidSlateDeep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EndlessScreen(
    profile: PlayerProfileEntity,
    runs: List<EndlessRunEntity>,
    onBack: () -> Unit,
    onLaunchEndless: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidSlateDeep, VoidSlate, PanelElevated.copy(alpha = 0.4f))))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            ScreenHeader(
                code = "MODE // PROCEDURAL",
                title = stringResource(R.string.label_endless),
                credits = profile.credits,
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Hero card
                item {
                    InstrumentCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = NominalMint.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AllInclusive, contentDescription = null, tint = NominalMint, modifier = Modifier.size(22.dp))
                                TelemetryTag(label = "MIXED TERRAIN & RADIAL", color = NominalMint)
                            }
                            Text(
                                text = "Infinite Procedural Descent",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ApolloBone
                            )
                            Text(
                                text = "Each touchdown drops you straight onto a newly generated asteroid, moon, or planet with fresh bonus objectives, escalating hazards, fuel carryover, and streak credit multipliers.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedTelemetry
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatPillBox("BEST STREAK", "${profile.bestEndlessStreak}", NominalMint, Modifier.weight(1f))
                                StatPillBox("HIGH SCORE", "${profile.bestEndlessScore}", SignalAmber, Modifier.weight(1f))
                            }
                            Button(
                                onClick = onLaunchEndless,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("launch_endless_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InternationalOrange,
                                    contentColor = ApolloBone
                                )
                            ) {
                                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("START ENDLESS RUN", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                item {
                    Text(
                        "FLIGHT LOG // TOP 10 RUNS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                if (runs.isEmpty()) {
                    item {
                        InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = MutedTelemetry.copy(alpha = 0.55f),
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = stringResource(R.string.empty_endless_runs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedTelemetry,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(runs) { index, run ->
                        val dateText = SimpleDateFormat("MMM d", Locale.US).format(Date(run.timestampMs))
                        InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (index == 0) SignalAmber else TelemetryCyan
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${run.totalScore} PTS",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ApolloBone
                                    )
                                    Text(
                                        text = "Streak ${run.streakReached} • Tier ${run.highestTier} • $dateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedTelemetry
                                    )
                                }
                                TelemetryTag(
                                    label = run.bestLandingGrade.substringBefore(" "),
                                    color = NominalMint
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun StatPillBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(VoidSlate, RoundedCornerShape(10.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
    }
}
