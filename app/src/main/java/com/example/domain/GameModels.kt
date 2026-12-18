package com.example.domain

import kotlin.math.PI

enum class WorldMode {
    FLAT_TERRAIN,
    RADIAL_BODY
}

enum class BodyVisualType {
    LUNAR,
    ASTEROID,
    RED_CANYON,
    FROZEN_MOON,
    DEEP_HORIZON
}

enum class ObjectiveType {
    COLLECT_ALL_BEACONS,
    FUEL_RESERVE,
    GENTLE_TOUCH,
    PAR_TIME,
    NO_HULL_DAMAGE,
    BULLSEYE_LANDING
}

enum class UpgradeType(
    val title: String,
    val shortCode: String,
    val description: String,
    val minLevel: Int,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int
) {
    THRUSTER(
        title = "Main Thruster",
        shortCode = "THR",
        description = "Higher engine acceleration for steep descents and heavy gravity.",
        minLevel = 1,
        maxLevel = 5,
        baseCost = 140,
        costStep = 130
    ),
    FUEL_TANK(
        title = "Fuel Reserves",
        shortCode = "FUE",
        description = "Expands cryogenic tank capacity for longer orbital burns.",
        minLevel = 1,
        maxLevel = 5,
        baseCost = 120,
        costStep = 115
    ),
    HULL_GEAR(
        title = "Hull & Struts",
        shortCode = "HUL",
        description = "Reinforces shock absorbers, safe tilt angle, and hull integrity.",
        minLevel = 1,
        maxLevel = 5,
        baseCost = 150,
        costStep = 135
    ),
    RCS_GYRO(
        title = "RCS Gyro",
        shortCode = "RCS",
        description = "Crisper rotation speed and responsive attitude damping.",
        minLevel = 1,
        maxLevel = 5,
        baseCost = 110,
        costStep = 100
    ),
    MAGNET(
        title = "Tractor Magnet",
        shortCode = "MAG",
        description = "Pulls nearby research beacons and fuel canisters into the bay.",
        minLevel = 1,
        maxLevel = 5,
        baseCost = 100,
        costStep = 95
    ),
    STABILIZER(
        title = "Auto-Level Assist",
        shortCode = "STB",
        description = "Unlocks the flight-deck stabilizer button to align and brake.",
        minLevel = 0,
        maxLevel = 3,
        baseCost = 220,
        costStep = 240
    );

    fun costForNextLevel(currentLevel: Int): Int? {
        if (currentLevel >= maxLevel) return null
        val step = (currentLevel - minLevel).coerceAtLeast(0)
        return baseCost + step * costStep
    }
}

enum class LiveryId(
    val displayName: String,
    val cost: Int,
    val hullColorHex: Long,
    val accentColorHex: Long,
    val foilColorHex: Long,
    val trimColorHex: Long,
    val subtitle: String
) {
    APOLLO_BONE(
        displayName = "Apollo Bone",
        cost = 0,
        hullColorHex = 0xFFF0EEE9,
        accentColorHex = 0xFFFF5A26,
        foilColorHex = 0xFFE5A93C,
        trimColorHex = 0xFF334155,
        subtitle = "Standard lunar expedition module"
    ),
    SAFETY_ORANGE(
        displayName = "Range Orange",
        cost = 260,
        hullColorHex = 0xFFFF5A26,
        accentColorHex = 0xFFF0EEE9,
        foilColorHex = 0xFFF8FAFC,
        trimColorHex = 0xFF1E293B,
        subtitle = "High-visibility flight test hull"
    ),
    ORBITAL_COBALT(
        displayName = "Orbital Cobalt",
        cost = 420,
        hullColorHex = 0xFF2563EB,
        accentColorHex = 0xFF38BDF8,
        foilColorHex = 0xFFF0EEE9,
        trimColorHex = 0xFF0F172A,
        subtitle = "Deep-space relay livery"
    ),
    OBSIDIAN_STEALTH(
        displayName = "Obsidian Carbon",
        cost = 650,
        hullColorHex = 0xFF1E293B,
        accentColorHex = 0xFF2DD4BF,
        foilColorHex = 0xFF64748B,
        trimColorHex = 0xFF38BDF8,
        subtitle = "Black-project thermal composite"
    );

    companion object {
        fun fromId(id: String): LiveryId = entries.firstOrNull { it.name == id } ?: APOLLO_BONE
    }
}

