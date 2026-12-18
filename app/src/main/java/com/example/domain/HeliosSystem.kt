package com.example.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object HeliosSystem {
    val WARP_STEPS = listOf(1, 5, 10, 25, 50)

    val bodies: List<RealisticBodyDef> = listOf(
        RealisticBodyDef(
            id = RealisticBodyId.SOLIS,
            parentId = null,
            orbitRadius = 0.0,
            initialAngleRad = 0.0,
            visualRadius = 115.0,
            atmosphereRadius = 165.0,
            mu = 1_850_000.0,
            soiRadius = 12_000.0,
            isStar = true,
            primaryColorHex = 0xFFF59E0B,
            shadeColorHex = 0xFFFF5A26,
            atmosphereColorHex = 0xFFFFB74D,
            padAnglesRad = emptyList(),
            description = "Central dwarf star. Massive gravity well—never approach the corona."
        ),
        RealisticBodyDef(
            id = RealisticBodyId.TERRA,
            parentId = RealisticBodyId.SOLIS,
            orbitRadius = 1150.0,
            initialAngleRad = -PI * 0.35,
            visualRadius = 68.0,
            atmosphereRadius = 92.0,
            mu = 250_000.0,
            soiRadius = 460.0,
            isStar = false,
            primaryColorHex = 0xFF2563EB,
            shadeColorHex = 0xFF1E3A8A,
            atmosphereColorHex = 0xFF38BDF8,
            padAnglesRad = listOf(-PI / 2.0, PI / 2.0),
            description = "Home world with thin atmosphere and equatorial recovery pads."
        ),
        RealisticBodyDef(
            id = RealisticBodyId.LUNA,
            parentId = RealisticBodyId.TERRA,
            orbitRadius = 335.0,
            initialAngleRad = 0.4,
            visualRadius = 29.0,
            atmosphereRadius = 0.0,
            mu = 16_000.0,
            soiRadius = 118.0,
            isStar = false,
            primaryColorHex = 0xFFCBD5E1,
            shadeColorHex = 0xFF64748B,
            atmosphereColorHex = 0xFF94A3B8,
            padAnglesRad = listOf(-PI / 2.0, 0.8),
            description = "Cratered airless moon orbiting Terra. Ideal first transfer target."
        ),
        RealisticBodyDef(
            id = RealisticBodyId.ARES,
            parentId = RealisticBodyId.SOLIS,
            orbitRadius = 1920.0,
            initialAngleRad = PI * 0.12,
            visualRadius = 56.0,
            atmosphereRadius = 74.0,
            mu = 155_000.0,
            soiRadius = 430.0,
            isStar = false,
            primaryColorHex = 0xFFC26444,
            shadeColorHex = 0xFF7C3220,
            atmosphereColorHex = 0xFFFF7847,
            padAnglesRad = listOf(-PI / 2.0, 0.0),
            description = "Rust-red outer planet with strong gravity and terracotta dunes."
        ),
        RealisticBodyDef(
            id = RealisticBodyId.PHOBOS,
            parentId = RealisticBodyId.ARES,
            orbitRadius = 205.0,
            initialAngleRad = 1.8,
            visualRadius = 18.0,
            atmosphereRadius = 0.0,
            mu = 8_500.0,
            soiRadius = 68.0,
            isStar = false,
            primaryColorHex = 0xFF9B8B7A,
            shadeColorHex = 0xFF4F463D,
            atmosphereColorHex = 0xFFF59E0B,
            padAnglesRad = listOf(-PI / 2.0),
            description = "Low-gravity rocky moonlet locked in tight orbit around Ares."
        ),
        RealisticBodyDef(
            id = RealisticBodyId.VESTA,
            parentId = RealisticBodyId.SOLIS,
            orbitRadius = 2620.0,
            initialAngleRad = PI * 0.88,
            visualRadius = 40.0,
            atmosphereRadius = 0.0,
            mu = 52_000.0,
            soiRadius = 280.0,
            isStar = false,
            primaryColorHex = 0xFF94A3B8,
            shadeColorHex = 0xFF334155,
            atmosphereColorHex = 0xFF2DD4BF,
            padAnglesRad = listOf(-PI / 2.0, PI / 3.0),
            description = "Distant metallic dwarf world in the outer Helios-4 belt."
        )
    )

    val bodyMap: Map<RealisticBodyId, RealisticBodyDef> = bodies.associateBy { it.id }

    fun getBody(id: RealisticBodyId): RealisticBodyDef = bodyMap.getValue(id)

    fun computeAllBodyStates(simTimeSec: Double): Map<RealisticBodyId, BodyKinematics> {
        val result = mutableMapOf<RealisticBodyId, BodyKinematics>()
        val solis = getBody(RealisticBodyId.SOLIS)
        result[solis.id] = BodyKinematics(solis.id, 0.0, 0.0, 0.0, 0.0)

        // First planets orbiting Solis
        bodies.filter { it.parentId == RealisticBodyId.SOLIS }.forEach { planet ->
            val omega = sqrt(solis.mu / (planet.orbitRadius * planet.orbitRadius * planet.orbitRadius))
            val theta = planet.initialAngleRad + omega * simTimeSec
            val px = cos(theta) * planet.orbitRadius
            val py = sin(theta) * planet.orbitRadius
            val vx = -sin(theta) * planet.orbitRadius * omega
            val vy = cos(theta) * planet.orbitRadius * omega
            result[planet.id] = BodyKinematics(planet.id, px, py, vx, vy)
        }

        // Then moons orbiting planets
        bodies.filter { it.parentId != null && it.parentId != RealisticBodyId.SOLIS }.forEach { moon ->
            val parentDef = getBody(moon.parentId!!)
            val parentState = result.getValue(parentDef.id)
            val omega = sqrt(parentDef.mu / (moon.orbitRadius * moon.orbitRadius * moon.orbitRadius))
            val theta = moon.initialAngleRad + omega * simTimeSec
            val lx = cos(theta) * moon.orbitRadius
            val ly = sin(theta) * moon.orbitRadius
            val lvx = -sin(theta) * moon.orbitRadius * omega
            val lvy = cos(theta) * moon.orbitRadius * omega
            result[moon.id] = BodyKinematics(
                moon.id,
                parentState.x + lx,
                parentState.y + ly,
                parentState.vx + lvx,
                parentState.vy + lvy
            )
        }

        return result
    }

    val contracts: List<RealisticContract> = listOf(
        RealisticContract(
            id = 1,
            code = "ORB-01",
            title = "First Circular Orbit",
            difficultyLabel = "CADET",
            briefing = "Launch off Terra's equatorial pad and establish a stable orbit above 40m altitude (below 160m) for 4 seconds.",
            startBodyId = RealisticBodyId.TERRA,
            startInOrbit = false,
            primaryType = RealisticObjectiveType.ORBIT_STABLE,
            primaryLabel = "Hold stable Terra orbit (40–160m)",
            targetBodyId = RealisticBodyId.TERRA,
            targetOrbitMinAlt = 40.0,
            targetOrbitMaxAlt = 160.0,
            bonusOne = RealisticBonusSpec("Finish with ≥35% fuel", isDeltaVCheck = true, threshold = 35f),
            bonusTwo = RealisticBonusSpec("Zero hull damage"),
            creditReward = 260
        ),
        RealisticContract(
            id = 2,
            code = "ORB-02",
            title = "Terra → Luna Transfer",
            difficultyLabel = "PILOT",
            briefing = "Depart Terra parking orbit, intercept Luna's moving gravity well, cancel orbital velocity with Retrograde SAS, and touch down softly.",
            startBodyId = RealisticBodyId.TERRA,
            startInOrbit = true,
            startOrbitAltitude = 62.0,
            primaryType = RealisticObjectiveType.LAND_BODY,
            primaryLabel = "Land safely on Luna",
            targetBodyId = RealisticBodyId.LUNA,
            bonusOne = RealisticBonusSpec("Finish with ≥30% fuel", isDeltaVCheck = true, threshold = 30f),
            bonusTwo = RealisticBonusSpec("Gentle touchdown"),
            creditReward = 360
        ),
        RealisticContract(
            id = 3,
            code = "ORB-03",
            title = "Lunar Return",
            difficultyLabel = "PILOT",
            briefing = "Lift off from Luna, burn retrograde against the Moon's orbit to drop back toward Terra, and touch down softly on home soil.",
            startBodyId = RealisticBodyId.LUNA,
            startInOrbit = false,
            primaryType = RealisticObjectiveType.LAND_BODY,
            primaryLabel = "Return and land on Terra",
            targetBodyId = RealisticBodyId.TERRA,
            bonusOne = RealisticBonusSpec("Finish with ≥28% fuel", isDeltaVCheck = true, threshold = 28f),
            bonusTwo = RealisticBonusSpec("Zero hull damage"),
            creditReward = 400
        ),
        RealisticContract(
            id = 4,
            code = "ORB-04",
            title = "Ares Hohmann Shot",
            difficultyLabel = "VETERAN",
            briefing = "Transfer from Terra orbit across interplanetary space into Ares's gravity well, use time warp to coast, and land on the red world.",
            startBodyId = RealisticBodyId.TERRA,
            startInOrbit = true,
            startOrbitAltitude = 70.0,
            primaryType = RealisticObjectiveType.LAND_BODY,
            primaryLabel = "Land safely on Ares",
            targetBodyId = RealisticBodyId.ARES,
            bonusOne = RealisticBonusSpec("Finish with ≥22% fuel", isDeltaVCheck = true, threshold = 22f),
            bonusTwo = RealisticBonusSpec("Gentle touchdown"),
            creditReward = 520
        ),
        RealisticContract(
            id = 5,
            code = "ORB-05",
            title = "Phobos Capture",
            difficultyLabel = "VETERAN",
            briefing = "Launch from Ares into orbit, match velocity with its tiny moonlet Phobos-IV, and complete a feather-light landing.",
            startBodyId = RealisticBodyId.ARES,
            startInOrbit = false,
            primaryType = RealisticObjectiveType.LAND_BODY,
            primaryLabel = "Land safely on Phobos-IV",
            targetBodyId = RealisticBodyId.PHOBOS,
            bonusOne = RealisticBonusSpec("Finish with ≥25% fuel", isDeltaVCheck = true, threshold = 25f),
            bonusTwo = RealisticBonusSpec("Zero hull damage"),
            creditReward = 580
        ),
        RealisticContract(
            id = 6,
            code = "ORB-06",
            title = "Solar Slingshot",
            difficultyLabel = "ACE",
            briefing = "Depart Terra orbit and harness Solis's immense gravity to reach distant Vesta in the outer Helios-4 belt.",
            startBodyId = RealisticBodyId.TERRA,
            startInOrbit = true,
            startOrbitAltitude = 80.0,
            primaryType = RealisticObjectiveType.LAND_BODY,
            primaryLabel = "Land safely on Vesta",
            targetBodyId = RealisticBodyId.VESTA,
            bonusOne = RealisticBonusSpec("Finish with ≥18% fuel", isDeltaVCheck = true, threshold = 18f),
            bonusTwo = RealisticBonusSpec("Gentle touchdown"),
            creditReward = 680
        ),
        RealisticContract(
            id = 7,
            code = "ORB-07",
            title = "Grand Tour Flyby",
            difficultyLabel = "ACE",
            briefing = "Swing within orbital proximity of Luna, Ares, and Vesta in a single expedition, then touch down on any world.",
            startBodyId = RealisticBodyId.TERRA,
            startInOrbit = true,
            startOrbitAltitude = 72.0,
            primaryType = RealisticObjectiveType.FLYBY_LIST,
            primaryLabel = "Fly by Luna, Ares & Vesta, then land",
            targetBodyId = RealisticBodyId.VESTA,
            requiredFlybyIds = listOf(RealisticBodyId.LUNA, RealisticBodyId.ARES, RealisticBodyId.VESTA),
            bonusOne = RealisticBonusSpec("Finish with ≥15% fuel", isDeltaVCheck = true, threshold = 15f),
            bonusTwo = RealisticBonusSpec("Zero hull damage"),
            creditReward = 820
        ),
        RealisticContract(
            id = 8,
            code = "ORB-08",
            title = "Apex Belt Return",
            difficultyLabel = "COMMANDER",
            briefing = "Liftoff from distant Vesta, plot an inbound transfer back to the inner system, and bring the lander safely home to Terra.",
            startBodyId = RealisticBodyId.VESTA,
            startInOrbit = false,
            primaryType = RealisticObjectiveType.ROUND_TRIP_LAND,
            primaryLabel = "Return from Vesta and land on Terra",
            targetBodyId = RealisticBodyId.TERRA,
            bonusOne = RealisticBonusSpec("Finish with ≥15% fuel", isDeltaVCheck = true, threshold = 15f),
            bonusTwo = RealisticBonusSpec("Gentle touchdown"),
            creditReward = 1000
        )
    )

    fun getContract(id: Int): RealisticContract =
        contracts.firstOrNull { it.id == id } ?: contracts.first()
}
