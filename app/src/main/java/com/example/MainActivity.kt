package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ApogeeViewModel
import com.example.ui.AppScreen
import com.example.ui.components.FlightManualSettingsSheet
import com.example.ui.screens.ActiveGameScreen
import com.example.ui.screens.EndlessScreen
import com.example.ui.screens.FlightDeckScreen
import com.example.ui.screens.HangarScreen
import com.example.ui.screens.MissionAtlasScreen
import com.example.ui.screens.RealisticGameScreen
import com.example.ui.screens.RealisticHubScreen
import com.example.ui.theme.ApogeeTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ApogeeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            ApogeeTheme {
                val backstack by viewModel.backstack.collectAsStateWithLifecycle()
                val levels by viewModel.levels.collectAsStateWithLifecycle()
                val profile by viewModel.profile.collectAsStateWithLifecycle()
                val endlessRuns by viewModel.endlessRuns.collectAsStateWithLifecycle()
                val realisticProgress by viewModel.realisticProgress.collectAsStateWithLifecycle()
                val gameState by viewModel.gameState.collectAsStateWithLifecycle()
                val realisticState by viewModel.realisticState.collectAsStateWithLifecycle()
                val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()

                val screen = backstack.lastOrNull() ?: AppScreen.FlightDeck

                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screen_nav"
                ) { target ->
                    when (target) {
                        AppScreen.FlightDeck -> FlightDeckScreen(
                            profile = profile,
                            levels = levels,
                            realisticProgress = realisticProgress,
                            onContinueMission = { levelNum -> viewModel.startCampaignMission(levelNum) },
                            onOpenAtlas = { viewModel.navigateTo(AppScreen.MissionAtlas) },
                            onOpenEndless = { viewModel.navigateTo(AppScreen.EndlessHub) },
                            onOpenRealistic = { viewModel.navigateTo(AppScreen.RealisticHub) },
                            onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) },
                            onOpenSettings = { viewModel.setSettingsVisible(true) }
                        )

                        AppScreen.MissionAtlas -> MissionAtlasScreen(
                            profile = profile,
                            levels = levels,
                            onBack = { viewModel.navigateBack() },
                            onLaunchLevel = { levelNum -> viewModel.startCampaignMission(levelNum) }
                        )

                        AppScreen.Hangar -> HangarScreen(
                            profile = profile,
                            onBack = { viewModel.navigateBack() },
                            onPurchaseUpgrade = { viewModel.purchaseUpgrade(it) },
                            onSelectLivery = { viewModel.selectLivery(it) }
                        )

                        AppScreen.EndlessHub -> EndlessScreen(
                            profile = profile,
                            runs = endlessRuns,
                            onBack = { viewModel.navigateBack() },
                            onLaunchEndless = { viewModel.startEndlessRun() }
                        )

                        AppScreen.RealisticHub -> RealisticHubScreen(
                            profile = profile,
                            progress = realisticProgress,
                            onBack = { viewModel.navigateBack() },
                            onStartContract = { id -> viewModel.startRealisticContract(id) },
                            onStartSandbox = { body, orbit, infFuel ->
                                viewModel.startRealisticSandbox(body, orbit, infFuel)
                            }
                        )

                        is AppScreen.RealisticFlight -> {
                            val rs = realisticState
                            if (rs != null) {
                                RealisticGameScreen(
                                    state = rs,
                                    profile = profile,
                                    onStepFrame = { dt -> viewModel.stepRealisticFrame(dt) },
                                    onControlsChanged = { controls -> viewModel.updateRealisticControls(controls) },
                                    onSetSas = { mode -> viewModel.setRealisticSas(mode) },
                                    onCycleWarp = { viewModel.cycleRealisticWarp() },
                                    onSetFocus = { body, overview -> viewModel.setRealisticFocus(body, overview) },
                                    onZoomPan = { z, dx, dy -> viewModel.applyRealisticZoomPan(z, dx, dy) },
                                    onBeginFlying = { viewModel.beginRealisticFlying() },
                                    onTogglePause = { viewModel.toggleRealisticPause() },
                                    onRetry = { viewModel.retryRealistic() },
                                    onNextContract = {
                                        val nextId = (rs.contract?.id ?: 0) + 1
                                        if (nextId <= 8) viewModel.startRealisticContract(nextId)
                                        else viewModel.navigateBack()
                                    },
                                    onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) },
                                    onBack = { viewModel.navigateBack() }
                                )
                            } else {
                                RealisticHubScreen(
                                    profile = profile,
                                    progress = realisticProgress,
                                    onBack = { viewModel.navigateBack() },
                                    onStartContract = { id -> viewModel.startRealisticContract(id) },
                                    onStartSandbox = { body, orbit, infFuel ->
                                        viewModel.startRealisticSandbox(body, orbit, infFuel)
                                    }
                                )
                            }
                        }

                        is AppScreen.ActiveGame -> {
                            val gs = gameState
                            if (gs != null) {
                                ActiveGameScreen(
                                    gameState = gs,
                                    profile = profile,
                                    onStepFrame = { dt -> viewModel.stepSimulation(dt) },
                                    onControlsChanged = { controls -> viewModel.updateControls(controls) },
                                    onBeginFlying = { viewModel.beginFlying() },
                                    onTogglePause = { viewModel.togglePause() },
                                    onRetry = { viewModel.retryCurrentDrop() },
                                    onNextMission = {
                                        val next = gs.blueprint.levelNumber + 1
                                        if (next <= 50) {
                                            viewModel.startCampaignMission(next)
                                        } else {
                                            viewModel.returnToDeck()
                                        }
                                    },
                                    onNextEndlessDrop = { viewModel.launchNextEndlessDrop() },
                                    onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) },
                                    onReturnToAtlas = { viewModel.returnToAtlas() },
                                    onBack = { viewModel.navigateBack() }
                                )
                            } else {
                                FlightDeckScreen(
                                    profile = profile,
                                    levels = levels,
                                    realisticProgress = realisticProgress,
                                    onContinueMission = { viewModel.startCampaignMission(it) },
                                    onOpenAtlas = { viewModel.navigateTo(AppScreen.MissionAtlas) },
                                    onOpenEndless = { viewModel.navigateTo(AppScreen.EndlessHub) },
                                    onOpenRealistic = { viewModel.navigateTo(AppScreen.RealisticHub) },
                                    onOpenHangar = { viewModel.navigateTo(AppScreen.Hangar) },
                                    onOpenSettings = { viewModel.setSettingsVisible(true) }
                                )
                            }
                        }
                    }
                }

                if (showSettings) {
                    FlightManualSettingsSheet(
                        profile = profile,
                        onDismiss = { viewModel.setSettingsVisible(false) },
                        onToggleSound = { viewModel.updateSettings(soundEnabled = it) },
                        onToggleHaptics = { viewModel.updateSettings(hapticsEnabled = it) },
                        onToggleTrajectory = { viewModel.updateSettings(showTrajectory = it) },
                        onToggleLeftHanded = { viewModel.updateSettings(leftHandedControls = it) },
                        onResetProgress = { viewModel.resetProgress() }
                    )
                }
            }
        }
    }
}
