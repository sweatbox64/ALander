package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApogeeDatabase
import com.example.data.EndlessRunEntity
import com.example.data.GameAudioHaptics
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RealisticProgressEntity
import com.example.domain.ActiveControls
import com.example.domain.ActiveGameState
import com.example.domain.CampaignGenerator
import com.example.domain.GamePhase
import com.example.domain.HeliosSystem
import com.example.domain.LandingGrade
import com.example.domain.LevelBlueprint
import com.example.domain.LiveryId
import com.example.domain.PhysicsEngine
import com.example.domain.RealisticBodyId
import com.example.domain.RealisticGameState
import com.example.domain.RealisticPhysicsEngine
import com.example.domain.SasMode
import com.example.domain.ShipStats
import com.example.domain.UpgradeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface AppScreen {
    data object FlightDeck : AppScreen
    data object MissionAtlas : AppScreen
    data object Hangar : AppScreen
    data object EndlessHub : AppScreen
    data object RealisticHub : AppScreen
    data class ActiveGame(val levelNumber: Int, val isEndless: Boolean) : AppScreen
    data class RealisticFlight(val contractId: Int?, val isSandbox: Boolean) : AppScreen
}

class ApogeeViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ApogeeDatabase.getInstance(application)
    val repository = GameRepository(db.gameDao())
    val audioHaptics = GameAudioHaptics(application)

    private val _backstack = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.FlightDeck))
    val backstack: StateFlow<List<AppScreen>> = _backstack.asStateFlow()

    val currentScreen: AppScreen
        get() = _backstack.value.last()

    val levels: StateFlow<List<LevelProgressEntity>> = repository.levels
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profile: StateFlow<PlayerProfileEntity> = repository.profile
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity())

    val endlessRuns: StateFlow<List<EndlessRunEntity>> = repository.topEndlessRuns
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val realisticProgress: StateFlow<List<RealisticProgressEntity>> = repository.realisticProgress
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _gameState = MutableStateFlow<ActiveGameState?>(null)
    val gameState: StateFlow<ActiveGameState?> = _gameState.asStateFlow()

    private val _realisticState = MutableStateFlow<RealisticGameState?>(null)
    val realisticState: StateFlow<RealisticGameState?> = _realisticState.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private var currentEndlessSeed = Random.nextInt(1000, 999999)
    private var bestEndlessGradeThisRun: LandingGrade = LandingGrade.HARD
    private var endlessRunLogged = false
    private var physicsAccumulator = 0f

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.profile.collect { p ->
                audioHaptics.soundEnabled = p.soundEnabled
                audioHaptics.hapticsEnabled = p.hapticsEnabled
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        audioHaptics.playClick()
        _backstack.update { it + screen }
    }

    fun navigateBack() {
        audioHaptics.stopThruster()
        audioHaptics.playClick()
        // If leaving an active endless run with a streak, log it once
        val gs = _gameState.value
        if (currentScreen is AppScreen.ActiveGame && gs != null && gs.blueprint.isEndless) {
            finalizeEndlessIfNeeded(gs)
        }
        _backstack.update { stack ->
            if (stack.size > 1) stack.dropLast(1) else stack
        }
    }

    fun returnToDeck() {
        audioHaptics.stopThruster()
        audioHaptics.playClick()
        val gs = _gameState.value
        if (gs != null && gs.blueprint.isEndless) {
            finalizeEndlessIfNeeded(gs)
        }
        _backstack.value = listOf(AppScreen.FlightDeck)
    }

    fun returnToAtlas() {
        audioHaptics.stopThruster()
        audioHaptics.playClick()
        val gs = _gameState.value
        if (gs != null && gs.blueprint.isEndless) {
            finalizeEndlessIfNeeded(gs)
        }
        _backstack.value = listOf(AppScreen.FlightDeck, AppScreen.MissionAtlas)
    }

    fun setSettingsVisible(visible: Boolean) {
        audioHaptics.playClick()
        _showSettings.value = visible
    }

    fun startCampaignMission(levelNumber: Int, autoFly: Boolean = false) {
        audioHaptics.playClick()
        val p = profile.value
        val stats = buildStats(p)
        val bp = CampaignGenerator.generateCampaignLevel(levelNumber)
        physicsAccumulator = 0f
        _gameState.value = PhysicsEngine.createInitialState(
            blueprint = bp,
            stats = stats,
            startPhase = if (autoFly) GamePhase.FLYING else GamePhase.BRIEFING
        )
        if (currentScreen !is AppScreen.ActiveGame) {
            _backstack.update { it + AppScreen.ActiveGame(levelNumber, isEndless = false) }
        } else {
            _backstack.update { it.dropLast(1) + AppScreen.ActiveGame(levelNumber, isEndless = false) }
        }
    }

    fun startEndlessRun() {
        audioHaptics.playClick()
        currentEndlessSeed = Random.nextInt(1000, 999999)
        bestEndlessGradeThisRun = LandingGrade.HARD
        endlessRunLogged = false
        val p = profile.value
        val stats = buildStats(p)
        val bp = CampaignGenerator.generateEndlessLevel(streak = 0, runSeed = currentEndlessSeed)
        physicsAccumulator = 0f
        _gameState.value = PhysicsEngine.createInitialState(
            blueprint = bp,
            stats = stats,
            startPhase = GamePhase.BRIEFING,
            endlessStreak = 0,
            endlessTotalScore = 0
        )
        if (currentScreen !is AppScreen.ActiveGame) {
            _backstack.update { it + AppScreen.ActiveGame(1, isEndless = true) }
        } else {
            _backstack.update { it.dropLast(1) + AppScreen.ActiveGame(1, isEndless = true) }
        }
    }

    fun launchNextEndlessDrop() {
        val current = _gameState.value ?: return
        val p = profile.value
        val stats = buildStats(p)
        val carryFuel = (current.fuel * 0.25f).coerceAtLeast(stats.maxFuel * 0.1f)
        val bp = CampaignGenerator.generateEndlessLevel(
            streak = current.endlessStreak,
            runSeed = currentEndlessSeed
        )
        physicsAccumulator = 0f
        _gameState.value = PhysicsEngine.createInitialState(
            blueprint = bp,
            stats = stats,
            startPhase = GamePhase.FLYING,
            endlessStreak = current.endlessStreak,
            endlessTotalScore = current.endlessTotalScore,
            carryFuelBonus = carryFuel
        )
    }

    fun retryCurrentDrop() {
        val current = _gameState.value ?: return
        if (current.blueprint.isEndless) {
            finalizeEndlessIfNeeded(current)
            startEndlessRun()
        } else {
            startCampaignMission(current.blueprint.levelNumber, autoFly = true)
        }
    }

    fun beginFlying() {
        audioHaptics.playClick()
        _gameState.update { it?.copy(phase = GamePhase.FLYING) }
    }

    fun togglePause() {
        audioHaptics.stopThruster()
        _gameState.update { gs ->
            if (gs == null) null
            else when (gs.phase) {
                GamePhase.FLYING -> gs.copy(phase = GamePhase.PAUSED, controls = ActiveControls())
                GamePhase.PAUSED -> gs.copy(phase = GamePhase.FLYING)
                else -> gs
            }
        }
    }

    fun updateControls(controls: ActiveControls) {
        _gameState.update { gs ->
            if (gs == null || gs.phase != GamePhase.FLYING) gs
            else gs.copy(controls = controls)
        }
        val activeThrust = _gameState.value?.let {
            it.phase == GamePhase.FLYING && it.controls.thrust && it.fuel > 0.05f
        } ?: false
        audioHaptics.setThrusterActive(activeThrust)
    }

    fun stepSimulation(frameDtSec: Float) {
        val current = _gameState.value ?: return
        if (current.phase == GamePhase.PAUSED || current.phase == GamePhase.BRIEFING) return

        val p = profile.value
        val stats = buildStats(p)
        val clampedDt = frameDtSec.coerceIn(0f, 0.05f)
        physicsAccumulator += clampedDt

        var state = current
        var anyFuel = false
        var anyBeacon = false
        var anyScrape = false
        var anyRelay = false
        var landedNow = false
        var crashedNow = false

        var steps = 0
        while (physicsAccumulator >= PhysicsEngine.FIXED_DT && steps < 4) {
            val (next, ev) = PhysicsEngine.step(
                state = state,
                stats = stats,
                dt = PhysicsEngine.FIXED_DT,
                showTrajectory = p.showTrajectory
            )
            state = next
            if (ev.collectedFuel) anyFuel = true
            if (ev.collectedBeacon) anyBeacon = true
            if (ev.hullScraped) anyScrape = true
            if (ev.relayReached) anyRelay = true
            if (ev.landedNow) landedNow = true
            if (ev.crashedNow) crashedNow = true
            physicsAccumulator -= PhysicsEngine.FIXED_DT
            steps++
        }

        if (anyFuel) audioHaptics.playPickup(isFuel = true)
        else if (anyBeacon) audioHaptics.playPickup(isFuel = false)
        if (anyRelay) audioHaptics.playPickup(isFuel = false)
        if (anyScrape) audioHaptics.playScrape()

        val thrustOn = state.phase == GamePhase.FLYING && state.controls.thrust && state.fuel > 0.05f
        audioHaptics.setThrusterActive(thrustOn)

        if (landedNow) {
            audioHaptics.playTouchdown()
            handleLandedPersistence(state)
        } else if (crashedNow) {
            audioHaptics.playCrash()
            if (state.blueprint.isEndless) {
                finalizeEndlessIfNeeded(state)
            }
        }

        _gameState.value = state
    }

    private fun handleLandedPersistence(state: ActiveGameState) {
        val fuelPct = ((state.fuel / state.maxFuel) * 100f).toInt().coerceIn(0, 100)
        viewModelScope.launch {
            if (state.blueprint.isEndless) {
                val grade = state.landingGrade ?: LandingGrade.GOOD
                if (grade.ordinal < bestEndlessGradeThisRun.ordinal) {
                    bestEndlessGradeThisRun = grade
                }
                val bonusCredits = state.blueprint.creditReward +
                    (if (state.sideOneDone) 30 else 0) +
                    (if (state.sideTwoDone) 30 else 0)
                repository.recordEndlessDropCredit(
                    creditsEarned = bonusCredits,
                    streak = state.endlessStreak,
                    totalScore = state.endlessTotalScore
                )
                _gameState.update { it?.copy(creditsEarned = bonusCredits) }
            } else {
                val earned = repository.recordCampaignCompletion(
                    levelNumber = state.blueprint.levelNumber,
                    sideOne = state.sideOneDone,
                    sideTwo = state.sideTwoDone,
                    score = state.dropScore,
                    fuelPercent = fuelPct,
                    timeSec = state.elapsedSec,
                    baseCredits = state.blueprint.creditReward
                )
                _gameState.update { it?.copy(creditsEarned = earned) }
            }
        }
    }

    private fun finalizeEndlessIfNeeded(state: ActiveGameState) {
        if (endlessRunLogged || state.endlessStreak <= 0) return
        endlessRunLogged = true
        viewModelScope.launch {
            repository.logEndlessRun(
                streakReached = state.endlessStreak,
                totalScore = state.endlessTotalScore,
                bestGrade = bestEndlessGradeThisRun.label
            )
        }
    }

    fun purchaseUpgrade(type: UpgradeType) {
        viewModelScope.launch {
            if (repository.purchaseUpgrade(type)) {
                audioHaptics.playUpgrade()
            }
        }
    }

    fun selectLivery(livery: LiveryId) {
        viewModelScope.launch {
            if (repository.unlockOrEquipLivery(livery)) {
                audioHaptics.playUpgrade()
            }
        }
    }

    fun updateSettings(
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null,
        showTrajectory: Boolean? = null,
        leftHandedControls: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateSettings(soundEnabled, hapticsEnabled, showTrajectory, leftHandedControls)
        }
    }

    fun startRealisticContract(contractId: Int) {
        audioHaptics.playClick()
        val stats = buildStats(profile.value)
        val contract = HeliosSystem.getContract(contractId)
        _realisticState.value = RealisticPhysicsEngine.createContractState(contract, stats)
        if (currentScreen !is AppScreen.RealisticFlight) {
            _backstack.update { it + AppScreen.RealisticFlight(contractId = contractId, isSandbox = false) }
        } else {
            _backstack.update { it.dropLast(1) + AppScreen.RealisticFlight(contractId = contractId, isSandbox = false) }
        }
    }

    fun startRealisticSandbox(
        startBodyId: RealisticBodyId,
        startInOrbit: Boolean,
        infiniteFuel: Boolean
    ) {
        audioHaptics.playClick()
        val stats = buildStats(profile.value)
        _realisticState.value = RealisticPhysicsEngine.createSandboxState(
            startBodyId = startBodyId,
            startInOrbit = startInOrbit,
            infiniteFuel = infiniteFuel,
            stats = stats
        )
        if (currentScreen !is AppScreen.RealisticFlight) {
            _backstack.update { it + AppScreen.RealisticFlight(contractId = null, isSandbox = true) }
        } else {
            _backstack.update { it.dropLast(1) + AppScreen.RealisticFlight(contractId = null, isSandbox = true) }
        }
    }

    fun beginRealisticFlying() {
        audioHaptics.playClick()
        _realisticState.update { it?.copy(phase = GamePhase.FLYING) }
    }

    fun toggleRealisticPause() {
        audioHaptics.stopThruster()
        _realisticState.update { rs ->
            if (rs == null) null
            else when (rs.phase) {
                GamePhase.FLYING -> rs.copy(phase = GamePhase.PAUSED, controls = ActiveControls(), timeWarp = 1)
                GamePhase.PAUSED -> rs.copy(phase = GamePhase.FLYING)
                else -> rs
            }
        }
    }

    fun retryRealistic() {
        val rs = _realisticState.value ?: return
        if (rs.isSandbox) {
            val startBody = rs.landedOnBodyId ?: rs.diagnostics?.refBodyId ?: RealisticBodyId.TERRA
            val safeBody = if (startBody == RealisticBodyId.SOLIS) RealisticBodyId.TERRA else startBody
            startRealisticSandbox(safeBody, startInOrbit = true, infiniteFuel = rs.infiniteFuel)
        } else {
            val cid = rs.contract?.id ?: 1
            startRealisticContract(cid)
        }
    }

    fun updateRealisticControls(controls: ActiveControls) {
        _realisticState.update { rs ->
            if (rs == null || rs.phase != GamePhase.FLYING) rs
            else rs.copy(controls = controls)
        }
        val activeThrust = _realisticState.value?.let {
            it.phase == GamePhase.FLYING && it.controls.thrust && (it.infiniteFuel || it.fuel > 0.05f)
        } ?: false
        audioHaptics.setThrusterActive(activeThrust)
    }

    fun setRealisticSas(mode: SasMode) {
        audioHaptics.playClick()
        _realisticState.update { rs ->
            rs?.copy(sasMode = if (rs.sasMode == mode) SasMode.OFF else mode)
        }
    }

    fun cycleRealisticWarp() {
        audioHaptics.playClick()
        _realisticState.update { rs ->
            if (rs == null) null
            else {
                val idx = HeliosSystem.WARP_STEPS.indexOf(rs.timeWarp).coerceAtLeast(0)
                val next = HeliosSystem.WARP_STEPS[(idx + 1) % HeliosSystem.WARP_STEPS.size]
                rs.copy(timeWarp = next, warpAutoDroppedNotice = null)
            }
        }
    }

    fun setRealisticFocus(bodyId: RealisticBodyId?, overview: Boolean) {
        audioHaptics.playClick()
        val stats = buildStats(profile.value)
        _realisticState.update { rs ->
            if (rs == null) null
            else {
                val nextZoom = when {
                    overview -> 0.14f
                    bodyId != null -> 0.68f
                    else -> 0.78f
                }
                RealisticPhysicsEngine.refreshDiagnosticsAndTrajectory(
                    rs.copy(
                        focusBodyId = bodyId,
                        systemOverviewMode = overview,
                        cameraZoom = nextZoom,
                        cameraPanX = 0f,
                        cameraPanY = 0f
                    ),
                    stats
                )
            }
        }
    }

    fun applyRealisticZoomPan(zoomMultiplier: Float, panDeltaX: Float, panDeltaY: Float) {
        _realisticState.update { rs ->
            if (rs == null) null
            else rs.copy(
                cameraZoom = (rs.cameraZoom * zoomMultiplier).coerceIn(0.08f, 3.2f),
                cameraPanX = rs.cameraPanX + panDeltaX,
                cameraPanY = rs.cameraPanY + panDeltaY
            )
        }
    }

    fun stepRealisticFrame(realDtSec: Float) {
        val current = _realisticState.value ?: return
        if (current.phase == GamePhase.BRIEFING || current.phase == GamePhase.PAUSED) return
        val stats = buildStats(profile.value)
        val (next, ev) = RealisticPhysicsEngine.step(current, stats, realDtSec)

        if (ev.tookOff) audioHaptics.playPickup(isFuel = false)
        if (ev.flybyNewBody) audioHaptics.playPickup(isFuel = true)
        if (ev.warpAutoDropped) audioHaptics.playClick()
        if (ev.landedNow && !ev.completedContract) audioHaptics.playTouchdown()
        if (ev.completedContract) {
            audioHaptics.playTouchdown()
            handleRealisticCompletion(next)
        } else if (ev.crashedNow) {
            audioHaptics.playCrash()
        }

        val thrustOn = next.phase == GamePhase.FLYING && next.controls.thrust && (next.infiniteFuel || next.fuel > 0.05f)
        audioHaptics.setThrusterActive(thrustOn)
        _realisticState.value = next
    }

    private fun handleRealisticCompletion(state: RealisticGameState) {
        val c = state.contract ?: return
        viewModelScope.launch {
            val earned = repository.recordRealisticContractCompletion(
                contractId = c.id,
                bonusOne = state.bonusOneDone,
                bonusTwo = state.bonusTwoDone,
                deltaVLeft = state.deltaVRemaining,
                timeSec = state.missionElapsedRealSec,
                baseCredits = c.creditReward
            )
            _realisticState.update { it?.copy(creditsEarned = earned) }
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
            _gameState.value = null
            _realisticState.value = null
            _backstack.value = listOf(AppScreen.FlightDeck)
        }
    }

    fun buildStats(p: PlayerProfileEntity): ShipStats = ShipStats.fromLevels(
        thruster = p.thrusterLevel,
        fuelTank = p.fuelTankLevel,
        hullGear = p.hullGearLevel,
        rcsGyro = p.rcsGyroLevel,
        magnet = p.magnetLevel,
        stabilizer = p.stabilizerLevel
    )

    override fun onCleared() {
        super.onCleared()
        audioHaptics.release()
    }
}
