package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.domain.CAMPAIGN_SECTORS
import com.example.domain.CampaignGenerator
import com.example.domain.LevelBlueprint
import com.example.domain.WorldMode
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionAtlasScreen(
    profile: PlayerProfileEntity,
    levels: List<LevelProgressEntity>,
    onBack: () -> Unit,
    onLaunchLevel: (Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedSector by remember {
        val def = ((profile.lastPlayedLevel - 1) / 10) + 1
        mutableIntStateOf(def.coerceIn(1, 5))
    }
    var briefingLevel by remember { mutableStateOf<Int?>(null) }

    val sectorInfo = CAMPAIGN_SECTORS[selectedSector - 1]
    val sectorAccent = Color(sectorInfo.horizonGlowHex)
    val levelMap = remember(levels) { levels.associateBy { it.levelNumber } }
    val sectorLevelNums = remember(selectedSector) {
        val start = (selectedSector - 1) * 10 + 1
        (start..(start + 9)).toList()
    }
    val blueprints = remember(selectedSector) {
        sectorLevelNums.associateWith { CampaignGenerator.generateCampaignLevel(it) }
    }
    val sectorStars = sectorLevelNums.sumOf { levelMap[it]?.bestStars ?: 0 }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(sectorInfo.skyTopHex), VoidSlate, Color(sectorInfo.skyBottomHex))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                code = "ATLAS // 50 SORTIES",
                title = stringResource(R.string.label_atlas),
                credits = profile.credits,
                onBack = onBack
            )

            // Sector Tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CAMPAIGN_SECTORS) { sec ->
                    val isSelected = sec.number == selectedSector
                    val secColor = Color(sec.horizonGlowHex)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSector = sec.number },
                        label = {
                            Text(
                                text = "S${sec.number} • ${sec.name.substringBefore(" ")}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("sector_tab_${sec.number}"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = PanelCharcoal,
                            labelColor = MutedTelemetry,
                            selectedContainerColor = secColor.copy(alpha = 0.22f),
                            selectedLabelColor = ApolloBone
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = PanelOutline,
                            selectedBorderColor = secColor
                        )
                    )
                }
            }

            // Sector Banner
            InstrumentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                borderColor = sectorAccent.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${sectorInfo.code} • ${sectorInfo.name.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sectorAccent
                        )
                        Text(
                            sectorInfo.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedTelemetry
                        )
                    }
                    TelemetryTag(label = "$sectorStars / 30 ★", color = SignalAmber)
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 700.dp
                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(bottom = 20.dp, end = 12.dp, top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1.25f)
                        ) {
                            items(sectorLevelNums) { num ->
                                val progress = levelMap[num]
                                val bp = blueprints[num] ?: return@items
                                MissionGridCard(
                                    levelNum = num,
                                    blueprint = bp,
                                    progress = progress,
                                    accent = sectorAccent,
                                    onClick = { briefingLevel = num }
                                )
                            }
                        }
                        val previewNum = briefingLevel ?: sectorLevelNums.first()
                        val previewBp = blueprints[previewNum] ?: CampaignGenerator.generateCampaignLevel(previewNum)
                        InstrumentCard(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            borderColor = sectorAccent.copy(alpha = 0.5f)
                        ) {
                            BriefingContent(
                                blueprint = previewBp,
                                progress = levelMap[previewNum],
                                accent = sectorAccent,
                                onLaunch = { onLaunchLevel(previewNum) },
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sectorLevelNums) { num ->
                            val progress = levelMap[num]
                            val bp = blueprints[num] ?: return@items
                            MissionGridCard(
                                levelNum = num,
                                blueprint = bp,
                                progress = progress,
                                accent = sectorAccent,
                                onClick = { briefingLevel = num }
                            )
                        }
                    }
                }
            }
        }
    }

    val sheetLevelNum = briefingLevel
    if (sheetLevelNum != null) {
        val bp = CampaignGenerator.generateCampaignLevel(sheetLevelNum)
        val prog = levelMap[sheetLevelNum]
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { briefingLevel = null },
            sheetState = sheetState,
            containerColor = PanelCharcoal,
            contentColor = ApolloBone
        ) {
            BriefingContent(
                blueprint = bp,
                progress = prog,
                accent = sectorAccent,
                onLaunch = {
                    briefingLevel = null
                    onLaunchLevel(sheetLevelNum)
                },
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)
            )
        }
    }
}

