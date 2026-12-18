package com.example.domain

enum class RealisticBodyId(val code: String, val displayName: String) {
    SOLIS("SOL", "Solis"),
    TERRA("TER", "Terra"),
    LUNA("LUN", "Luna"),
    ARES("ARS", "Ares"),
    PHOBOS("PHB", "Phobos-IV"),
    VESTA("VES", "Vesta")
}

data class RealisticBodyDef(
    val id: RealisticBodyId,
    val parentId: RealisticBodyId?,
    val orbitRadius: Double,
    val initialAngleRad: Double,
    val visualRadius: Double,
    val atmosphereRadius: Double, // 0 if airless
    val mu: Double, // G * M (surface accel = mu / r^2)
    val soiRadius: Double, // Sphere of influence radius
    val isStar: Boolean,
    val primaryColorHex: Long,
    val shadeColorHex: Long,
    val atmosphereColorHex: Long,
    val padAnglesRad: List<Double>, // local angles where landing pads sit
    val description: String
)

data class BodyKinematics(
    val id: RealisticBodyId,
    val x: Double,
    val y: Double,
    val vx: Double,
    val vy: Double
)

enum class SasMode(val shortLabel: String, val displayName: String) {
    OFF("OFF", "Manual"),
    PROGRADE("PRO", "Prograde"),
    RETROGRADE("RET", "Retrograde"),
    RADIAL_OUT("RAD", "Radial Out")
}

enum class RealisticObjectiveType {
    ORBIT_STABLE,
    LAND_BODY,
    FLYBY_LIST,
    ROUND_TRIP_LAND
}

data class RealisticBonusSpec(
    val label: String,
    val isDeltaVCheck: Boolean = false,
    val threshold: Float = 0f
)

data class RealisticContract(
    val id: Int,
    val title: String,
    val code: String,
    val difficultyLabel: String,
    val briefing: String,
    val startBodyId: RealisticBodyId,
    val startInOrbit: Boolean,
    val startOrbitAltitude: Double = 0.0,
    val startPadAngleRad: Double = -Math.PI / 2.0,
    val primaryType: RealisticObjectiveType,
    val primaryLabel: String,
    val targetBodyId: RealisticBodyId,
    val requiredFlybyIds: List<RealisticBodyId> = emptyList(),
    val targetOrbitMinAlt: Double = 0.0,
    val targetOrbitMaxAlt: Double = 0.0,
    val bonusOne: RealisticBonusSpec,
    val bonusTwo: RealisticBonusSpec,
    val creditReward: Int
)

data class TrajectoryPoint(
    val relX: Float,
    val relY: Float,
    val absX: Float,
    val absY: Float
)

data class OrbitDiagnostics(
    val refBodyId: RealisticBodyId,
    val altitude: Double,
    val relSpeed: Double,
    val radialSpeed: Double,
    val tangentialSpeed: Double,
    val apoapsisAlt: Double,
    val periapsisAlt: Double,
    val apoapsisRelPos: Vec2?,
    val periapsisRelPos: Vec2?,
    val predictedImpactBody: RealisticBodyId?,
    val predictedImpactRelPos: Vec2?,
    val isClosedOrbit: Boolean,
    val soiInterceptBody: RealisticBodyId?
)

data class RealisticGameState(
    val isSandbox: Boolean,
    val contract: RealisticContract?,
    val infiniteFuel: Boolean = false,
    val phase: GamePhase = GamePhase.BRIEFING,
    val simTimeSec: Double = 0.0,
    val missionElapsedRealSec: Float = 0f,
    val bodies: Map<RealisticBodyId, BodyKinematics> = emptyMap(),
    val shipX: Double = 0.0,
    val shipY: Double = 0.0,
    val shipVx: Double = 0.0,
    val shipVy: Double = 0.0,
    val angleRad: Float = 0f,
    val angularVel: Float = 0f,
    val fuel: Float = 100f,
    val maxFuel: Float = 100f,
    val deltaVRemaining: Int = 1800,
    val hull: Float = 100f,
    val maxHull: Float = 100f,
    val landedOnBodyId: RealisticBodyId? = null,
    val visitedBodies: Set<RealisticBodyId> = emptySet(),
    val flybyBodies: Set<RealisticBodyId> = emptySet(),
    val departedStartBody: Boolean = false,
    val stableOrbitTimerSec: Float = 0f,
    val timeWarp: Int = 1,
    val warpAutoDroppedNotice: String? = null,
    val sasMode: SasMode = SasMode.OFF,
    val focusBodyId: RealisticBodyId? = null, // null = follow ship
    val systemOverviewMode: Boolean = false,
    val cameraZoom: Float = 1.0f, // multiplier on base view
    val cameraPanX: Float = 0f,
    val cameraPanY: Float = 0f,
    val diagnostics: OrbitDiagnostics? = null,
    val trajectory: List<TrajectoryPoint> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val controls: ActiveControls = ActiveControls(),
    val angleErrorDeg: Float = 0f,
    val landingGrade: LandingGrade? = null,
    val bonusOneDone: Boolean = false,
    val bonusTwoDone: Boolean = false,
    val starsEarned: Int = 0,
    val creditsEarned: Int = 0,
    val crashReason: String? = null,
    val hullDamaged: Boolean = false,
    val landedCountInSandbox: Int = 0,
    val statusBanner: String? = null,
    val shakeIntensity: Float = 0f,
    val shockRingProgress: Float = 0f,
    val frameTick: Long = 0L
)
