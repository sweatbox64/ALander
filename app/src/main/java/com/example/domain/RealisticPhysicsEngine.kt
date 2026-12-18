package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Symplectic Velocity Verlet N-body orbital physics engine.
 * Sums true inverse-square gravity from every body in Helios-4 simultaneously.
 */
object RealisticPhysicsEngine {
    private const val SHIP_CLEARANCE = 14.0
    private const val SOFTENING_SQ = 12.0

    data class RealisticEvents(
        val landedNow: Boolean = false,
        val crashedNow: Boolean = false,
        val completedContract: Boolean = false,
        val flybyNewBody: Boolean = false,
        val warpAutoDropped: Boolean = false,
        val tookOff: Boolean = false
    )

    fun realisticThrustAccel(stats: ShipStats): Double =
        118.0 + ((stats.thrustAccel - 220f) / 34f) * 18.0

    fun realisticBurnRate(stats: ShipStats): Double =
        (9.5 - ((stats.thrustAccel - 220f) / 34f) * 0.25).coerceAtLeast(6.5)

    fun computeDeltaV(fuel: Float, stats: ShipStats): Int {
        val accel = realisticThrustAccel(stats)
        val burn = realisticBurnRate(stats)
        val burnSec = fuel.toDouble() / burn
        // Scaled to realistic-feeling orbital delta-V display units (m/s)
        return (burnSec * accel * 2.2).toInt().coerceAtLeast(0)
    }

    fun createContractState(
        contract: RealisticContract,
        stats: ShipStats
    ): RealisticGameState {
        return createInitialState(
            startBodyId = contract.startBodyId,
            startInOrbit = contract.startInOrbit,
            startOrbitAltitude = contract.startOrbitAltitude,
            startPadAngleRad = contract.startPadAngleRad,
            stats = stats,
            isSandbox = false,
            contract = contract,
            infiniteFuel = false
        )
    }

    fun createSandboxState(
        startBodyId: RealisticBodyId,
        startInOrbit: Boolean,
        infiniteFuel: Boolean,
        stats: ShipStats
    ): RealisticGameState {
        val alt = when (startBodyId) {
            RealisticBodyId.TERRA -> 68.0
            RealisticBodyId.LUNA -> 42.0
            RealisticBodyId.ARES -> 58.0
            RealisticBodyId.PHOBOS -> 28.0
            RealisticBodyId.VESTA -> 48.0
            else -> 68.0
        }
        return createInitialState(
            startBodyId = startBodyId,
            startInOrbit = startInOrbit,
            startOrbitAltitude = alt,
            startPadAngleRad = -PI / 2.0,
            stats = stats,
            isSandbox = true,
            contract = null,
            infiniteFuel = infiniteFuel
        )
    }

