package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.domain.GamePhase
import com.example.domain.RealisticBodyId
import com.example.domain.RealisticGameState
import com.example.domain.RealisticObjectiveType
import com.example.domain.SasMode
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
fun RealisticGameScreen(
    state: RealisticGameState,
    profile: PlayerProfileEntity,
    onStepFrame: (Float) -> Unit,
    onControlsChanged: (ActiveControls) -> Unit,
    onSetSas: (SasMode) -> Unit,
    onCycleWarp: () -> Unit,
    onSetFocus: (RealisticBodyId?, Boolean) -> Unit,
    onZoomPan: (Float, Float, Float) -> Unit,
    onBeginFlying: () -> Unit,
    onTogglePause: () -> Unit,
    onRetry: () -> Unit,
    onNextContract: () -> Unit,
    onOpenHangar: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        when (state.phase) {
            GamePhase.FLYING -> onTogglePause()
            GamePhase.PAUSED -> onTogglePause()
            else -> onBack()
        }
    }

    var animTime by remember { mutableFloatStateOf(0f) }
    var rotateLeft by remember { mutableStateOf(false) }
    var rotateRight by remember { mutableStateOf(false) }
    var thrust by remember { mutableStateOf(false) }

    LaunchedEffect(state.phase) {
        if (state.phase != GamePhase.FLYING) {
            rotateLeft = false
            rotateRight = false
            thrust = false
            onControlsChanged(ActiveControls())
        }
    }

    LaunchedEffect(rotateLeft, rotateRight, thrust) {
        onControlsChanged(
            ActiveControls(rotateLeft = rotateLeft, rotateRight = rotateRight, thrust = thrust)
        )
    }

    DisposableEffect(Unit) {
        onDispose { onControlsChanged(ActiveControls()) }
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

    val diag = state.diagnostics
    val refCode = diag?.refBodyId?.code ?: "SOL"
    val altText = "${diag?.altitude?.toInt() ?: 0}m"
    val velText = "${diag?.relSpeed?.toInt() ?: 0}"
    val dvText = if (state.infiniteFuel) "INF" else "${state.deltaVRemaining}"
    val apText = if (diag?.isClosedOrbit == true) "${diag.apoapsisAlt.toInt()}" else "ESC"
    val peText = "${diag?.periapsisAlt?.toInt() ?: 0}"

    Box(modifier = Modifier.fillMaxSize().background(VoidSlate)) {
        // Pinch-to-zoom & pan orbital viewport
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        onZoomPan(zoom, pan.x, pan.y)
                    }
                }
        ) {
            renderHeliosSystem(state = state, profile = profile, animTimeSec = animTime)
        }

        // Top Orbital Telemetry HUD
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
                Surface(
                    color = VoidSlate.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PanelOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrbStat("REF", refCode, TelemetryCyan)
                        OrbStat("ALT", altText, ApolloBone)
                        OrbStat("VEL", velText, NominalMint)
                        OrbStat("ΔV", dvText, SignalAmber)
                        OrbStat("AP/PE", "$apText/$peText", if (diag?.predictedImpactBody != null) CriticalCoral else TelemetryCyan)
                    }
                }

                Surface(
                    color = VoidSlate.copy(alpha = 0.84f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PanelOutline)
                ) {
                    IconButton(onClick = onTogglePause, modifier = Modifier.testTag("realistic_pause_button")) {
                        Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause), tint = ApolloBone)
                    }
                }
            }

            // Focus target switcher row + status badges
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FocusPill(
                        label = "SHIP",
                        selected = !state.systemOverviewMode && state.focusBodyId == null,
                        onClick = { onSetFocus(null, false) }
                    )
                }
                item {
                    FocusPill(
                        label = "SYS",
                        selected = state.systemOverviewMode,
                        onClick = { onSetFocus(null, true) }
                    )
                }
                items(listOf(RealisticBodyId.TERRA, RealisticBodyId.LUNA, RealisticBodyId.ARES, RealisticBodyId.PHOBOS, RealisticBodyId.VESTA)) { bid ->
                    FocusPill(
                        label = bid.code,
                        selected = !state.systemOverviewMode && state.focusBodyId == bid,
                        onClick = { onSetFocus(bid, false) }
                    )
                }
            }

            // Live contract status / warning pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.contract?.primaryType == RealisticObjectiveType.ORBIT_STABLE && state.stableOrbitTimerSec > 0f) {
                    TelemetryTag(
                        "HOLD ORBIT ${String.format("%.1f", state.stableOrbitTimerSec)}/4.0s",
                        NominalMint
                    )
                }
                if (state.contract?.primaryType == RealisticObjectiveType.FLYBY_LIST) {
                    val done = state.contract.requiredFlybyIds.count { state.flybyBodies.contains(it) }
                    TelemetryTag("FLYBYS $done/${state.contract.requiredFlybyIds.size}", TelemetryCyan)
                }
                diag?.soiInterceptBody?.let { intercept ->
                    TelemetryTag("INTERCEPT ${intercept.code}", SignalAmber)
                }
                diag?.predictedImpactBody?.let { impact ->
                    TelemetryTag("IMPACT ${impact.code}", CriticalCoral)
                }
                state.warpAutoDroppedNotice?.let {
                    TelemetryTag(it, SignalAmber)
                }
            }
        }

        // Bottom Controls + SAS & Time Warp Strip during active flight
        if (state.phase == GamePhase.FLYING) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // SAS & WARP compact strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SasMode.entries.forEach { mode ->
                            val active = state.sasMode == mode
                            Surface(
                                onClick = { onSetSas(mode) },
                                color = if (active) TelemetryCyan.copy(alpha = 0.28f) else VoidSlate.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) TelemetryCyan else PanelOutline),
                                modifier = Modifier.height(48.dp).testTag("sas_${mode.name.lowercase()}")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) ApolloBone else MutedTelemetry
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onCycleWarp,
                        color = if (state.timeWarp > 1) SignalAmber.copy(alpha = 0.25f) else VoidSlate.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (state.timeWarp > 1) SignalAmber else PanelOutline),
                        modifier = Modifier.height(48.dp).testTag("warp_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.FastForward,
                                contentDescription = "Time warp",
                                tint = if (state.timeWarp > 1) SignalAmber else ApolloBone,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${state.timeWarp}×",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.timeWarp > 1) SignalAmber else ApolloBone
                            )
                        }
                    }
                }

                // Multi-touch flight thumb controls
                val leftBtns: @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OrbHoldButton(
                            icon = Icons.AutoMirrored.Filled.RotateLeft,
                            label = "CCW",
                            contentDesc = stringResource(R.string.cd_rotate_left),
                            active = rotateLeft,
                            accent = TelemetryCyan,
                            sizeDp = 70,
                            tag = "orb_btn_ccw",
                            onPressedChange = { rotateLeft = it }
                        )
                        OrbHoldButton(
                            icon = Icons.AutoMirrored.Filled.RotateRight,
                            label = "CW",
                            contentDesc = stringResource(R.string.cd_rotate_right),
                            active = rotateRight,
                            accent = TelemetryCyan,
                            sizeDp = 70,
                            tag = "orb_btn_cw",
                            onPressedChange = { rotateRight = it }
                        )
                    }
                }
                val rightBtn: @Composable () -> Unit = {
                    OrbHoldButton(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = "BURN",
                        contentDesc = stringResource(R.string.cd_thrust),
                        active = thrust,
                        accent = InternationalOrange,
                        sizeDp = 82,
                        tag = "orb_btn_burn",
                        onPressedChange = { thrust = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (profile.leftHandedControls) {
                        rightBtn()
                        leftBtns()
                    } else {
                        leftBtns()
                        rightBtn()
                    }
                }
            }
        }

        // Briefing Overlay
        AnimatedVisibility(
            visible = state.phase == GamePhase.BRIEFING,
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
                borderColor = TelemetryCyan.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val c = state.contract
                    TelemetryTag(
                        label = if (c != null) "${c.code} • ${c.difficultyLabel}" else "SANDBOX • HELIOS-4",
                        color = TelemetryCyan
                    )
                    Text(
                        text = c?.title ?: "Open System Flight",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ApolloBone
                    )
                    Text(
                        text = c?.briefing ?: "Pinch to zoom out across all 6 orbiting bodies. Use SAS (PRO/RET/RAD) and Time Warp (1×–50×) to plot transfers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedTelemetry
                    )
                    if (c != null) {
                        Text("PRIMARY: ${c.primaryLabel}", style = MaterialTheme.typography.bodyMedium, color = NominalMint)
                    }
                    Button(
                        onClick = onBeginFlying,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("realistic_launch_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("ENGAGE FLIGHT COMPUTER", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Pause Overlay
        if (state.phase == GamePhase.PAUSED) {
            Box(
                modifier = Modifier.fillMaxSize().background(VoidSlate.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                InstrumentCard(modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).padding(24.dp)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("ORBIT // HOLD", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                        Text(state.contract?.title ?: "Sandbox Flight", style = MaterialTheme.typography.headlineMedium, color = ApolloBone)
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                        ) {
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PanelOutline)
                        ) {
                            Text("RESTART", style = MaterialTheme.typography.labelLarge, color = ApolloBone)
                        }
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CriticalCoral.copy(alpha = 0.5f))
                        ) {
                            Text("EXIT TO HUB", style = MaterialTheme.typography.labelLarge, color = CriticalCoral)
                        }
                    }
                }
            }
        }

        // Contract Complete Overlay
        if (state.phase == GamePhase.LANDED && state.contract != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(VoidSlate.copy(alpha = 0.68f)),
                contentAlignment = Alignment.Center
            ) {
                InstrumentCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).padding(20.dp),
                    borderColor = NominalMint.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryTag(state.landingGrade?.label ?: "CONTRACT COMPLETE", NominalMint)
                        Text(state.contract.title, style = MaterialTheme.typography.headlineMedium, color = ApolloBone)
                        StarRow(earned = state.starsEarned, total = 3, starSize = 28)

                        Column(
                            modifier = Modifier.fillMaxWidth().background(PanelElevated, RoundedCornerShape(12.dp)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OrbObjRow(state.contract.primaryLabel, true)
                            OrbObjRow(state.contract.bonusOne.label, state.bonusOneDone)
                            OrbObjRow(state.contract.bonusTwo.label, state.bonusTwoDone)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("ΔV LEFT", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                                Text("${state.deltaVRemaining}", style = MaterialTheme.typography.titleLarge, color = TelemetryCyan)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("CREDITS", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                                Text("+${state.creditsEarned}", style = MaterialTheme.typography.titleLarge, color = SignalAmber)
                            }
                        }

                        Button(
                            onClick = onNextContract,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                        ) {
                            Text(if (state.contract.id < 8) "NEXT CONTRACT" else "RETURN TO HUB", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = ApolloBone, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("RETRY", style = MaterialTheme.typography.labelMedium, color = ApolloBone)
                            }
                            OutlinedButton(onClick = onOpenHangar, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(10.dp)) {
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
        if (state.phase == GamePhase.CRASHED) {
            Box(
                modifier = Modifier.fillMaxSize().background(VoidSlate.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                InstrumentCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 390.dp).padding(20.dp),
                    borderColor = CriticalCoral.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryTag("SIGNAL LOST", CriticalCoral)
                        Text("VESSEL DESTROYED", style = MaterialTheme.typography.headlineMedium, color = ApolloBone)
                        Text(state.crashReason ?: "Exceeded structural tolerance.", style = MaterialTheme.typography.bodyLarge, color = MutedTelemetry)
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = InternationalOrange)
                        ) {
                            Text("RETRY FLIGHT", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(10.dp)) {
                            Text("EXIT TO HUB", style = MaterialTheme.typography.labelMedium, color = ApolloBone)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun FocusPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) TelemetryCyan.copy(alpha = 0.25f) else VoidSlate.copy(alpha = 0.75f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (selected) TelemetryCyan else PanelOutline),
        modifier = Modifier.height(48.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) ApolloBone else MutedTelemetry
            )
        }
    }
}

@Composable
private fun OrbObjRow(label: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) NominalMint else MutedTelemetry,
            modifier = Modifier.size(18.dp)
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (done) ApolloBone else MutedTelemetry)
    }
}

@Composable
private fun OrbHoldButton(
    icon: ImageVector,
    label: String,
    contentDesc: String,
    active: Boolean,
    accent: Color,
    sizeDp: Int,
    tag: String,
    onPressedChange: (Boolean) -> Unit
) {
    val bgColor = if (active) accent.copy(alpha = 0.88f) else VoidSlate.copy(alpha = 0.75f)
    val borderColor = if (active) ApolloBone else accent.copy(alpha = 0.65f)
    Surface(
        modifier = Modifier
            .size(sizeDp.dp)
            .semantics { contentDescription = contentDesc }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        onPressedChange(event.changes.any { it.pressed })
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
            Icon(icon, contentDescription = null, tint = if (active) ApolloBone else accent, modifier = Modifier.size((sizeDp * 0.40f).dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) ApolloBone else MutedTelemetry)
        }
    }
}
