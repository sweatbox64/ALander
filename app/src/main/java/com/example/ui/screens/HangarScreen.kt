package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.domain.EndlessRunEntityMapper
import com.example.domain.LiveryId
import com.example.domain.UpgradeType
import com.example.ui.components.InstrumentCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.TelemetryTag
import com.example.ui.components.drawLanderCraft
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
import kotlin.math.sin

@Composable
fun HangarScreen(
    profile: PlayerProfileEntity,
    onBack: () -> Unit,
    onPurchaseUpgrade: (UpgradeType) -> Unit,
    onSelectLivery: (LiveryId) -> Unit
) {
    BackHandler(onBack = onBack)

    val equippedLivery = LiveryId.fromId(profile.equippedLivery)
    val unlockedLiveries = EndlessRunEntityMapper.parseCsv(profile.unlockedLiveriesCsv)
    val blueprintCd = stringResource(R.string.cd_ship_blueprint)

    val infinite = rememberInfiniteTransition(label = "blueprint")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "hover"
    )
    val flicker by infinite.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(240, easing = LinearEasing), RepeatMode.Reverse),
        label = "flicker"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidSlateDeep, VoidSlate)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            ScreenHeader(
                code = "BAY-02 // MODIFICATIONS",
                title = stringResource(R.string.label_hangar),
                credits = profile.credits,
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Live Blueprint Preview
                item {
                    InstrumentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp),
                        containerColor = Color(0xFF0A1424),
                        borderColor = TelemetryCyan.copy(alpha = 0.45f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .semantics { contentDescription = blueprintCd }
                            ) {
                                // Blueprint grid
                                val gridStep = 28.dp.toPx()
                                var gx = 0f
                                while (gx < size.width) {
                                    drawLine(Color(0xFF38BDF8).copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                                    gx += gridStep
                                }
                                var gy = 0f
                                while (gy < size.height) {
                                    drawLine(Color(0xFF38BDF8).copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), 1f)
                                    gy += gridStep
                                }
                                val cx = size.width * 0.5f
                                val cy = size.height * 0.5f + sin(phase) * 7f
                                drawCircle(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.25f),
                                    radius = 74.dp.toPx(),
                                    center = Offset(cx, size.height * 0.5f),
                                    style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                                )
                                drawLanderCraft(
                                    center = Offset(cx, cy),
                                    scale = 3.2f,
                                    angleDeg = sin(phase * 0.7f) * 4f,
                                    livery = equippedLivery,
                                    thrusterLevel = profile.thrusterLevel,
                                    fuelTankLevel = profile.fuelTankLevel,
                                    hullGearLevel = profile.hullGearLevel,
                                    stabilizerLevel = profile.stabilizerLevel,
                                    thrustActive = true,
                                    stabilizeActive = profile.stabilizerLevel > 0,
                                    flameFlicker = flicker,
                                    showMagnetRing = profile.magnetLevel >= 2
                                )
                            }
                            TelemetryTag(
                                label = "MK-${profile.thrusterLevel + profile.hullGearLevel - 1} // ${equippedLivery.displayName.uppercase()}",
                                color = TelemetryCyan,
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                            )
                            Text(
                                text = "LIVE PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedTelemetry,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                            )
                        }
                    }
                }

                // Hull Liveries selector
                item {
                    Text(
                        "CHASSIS LIVERIES",
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalAmber,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(LiveryId.entries) { livery ->
                            val isUnlocked = unlockedLiveries.contains(livery.name)
                            val isEquipped = profile.equippedLivery == livery.name
                            val canAfford = profile.credits >= livery.cost
                            Surface(
                                modifier = Modifier
                                    .widthIn(min = 148.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = isUnlocked || canAfford) { onSelectLivery(livery) }
                                    .testTag("livery_${livery.name.lowercase()}"),
                                color = if (isEquipped) PanelElevated else PanelCharcoal,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.2.dp,
                                    when {
                                        isEquipped -> NominalMint
                                        isUnlocked -> PanelOutline
                                        canAfford -> SignalAmber.copy(alpha = 0.55f)
                                        else -> PanelOutline.copy(alpha = 0.5f)
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(Modifier.size(16.dp).background(Color(livery.hullColorHex), CircleShape))
                                        Box(Modifier.size(16.dp).background(Color(livery.accentColorHex), CircleShape))
                                        Spacer(Modifier.weight(1f))
                                        if (isEquipped) {
                                            Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = NominalMint, modifier = Modifier.size(16.dp))
                                        } else if (!isUnlocked) {
                                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedTelemetry, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Text(
                                        livery.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ApolloBone
                                    )
                                    Text(
                                        text = when {
                                            isEquipped -> "EQUIPPED"
                                            isUnlocked -> "OWNED • TAP"
                                            else -> "${livery.cost} CR"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isEquipped -> NominalMint
                                            isUnlocked -> TelemetryCyan
                                            canAfford -> SignalAmber
                                            else -> MutedTelemetry
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Functional System Upgrades
                item {
                    Text(
                        "FLIGHT SYSTEMS & MODULES",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(UpgradeType.entries) { type ->
                    val currentLvl = when (type) {
                        UpgradeType.THRUSTER -> profile.thrusterLevel
                        UpgradeType.FUEL_TANK -> profile.fuelTankLevel
                        UpgradeType.HULL_GEAR -> profile.hullGearLevel
                        UpgradeType.RCS_GYRO -> profile.rcsGyroLevel
                        UpgradeType.MAGNET -> profile.magnetLevel
                        UpgradeType.STABILIZER -> profile.stabilizerLevel
                    }
                    val cost = type.costForNextLevel(currentLvl)
                    val canBuy = cost != null && profile.credits >= cost

                    InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TelemetryTag(label = type.shortCode, color = TelemetryCyan)
                                        Text(
                                            type.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ApolloBone
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        type.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedTelemetry
                                    )
                                }

                                if (cost == null) {
                                    TelemetryTag(label = "MAXED", color = NominalMint)
                                } else {
                                    Button(
                                        onClick = { onPurchaseUpgrade(type) },
                                        enabled = canBuy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("upgrade_${type.name.lowercase()}"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = InternationalOrange,
                                            contentColor = ApolloBone,
                                            disabledContainerColor = PanelElevated,
                                            disabledContentColor = MutedTelemetry
                                        )
                                    ) {
                                        Text("$cost CR", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            // Segmented level pips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val segments = type.maxLevel
                                for (i in 1..segments) {
                                    val filled = i <= currentLvl
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .background(
                                                if (filled) NominalMint else VoidSlate,
                                                RoundedCornerShape(4.dp)
                                            )
                                    )
                                }
                                Text(
                                    text = "LV $currentLvl/${type.maxLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedTelemetry,
                                    modifier = Modifier.padding(start = 6.dp)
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