    private fun createInitialState(
        startBodyId: RealisticBodyId,
        startInOrbit: Boolean,
        startOrbitAltitude: Double,
        startPadAngleRad: Double,
        stats: ShipStats,
        isSandbox: Boolean,
        contract: RealisticContract?,
        infiniteFuel: Boolean
    ): RealisticGameState {
        val bodies = HeliosSystem.computeAllBodyStates(0.0)
        val bodyDef = HeliosSystem.getBody(startBodyId)
        val bodyState = bodies.getValue(startBodyId)

        // Realistic Mode gives a generous boosted tank so interplanetary transfers feel rewarding
        val maxFuel = stats.maxFuel * 1.6f
        val (sx, sy, svx, svy, ang, landedId) = if (startInOrbit) {
            val r = bodyDef.visualRadius + startOrbitAltitude
            val spawnTheta = -PI / 2.0
            val circSpeed = sqrt(bodyDef.mu / r)
            val px = bodyState.x + cos(spawnTheta) * r
            val py = bodyState.y + sin(spawnTheta) * r
            val vx = bodyState.vx - sin(spawnTheta) * circSpeed
            val vy = bodyState.vy + cos(spawnTheta) * circSpeed
            val progradeAng = atan2(-sin(spawnTheta), -cos(spawnTheta)).toFloat()
            Sextuple(px, py, vx, vy, progradeAng, null)
        } else {
            val r = bodyDef.visualRadius + SHIP_CLEARANCE
            val nx = cos(startPadAngleRad)
            val ny = sin(startPadAngleRad)
            val upAng = atan2(nx, -ny).toFloat()
            Sextuple(
                bodyState.x + nx * r,
                bodyState.y + ny * r,
                bodyState.vx,
                bodyState.vy,
                upAng,
                startBodyId
            )
        }

        val initial = RealisticGameState(
            isSandbox = isSandbox,
            contract = contract,
            infiniteFuel = infiniteFuel,
            phase = GamePhase.BRIEFING,
            simTimeSec = 0.0,
            bodies = bodies,
            shipX = sx,
            shipY = sy,
            shipVx = svx,
            shipVy = svy,
            angleRad = ang,
            fuel = maxFuel,
            maxFuel = maxFuel,
            deltaVRemaining = computeDeltaV(maxFuel, stats),
            hull = stats.maxHull,
            maxHull = stats.maxHull,
            landedOnBodyId = landedId,
            focusBodyId = null,
            cameraZoom = if (startInOrbit) 0.72f else 1.25f
        )
        return refreshDiagnosticsAndTrajectory(initial, stats)
    }

    private data class Sextuple(
        val x: Double,
        val y: Double,
        val vx: Double,
        val vy: Double,
        val angle: Float,
        val landedId: RealisticBodyId?
    )