data class ShipStats(
    val thrustAccel: Float,
    val maxFuel: Float,
    val fuelBurnRate: Float,
    val maxSafeSpeed: Float,
    val maxSafeAngleRad: Float,
    val maxHull: Float,
    val rotationSpeed: Float,
    val angularDamping: Float,
    val magnetRadius: Float,
    val stabilizerLevel: Int
) {
    companion object {
        fun fromLevels(
            thruster: Int,
            fuelTank: Int,
            hullGear: Int,
            rcsGyro: Int,
            magnet: Int,
            stabilizer: Int
        ): ShipStats {
            return ShipStats(
                thrustAccel = 220f + (thruster - 1) * 34f,
                maxFuel = 100f + (fuelTank - 1) * 20f,
                fuelBurnRate = 18.5f - (thruster - 1) * 0.55f,
                maxSafeSpeed = 98f + (hullGear - 1) * 18f,
                maxSafeAngleRad = ((19f + (hullGear - 1) * 3f) * (PI / 180.0)).toFloat(),
                maxHull = 100f + (hullGear - 1) * 22f,
                rotationSpeed = 2.6f + (rcsGyro - 1) * 0.42f,
                angularDamping = 3.2f + (rcsGyro - 1) * 0.85f,
                magnetRadius = 38f + (magnet - 1) * 18f,
                stabilizerLevel = stabilizer
            )
        }
    }
}

data class SectorInfo(
    val number: Int,
    val name: String,
    val code: String,
    val tagline: String,
    val bodyType: BodyVisualType,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val horizonGlowHex: Long,
    val surfaceColorHex: Long,
    val surfaceShadeHex: Long
)

val CAMPAIGN_SECTORS = listOf(
    SectorInfo(
        number = 1,
        name = "Lunar Mare",
        code = "SEC-01",
        tagline = "Low-gravity basalt flats & first radial moonlets",
        bodyType = BodyVisualType.LUNAR,
        skyTopHex = 0xFF090D16,
        skyBottomHex = 0xFF141D2E,
        horizonGlowHex = 0xFF38BDF8,
        surfaceColorHex = 0xFF94A3B8,
        surfaceShadeHex = 0xFF475569
    ),
    SectorInfo(
        number = 2,
        name = "Rubble Belt",
        code = "SEC-02",
        tagline = "360° asteroid landings & drifting boulder fields",
        bodyType = BodyVisualType.ASTEROID,
        skyTopHex = 0xFF0B0E17,
        skyBottomHex = 0xFF1B1926,
        horizonGlowHex = 0xFFF59E0B,
        surfaceColorHex = 0xFF8C7E6F,
        surfaceShadeHex = 0xFF4B423A
    ),
    SectorInfo(
        number = 3,
        name = "Red Canyons",
        code = "SEC-03",
        tagline = "Heavy dunes, tight gorges & crosswind corridors",
        bodyType = BodyVisualType.RED_CANYON,
        skyTopHex = 0xFF120C14,
        skyBottomHex = 0xFF2B181A,
        horizonGlowHex = 0xFFFF5A26,
        surfaceColorHex = 0xFFB86B52,
        surfaceShadeHex = 0xFF6B3626
    ),
    SectorInfo(
        number = 4,
        name = "Frozen Moons",
        code = "SEC-04",
        tagline = "Cryo geyser vents, moving barges & twin gravity wells",
        bodyType = BodyVisualType.FROZEN_MOON,
        skyTopHex = 0xFF07111C,
        skyBottomHex = 0xFF11283B,
        horizonGlowHex = 0xFF2DD4BF,
        surfaceColorHex = 0xFFA5C9DC,
        surfaceShadeHex = 0xFF486B82
    ),
    SectorInfo(
        number = 5,
        name = "Deep Horizon",
        code = "SEC-05",
        tagline = "High-gravity relays, multi-pad drops & hazard gauntlets",
        bodyType = BodyVisualType.DEEP_HORIZON,
        skyTopHex = 0xFF070912,
        skyBottomHex = 0xFF1E1A2D,
        horizonGlowHex = 0xFFFB7185,
        surfaceColorHex = 0xFF7B879B,
        surfaceShadeHex = 0xFF333B4D
    )
)

data class SideObjectiveSpec(
    val type: ObjectiveType,
    val label: String,
    val threshold: Float = 0f
)

data class Vec2(val x: Float, val y: Float)

data class TerrainPoint(val x: Float, val y: Float)

data class FlatPadSpec(
    val id: Int,
    val label: String,
    val centerX: Float,
    val y: Float,
    val width: Float,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 0f,
    val phase: Float = 0f,
    val isRelayFirst: Boolean = false
)

data class RadialBodySpec(
    val id: Int,
    val centerX: Float,
    val centerY: Float,
    val baseRadius: Float,
    val gravityStrength: Float, // surface acceleration at baseRadius
    val contourRadii: List<Float>, // polar samples around 0..2PI
    val padAngleRad: Float?, // null for non-landing companion body
    val padArcRad: Float = 0.42f,
    val padLabel: String = "A",
    val isRelayFirst: Boolean = false
)