@Composable
private fun MissionGridCard(
    levelNum: Int,
    blueprint: LevelBlueprint,
    progress: LevelProgressEntity?,
    accent: Color,
    onClick: () -> Unit
) {
    val unlocked = progress?.unlocked ?: (levelNum == 1)
    val stars = progress?.bestStars ?: 0
    val isRadial = blueprint.mode == WorldMode.RADIAL_BODY

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("mission_card_$levelNum"),
        color = if (unlocked) PanelCharcoal else VoidSlate.copy(alpha = 0.7f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                !unlocked -> PanelOutline.copy(alpha = 0.45f)
                stars == 3 -> SignalAmber.copy(alpha = 0.6f)
                progress?.primaryCompleted == true -> NominalMint.copy(alpha = 0.45f)
                else -> accent.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "M${levelNum.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (unlocked) accent else MutedTelemetry.copy(alpha = 0.5f)
                )
                if (!unlocked) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = MutedTelemetry.copy(alpha = 0.45f),
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isRadial) Icons.Filled.Public else Icons.Filled.Landscape,
                        contentDescription = if (isRadial) "Radial body" else "Terrain landing",
                        tint = if (isRadial) TelemetryCyan else ApolloBone.copy(alpha = 0.75f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = blueprint.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (unlocked) ApolloBone else MutedTelemetry.copy(alpha = 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${blueprint.gravityLabel} • ${if (isRadial) "360°" else "FLAT"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedTelemetry.copy(alpha = if (unlocked) 1f else 0.4f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarRow(earned = stars, starSize = 15)
                if (progress != null && progress.bestFuelPercent > 0) {
                    Text(
                        "${progress.bestFuelPercent}%F",
                        style = MaterialTheme.typography.labelSmall,
                        color = NominalMint
                    )
                }
            }
        }
    }
}

@Composable
private fun BriefingContent(
    blueprint: LevelBlueprint,
    progress: LevelProgressEntity?,
    accent: Color,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRadial = blueprint.mode == WorldMode.RADIAL_BODY
    val unlocked = progress?.unlocked ?: (blueprint.levelNumber == 1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryTag(
                label = if (isRadial) "360° RADIAL GRAVITY" else "TERRAIN DESCENT",
                color = if (isRadial) TelemetryCyan else accent
            )
            TelemetryTag(label = blueprint.gravityLabel, color = SignalAmber)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "MISSION ${blueprint.levelNumber.toString().padStart(2, '0')}",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Text(
                text = blueprint.title,
                style = MaterialTheme.typography.headlineMedium,
                color = ApolloBone
            )
            Text(
                text = blueprint.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MutedTelemetry
            )
        }

        HorizontalDivider(color = PanelOutline)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("FLIGHT OBJECTIVES", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
            ObjectiveCheckLine(blueprint.primaryLabel, progress?.primaryCompleted == true, isPrimary = true)
            ObjectiveCheckLine(blueprint.sideOne.label, progress?.sideOneCompleted == true, isPrimary = false)
            ObjectiveCheckLine(blueprint.sideTwo.label, progress?.sideTwoCompleted == true, isPrimary = false)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelElevated, RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("BASE PAYOUT", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                Text("+${blueprint.creditReward} CR", style = MaterialTheme.typography.labelLarge, color = SignalAmber)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("HAZARDS", style = MaterialTheme.typography.labelSmall, color = MutedTelemetry)
                val hazards = buildList {
                    if (blueprint.windZones.isNotEmpty()) add("WIND")
                    if (blueprint.geyserVents.isNotEmpty()) add("GEYSERS")
                    if (blueprint.debris.isNotEmpty()) add("DEBRIS")
                    if (blueprint.flatPads.any { it.moveRange > 0f }) add("MOVING PAD")
                    if (blueprint.flatPads.any { it.isRelayFirst } || blueprint.radialBodies.any { it.isRelayFirst }) add("RELAY")
                }
                Text(
                    if (hazards.isEmpty()) "NONE" else hazards.joinToString(" • "),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hazards.isEmpty()) NominalMint else InternationalOrange
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = onLaunch,
            enabled = unlocked,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("launch_mission_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = InternationalOrange,
                contentColor = ApolloBone
            )
        ) {
            Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.label_launch), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ObjectiveCheckLine(label: String, done: Boolean, isPrimary: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = when {
                done -> NominalMint
                isPrimary -> InternationalOrange
                else -> MutedTelemetry
            },
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = if (isPrimary) "PRIMARY: $label" else label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) ApolloBone else MutedTelemetry
        )
    }
}