    fun step(
        state: RealisticGameState,
        stats: ShipStats,
        realDtSec: Float
    ): Pair<RealisticGameState, RealisticEvents> {
        if (state.phase != GamePhase.FLYING) {
            return state.copy(
                particles = updateParticles(state.particles, realDtSec),
                shockRingProgress = (state.shockRingProgress + realDtSec * 1.4f).coerceAtMost(1f),
                shakeIntensity = (state.shakeIntensity - realDtSec * 24f).coerceAtLeast(0f)
            ) to RealisticEvents()
        }

        val dtReal = realDtSec.coerceIn(0f, 0.05f)
        var events = RealisticEvents()
        var warp = state.timeWarp
        var warpNotice: String? = null

        val wantThrust = state.controls.thrust && (state.infiniteFuel || state.fuel > 0.05f)
        if (wantThrust && warp > 1) {
            warp = 1
            warpNotice = "WARP → 1× (ENGINE BURN)"
            events = events.copy(warpAutoDropped = true)
        }

        var simTime = state.simTimeSec
        var x = state.shipX
        var y = state.shipY
        var vx = state.shipVx
        var vy = state.shipVy
        var angle = state.angleRad
        var angVel = state.angularVel
        var fuel = state.fuel
        var hull = state.hull
        var landedId = state.landedOnBodyId
        var departed = state.departedStartBody
        var stableTimer = state.stableOrbitTimerSec
        var shake = (state.shakeIntensity - dtReal * 20f).coerceAtLeast(0f)
        val visited = state.visitedBodies.toMutableSet()
        val flybys = state.flybyBodies.toMutableSet()
        val particles = updateParticles(state.particles, dtReal).toMutableList()
        var statusBanner: String? = null

        // Determine current dominant body before stepping for rotation & SAS target
        val prevBodies = state.bodies.ifEmpty { HeliosSystem.computeAllBodyStates(simTime) }
        val refIdBefore = findDominantBody(x, y, prevBodies)
        val refStateBefore = prevBodies.getValue(refIdBefore)
        val relVxBefore = vx - refStateBefore.vx
        val relVyBefore = vy - refStateBefore.vy
        val relSpeedBefore = hypot(relVxBefore, relVyBefore)
        val dxRef = x - refStateBefore.x
        val dyRef = y - refStateBefore.y

        // Manual or SAS rotation
        val rotInput = (if (state.controls.rotateRight) 1f else 0f) - (if (state.controls.rotateLeft) 1f else 0f)
        var sasMode = state.sasMode
        if (rotInput != 0f) {
            sasMode = SasMode.OFF
            angVel += rotInput * stats.rotationSpeed * 6.0f * dtReal
            angVel = angVel.coerceIn(-stats.rotationSpeed * 1.3f, stats.rotationSpeed * 1.3f)
        } else if (sasMode != SasMode.OFF) {
            val targetAngle: Float? = when (sasMode) {
                SasMode.PROGRADE -> if (relSpeedBefore > 0.6) atan2(relVxBefore, -relVyBefore).toFloat() else null
                SasMode.RETROGRADE -> if (relSpeedBefore > 0.6) atan2(-relVxBefore, relVyBefore).toFloat() else null
                SasMode.RADIAL_OUT -> atan2(dxRef, -dyRef).toFloat()
                SasMode.OFF -> null
            }
            if (targetAngle != null) {
                val err = normalizeAngle(targetAngle - angle)
                val kp = 5.2f + stats.rcsGyroLevelCompat()
                angVel += err * kp * dtReal * 2.5f
                angVel *= (1f - dtReal * 7.5f).coerceAtLeast(0f)
                angVel = angVel.coerceIn(-stats.rotationSpeed * 1.4f, stats.rotationSpeed * 1.4f)
            }
        } else {
            angVel *= (1f - stats.angularDamping * dtReal).coerceAtLeast(0f)
        }
        angle = normalizeAngle(angle + angVel * dtReal)

        val thrustAccel = if (wantThrust) realisticThrustAccel(stats) else 0.0
        val totalSimDt = dtReal.toDouble() * warp.toDouble()

        // Adaptive symplectic sub-stepping
        val maxSubStep = when {
            warp >= 25 -> 0.08
            warp >= 10 -> 0.05
            else -> 0.025
        }
        val subSteps = ((totalSimDt / maxSubStep).toInt() + 1).coerceIn(1, 32)
        val h = totalSimDt / subSteps

        var currentBodies = prevBodies
        val thrustDirX = sin(angle.toDouble())
        val thrustDirY = -cos(angle.toDouble())

        for (stepIdx in 0 until subSteps) {
            val nextTime = simTime + h
            val nextBodies = HeliosSystem.computeAllBodyStates(nextTime)

            if (landedId != null) {
                val bDef = HeliosSystem.getBody(landedId)
                val bCur = currentBodies.getValue(landedId)
                val bNext = nextBodies.getValue(landedId)
                val nx = (x - bCur.x) / hypot(x - bCur.x, y - bCur.y).coerceAtLeast(0.001)
                val ny = (y - bCur.y) / hypot(x - bCur.x, y - bCur.y).coerceAtLeast(0.001)

                if (wantThrust) {
                    val pushDot = thrustDirX * nx + thrustDirY * ny
                    val surfG = bDef.mu / (bDef.visualRadius * bDef.visualRadius)
                    if (pushDot * thrustAccel > surfG * 0.65) {
                        // Liftoff!
                        landedId = null
                        events = events.copy(tookOff = true)
                        x = bNext.x + nx * (bDef.visualRadius + SHIP_CLEARANCE + 2.5)
                        y = bNext.y + ny * (bDef.visualRadius + SHIP_CLEARANCE + 2.5)
                        vx = bNext.vx + thrustDirX * thrustAccel * h + nx * 3.0
                        vy = bNext.vy + thrustDirY * thrustAccel * h + ny * 3.0
                    } else {
                        x = bNext.x + nx * (bDef.visualRadius + SHIP_CLEARANCE)
                        y = bNext.y + ny * (bDef.visualRadius + SHIP_CLEARANCE)
                        vx = bNext.vx
                        vy = bNext.vy
                    }
                } else {
                    x = bNext.x + nx * (bDef.visualRadius + SHIP_CLEARANCE)
                    y = bNext.y + ny * (bDef.visualRadius + SHIP_CLEARANCE)
                    vx = bNext.vx
                    vy = bNext.vy
                }
                simTime = nextTime
                currentBodies = nextBodies
                continue
            }

            // Symplectic Velocity Verlet step under full N-body gravity
            val (ax0, ay0) = computeNBodyAccel(x, y, currentBodies)
            val totAx0 = ax0 + thrustDirX * thrustAccel
            val totAy0 = ay0 + thrustDirY * thrustAccel

            val nx = x + vx * h + 0.5 * totAx0 * h * h
            val ny = y + vy * h + 0.5 * totAy0 * h * h

            val (ax1, ay1) = computeNBodyAccel(nx, ny, nextBodies)
            val totAx1 = ax1 + thrustDirX * thrustAccel
            val totAy1 = ay1 + thrustDirY * thrustAccel

            val nvx = vx + 0.5 * (totAx0 + totAx1) * h
            val nvy = vy + 0.5 * (totAy0 + totAy1) * h

            x = nx
            y = ny
            vx = nvx
            vy = nvy
            simTime = nextTime
            currentBodies = nextBodies

            // Check flybys & collisions against every body
            for (def in HeliosSystem.bodies) {
                val b = currentBodies.getValue(def.id)
                val dx = x - b.x
                val dy = y - b.y
                val dist = hypot(dx, dy).coerceAtLeast(0.001)

                // Track departure from start body
                if (state.contract != null && def.id == state.contract.startBodyId && dist > def.visualRadius + 24.0) {
                    departed = true
                }

                // Track orbital flybys
                if (!def.isStar && dist <= def.soiRadius * 0.92) {
                    if (flybys.add(def.id)) {
                        events = events.copy(flybyNewBody = true)
                        statusBanner = "FLYBY LOGGED: ${def.id.displayName.uppercase()}"
                    }
                }

                // Auto drop warp if approaching surface or star corona
                val dangerAlt = if (def.isStar) def.atmosphereRadius + 140.0 else def.visualRadius + def.visualRadius * 0.65
                if (warp > 1 && dist < dangerAlt) {
                    val vDot = (vx - b.vx) * (dx / dist) + (vy - b.vy) * (dy / dist)
                    if (vDot < -1.0) {
                        warp = 1
                        warpNotice = "WARP → 1× (${def.id.code} PROXIMITY)"
                        events = events.copy(warpAutoDropped = true)
                    }
                }

                // Star heat boundary check
                if (def.isStar && dist <= def.atmosphereRadius) {
                    return crashRealistic(
                        state.copy(
                            simTimeSec = simTime, bodies = currentBodies,
                            shipX = x, shipY = y, shipVx = vx, shipVy = vy,
                            angleRad = angle, fuel = fuel, hull = 0f,
                            hullDamaged = true, particles = particles
                        ),
                        reason = "Thermal breach inside Solis corona"
                    ) to events.copy(crashedNow = true)
                }

                // Planetary surface contact
                if (!def.isStar && dist - SHIP_CLEARANCE <= def.visualRadius) {
                    val ux = dx / dist
                    val uy = dy / dist
                    val relVx = vx - b.vx
                    val relVy = vy - b.vy
                    val relSpd = hypot(relVx, relVy)
                    val localUpAngle = atan2(ux, -uy).toFloat()
                    val angErr = abs(normalizeAngle(angle - localUpAngle))
                    val safeSpeed = stats.maxSafeSpeed * 0.85f // slightly crisper Newtonian limit (83..145)
                    val safeAngle = stats.maxSafeAngleRad + 0.14f

                    if (relSpd <= safeSpeed && angErr <= safeAngle) {
                        landedId = def.id
                        x = b.x + ux * (def.visualRadius + SHIP_CLEARANCE)
                        y = b.y + uy * (def.visualRadius + SHIP_CLEARANCE)
                        vx = b.vx
                        vy = b.vy
                        angle = localUpAngle
                        angVel = 0f
                        visited.add(def.id)
                        flybys.add(def.id)
                        shake = 6f
                        events = events.copy(landedNow = true)
                        spawnParticles(particles, b.x + ux * def.visualRadius, b.y + uy * def.visualRadius, 16, 0xFF2DD4BF)

                        val contractDone = checkLandingContract(state, def.id, departed, flybys)
                        if (contractDone && state.contract != null) {
                            val fuelPct = ((fuel / state.maxFuel) * 100f).toInt().coerceIn(0, 100)
                            val b1 = evalBonus(state.contract.bonusOne, fuelPct, relSpd.toFloat(), safeSpeed, state.hullDamaged)
                            val b2 = evalBonus(state.contract.bonusTwo, fuelPct, relSpd.toFloat(), safeSpeed, state.hullDamaged)
                            val grade = when {
                                relSpd <= safeSpeed * 0.5f -> LandingGrade.NOMINAL
                                relSpd <= safeSpeed * 0.8f -> LandingGrade.GOOD
                                else -> LandingGrade.HARD
                            }
                            val finished = state.copy(
                                phase = GamePhase.LANDED,
                                simTimeSec = simTime,
                                missionElapsedRealSec = state.missionElapsedRealSec + dtReal,
                                bodies = currentBodies,
                                shipX = x, shipY = y, shipVx = vx, shipVy = vy,
                                angleRad = angle, angularVel = 0f,
                                fuel = fuel, deltaVRemaining = computeDeltaV(fuel, stats),
                                hull = hull, landedOnBodyId = landedId,
                                visitedBodies = visited, flybyBodies = flybys,
                                departedStartBody = departed,
                                landingGrade = grade,
                                bonusOneDone = b1, bonusTwoDone = b2,
                                starsEarned = 1 + (if (b1) 1 else 0) + (if (b2) 1 else 0),
                                timeWarp = 1, sasMode = SasMode.OFF,
                                particles = particles, shockRingProgress = 0.05f, shakeIntensity = 6f
                            )
                            return refreshDiagnosticsAndTrajectory(finished, stats) to events.copy(completedContract = true)
                        } else if (state.isSandbox) {
                            statusBanner = "TOUCHDOWN: ${def.id.displayName.uppercase()}"
                        }
                        break
                    } else {
                        val reason = if (relSpd > safeSpeed) {
                            "Hard impact on ${def.id.displayName} (${relSpd.toInt()} u/s)"
                        } else {
                            "Misaligned touchdown on ${def.id.displayName} (${Math.toDegrees(angErr.toDouble()).toInt()}°)"
                        }
                        return crashRealistic(
                            state.copy(
                                simTimeSec = simTime, bodies = currentBodies,
                                shipX = b.x + ux * (def.visualRadius + 6.0),
                                shipY = b.y + uy * (def.visualRadius + 6.0),
                                shipVx = vx, shipVy = vy, angleRad = angle,
                                fuel = fuel, hull = 0f, hullDamaged = true,
                                particles = particles
                            ),
                            reason = reason
                        ) to events.copy(crashedNow = true)
                    }
                }
            }
        }

        // Fuel consumption & thruster particles
        if (wantThrust) {
            if (!state.infiniteFuel) {
                fuel = (fuel - (realisticBurnRate(stats) * dtReal).toFloat()).coerceAtLeast(0f)
            }
            repeat(2) {
                val spread = (Random.nextFloat() - 0.5f) * 0.4f
                val eject = 120f + Random.nextFloat() * 80f
                particles.add(
                    Particle(
                        x = (x - thrustDirX * 15.0).toFloat(),
                        y = (y - thrustDirY * 15.0).toFloat(),
                        vx = vx.toFloat() - sin(angle + spread) * eject,
                        vy = vy.toFloat() + cos(angle + spread) * eject,
                        life = 0.25f + Random.nextFloat() * 0.15f,
                        maxLife = 0.40f,
                        size = 4f + Random.nextFloat() * 3.5f,
                        colorHex = if (Random.nextFloat() < 0.65f) 0xFFFF5A26 else 0xFFFDE047
                    )
                )
            }
        }

        val updated = state.copy(
            simTimeSec = simTime,
            missionElapsedRealSec = state.missionElapsedRealSec + dtReal,
            bodies = currentBodies,
            shipX = x,
            shipY = y,
            shipVx = vx,
            shipVy = vy,
            angleRad = angle,
            angularVel = angVel,
            fuel = fuel,
            deltaVRemaining = if (state.infiniteFuel) 9999 else computeDeltaV(fuel, stats),
            hull = hull,
            landedOnBodyId = landedId,
            visitedBodies = visited,
            flybyBodies = flybys,
            departedStartBody = departed,
            timeWarp = warp,
            warpAutoDroppedNotice = warpNotice ?: state.warpAutoDroppedNotice,
            sasMode = sasMode,
            particles = particles,
            shakeIntensity = shake,
            statusBanner = statusBanner ?: state.statusBanner,
            landedCountInSandbox = if (events.landedNow && state.isSandbox) state.landedCountInSandbox + 1 else state.landedCountInSandbox,
            frameTick = state.frameTick + 1L
        )

        val diagState = refreshDiagnosticsAndTrajectory(updated, stats)

        // Check ORBIT_STABLE contract completion
        val c = diagState.contract
        if (c != null && c.primaryType == RealisticObjectiveType.ORBIT_STABLE) {
            val d = diagState.diagnostics
            val isGoodOrbit = d != null &&
                d.refBodyId == c.targetBodyId &&
                diagState.landedOnBodyId == null &&
                d.predictedImpactBody == null &&
                d.periapsisAlt >= c.targetOrbitMinAlt &&
                d.apoapsisAlt <= c.targetOrbitMaxAlt &&
                d.isClosedOrbit
            if (isGoodOrbit) {
                stableTimer += dtReal
                if (stableTimer >= 4.0f) {
                    val fuelPct = ((fuel / state.maxFuel) * 100f).toInt().coerceIn(0, 100)
                    val b1 = evalBonus(c.bonusOne, fuelPct, 0f, 100f, state.hullDamaged)
                    val b2 = evalBonus(c.bonusTwo, fuelPct, 0f, 100f, state.hullDamaged)
                    val completed = diagState.copy(
                        phase = GamePhase.LANDED,
                        stableOrbitTimerSec = stableTimer,
                        landingGrade = LandingGrade.NOMINAL,
                        bonusOneDone = b1,
                        bonusTwoDone = b2,
                        starsEarned = 1 + (if (b1) 1 else 0) + (if (b2) 1 else 0),
                        timeWarp = 1
                    )
                    return completed to events.copy(completedContract = true)
                }
            } else {
                stableTimer = (stableTimer - dtReal * 0.5f).coerceAtLeast(0f)
            }
            return diagState.copy(stableOrbitTimerSec = stableTimer) to events
        }

        return diagState to events
    }

