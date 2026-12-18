package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object PhysicsEngine {
    const val FIXED_DT = 1f / 60f
    const val SHIP_COLLISION_RADIUS = 16f
    const val SHIP_FOOT_CLEARANCE = 22f

    data class StepEvents(
        val collectedFuel: Boolean = false,
        val collectedBeacon: Boolean = false,
        val hullScraped: Boolean = false,
        val relayReached: Boolean = false,
        val landedNow: Boolean = false,
        val crashedNow: Boolean = false
    )

    fun createInitialState(
        blueprint: LevelBlueprint,
        stats: ShipStats,
        startPhase: GamePhase = GamePhase.BRIEFING,
        endlessStreak: Int = 0,
        endlessTotalScore: Int = 0,
        carryFuelBonus: Float = 0f
    ): ActiveGameState {
        val startingFuel = (stats.maxFuel * blueprint.baseFuelRatio + carryFuelBonus).coerceIn(
            stats.maxFuel * 0.65f,
            stats.maxFuel
        )
        val initial = ActiveGameState(
            blueprint = blueprint,
            phase = startPhase,
            shipX = blueprint.spawnX,
            shipY = blueprint.spawnY,
            vx = blueprint.spawnVx,
            vy = blueprint.spawnVy,
            angleRad = blueprint.spawnAngleRad,
            fuel = startingFuel,
            maxFuel = stats.maxFuel,
            hull = stats.maxHull,
            maxHull = stats.maxHull,
            endlessStreak = endlessStreak,
            endlessTotalScore = endlessTotalScore,
            cameraX = if (blueprint.mode == WorldMode.FLAT_TERRAIN) blueprint.worldWidth * 0.5f else 0f,
            cameraY = if (blueprint.mode == WorldMode.FLAT_TERRAIN) blueprint.worldHeight * 0.52f else 0f,
            cameraZoom = if (blueprint.mode == WorldMode.FLAT_TERRAIN) 0.92f else 0.9f
        )
        return updateTelemetryAndCamera(initial, stats, FIXED_DT)
    }

    fun step(
        state: ActiveGameState,
        stats: ShipStats,
        dt: Float,
        showTrajectory: Boolean
    ): Pair<ActiveGameState, StepEvents> {
        if (state.phase != GamePhase.FLYING) {
            // Still animate particles/shock ring after landing/crash
            val decayed = state.copy(
                particles = updateParticles(state.particles, dt),
                shockRingProgress = (state.shockRingProgress + dt * 1.6f).coerceAtMost(1f),
                shakeIntensity = (state.shakeIntensity - dt * 28f).coerceAtLeast(0f)
            )
            return decayed to StepEvents()
        }

        val bp = state.blueprint
        var x = state.shipX
        var y = state.shipY
        var vx = state.vx
        var vy = state.vy
        var angle = state.angleRad
        var angVel = state.angularVel
        var fuel = state.fuel
        var hull = state.hull
        var elapsed = state.elapsedSec + dt
        var hullDamaged = state.hullDamaged
        var lastHit = state.lastHitTimeSec
        var relayDone = state.relayStageCompleted
        var shake = (state.shakeIntensity - dt * 24f).coerceAtLeast(0f)
        val collected = state.collectedIds.toMutableSet()
        val particles = updateParticles(state.particles, dt).toMutableList()
        var events = StepEvents()

        val idealUpAngle = computeIdealUpAngle(bp, x, y)
        var thrustActive = state.controls.thrust && fuel > 0.01f
        var stabilizeActive = state.controls.stabilize && stats.stabilizerLevel > 0 && fuel > 0.01f

        // Rotation controls
        val rotInput = (if (state.controls.rotateRight) 1f else 0f) - (if (state.controls.rotateLeft) 1f else 0f)
        if (rotInput != 0f) {
            angVel += rotInput * stats.rotationSpeed * 6.5f * dt
            angVel = angVel.coerceIn(-stats.rotationSpeed * 1.35f, stats.rotationSpeed * 1.35f)
            // Small RCS puff particles
            if (state.frameTick % 2L == 0L) {
                val side = -rotInput
                val perpX = cos(angle) * side
                val perpY = sin(angle) * side
                particles.add(
                    Particle(
                        x = x - perpX * 14f,
                        y = y - perpY * 14f,
                        vx = vx - perpX * 65f + (Random.nextFloat() - 0.5f) * 20f,
                        vy = vy - perpY * 65f + (Random.nextFloat() - 0.5f) * 20f,
                        life = 0.22f,
                        maxLife = 0.22f,
                        size = 3.2f,
                        colorHex = 0xFFE2E8F0
                    )
                )
            }
        } else {
            val damp = (1f - stats.angularDamping * dt).coerceAtLeast(0f)
            angVel *= damp
        }

        // Auto-level stabilizer assist (when unlocked & held)
        if (stabilizeActive) {
            val err = normalizeAngle(idealUpAngle - angle)
            val gain = 3.2f + stats.stabilizerLevel * 1.4f
            angVel += err * gain * dt * 3.0f
            angVel *= (1f - dt * 6f).coerceAtLeast(0f)
            val speed = hypot(vx, vy)
            if (speed > 8f) {
                val brakeAccel = (95f + stats.stabilizerLevel * 45f)
                val bx = -(vx / speed) * brakeAccel
                val by = -(vy / speed) * brakeAccel
                vx += bx * dt
                vy += by * dt
                fuel = (fuel - 10.5f * dt).coerceAtLeast(0f)
                if (state.frameTick % 2L == 0L) {
                    particles.add(
                        Particle(
                            x = x + (vx / speed) * 16f,
                            y = y + (vy / speed) * 16f,
                            vx = (vx / speed) * 90f,
                            vy = (vy / speed) * 90f,
                            life = 0.25f,
                            maxLife = 0.25f,
                            size = 4.5f,
                            colorHex = 0xFF38BDF8
                        )
                    )
                }
            }
        }

        angle = normalizeAngle(angle + angVel * dt)

        // Gravity acceleration
        val (gx, gy) = computeGravity(bp, x, y)
        vx += gx * dt
        vy += gy * dt

        // Crosswind zones
        var inWind = false
        bp.windZones.forEach { w ->
            if (x in w.x..(w.x + w.width) && y in w.y..(w.y + w.height)) {
                vx += w.forceX * dt
                vy += w.forceY * dt
                inWind = true
            }
        }

        // Cryo geyser vents
        var hitGeyser = false
        bp.geyserVents.forEach { v ->
            if (isGeyserActive(v, elapsed)) {
                val dx = x - v.x
                val dy = y - v.y
                val proj = dx * v.dirX + dy * v.dirY
                val perp = abs(dx * (-v.dirY) + dy * v.dirX)
                if (proj in 0f..v.length && perp <= v.halfWidth) {
                    val falloff = (1f - proj / v.length).coerceIn(0.25f, 1f)
                    vx += v.dirX * v.force * falloff * dt
                    vy += v.dirY * v.force * falloff * dt
                    hitGeyser = true
                }
            }
        }

        // Main thruster force
        if (thrustActive) {
            val dirX = sin(angle)
            val dirY = -cos(angle)
            vx += dirX * stats.thrustAccel * dt
            vy += dirY * stats.thrustAccel * dt
            fuel = (fuel - stats.fuelBurnRate * dt).coerceAtLeast(0f)

            // Spawn hot orange/amber flame plume
            val nozzleX = x - dirX * 18f
            val nozzleY = y - dirY * 18f
            repeat(2) {
                val spread = (Random.nextFloat() - 0.5f) * 0.45f
                val eject = 150f + Random.nextFloat() * 110f
                val pDirX = -sin(angle + spread)
                val pDirY = cos(angle + spread)
                particles.add(
                    Particle(
                        x = nozzleX + (Random.nextFloat() - 0.5f) * 5f,
                        y = nozzleY + (Random.nextFloat() - 0.5f) * 5f,
                        vx = vx + pDirX * eject,
                        vy = vy + pDirY * eject,
                        life = 0.24f + Random.nextFloat() * 0.14f,
                        maxLife = 0.38f,
                        size = 4.8f + Random.nextFloat() * 4f,
                        colorHex = if (Random.nextFloat() < 0.65f) 0xFFFF5A26 else 0xFFFDE047
                    )
                )
            }
        }

        // Integrate position
        x += vx * dt
        y += vy * dt

        // Soft orbital boundary containment for flat mode
        if (bp.mode == WorldMode.FLAT_TERRAIN) {
            if (x < 24f) { x = 24f; vx = abs(vx) * 0.35f }
            if (x > bp.worldWidth - 24f) { x = bp.worldWidth - 24f; vx = -abs(vx) * 0.35f }
            if (y < 36f) { y = 36f; vy = abs(vy) * 0.3f }
        } else {
            // Soft outer boundary ring for radial space
            val distOrigin = hypot(x, y)
            if (distOrigin > 720f) {
                val nx = x / distOrigin
                val ny = y / distOrigin
                x = nx * 720f
                y = ny * 720f
                val dot = vx * nx + vy * ny
                if (dot > 0f) {
                    vx -= nx * dot * 1.3f
                    vy -= ny * dot * 1.3f
                }
            }
        }

        // Tractor magnet + collectibles check
        var magTarget: Vec2? = null
        bp.collectibles.forEach { c ->
            if (!collected.contains(c.id)) {
                val d = hypot(c.x - x, c.y - y)
                if (d < 28f) {
                    collected.add(c.id)
                    if (c.isFuel) {
                        fuel = (fuel + c.value).coerceAtMost(stats.maxFuel)
                        events = events.copy(collectedFuel = true)
                    } else {
                        events = events.copy(collectedBeacon = true)
                    }
                    repeat(10) {
                        val a = Random.nextFloat() * PI.toFloat() * 2f
                        particles.add(
                            Particle(
                                x = c.x, y = c.y,
                                vx = cos(a) * (40f + Random.nextFloat() * 60f),
                                vy = sin(a) * (40f + Random.nextFloat() * 60f),
                                life = 0.45f, maxLife = 0.45f, size = 4f,
                                colorHex = if (c.isFuel) 0xFF2DD4BF else 0xFF38BDF8
                            )
                        )
                    }
                } else if (d < stats.magnetRadius) {
                    magTarget = Vec2(c.x, c.y)
                    // Subtle auto-collect pull when right inside magnet envelope
                    if (d < stats.magnetRadius * 0.72f) {
                        collected.add(c.id)
                        if (c.isFuel) {
                            fuel = (fuel + c.value).coerceAtMost(stats.maxFuel)
                            events = events.copy(collectedFuel = true)
                        } else {
                            events = events.copy(collectedBeacon = true)
                        }
                    }
                }
            }
        }

        // Orbiting debris collision
        bp.debris.forEach { d ->
            val pos = debrisPosition(d, elapsed)
            val dist = hypot(x - pos.x, y - pos.y)
            val hitDist = d.radius + SHIP_COLLISION_RADIUS
            if (dist < hitDist && dist > 0.001f) {
                val nx = (x - pos.x) / dist
                val ny = (y - pos.y) / dist
                x = pos.x + nx * (hitDist + 2f)
                y = pos.y + ny * (hitDist + 2f)
                val relSpeed = abs(vx * nx + vy * ny)
                vx = vx * 0.45f + nx * (65f + relSpeed * 0.45f)
                vy = vy * 0.45f + ny * (65f + relSpeed * 0.45f)
                if (elapsed - lastHit > 0.45f) {
                    lastHit = elapsed
                    hull = (hull - (28f + relSpeed * 0.28f)).coerceAtLeast(0f)
                    hullDamaged = true
                    shake = 12f
                    events = events.copy(hullScraped = true)
                    spawnSparks(particles, x - nx * 12f, y - ny * 12f, 10, 0xFFF59E0B)
                }
            }
        }

        if (hull <= 0f) {
            return crashState(
                state.copy(
                    shipX = x, shipY = y, vx = vx, vy = vy, angleRad = angle,
                    fuel = fuel, hull = 0f, hullDamaged = true, elapsedSec = elapsed,
                    collectedIds = collected, particles = particles, shakeIntensity = 20f
                ),
                reason = "Debris impact destroyed the hull"
            ) to events.copy(crashedNow = true)
        }

        // Terrain / Radial Body surface contact check
        val speed = hypot(vx, vy)
        if (bp.mode == WorldMode.FLAT_TERRAIN) {
            val activePadHit = bp.flatPads.firstOrNull { pad ->
                val padX = flatPadCurrentX(pad, elapsed)
                val inX = abs(x - padX) <= pad.width * 0.5f - 6f
                val footY = y + SHIP_FOOT_CLEARANCE
                inX && footY >= pad.y && y - 14f <= pad.y + 12f && vy >= -12f
            }
            if (activePadHit != null) {
                val padX = flatPadCurrentX(activePadHit, elapsed)
                val angleErr = abs(normalizeAngle(angle))
                val isRelayPad = activePadHit.isRelayFirst && !relayDone
                val isTargetOk = !activePadHit.isRelayFirst && (!bp.flatPads.any { it.isRelayFirst } || relayDone)
                if (speed <= stats.maxSafeSpeed && angleErr <= stats.maxSafeAngleRad) {
                    if (isRelayPad) {
                        relayDone = true
                        y = activePadHit.y - SHIP_FOOT_CLEARANCE - 2f
                        vy = -48f // gentle launch bounce ready for hop to Pad B
                        vx *= 0.4f
                        events = events.copy(relayReached = true)
                        spawnSparks(particles, x, activePadHit.y, 14, 0xFF2DD4BF)
                    } else if (isTargetOk) {
                        val offsetRatio = (abs(x - padX) / (activePadHit.width * 0.5f)).coerceIn(0f, 1f)
                        val landed = evaluateLanding(
                            base = state.copy(
                                shipX = x, shipY = activePadHit.y - SHIP_FOOT_CLEARANCE,
                                vx = 0f, vy = 0f, angleRad = 0f, angularVel = 0f,
                                fuel = fuel, hull = hull, hullDamaged = hullDamaged,
                                elapsedSec = elapsed, relayStageCompleted = relayDone,
                                collectedIds = collected, particles = particles,
                                landedPadLabel = activePadHit.label,
                                landedPadOffsetRatio = offsetRatio,
                                shockRingProgress = 0.05f, shakeIntensity = 5f
                            ),
                            impactSpeed = speed,
                            maxSafeSpeed = stats.maxSafeSpeed
                        )
                        return landed to events.copy(landedNow = true)
                    } else {
                        // Wrong pad order -> gentle bounce reminder
                        y = activePadHit.y - SHIP_FOOT_CLEARANCE - 2f
                        vy = -55f
                    }
                } else {
                    val reason = if (speed > stats.maxSafeSpeed) {
                        "Touchdown too fast (${speed.toInt()} m/s)"
                    } else {
                        "Landing angle too steep (${Math.toDegrees(angleErr.toDouble()).toInt()}°)"
                    }
                    return crashState(
                        state.copy(
                            shipX = x, shipY = activePadHit.y - SHIP_FOOT_CLEARANCE,
                            vx = vx, vy = vy, angleRad = angle, fuel = fuel, hull = 0f,
                            hullDamaged = true, elapsedSec = elapsed,
                            collectedIds = collected, particles = particles
                        ),
                        reason = reason
                    ) to events.copy(crashedNow = true)
                }
            } else {
                // Check raw terrain height collision
                val groundY = sampleTerrainHeight(bp.terrainPoints, x)
                if (y + SHIP_FOOT_CLEARANCE >= groundY) {
                    if (speed < stats.maxSafeSpeed * 0.42f && hull > 30f && elapsed - lastHit > 0.5f) {
                        // Glancing scrape bounce if moving very slowly
                        y = groundY - SHIP_FOOT_CLEARANCE - 2f
                        vy = -maxOf(42f, abs(vy) * 0.6f)
                        hull = (hull - 24f).coerceAtLeast(1f)
                        hullDamaged = true
                        lastHit = elapsed
                        shake = 9f
                        events = events.copy(hullScraped = true)
                        spawnSparks(particles, x, groundY, 10, 0xFFF59E0B)
                    } else {
                        return crashState(
                            state.copy(
                                shipX = x, shipY = groundY - 12f,
                                vx = vx, vy = vy, angleRad = angle, fuel = fuel, hull = 0f,
                                hullDamaged = true, elapsedSec = elapsed,
                                collectedIds = collected, particles = particles
                            ),
                            reason = "Missed the landing zone"
                        ) to events.copy(crashedNow = true)
                    }
                }
            }
        } else {
            // RADIAL_BODY collision check
            for (body in bp.radialBodies) {
                val dx = x - body.centerX
                val dy = y - body.centerY
                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                val surfAngle = atan2(dy, dx)
                val surfRadius = sampleRadialRadius(body, surfAngle)
                if (dist - SHIP_FOOT_CLEARANCE <= surfRadius) {
                    val nx = dx / dist
                    val ny = dy / dist
                    val upAngle = atan2(nx, -ny)
                    val angleErr = abs(normalizeAngle(angle - upAngle))
                    val radialInwardSpeed = -(vx * nx + vy * ny)
                    val onPad = body.padAngleRad != null &&
                        abs(normalizeAngle(surfAngle - body.padAngleRad)) <= body.padArcRad * 0.5f

                    if (onPad && speed <= stats.maxSafeSpeed && angleErr <= stats.maxSafeAngleRad) {
                        val isRelayPad = body.isRelayFirst && !relayDone
                        val needRelay = bp.radialBodies.any { it.isRelayFirst } && !relayDone
                        if (isRelayPad) {
                            relayDone = true
                            val pushR = surfRadius + SHIP_FOOT_CLEARANCE + 4f
                            x = body.centerX + nx * pushR
                            y = body.centerY + ny * pushR
                            vx = nx * 56f
                            vy = ny * 56f
                            events = events.copy(relayReached = true)
                            spawnSparks(particles, body.centerX + nx * surfRadius, body.centerY + ny * surfRadius, 14, 0xFF2DD4BF)
                        } else if (!needRelay) {
                            val padAng = body.padAngleRad ?: surfAngle
                            val offsetRatio = (abs(normalizeAngle(surfAngle - padAng)) / (body.padArcRad * 0.5f)).coerceIn(0f, 1f)
                            val landR = surfRadius + SHIP_FOOT_CLEARANCE
                            val landed = evaluateLanding(
                                base = state.copy(
                                    shipX = body.centerX + nx * landR,
                                    shipY = body.centerY + ny * landR,
                                    vx = 0f, vy = 0f,
                                    angleRad = upAngle, angularVel = 0f,
                                    fuel = fuel, hull = hull, hullDamaged = hullDamaged,
                                    elapsedSec = elapsed, relayStageCompleted = relayDone,
                                    collectedIds = collected, particles = particles,
                                    landedPadLabel = body.padLabel,
                                    landedPadOffsetRatio = offsetRatio,
                                    shockRingProgress = 0.05f, shakeIntensity = 5f
                                ),
                                impactSpeed = maxOf(speed, radialInwardSpeed),
                                maxSafeSpeed = stats.maxSafeSpeed
                            )
                            return landed to events.copy(landedNow = true)
                        } else {
                            val pushR = surfRadius + SHIP_FOOT_CLEARANCE + 4f
                            x = body.centerX + nx * pushR
                            y = body.centerY + ny * pushR
                            vx = nx * 55f
                            vy = ny * 55f
                        }
                    } else if (!onPad && speed < stats.maxSafeSpeed * 0.4f && hull > 30f && elapsed - lastHit > 0.5f) {
                        val pushR = surfRadius + SHIP_FOOT_CLEARANCE + 3f
                        x = body.centerX + nx * pushR
                        y = body.centerY + ny * pushR
                        vx = nx * 48f
                        vy = ny * 48f
                        hull = (hull - 24f).coerceAtLeast(1f)
                        hullDamaged = true
                        lastHit = elapsed
                        shake = 9f
                        events = events.copy(hullScraped = true)
                        spawnSparks(particles, body.centerX + nx * surfRadius, body.centerY + ny * surfRadius, 10, 0xFFF59E0B)
                    } else {
                        val reason = when {
                            !onPad -> "Impacted off-pad terrain"
                            speed > stats.maxSafeSpeed -> "Touchdown too fast (${speed.toInt()} m/s)"
                            else -> "Angle misaligned (${Math.toDegrees(angleErr.toDouble()).toInt()}°)"
                        }
                        return crashState(
                            state.copy(
                                shipX = body.centerX + nx * (surfRadius + 10f),
                                shipY = body.centerY + ny * (surfRadius + 10f),
                                vx = vx, vy = vy, angleRad = angle, fuel = fuel, hull = 0f,
                                hullDamaged = true, elapsedSec = elapsed,
                                collectedIds = collected, particles = particles
                            ),
                            reason = reason
                        ) to events.copy(crashedNow = true)
                    }
                }
            }
        }

        val trajectory = if (showTrajectory && state.frameTick % 2L == 0L) {
            predictTrajectory(bp, x, y, vx, vy)
        } else {
            state.trajectoryPoints
        }

        val nextState = state.copy(
            shipX = x,
            shipY = y,
            vx = vx,
            vy = vy,
            angleRad = angle,
            angularVel = angVel,
            fuel = fuel,
            hull = hull,
            elapsedSec = elapsed,
            relayStageCompleted = relayDone,
            collectedIds = collected,
            particles = particles,
            trajectoryPoints = trajectory,
            activeWindForce = inWind,
            activeGeyserHit = hitGeyser,
            shakeIntensity = shake,
            lastHitTimeSec = lastHit,
            hullDamaged = hullDamaged,
            magneticTarget = magTarget,
            frameTick = state.frameTick + 1L
        )
        return updateTelemetryAndCamera(nextState, stats, dt) to events
    }

    private fun evaluateLanding(
        base: ActiveGameState,
        impactSpeed: Float,
        maxSafeSpeed: Float
    ): ActiveGameState {
        val ratio = (impactSpeed / maxSafeSpeed).coerceIn(0f, 1.5f)
        val grade = when {
            ratio <= 0.50f -> LandingGrade.NOMINAL
            ratio <= 0.78f -> LandingGrade.GOOD
            else -> LandingGrade.HARD
        }
        val fuelPct = ((base.fuel / base.maxFuel) * 100f).toInt().coerceIn(0, 100)
        val sideOneDone = evaluateObjective(base.blueprint.sideOne, base, fuelPct, impactSpeed, maxSafeSpeed)
        val sideTwoDone = evaluateObjective(base.blueprint.sideTwo, base, fuelPct, impactSpeed, maxSafeSpeed)
        val stars = 1 + (if (sideOneDone) 1 else 0) + (if (sideTwoDone) 1 else 0)
        val beaconCount = base.blueprint.collectibles.count { !it.isFuel && base.collectedIds.contains(it.id) }
        val baseScore = (500 + fuelPct * 8 + beaconCount * 250 + (if (sideOneDone) 300 else 0) + (if (sideTwoDone) 300 else 0))
        val streakMult = if (base.blueprint.isEndless) 1f + base.endlessStreak * 0.25f else 1f
        val dropScore = (baseScore * grade.bonusMultiplier * streakMult).toInt()
        val burst = base.particles.toMutableList()
        spawnSparks(burst, base.shipX, base.shipY + 18f, 18, 0xFF2DD4BF)

        return base.copy(
            phase = GamePhase.LANDED,
            landingGrade = grade,
            sideOneDone = sideOneDone,
            sideTwoDone = sideTwoDone,
            starsEarned = stars,
            dropScore = dropScore,
            particles = burst,
            endlessStreak = if (base.blueprint.isEndless) base.endlessStreak + 1 else 0,
            endlessTotalScore = if (base.blueprint.isEndless) base.endlessTotalScore + dropScore else dropScore
        )
    }

    private fun evaluateObjective(
        spec: SideObjectiveSpec,
        state: ActiveGameState,
        fuelPct: Int,
        impactSpeed: Float,
        maxSafeSpeed: Float
    ): Boolean = when (spec.type) {
        ObjectiveType.COLLECT_ALL_BEACONS -> {
            val req = state.blueprint.collectibles.filter { !it.isFuel }
            req.isNotEmpty() && req.all { state.collectedIds.contains(it.id) }
        }
        ObjectiveType.FUEL_RESERVE -> fuelPct >= spec.threshold.toInt()
        ObjectiveType.GENTLE_TOUCH -> impactSpeed <= maxSafeSpeed * spec.threshold
        ObjectiveType.PAR_TIME -> state.elapsedSec <= spec.threshold
        ObjectiveType.NO_HULL_DAMAGE -> !state.hullDamaged
        ObjectiveType.BULLSEYE_LANDING -> state.landedPadOffsetRatio <= spec.threshold
    }

    private fun crashState(state: ActiveGameState, reason: String): ActiveGameState {
        val boom = state.particles.toMutableList()
        spawnSparks(boom, state.shipX, state.shipY, 34, 0xFFFF5A26)
        spawnSparks(boom, state.shipX, state.shipY, 18, 0xFFFDE047)
        spawnSparks(boom, state.shipX, state.shipY, 14, 0xFFF0EEE9)
        return state.copy(
            phase = GamePhase.CRASHED,
            landingGrade = LandingGrade.CRASH,
            crashReason = reason,
            particles = boom,
            shakeIntensity = 22f,
            shockRingProgress = 0.05f
        )
    }

    private fun spawnSparks(
        list: MutableList<Particle>,
        x: Float,
        y: Float,
        count: Int,
        colorHex: Long
    ) {
        repeat(count) {
            val a = Random.nextFloat() * PI.toFloat() * 2f
            val spd = 45f + Random.nextFloat() * 190f
            val life = 0.35f + Random.nextFloat() * 0.5f
            list.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    life = life,
                    maxLife = life,
                    size = 3f + Random.nextFloat() * 4.5f,
                    colorHex = colorHex
                )
            )
        }
    }

    private fun updateParticles(list: List<Particle>, dt: Float): List<Particle> {
        if (list.isEmpty()) return list
        val next = ArrayList<Particle>(list.size)
        for (p in list) {
            val rem = p.life - dt
            if (rem > 0f) {
                next.add(p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = rem))
            }
        }
        return if (next.size > 160) next.takeLast(160) else next
    }

    fun computeGravity(bp: LevelBlueprint, x: Float, y: Float): Pair<Float, Float> {
        if (bp.mode == WorldMode.FLAT_TERRAIN) return 0f to bp.flatGravity
        var gx = 0f
        var gy = 0f
        bp.radialBodies.forEach { body ->
            val dx = body.centerX - x
            val dy = body.centerY - y
            val dist = hypot(dx, dy).coerceAtLeast(body.baseRadius * 0.72f)
            val accel = body.gravityStrength * (body.baseRadius / dist).pow(1.28f)
            gx += (dx / dist) * accel
            gy += (dy / dist) * accel
        }
        return gx to gy
    }

    private fun computeIdealUpAngle(bp: LevelBlueprint, x: Float, y: Float): Float {
        if (bp.mode == WorldMode.FLAT_TERRAIN) return 0f
        val nearest = bp.radialBodies.minByOrNull { hypot(x - it.centerX, y - it.centerY) - it.baseRadius }
            ?: return 0f
        val dx = x - nearest.centerX
        val dy = y - nearest.centerY
        return atan2(dx, -dy)
    }

    fun predictTrajectory(bp: LevelBlueprint, x: Float, y: Float, vx: Float, vy: Float): List<Vec2> {
        val pts = mutableListOf<Vec2>()
        var px = x
        var py = y
        var pvx = vx
        var pvy = vy
        val stepDt = 0.11f
        for (i in 0 until 28) {
            val (gx, gy) = computeGravity(bp, px, py)
            pvx += gx * stepDt
            pvy += gy * stepDt
            px += pvx * stepDt
            py += pvy * stepDt
            pts.add(Vec2(px, py))
            if (bp.mode == WorldMode.FLAT_TERRAIN) {
                if (py >= sampleTerrainHeight(bp.terrainPoints, px)) break
            } else {
                val hit = bp.radialBodies.any { hypot(px - it.centerX, py - it.centerY) <= it.baseRadius }
                if (hit) break
            }
        }
        return pts
    }

    private fun updateTelemetryAndCamera(
        state: ActiveGameState,
        stats: ShipStats,
        dt: Float
    ): ActiveGameState {
        val bp = state.blueprint
        val totalSpd = hypot(state.vx, state.vy)
        val idealAngle = computeIdealUpAngle(bp, state.shipX, state.shipY)
        val angleErrDeg = Math.toDegrees(abs(normalizeAngle(state.angleRad - idealAngle)).toDouble()).toFloat()

        val altitude: Float
        val padDist: Float
        val targetCamX: Float
        val targetCamY: Float
        val targetZoom: Float
        val vSpeed: Float
        val hSpeed: Float

        if (bp.mode == WorldMode.FLAT_TERRAIN) {
            val groundY = sampleTerrainHeight(bp.terrainPoints, state.shipX)
            altitude = (groundY - (state.shipY + SHIP_FOOT_CLEARANCE)).coerceAtLeast(0f)
            val targetPad = bp.flatPads.firstOrNull {
                if (bp.flatPads.any { p -> p.isRelayFirst } && !state.relayStageCompleted) it.isRelayFirst else !it.isRelayFirst
            } ?: bp.flatPads.first()
            val padX = flatPadCurrentX(targetPad, state.elapsedSec)
            padDist = hypot(state.shipX - padX, state.shipY - targetPad.y)
            vSpeed = state.vy
            hSpeed = state.vx
            targetCamX = bp.worldWidth * 0.5f * 0.45f + state.shipX * 0.55f
            targetCamY = bp.worldHeight * 0.5f * 0.35f + (state.shipY + 130f) * 0.65f
            targetZoom = when {
                altitude < 180f -> 1.38f
                altitude < 360f -> 1.15f
                else -> 0.90f
            }
        } else {
            val nearest = bp.radialBodies.minByOrNull { hypot(state.shipX - it.centerX, state.shipY - it.centerY) - it.baseRadius }
                ?: bp.radialBodies.first()
            val dx = state.shipX - nearest.centerX
            val dy = state.shipY - nearest.centerY
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val surfR = sampleRadialRadius(nearest, atan2(dy, dx))
            altitude = (dist - SHIP_FOOT_CLEARANCE - surfR).coerceAtLeast(0f)
            val nx = dx / dist
            val ny = dy / dist
            vSpeed = -(state.vx * nx + state.vy * ny) // positive when approaching surface
            hSpeed = state.vx * (-ny) + state.vy * nx
            padDist = altitude
            targetCamX = state.shipX * 0.45f + nearest.centerX * 0.55f
            targetCamY = state.shipY * 0.45f + nearest.centerY * 0.55f
            targetZoom = when {
                altitude < 110f -> 1.36f
                altitude < 220f -> 1.12f
                else -> 0.88f
            }
        }

        val readyState = when {
            totalSpd <= stats.maxSafeSpeed * 0.72f && angleErrDeg <= Math.toDegrees(stats.maxSafeAngleRad.toDouble()) * 0.85 -> 1
            totalSpd <= stats.maxSafeSpeed && angleErrDeg <= Math.toDegrees(stats.maxSafeAngleRad.toDouble()) -> 2
            else -> 3
        }

        val lerpFactor = (dt * 3.8f).coerceIn(0f, 1f)
        return state.copy(
            altitude = altitude,
            verticalSpeed = vSpeed,
            horizontalSpeed = hSpeed,
            totalSpeed = totalSpd,
            angleErrorDeg = angleErrDeg,
            nearestPadDistance = padDist,
            nearestPadReadyState = readyState,
            cameraX = state.cameraX + (targetCamX - state.cameraX) * lerpFactor,
            cameraY = state.cameraY + (targetCamY - state.cameraY) * lerpFactor,
            cameraZoom = state.cameraZoom + (targetZoom - state.cameraZoom) * lerpFactor
        )
    }

    fun flatPadCurrentX(pad: FlatPadSpec, elapsedSec: Float): Float {
        if (pad.moveRange <= 0f || pad.moveSpeed <= 0f) return pad.centerX
        return pad.centerX + sin(elapsedSec * pad.moveSpeed + pad.phase) * pad.moveRange
    }

    fun isGeyserActive(v: GeyserVentSpec, elapsedSec: Float): Boolean {
        val t = (elapsedSec + v.phaseSec) % v.cycleSec
        return t < v.activeSec
    }

    fun debrisPosition(d: DebrisSpec, elapsedSec: Float): Vec2 {
        val a = d.initialPhase + elapsedSec * d.angularSpeed
        return Vec2(
            d.orbitCenterX + cos(a) * d.orbitRadiusX,
            d.orbitCenterY + sin(a) * d.orbitRadiusY
        )
    }

    fun sampleTerrainHeight(points: List<TerrainPoint>, x: Float): Float {
        if (points.isEmpty()) return 1200f
        if (x <= points.first().x) return points.first().y
        if (x >= points.last().x) return points.last().y
        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            if (x in p1.x..p2.x) {
                val span = (p2.x - p1.x).coerceAtLeast(0.001f)
                val t = (x - p1.x) / span
                return p1.y + (p2.y - p1.y) * t
            }
        }
        return points.last().y
    }

    fun sampleRadialRadius(body: RadialBodySpec, angleRad: Float): Float {
        val list = body.contourRadii
        if (list.isEmpty()) return body.baseRadius
        var norm = angleRad % (2f * PI.toFloat())
        if (norm < 0f) norm += (2f * PI.toFloat())
        val fIdx = (norm / (2f * PI.toFloat())) * list.size
        val i0 = fIdx.toInt() % list.size
        val i1 = (i0 + 1) % list.size
        val t = fIdx - fIdx.toInt()
        return list[i0] + (list[i1] - list[i0]) * t
    }
}
