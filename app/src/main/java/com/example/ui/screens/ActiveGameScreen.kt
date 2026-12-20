package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.domain.ActiveControls
import com.example.domain.ActiveGameState
import com.example.domain.GamePhase
import com.example.domain.LandingGrade
import com.example.ui.components.InstrumentCard
import com.example.ui.components.StarRow
import com.example.ui.components.TelemetryTag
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
fun ActiveGameScreen(
    gameState: ActiveGameState,
    profile: PlayerProfileEntity,
    onStepFrame: (Float) -> Unit,
    onControlsChanged: (ActiveControls) -> Unit,
    onBeginFlying: () -> Unit,
    onTogglePause: () -> Unit,
    onRetry: () -> Unit,
    onNextMission: () -> Unit,
    onNextEndlessDrop: () -> Unit,
    onOpenHangar: () -> Unit,
    onReturnToAtlas: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        when (gameState.phase) {
            GamePhase.FLYING -> onTogglePause()
            GamePhase.PAUSED -> onTogglePause()
            else -> onBack()
        }
    }

    var animTime by remember { mutableFloatStateOf(0f) }
    var rotateLeft by remember { mutableStateOf(false) }
    var rotateRight by remember { mutableStateOf(false) }
    var thrust by remember { mutableStateOf(false) }
    var stabilize by remember { mutableStateOf(false) }

    // Reset active button holds whenever not flying
    LaunchedEffect(gameState.phase) {
        if (gameState.phase != GamePhase.FLYING) {
            rotateLeft = false
            rotateRight = false
            thrust = false
            stabilize = false
            onControlsChanged(ActiveControls())
        }
    }

    LaunchedEffect(rotateLeft, rotateRight, thrust, stabilize) {
        onControlsChanged(
            ActiveControls(
                rotateLeft = rotateLeft,
                rotateRight = rotateRight,
                thrust = thrust,
                stabilize = stabilize
            )
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            onControlsChanged(ActiveControls())
        }
    }

    val stepCallback by rememberUpdatedState(onStepFrame)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 1f / 60f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                animTime += dt
                stepCallback(dt)
            }
        }
    }

    val fuelPct = ((gameState.fuel / gameState.maxFuel) * 100f).toInt().coerceIn(0, 100)
    val hullPct = ((gameState.hull / gameState.maxHull) * 100f).toInt().coerceIn(0, 100)
    val readyColor = when (gameState.nearestPadReadyState) {
        1 -> TelemetryCyan
        2 -> SignalAmber
        else -> CriticalCoral
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidSlate)) {
        // Full-bleed live physics Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            renderFlightWorld(state = gameState, profile = profile, animTimeSec = animTime)
        }

        // Top Telemetry HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left Telemetry Readout Pod
                Surface(
                    color = VoidSlate.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PanelOutline.copy(alpha = 0.8f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryCell("ALT", "${gameState.altitude.toInt()}m", ApolloBone)
                        TelemetryCell("SPD", "${gameState.totalSpeed.toInt()}", readyColor)
                        TelemetryCell("ANG", "${gameState.angleErrorDeg.toInt()}°", readyColor)
                    }
                }

                // Right Mission / Pause Pod
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = VoidSlate.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PanelOutline.copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = if (gameState.blueprint.isEndless) {
                                    "DROP #${gameState.blueprint.levelNumber}"
                                } else {
                                    "M${gameState.blueprint.levelNumber.toString().padStart(2, '0')}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = TelemetryCyan
                            )
                            Text(
                                text = String.format("%.1fs", gameState.elapsedSec),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedTelemetry
                            )
                        }
                    }

                    Surface(
                        color = VoidSlate.copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PanelOutline)
                    ) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = ApolloBone
                            )
                        }
                    }
                }
            }

            // Fuel & Hull slim bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SlimGauge(
                    label = "FUEL $fuelPct%",
                    progress = (fuelPct / 100f),
                    color = when {
                        fuelPct <= 20 -> CriticalCoral
                        fuelPct <= 40 -> SignalAmber
                        else -> NominalMint
                    },
                    modifier = Modifier.weight(1f)
                )
                SlimGauge(
                    label = "HULL $hullPct%",
                    progress = (hullPct / 100f),
                    color = if (hullPct <= 40) CriticalCoral else TelemetryCyan,
                    modifier = Modifier.weight(0.7f)
                )
            }

            // Active status warning pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (gameState.activeWindForce) TelemetryTag("WIND SHEAR", SignalAmber)
                if (gameState.activeGeyserHit) TelemetryTag("CRYO UPDRAFT", TelemetryCyan)
                if (gameState.blueprint.flatPads.any { it.isRelayFirst } || gameState.blueprint.radialBodies.any { it.isRelayFirst }) {
                    TelemetryTag(
                        label = if (gameState.relayStageCompleted) "NEXT: LAND PAD B" else "TOUCH PAD A FIRST",
                        color = if (gameState.relayStageCompleted) NominalMint else SignalAmber
                    )
                }
                if (gameState.blueprint.isEndless) {
                    TelemetryTag("STREAK ${gameState.endlessStreak}", NominalMint)
                }
            }
        }

        // Bottom Multi-Touch Flight Control Deck (during active flight)
        if (gameState.phase == GamePhase.FLYING) {
            val leftCluster: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoldFlightButton(
                        icon = Icons.AutoMirrored.Filled.RotateLeft,
                        label = "CCW",
                        contentDesc = stringResource(R.string.cd_rotate_left),
                        active = rotateLeft,
                        accent = TelemetryCyan,
                        sizeDp = 72,
                        tag = "btn_rotate_left",
                        onPressedChange = { rotateLeft = it }
                    )
                    HoldFlightButton(
                        icon = Icons.AutoMirrored.Filled.RotateRight,
                        label = "CW",
                        contentDesc = stringResource(R.string.cd_rotate_right),
                        active = rotateRight,
                        accent = TelemetryCyan,
                        sizeDp = 72,
                        tag = "btn_rotate_right",
                        onPressedChange = { rotateRight = it }
                    )
                }
            }

            val rightCluster: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (profile.stabilizerLevel > 0) {
                        HoldFlightButton(
                            icon = Icons.Filled.Radar,
                            label = "AUTO",
                            contentDesc = stringResource(R.string.cd_stabilize),
                            active = stabilize,
                            accent = NominalMint,
                            sizeDp = 62,
                            tag = "btn_stabilize",
                            onPressedChange = { stabilize = it }
                        )
                    }
                    HoldFlightButton(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = "BURN",
                        contentDesc = stringResource(R.string.cd_thrust),
                        active = thrust,
                        accent = InternationalOrange,
                        sizeDp = 84,
                        tag = "btn_thrust",
                        onPressedChange = { thrust = it }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (profile.leftHandedControls) {
                    rightCluster()
                    leftCluster()
                } else {
                    leftCluster()
                    rightCluster()
                }
            }
        }

        // Pre-Flight Live Briefing Overlay
        AnimatedVisibility(
            visible = gameState.phase == GamePhase.BRIEFING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            InstrumentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
                containerColor = PanelCharcoal.copy(alpha = 0.94f),
                borderColor = InternationalOrange.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${gameState.blueprint.sector.code} • ${gameState.blueprint.gravityLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryCyan
                            )
                            Text(
                                text = gameState.blueprint.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = ApolloBone
                            )
                        }
                        TelemetryTag(
                            label = if (gameState.blueprint.mode.name == "RADIAL_BODY") "360° RADIAL" else "TERRAIN",
                            color = SignalAmber
                        )
                    }

                    Text(
                        text = "PRIMARY: ${gameState.blueprint.primaryLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApolloBone
                    )
                    Text(
                        text = "BONUS: ${gameState.blueprint.sideOne.label}  •  ${gameState.blueprint.sideTwo.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedTelemetry
                    )

                    Button(
                        onClick = onBeginFlying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_flight_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InternationalOrange,
                            contentColor = ApolloBone
                        )
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("IGNITE & DESCEND", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Pause Overlay
        if (gameState.phase == GamePhase.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidSlate.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                InstrumentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .padding(24.dp),
                    borderColor = TelemetryCyan.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("HOLD // PAUSED", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        Text(gameState.blueprint.title, style = MaterialTheme.typography.headlineMedium, color = ApolloBone)
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                        ) {
                            Text(stringResource(R.string.label_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_retry_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PanelOutline)
                        ) {
                            Text(stringResource(R.string.label_retry), style = MaterialTheme.typography.labelLarge, color = ApolloBone)
                        }
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_abort_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CriticalCoral.copy(alpha = 0.5f))
                        ) {
                            Text(stringResource(R.string.label_abort), style = MaterialTheme.typography.labelLarge, color = CriticalCoral)
                        }
                    }
                }
            }
        }

        // Landed Debrief Overlay
        if (gameState.phase == GamePhase.LANDED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidSlate.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                InstrumentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .padding(20.dp),
                    borderColor = NominalMint.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val grade = gameState.landingGrade ?: LandingGrade.GOOD
                        TelemetryTag(label = grade.label, color = NominalMint)
                        Text(
                            text = if (gameState.blueprint.isEndless) "DROP #${gameState.endlessStreak} CLEARED" else "MISSION COMPLETE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ApolloBone
                        )
                        StarRow(earned = gameState.starsEarned, total = 3, starSize = 28)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PanelElevated, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DebriefObjectiveRow(gameState.blueprint.primaryLabel, true)
                            DebriefObjectiveRow(gameState.blueprint.sideOne.label, gameState.sideOneDone)
                            DebriefObjectiveRow(gameState.blueprint.sideTwo.label, gameState.sideTwoDone)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DebriefMetric("SCORE", "${gameState.dropScore}", TelemetryCyan)
                            DebriefMetric("FUEL LEFT", "$fuelPct%", NominalMint)
                            DebriefMetric("CREDITS", "+${gameState.creditsEarned}", SignalAmber)
                        }

                        Button(
                            onClick = {
                                if (gameState.blueprint.isEndless) onNextEndlessDrop() else onNextMission()
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("debrief_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                        ) {
                            Text(
                                text = when {
                                    gameState.blueprint.isEndless -> stringResource(R.string.label_next_drop)
                                    gameState.blueprint.levelNumber >= 50 -> stringResource(R.string.label_return_deck)
                                    else -> stringResource(R.string.label_next_mission)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("debrief_retry_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, PanelOutline)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = ApolloBone, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("RETRY", style = MaterialTheme.typography.labelMedium, color = ApolloBone)
                            }
                            OutlinedButton(
                                onClick = onOpenHangar,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("debrief_hangar_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("HANGAR", style = MaterialTheme.typography.labelMedium, color = SignalAmber)
                            }
                        }
                    }
                }
            }
        }

        // Crashed Overlay
        if (gameState.phase == GamePhase.CRASHED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidSlate.copy(alpha = 0.68f)),
                contentAlignment = Alignment.Center
            ) {
                InstrumentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 390.dp)
                        .padding(20.dp),
                    borderColor = CriticalCoral.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryTag(label = "SIGNAL LOST", color = CriticalCoral)
                        Text(
                            text = if (gameState.blueprint.isEndless) "RUN ENDED" else "HULL BREACH",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ApolloBone
                        )
                        Text(
                            text = gameState.crashReason ?: "Impact exceeded structural limits.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MutedTelemetry
                        )
                        if (gameState.blueprint.isEndless) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                DebriefMetric("STREAK", "${gameState.endlessStreak}", NominalMint)
                                DebriefMetric("TOTAL SCORE", "${gameState.endlessTotalScore}", SignalAmber)
                            }
                        }

                        Button(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("crash_retry_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = if (gameState.blueprint.isEndless) "NEW ENDLESS RUN" else stringResource(R.string.label_retry),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (!gameState.blueprint.isEndless) {
                            OutlinedButton(
                                onClick = onReturnToAtlas,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("crash_return_atlas_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TelemetryCyan.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    Icons.Filled.Explore,
                                    contentDescription = null,
                                    tint = TelemetryCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.label_return_atlas),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TelemetryCyan
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenHangar,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("crash_hangar_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.5f))
                            ) {
                                Text("HANGAR", style = MaterialTheme.typography.labelMedium, color = SignalAmber)
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("crash_back_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, PanelOutline)
                            ) {
                                Text("EXIT", style = MaterialTheme.typography.labelMedium, color = ApolloBone)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldFlightButton(
    icon: ImageVector,
    label: String,
    contentDesc: String,
    active: Boolean,
    accent: Color,
    sizeDp: Int,
    tag: String,
    onPressedChange: (Boolean) -> Unit
) {
    val bgColor = if (active) accent.copy(alpha = 0.88f) else VoidSlate.copy(alpha = 0.72f)
    val borderColor = if (active) ApolloBone else accent.copy(alpha = 0.65f)
    val iconColor = if (active) ApolloBone else accent

    Surface(
        modifier = Modifier
            .size(sizeDp.dp)
            .semantics { contentDescription = contentDesc }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyPressed = event.changes.any { it.pressed }
                        onPressedChange(anyPressed)
                        event.changes.forEach { it.consume() }
                    }
                }
            },
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (active) 2.5.dp else 1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size((sizeDp * 0.40f).dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) ApolloBone else MutedTelemetry
            )
        }
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor)
    }
}

@Composable
private fun SlimGauge(
    label: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = VoidSlate.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun DebriefObjectiveRow(label: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) NominalMint else MutedTelemetry,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) ApolloBone else MutedTelemetry
        )
    }
}

@Composable
private fun DebriefMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}