    private fun checkLandingContract(
        state: RealisticGameState,
        landedBody: RealisticBodyId,
        departedStart: Boolean,
        flybys: Set<RealisticBodyId>
    ): Boolean {
        val c = state.contract ?: return false
        return when (c.primaryType) {
            RealisticObjectiveType.ORBIT_STABLE -> false
            RealisticObjectiveType.LAND_BODY -> landedBody == c.targetBodyId
            RealisticObjectiveType.ROUND_TRIP_LAND -> departedStart && landedBody == c.targetBodyId
            RealisticObjectiveType.FLYBY_LIST -> c.requiredFlybyIds.all { flybys.contains(it) }
        }
    }

    private fun evalBonus(
        spec: RealisticBonusSpec,
        fuelPct: Int,
        relSpeed: Float,
        safeSpeed: Float,
        hullDamaged: Boolean
    ): Boolean {
        return when {
            spec.isDeltaVCheck -> fuelPct >= spec.threshold.toInt()
            spec.label.contains("Gentle", ignoreCase = true) -> relSpeed <= safeSpeed * 0.58f
            spec.label.contains("Zero hull", ignoreCase = true) -> !hullDamaged
            else -> true
        }
    }

    private fun crashRealistic(state: RealisticGameState, reason: String): RealisticGameState {
        val boom = state.particles.toMutableList()
        spawnParticles(boom, state.shipX, state.shipY, 36, 0xFFFF5A26)
        spawnParticles(boom, state.shipX, state.shipY, 16, 0xFFFDE047)
        return state.copy(
            phase = GamePhase.CRASHED,
            landingGrade = LandingGrade.CRASH,
            crashReason = reason,
            particles = boom,
            timeWarp = 1,
            sasMode = SasMode.OFF,
            shakeIntensity = 20f,
            shockRingProgress = 0.05f
        )
    }

