package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object CampaignGenerator {

    private val sectorMissionTitles = mapOf(
        1 to listOf(
            "Tranquility Drop" to "Basic powered descent onto Mare Basin.",
            "Beacon Approach" to "Collect orbital telemetry on final approach.",
            "Crater Rim" to "Thread a narrow landing terrace past jagged walls.",
            "Low Fuel Glide" to "Conserve propellant along a gentle lateral glide.",
            "Basalt Shelf" to "High ridge approach with dual research beacons.",
            "Ridge Drift" to "Counter initial sideways velocity before touchdown.",
            "Twin Craters" to "Thread between volcanic cones onto Pad Alpha.",
            "Fuel Hop" to "Snag the drifting cryo canister for extra margin.",
            "Selene Mini" to "First 360° radial moonlet gravity well.",
            "Apogee Gate" to "Radial moonlet landing with side-orbit pickup."
        ),
        2 to listOf(
            "Ceres Outpost" to "Radial asteroid landing with lumpy contour.",
            "Tumble Zone" to "Weave past an orbiting boulder onto the beacon pad.",
            "Spinning Scar" to "Flat ridge approach inside a light rubble field.",
            "Dust Devil" to "Navigate cross-sector drift onto a short shelf.",
            "Pallas Core" to "Collect two orbital cores around a dense rock.",
            "Slingshot Pad" to "Start tangentially and bleed speed into orbit.",
            "Gravel Trench" to "Deep crater landing with twin orbiting rocks.",
            "Vesta Spire" to "Radial body with elevated landing mesa.",
            "Debris Curtain" to "Time your descent through moving asteroid shards.",
            "Belt Relay" to "Multi-pad asteroid delivery from Pad A to Pad B."
        ),
        3 to listOf(
            "Ochre Flats" to "Higher gravity touchdown over dusty dunes.",
            "Crosswind Run" to "First sustained lateral wind shear zone.",
            "Gale Basin" to "Stronger crosswinds demand proactive tilt trim.",
            "Rust Monolith" to "Radial terracotta world with atmospheric breeze.",
            "Canyon Squeeze" to "Drop between towering mesa walls onto Pad Alpha.",
            "Sandstorm Drift" to "Dual wind layers pushing opposite directions.",
            "Thermal Ridge" to "Balanced burn through high red-planet gravity.",
            "Eros Crater" to "Curved approach to a deep sheltered pad.",
            "Dust Orbit" to "Radial body surrounded by drifting ore shards.",
            "Ares Relay" to "Two-stage Martian outpost drop under crosswinds."
        ),
        4 to listOf(
            "Europa Shelf" to "Cryo ice flat with a pulsing geyser updraft.",
            "Glacier Well" to "Radial icy moon with periodic plume vents.",
            "Barge Alpha" to "First mobile landing platform in slow translation.",
            "Dual Orbit" to "Binary gravity pull between moon and asteroid.",
            "Frost Corridor" to "Time your burn between alternating cryo geysers.",
            "Enceladus Arc" to "Orbital radial landing with strong polar vents.",
            "Drift Barge" to "Moving ice pad paired with drifting fuel cells.",
            "Twin Anchors" to "Cross-body transfer around a companion ice rock.",
            "Subzero Surge" to "High-speed moving platform and orbiting shards.",
            "Cryo Relay" to "Two-pad transfer across a vented frozen shelf."
        ),
        5 to listOf(
            "Event Horizon" to "Heavy gravity drop with tight fuel budgeting.",
            "Iron Core" to "Dense radial planetoid with intense inward pull.",
            "Kepler Drift" to "Fast orbital entry over a narrow target pad.",
            "Crossfire" to "Wind shear combined with debris ring patrols.",
            "Pendulum Barge" to "High-gravity descent onto a fast-moving platform.",
            "Binary Vault" to "Twin radial bodies framing a canyon beacon.",
            "Solar Flare" to "Erratic geyser vents and tight par timer.",
            "Aphelion Run" to "Long fuel-critical traverse across jagged peaks.",
            "Obsidian Gate" to "Radial core surrounded by twin debris rings.",
            "Apex Relay" to "Final multi-pad mission through every hazard."
        )
    )

    fun generateCampaignLevel(levelNumber: Int): LevelBlueprint {
        val clamped = levelNumber.coerceIn(1, 50)
        val sectorNum = ((clamped - 1) / 10) + 1
        val indexInSector = (clamped - 1) % 10 // 0..9
        val sector = CAMPAIGN_SECTORS[sectorNum - 1]
        val titlePair = sectorMissionTitles[sectorNum]?.get(indexInSector)
            ?: ("Sector $sectorNum Drop" to "Complete a nominal surface landing.")
        val rng = Random(clamped * 7919 + sectorNum * 31)

        val useRadial = when {
            clamped <= 8 -> false
            clamped in 9..10 -> true
            sectorNum == 2 -> indexInSector in listOf(0, 1, 4, 5, 7, 9)
            sectorNum == 3 -> indexInSector in listOf(3, 8)
            sectorNum == 4 -> indexInSector in listOf(1, 3, 5, 7)
            sectorNum == 5 -> indexInSector in listOf(1, 5, 8)
            else -> false
        }

        val difficulty = (clamped - 1) / 49f // 0f..1f
        val creditReward = 110 + sectorNum * 35 + indexInSector * 14

        return if (useRadial) {
            buildRadialLevel(
                levelNumber = clamped,
                isEndless = false,
                title = titlePair.first,
                subtitle = titlePair.second,
                sector = sector,
                difficulty = difficulty,
                rng = rng,
                creditReward = creditReward,
                enableRelay = clamped in listOf(20, 50),
                enableTwinBody = clamped in listOf(34, 38, 46),
                debrisCount = when {
                    clamped < 12 -> 0
                    clamped < 22 -> if (indexInSector == 1 || indexInSector == 5) 1 else 0
                    clamped < 35 -> if (indexInSector % 2 == 1) 2 else 1
                    else -> if (indexInSector >= 7) 3 else 2
                },
                ventCount = if (sectorNum >= 4 && indexInSector in listOf(1, 5, 6, 8)) 2 else 0,
                windActive = sectorNum == 3 || (sectorNum == 5 && indexInSector >= 3)
            )
        } else {
            buildFlatLevel(
                levelNumber = clamped,
                isEndless = false,
                title = titlePair.first,
                subtitle = titlePair.second,
                sector = sector,
                difficulty = difficulty,
                rng = rng,
                creditReward = creditReward,
                enableMovingPad = sectorNum >= 4 && indexInSector in listOf(2, 6, 8, 9) || clamped in listOf(45, 50),
                enableRelay = clamped in listOf(30, 40, 50),
                debrisCount = when {
                    clamped in listOf(13, 17, 19) -> if (clamped == 19) 2 else 1
                    clamped in listOf(29, 39, 44, 49) -> 2
                    else -> 0
                },
                windCount = when {
                    sectorNum == 3 && indexInSector >= 1 -> if (indexInSector >= 5) 2 else 1
                    sectorNum == 5 && indexInSector in listOf(3, 6, 9) -> 1
                    else -> 0
                },
                ventCount = when {
                    sectorNum == 4 && indexInSector in listOf(0, 4, 9) -> if (indexInSector == 4) 2 else 1
                    sectorNum == 5 && indexInSector in listOf(6, 7, 9) -> 1
                    else -> 0
                }
            )
        }
    }

    fun generateEndlessLevel(streak: Int, runSeed: Int): LevelBlueprint {
        val dropNumber = streak + 1
        val tier = (streak / 3).coerceAtMost(6)
        val sector = CAMPAIGN_SECTORS[(streak / 2) % CAMPAIGN_SECTORS.size]
        val rng = Random(runSeed * 4999 + dropNumber * 1013)
        val difficulty = (0.12f + tier * 0.14f + rng.nextFloat() * 0.12f).coerceIn(0.1f, 1.0f)
        val useRadial = dropNumber >= 2 && rng.nextFloat() < (0.35f + tier * 0.05f).coerceAtMost(0.58f)
        val title = "Drop #${dropNumber.toString().padStart(2, '0')} • ${sector.name}"
        val subtitle = if (useRadial) "Procedural radial gravity descent" else "Procedural terrain survey drop"
        val credits = 65 + tier * 22 + (if (useRadial) 15 else 0)

        return if (useRadial) {
            buildRadialLevel(
                levelNumber = dropNumber,
                isEndless = true,
                title = title,
                subtitle = subtitle,
                sector = sector,
                difficulty = difficulty,
                rng = rng,
                creditReward = credits,
                enableRelay = false,
                enableTwinBody = tier >= 2 && rng.nextFloat() < 0.4f,
                debrisCount = (tier / 2).coerceIn(0, 3),
                ventCount = if (tier >= 2 && rng.nextFloat() < 0.45f) 1 else 0,
                windActive = tier >= 1 && rng.nextFloat() < 0.35f
            )
        } else {
            buildFlatLevel(
                levelNumber = dropNumber,
                isEndless = true,
                title = title,
                subtitle = subtitle,
                sector = sector,
                difficulty = difficulty,
                rng = rng,
                creditReward = credits,
                enableMovingPad = tier >= 1 && rng.nextFloat() < 0.45f,
                enableRelay = false,
                debrisCount = if (tier >= 1 && rng.nextFloat() < 0.5f) (1 + tier / 3).coerceAtMost(2) else 0,
                windCount = if (tier >= 1 && rng.nextFloat() < 0.45f) 1 else 0,
                ventCount = if (tier >= 2 && rng.nextFloat() < 0.4f) 1 else 0
            )
        }
    }

    private fun buildFlatLevel(
        levelNumber: Int,
        isEndless: Boolean,
        title: String,
        subtitle: String,
        sector: SectorInfo,
        difficulty: Float,
        rng: Random,
        creditReward: Int,
        enableMovingPad: Boolean,
        enableRelay: Boolean,
        debrisCount: Int,
        windCount: Int,
        ventCount: Int
    ): LevelBlueprint {
        val worldW = 920f
        val worldH = 1380f
        val gravity = 52f + difficulty * 64f + when (sector.bodyType) {
            BodyVisualType.LUNAR -> 0f
            BodyVisualType.ASTEROID -> -8f
            BodyVisualType.RED_CANYON -> 18f
            BodyVisualType.FROZEN_MOON -> 8f
            BodyVisualType.DEEP_HORIZON -> 26f
        }
        val padWidth = (158f - difficulty * 56f).coerceIn(92f, 160f)

        val primaryPadX = if (enableRelay) {
            worldW * 0.74f
        } else {
            (worldW * (0.24f + rng.nextFloat() * 0.52f)).coerceIn(150f, worldW - 150f)
        }
        val primaryPadY = (1140f + rng.nextFloat() * 80f).coerceIn(1100f, 1240f)

        val relayPad = if (enableRelay) {
            FlatPadSpec(
                id = 1,
                label = "A",
                centerX = worldW * 0.25f,
                y = primaryPadY - 60f,
                width = padWidth + 14f,
                isRelayFirst = true
            )
        } else null

        val finalPad = FlatPadSpec(
            id = if (enableRelay) 2 else 1,
            label = if (enableRelay) "B" else "A",
            centerX = primaryPadX,
            y = primaryPadY,
            width = padWidth,
            moveRange = if (enableMovingPad && !enableRelay) (75f + difficulty * 65f) else 0f,
            moveSpeed = if (enableMovingPad && !enableRelay) (0.75f + difficulty * 0.6f) else 0f,
            phase = rng.nextFloat() * (PI.toFloat() * 2f),
            isRelayFirst = false
        )

        val pads = listOfNotNull(relayPad, finalPad)

        // Generate jagged terrain contour flattening beneath static pads
        val points = mutableListOf<TerrainPoint>()
        val segments = 26
        val roughAmp = 75f + difficulty * 95f
        for (i in 0..segments) {
            val px = (i.toFloat() / segments) * worldW
            var py = primaryPadY - 30f + sin(i * 0.85f + levelNumber) * roughAmp * 0.65f +
                (rng.nextFloat() - 0.5f) * roughAmp * 0.7f
            // Higher valley walls on edges
            if (i <= 2 || i >= segments - 2) {
                py -= 130f + difficulty * 90f
            }
            // Carve flat space around static pads (or basin underneath moving pad)
            pads.forEach { pad ->
                val dx = abs(px - pad.centerX)
                val safeHalf = pad.width * 0.58f + pad.moveRange
                if (dx < safeHalf) {
                    py = if (pad.moveRange > 0f) (pad.y + 68f).coerceAtMost(worldH - 40f) else pad.y
                } else if (dx < safeHalf + 55f) {
                    val t = (dx - safeHalf) / 55f
                    val baseTarget = if (pad.moveRange > 0f) pad.y + 68f else pad.y
                    py = baseTarget * (1f - t) + py * t
                }
            }
            points.add(TerrainPoint(px, py.coerceIn(820f, worldH - 40f)))
        }

        val spawnX = when {
            enableRelay -> worldW * 0.5f
            primaryPadX < worldW * 0.5f -> worldW * 0.68f
            else -> worldW * 0.30f
        }
        val spawnY = 175f
        val spawnVx = if (difficulty > 0.25f) ((rng.nextFloat() - 0.5f) * (50f + difficulty * 55f)) else 0f

        // Collectibles (research beacons + optional fuel canister)
        val collectibles = mutableListOf<CollectibleSpec>()
        val midX = (spawnX + primaryPadX) * 0.5f
        collectibles.add(
            CollectibleSpec(
                id = 101,
                x = (midX + (rng.nextFloat() - 0.5f) * 140f).coerceIn(130f, worldW - 130f),
                y = 480f + rng.nextFloat() * 140f,
                isFuel = false,
                value = 250f
            )
        )
        if (levelNumber >= 4 || isEndless) {
            collectibles.add(
                CollectibleSpec(
                    id = 102,
                    x = (primaryPadX + (if (primaryPadX > worldW * 0.5f) -150f else 150f)).coerceIn(120f, worldW - 120f),
                    y = 740f + rng.nextFloat() * 120f,
                    isFuel = false,
                    value = 250f
                )
            )
        }
        if (levelNumber >= 8 || difficulty > 0.35f) {
            collectibles.add(
                CollectibleSpec(
                    id = 103,
                    x = (spawnX + (rng.nextFloat() - 0.5f) * 260f).coerceIn(130f, worldW - 130f),
                    y = 610f + rng.nextFloat() * 120f,
                    isFuel = true,
                    value = 28f
                )
            )
        }

        // Wind zones
        val winds = (0 until windCount).map { idx ->
            val dir = if ((idx + levelNumber) % 2 == 0) 1f else -1f
            WindZoneSpec(
                x = 60f,
                y = 400f + idx * 280f,
                width = worldW - 120f,
                height = 170f,
                forceX = dir * (28f + difficulty * 32f),
                forceY = 0f
            )
        }

        // Geyser vents (push upward near terrain)
        val vents = (0 until ventCount).map { idx ->
            val vx = if (primaryPadX > worldW * 0.5f) {
                worldW * (0.28f + idx * 0.2f)
            } else {
                worldW * (0.72f - idx * 0.2f)
            }
            GeyserVentSpec(
                x = vx,
                y = primaryPadY - 10f,
                dirX = 0f,
                dirY = -1f,
                length = 340f,
                halfWidth = 44f,
                force = 115f + difficulty * 65f,
                cycleSec = 4.2f,
                activeSec = 2.0f,
                phaseSec = idx * 1.9f
            )
        }

        // Drifting debris hazards
        val debris = (0 until debrisCount).map { idx ->
            DebrisSpec(
                id = 200 + idx,
                orbitCenterX = worldW * (0.48f + (idx - 0.5f) * 0.14f),
                orbitCenterY = 560f + idx * 210f,
                orbitRadiusX = 180f + rng.nextFloat() * 110f,
                orbitRadiusY = 30f + rng.nextFloat() * 40f,
                angularSpeed = (if (idx % 2 == 0) 0.55f else -0.65f) * (1f + difficulty * 0.4f),
                initialPhase = rng.nextFloat() * PI.toFloat() * 2f,
                radius = 22f + rng.nextFloat() * 10f
            )
        }

        val (sideOne, sideTwo) = chooseSideObjectives(
            levelNumber = levelNumber,
            isEndless = isEndless,
            hasBeacons = collectibles.any { !it.isFuel },
            difficulty = difficulty,
            rng = rng,
            isRadial = false
        )

        val gravityG = String.format("%.2fg", gravity / 98f)
        val primaryText = if (enableRelay) "Touch Pad A, then land on Pad B" else "Land safely on Pad A"

        return LevelBlueprint(
            levelNumber = levelNumber,
            isEndless = isEndless,
            title = title,
            subtitle = subtitle,
            sector = sector,
            mode = WorldMode.FLAT_TERRAIN,
            gravityLabel = gravityG,
            worldWidth = worldW,
            worldHeight = worldH,
            flatGravity = gravity,
            terrainPoints = points,
            flatPads = pads,
            spawnX = spawnX,
            spawnY = spawnY,
            spawnVx = spawnVx,
            baseFuelRatio = (1.0f - difficulty * 0.16f).coerceIn(0.82f, 1.0f),
            collectibles = collectibles,
            windZones = winds,
            geyserVents = vents,
            debris = debris,
            primaryLabel = primaryText,
            sideOne = sideOne,
            sideTwo = sideTwo,
            creditReward = creditReward
        )
    }

    private fun buildRadialLevel(
        levelNumber: Int,
        isEndless: Boolean,
        title: String,
        subtitle: String,
        sector: SectorInfo,
        difficulty: Float,
        rng: Random,
        creditReward: Int,
        enableRelay: Boolean,
        enableTwinBody: Boolean,
        debrisCount: Int,
        ventCount: Int,
        windActive: Boolean
    ): LevelBlueprint {
        val baseRadius = (185f + rng.nextFloat() * 48f)
        val gravity = 66f + difficulty * 58f
        val padAngle = (-PI / 2.0 + (rng.nextFloat() - 0.5f) * 2.2).toFloat()
        val padArc = (0.48f - difficulty * 0.14f).coerceIn(0.32f, 0.50f)

        val contourCount = 64
        val contour = (0 until contourCount).map { i ->
            val ang = (i.toFloat() / contourCount) * (PI.toFloat() * 2f)
            val distFromPad = abs(normalizeAngle(ang - padAngle))
            val relief = sin(ang * 5f + levelNumber) * 14f +
                cos(ang * 9f - levelNumber * 0.6f) * 8f +
                (rng.nextFloat() - 0.5f) * 8f
            when {
                distFromPad < padArc * 0.62f -> baseRadius
                distFromPad < padArc * 0.95f -> {
                    val t = (distFromPad - padArc * 0.62f) / (padArc * 0.33f)
                    baseRadius + relief * t
                }
                else -> baseRadius + relief
            }
        }

        val primaryBody = RadialBodySpec(
            id = 1,
            centerX = 0f,
            centerY = 0f,
            baseRadius = baseRadius,
            gravityStrength = gravity,
            contourRadii = contour,
            padAngleRad = padAngle,
            padArcRad = padArc,
            padLabel = if (enableRelay) "B" else "A",
            isRelayFirst = false
        )

        val bodies = mutableListOf(primaryBody)
        if (enableTwinBody || enableRelay) {
            val secondAngle = padAngle + PI.toFloat() * 0.85f
            val secondDist = baseRadius + 370f
            val r2 = 88f
            val contour2 = (0 until 36).map { i ->
                val a = (i / 36f) * (PI.toFloat() * 2f)
                r2 + sin(a * 4f + levelNumber) * 8f
            }
            bodies.add(
                RadialBodySpec(
                    id = 2,
                    centerX = cos(secondAngle) * secondDist,
                    centerY = sin(secondAngle) * secondDist,
                    baseRadius = r2,
                    gravityStrength = gravity * 0.52f,
                    contourRadii = contour2,
                    padAngleRad = if (enableRelay) (secondAngle + PI.toFloat()) else null,
                    padArcRad = 0.62f,
                    padLabel = "A",
                    isRelayFirst = enableRelay
                )
            )
        }

        val spawnAngle = padAngle + (if (rng.nextBoolean()) 1.55f else -1.55f)
        val spawnDist = baseRadius + 310f + rng.nextFloat() * 55f
        val spawnX = cos(spawnAngle) * spawnDist
        val spawnY = sin(spawnAngle) * spawnDist
        // Gentle orbital tangential velocity
        val tangentDir = if (spawnAngle > padAngle) -1f else 1f
        val tangentSpeed = 34f + difficulty * 32f
        val spawnVx = -sin(spawnAngle) * tangentSpeed * tangentDir
        val spawnVy = cos(spawnAngle) * tangentSpeed * tangentDir
        val spawnShipAngle = kotlin.math.atan2(cos(spawnAngle), -sin(spawnAngle))

        val collectibles = mutableListOf<CollectibleSpec>()
        val midAngle = (spawnAngle + padAngle) * 0.5f
        collectibles.add(
            CollectibleSpec(
                id = 111,
                x = cos(midAngle) * (baseRadius + 180f),
                y = sin(midAngle) * (baseRadius + 180f),
                isFuel = false,
                value = 300f
            )
        )
        collectibles.add(
            CollectibleSpec(
                id = 112,
                x = cos(padAngle + (if (spawnAngle > padAngle) -0.9f else 0.9f)) * (baseRadius + 215f),
                y = sin(padAngle + (if (spawnAngle > padAngle) -0.9f else 0.9f)) * (baseRadius + 215f),
                isFuel = true,
                value = 30f
            )
        )

        val debris = (0 until debrisCount).map { idx ->
            DebrisSpec(
                id = 300 + idx,
                orbitCenterX = 0f,
                orbitCenterY = 0f,
                orbitRadiusX = baseRadius + 115f + idx * 72f,
                orbitRadiusY = baseRadius + 115f + idx * 72f,
                angularSpeed = (if (idx % 2 == 0) 0.52f else -0.44f) * (1f + difficulty * 0.35f),
                initialPhase = idx * 2.1f + rng.nextFloat(),
                radius = 18f + rng.nextFloat() * 8f
            )
        }

        val vents = (0 until ventCount).map { idx ->
            val vAngle = padAngle + (if (idx % 2 == 0) 1.05f else -1.05f)
            GeyserVentSpec(
                x = cos(vAngle) * (baseRadius - 2f),
                y = sin(vAngle) * (baseRadius - 2f),
                dirX = cos(vAngle),
                dirY = sin(vAngle),
                length = 230f,
                halfWidth = 38f,
                force = 115f + difficulty * 45f,
                cycleSec = 4.4f,
                activeSec = 2.0f,
                phaseSec = idx * 1.7f
            )
        }

        val winds = if (windActive) {
            listOf(
                WindZoneSpec(
                    x = -460f,
                    y = -460f,
                    width = 920f,
                    height = 920f,
                    forceX = (if (levelNumber % 2 == 0) 1f else -1f) * (18f + difficulty * 18f),
                    forceY = 0f
                )
            )
        } else emptyList()

        val (sideOne, sideTwo) = chooseSideObjectives(
            levelNumber = levelNumber,
            isEndless = isEndless,
            hasBeacons = true,
            difficulty = difficulty,
            rng = rng,
            isRadial = true
        )

        return LevelBlueprint(
            levelNumber = levelNumber,
            isEndless = isEndless,
            title = title,
            subtitle = subtitle,
            sector = sector,
            mode = WorldMode.RADIAL_BODY,
            gravityLabel = String.format("%.2fg", gravity / 98f),
            worldWidth = 1040f,
            worldHeight = 1040f,
            flatGravity = gravity,
            radialBodies = bodies,
            spawnX = spawnX,
            spawnY = spawnY,
            spawnVx = spawnVx,
            spawnVy = spawnVy,
            spawnAngleRad = spawnShipAngle,
            baseFuelRatio = (1.0f - difficulty * 0.14f).coerceIn(0.84f, 1.0f),
            collectibles = collectibles,
            windZones = winds,
            geyserVents = vents,
            debris = debris,
            primaryLabel = if (enableRelay) "Touch Pad A on moonlet, land Pad B" else "Land safely on the glowing pad",
            sideOne = sideOne,
            sideTwo = sideTwo,
            creditReward = creditReward
        )
    }

    private fun chooseSideObjectives(
        levelNumber: Int,
        isEndless: Boolean,
        hasBeacons: Boolean,
        difficulty: Float,
        rng: Random,
        isRadial: Boolean
    ): Pair<SideObjectiveSpec, SideObjectiveSpec> {
        val fuelPct = (35 - (difficulty * 15).toInt()).coerceIn(20, 40)
        val parSec = (if (isRadial) 34f else 28f) + difficulty * 14f

        val pool = mutableListOf<SideObjectiveSpec>()
        if (hasBeacons) {
            pool.add(SideObjectiveSpec(ObjectiveType.COLLECT_ALL_BEACONS, "Collect research beacons"))
        }
        pool.add(SideObjectiveSpec(ObjectiveType.FUEL_RESERVE, "Finish with ≥$fuelPct% fuel", fuelPct.toFloat()))
        pool.add(SideObjectiveSpec(ObjectiveType.GENTLE_TOUCH, "Gentle touchdown", 0.58f))
        pool.add(SideObjectiveSpec(ObjectiveType.PAR_TIME, "Touch down under ${parSec.toInt()}s", parSec))
        pool.add(SideObjectiveSpec(ObjectiveType.NO_HULL_DAMAGE, "Zero hull damage"))
        pool.add(SideObjectiveSpec(ObjectiveType.BULLSEYE_LANDING, "Land near pad center", 0.34f))

        if (!isEndless && levelNumber == 1) {
            return pool.first { it.type == ObjectiveType.FUEL_RESERVE } to
                pool.first { it.type == ObjectiveType.GENTLE_TOUCH }
        }
        val shuffled = pool.shuffled(rng)
        return shuffled[0] to shuffled[1]
    }
}

fun normalizeAngle(rad: Float): Float {
    var a = rad
    while (a > PI) a -= (2.0 * PI).toFloat()
    while (a < -PI) a += (2.0 * PI).toFloat()
    return a
}