data class CollectibleSpec(
    val id: Int,
    val x: Float,
    val y: Float,
    val isFuel: Boolean,
    val value: Float // fuel amount if isFuel, score bonus otherwise
)

data class WindZoneSpec(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val forceX: Float,
    val forceY: Float
)

data class GeyserVentSpec(
    val x: Float,
    val y: Float,
    val dirX: Float,
    val dirY: Float,
    val length: Float,
    val halfWidth: Float,
    val force: Float,
    val cycleSec: Float,
    val activeSec: Float,
    val phaseSec: Float
)

data class DebrisSpec(
    val id: Int,
    val orbitCenterX: Float,
    val orbitCenterY: Float,
    val orbitRadiusX: Float,
    val orbitRadiusY: Float,
    val angularSpeed: Float,
    val initialPhase: Float,
    val radius: Float
)

data class LevelBlueprint(
    val levelNumber: Int, // 1..50 for campaign, or drop streak index for Endless
    val isEndless: Boolean,
    val title: String,
    val subtitle: String,
    val sector: SectorInfo,
    val mode: WorldMode,
    val gravityLabel: String,
    val worldWidth: Float,
    val worldHeight: Float,
    val flatGravity: Float,
    val terrainPoints: List<TerrainPoint> = emptyList(),
    val flatPads: List<FlatPadSpec> = emptyList(),
    val radialBodies: List<RadialBodySpec> = emptyList(),
    val spawnX: Float,
    val spawnY: Float,
    val spawnVx: Float = 0f,
    val spawnVy: Float = 0f,
    val spawnAngleRad: Float = 0f,
    val baseFuelRatio: Float = 1f,
    val collectibles: List<CollectibleSpec> = emptyList(),
    val windZones: List<WindZoneSpec> = emptyList(),
    val geyserVents: List<GeyserVentSpec> = emptyList(),
    val debris: List<DebrisSpec> = emptyList(),
    val primaryLabel: String,
    val sideOne: SideObjectiveSpec,
    val sideTwo: SideObjectiveSpec,
    val creditReward: Int
)

enum class GamePhase {
    BRIEFING,
    FLYING,
    PAUSED,
    LANDED,
    CRASHED
}

enum class LandingGrade(val label: String, val bonusMultiplier: Float) {
    NOMINAL("PERFECT TOUCHDOWN", 1.35f),
    GOOD("CLEAN LANDING", 1.1f),
    HARD("HARD CONTACT", 0.85f),
    CRASH("HULL BREACH", 0f)
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val colorHex: Long
)

data class ActiveControls(
    val rotateLeft: Boolean = false,
    val rotateRight: Boolean = false,
    val thrust: Boolean = false,
    val stabilize: Boolean = false
)

data class ActiveGameState(
    val blueprint: LevelBlueprint,
    val phase: GamePhase = GamePhase.BRIEFING,
    val shipX: Float = 0f,
    val shipY: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angleRad: Float = 0f,
    val angularVel: Float = 0f,
    val fuel: Float = 100f,
    val maxFuel: Float = 100f,
    val hull: Float = 100f,
    val maxHull: Float = 100f,
    val elapsedSec: Float = 0f,
    val relayStageCompleted: Boolean = false,
    val collectedIds: Set<Int> = emptySet(),
    val particles: List<Particle> = emptyList(),
    val trajectoryPoints: List<Vec2> = emptyList(),
    val altitude: Float = 0f,
    val verticalSpeed: Float = 0f,
    val horizontalSpeed: Float = 0f,
    val totalSpeed: Float = 0f,
    val angleErrorDeg: Float = 0f,
    val nearestPadDistance: Float = 999f,
    val nearestPadReadyState: Int = 0, // 0=neutral, 1=safe, 2=caution, 3=danger
    val activeWindForce: Boolean = false,
    val activeGeyserHit: Boolean = false,
    val shakeIntensity: Float = 0f,
    val lastHitTimeSec: Float = -10f,
    val hullDamaged: Boolean = false,
    val landedPadLabel: String? = null,
    val landedPadOffsetRatio: Float = 1f,
    val landingGrade: LandingGrade? = null,
    val sideOneDone: Boolean = false,
    val sideTwoDone: Boolean = false,
    val starsEarned: Int = 0,
    val dropScore: Int = 0,
    val creditsEarned: Int = 0,
    val crashReason: String? = null,
    val controls: ActiveControls = ActiveControls(),
    val endlessStreak: Int = 0,
    val endlessTotalScore: Int = 0,
    val magneticTarget: Vec2? = null,
    val shockRingProgress: Float = 0f,
    val cameraX: Float = 0f,
    val cameraY: Float = 0f,
    val cameraZoom: Float = 1f,
    val frameTick: Long = 0L
)