    private fun spawnParticles(
        list: MutableList<Particle>,
        x: Double,
        y: Double,
        count: Int,
        colorHex: Long
    ) {
        repeat(count) {
            val a = Random.nextFloat() * PI.toFloat() * 2f
            val spd = 35f + Random.nextFloat() * 140f
            val life = 0.4f + Random.nextFloat() * 0.5f
            list.add(
                Particle(
                    x = x.toFloat(),
                    y = y.toFloat(),
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    life = life,
                    maxLife = life,
                    size = 3f + Random.nextFloat() * 4f,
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
        return if (next.size > 140) next.takeLast(140) else next
    }

    fun computeNBodyAccel(
        x: Double,
        y: Double,
        bodies: Map<RealisticBodyId, BodyKinematics>
    ): Pair<Double, Double> {
        var ax = 0.0
        var ay = 0.0
        for (def in HeliosSystem.bodies) {
            val b = bodies.getValue(def.id)
            val dx = b.x - x
            val dy = b.y - y
            val distSq = dx * dx + dy * dy + SOFTENING_SQ
            val dist = sqrt(distSq)
            val a = def.mu / distSq
            ax += (dx / dist) * a
            ay += (dy / dist) * a
        }
        return ax to ay
    }

    fun findDominantBody(
        x: Double,
        y: Double,
        bodies: Map<RealisticBodyId, BodyKinematics>
    ): RealisticBodyId {
        // Prefer smallest SOI that currently contains the ship (Moon beats Planet beats Star)
        val candidates = HeliosSystem.bodies.filter { def ->
            if (def.isStar) true
            else {
                val b = bodies.getValue(def.id)
                hypot(x - b.x, y - b.y) <= def.soiRadius
            }
        }
        return candidates.minByOrNull { it.soiRadius }?.id ?: RealisticBodyId.SOLIS
    }

    fun refreshDiagnosticsAndTrajectory(
        state: RealisticGameState,
        stats: ShipStats
    ): RealisticGameState {
        val bodies = state.bodies.ifEmpty { HeliosSystem.computeAllBodyStates(state.simTimeSec) }
        val refId = state.focusBodyId ?: findDominantBody(state.shipX, state.shipY, bodies)
        val refDef = HeliosSystem.getBody(refId)
        val refState = bodies.getValue(refId)

        val dx = state.shipX - refState.x
        val dy = state.shipY - refState.y
        val dist = hypot(dx, dy).coerceAtLeast(0.001)
        val nx = dx / dist
        val ny = dy / dist
        val relVx = state.shipVx - refState.vx
        val relVy = state.shipVy - refState.vy
        val relSpeed = hypot(relVx, relVy)
        val radialSpd = relVx * nx + relVy * ny
        val tangSpd = relVx * (-ny) + relVy * nx
        val altitude = (dist - SHIP_CLEARANCE - refDef.visualRadius).coerceAtLeast(0.0)
        val upAngle = atan2(nx, -ny).toFloat()
        val angErrDeg = Math.toDegrees(abs(normalizeAngle(state.angleRad - upAngle)).toDouble()).toFloat()

        // Forward N-body trajectory prediction in ref body's co-moving frame
        val pts = ArrayList<TrajectoryPoint>(120)
        var minAlt = altitude
        var maxAlt = altitude
        var pePos: Vec2? = Vec2(dx.toFloat(), dy.toFloat())
        var apPos: Vec2? = Vec2(dx.toFloat(), dy.toFloat())
        var impactBody: RealisticBodyId? = null
        var impactRel: Vec2? = null
        var soiIntercept: RealisticBodyId? = null

        if (state.landedOnBodyId == null && state.phase != GamePhase.CRASHED) {
            var px = state.shipX
            var py = state.shipY
            var pvx = state.shipVx
            var pvy = state.shipVy
            var pt = state.simTimeSec
            val predDt = when (refId) {
                RealisticBodyId.SOLIS -> 1.15
                RealisticBodyId.TERRA, RealisticBodyId.ARES -> 0.34
                else -> 0.22
            }
            var predBodies = bodies
            for (i in 0 until 125) {
                val (ax0, ay0) = computeNBodyAccel(px, py, predBodies)
                val nxPos = px + pvx * predDt + 0.5 * ax0 * predDt * predDt
                val nyPos = py + pvy * predDt + 0.5 * ay0 * predDt * predDt
                val nt = pt + predDt
                val nextPredBodies = HeliosSystem.computeAllBodyStates(nt)
                val (ax1, ay1) = computeNBodyAccel(nxPos, nyPos, nextPredBodies)
                pvx += 0.5 * (ax0 + ax1) * predDt
                pvy += 0.5 * (ay0 + ay1) * predDt
                px = nxPos
                py = nyPos
                pt = nt
                predBodies = nextPredBodies

                val pRef = predBodies.getValue(refId)
                val rdx = px - pRef.x
                val rdy = py - pRef.y
                val rDist = hypot(rdx, rdy)
                val pAlt = rDist - refDef.visualRadius
                pts.add(TrajectoryPoint(rdx.toFloat(), rdy.toFloat(), px.toFloat(), py.toFloat()))

                if (pAlt < minAlt) {
                    minAlt = pAlt
                    pePos = Vec2(rdx.toFloat(), rdy.toFloat())
                }
                if (pAlt > maxAlt) {
                    maxAlt = pAlt
                    apPos = Vec2(rdx.toFloat(), rdy.toFloat())
                }

                // Detect SOI crossing into another body
                if (soiIntercept == null) {
                    val dom = findDominantBody(px, py, predBodies)
                    if (dom != refId && dom != RealisticBodyId.SOLIS) {
                        soiIntercept = dom
                    }
                }

                // Detect predicted impact
                val hit = HeliosSystem.bodies.firstOrNull { def ->
                    val b = predBodies.getValue(def.id)
                    val limit = if (def.isStar) def.atmosphereRadius else def.visualRadius
                    hypot(px - b.x, py - b.y) <= limit
                }
                if (hit != null) {
                    impactBody = hit.id
                    impactRel = Vec2(rdx.toFloat(), rdy.toFloat())
                    break
                }
            }
        }

        // Check specific mechanical orbital energy around reference body (closed ellipse check!)
        val specificEnergy = 0.5 * relSpeed * relSpeed - refDef.mu / dist
        val isClosed = specificEnergy < 0.0

        val diag = OrbitDiagnostics(
            refBodyId = refId,
            altitude = altitude,
            relSpeed = relSpeed,
            radialSpeed = radialSpd,
            tangentialSpeed = tangSpd,
            apoapsisAlt = maxAlt.coerceAtLeast(0.0),
            periapsisAlt = minAlt.coerceAtLeast(0.0),
            apoapsisRelPos = if (isClosed) apPos else null,
            periapsisRelPos = pePos,
            predictedImpactBody = impactBody,
            predictedImpactRelPos = impactRel,
            isClosedOrbit = isClosed,
            soiInterceptBody = soiIntercept
        )

        return state.copy(
            diagnostics = diag,
            trajectory = pts,
            angleErrorDeg = angErrDeg
        )
    }

    private fun ShipStats.rcsGyroLevelCompat(): Float = (this.rotationSpeed - 2.6f) * 2.5f
}
