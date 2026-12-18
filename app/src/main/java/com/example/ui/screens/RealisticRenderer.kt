package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.PlayerProfileEntity
import com.example.domain.GamePhase
import com.example.domain.HeliosSystem
import com.example.domain.LiveryId
import com.example.domain.RealisticBodyId
import com.example.domain.RealisticGameState
import com.example.ui.components.drawLanderCraft
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val realisticStars: List<Triple<Float, Float, Float>> = run {
    val rnd = Random(2069)
    (0 until 110).map {
        Triple(rnd.nextFloat(), rnd.nextFloat(), 0.7f + rnd.nextFloat() * 1.8f)
    }
}

fun DrawScope.renderHeliosSystem(
    state: RealisticGameState,
    profile: PlayerProfileEntity,
    animTimeSec: Float
) {
    // Matte deep-space void
    drawRect(
        brush = Brush.radialGradient(
            listOf(Color(0xFF101B2E), Color(0xFF060A12)),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = maxOf(size.width, size.height) * 0.8f
        ),
        size = size
    )

    // Subtle fixed starfield
    realisticStars.forEachIndexed { idx, (sx, sy, sr) ->
        val twinkle = 0.35f + 0.45f * sin(animTimeSec * (0.9f + (idx % 4) * 0.3f) + idx)
        drawCircle(
            color = Color(0xFFF0EEE9).copy(alpha = twinkle),
            radius = sr,
            center = Offset(sx * size.width, sy * size.height)
        )
    }

    val bodies = state.bodies.ifEmpty { HeliosSystem.computeAllBodyStates(state.simTimeSec) }
    val focusPos = when {
        state.systemOverviewMode -> Offset(0f, 0f)
        state.focusBodyId != null -> {
            val b = bodies.getValue(state.focusBodyId)
            Offset(b.x.toFloat(), b.y.toFloat())
        }
        else -> Offset(state.shipX.toFloat(), state.shipY.toFloat())
    }

    val baseScale = minOf(size.width, size.height) / 420f
    val worldScale = baseScale * state.cameraZoom
    val strokeCompensation = (1f / worldScale).coerceIn(0.6f, 18f)

    val shakeX = if (state.shakeIntensity > 0.2f) sin(animTimeSec * 70f) * state.shakeIntensity else 0f
    val shakeY = if (state.shakeIntensity > 0.2f) cos(animTimeSec * 85f) * state.shakeIntensity else 0f

    withTransform({
        translate(
            left = size.width * 0.5f + state.cameraPanX + shakeX,
            top = size.height * 0.48f + state.cameraPanY + shakeY
        )
        scale(scaleX = worldScale, scaleY = worldScale, pivot = Offset.Zero)
        translate(left = -focusPos.x, top = -focusPos.y)
    }) {
        // 1. Orbital track rings around parent bodies
        for (def in HeliosSystem.bodies) {
            val parentId = def.parentId ?: continue
            val parent = bodies.getValue(parentId)
            drawCircle(
                color = Color(def.atmosphereColorHex).copy(alpha = if (parentId == RealisticBodyId.SOLIS) 0.16f else 0.22f),
                radius = def.orbitRadius.toFloat(),
                center = Offset(parent.x.toFloat(), parent.y.toFloat()),
                style = Stroke(width = 1.2f * strokeCompensation)
            )
        }

        // 2. Sphere-of-Influence subtle rings (when reasonably zoomed out)
        if (worldScale < 0.9f) {
            for (def in HeliosSystem.bodies) {
                if (def.isStar) continue
                val b = bodies.getValue(def.id)
                val isRef = state.diagnostics?.refBodyId == def.id
                drawCircle(
                    color = Color(def.atmosphereColorHex).copy(alpha = if (isRef) 0.26f else 0.1f),
                    radius = def.soiRadius.toFloat(),
                    center = Offset(b.x.toFloat(), b.y.toFloat()),
                    style = Stroke(
                        width = (if (isRef) 1.5f else 1.0f) * strokeCompensation,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * strokeCompensation, 12f * strokeCompensation))
                    )
                )
            }
        }

        // 3. Celestial Bodies (Solis, Terra, Luna, Ares, Phobos-IV, Vesta)
        for (def in HeliosSystem.bodies) {
            val b = bodies.getValue(def.id)
            val center = Offset(b.x.toFloat(), b.y.toFloat())
            val r = def.visualRadius.toFloat()

            // Corona / Atmosphere halo
            if (def.atmosphereRadius > 0.0) {
                val atmoR = def.atmosphereRadius.toFloat()
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(def.atmosphereColorHex).copy(alpha = if (def.isStar) 0.65f else 0.28f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = if (def.isStar) atmoR * 2.1f else atmoR * 1.18f
                    ),
                    radius = if (def.isStar) atmoR * 2.1f else atmoR * 1.18f,
                    center = center
                )
                if (def.isStar) {
                    // Lethal heat ring indicator
                    drawCircle(
                        color = Color(0xFFFF5A26).copy(alpha = 0.45f),
                        radius = atmoR,
                        center = center,
                        style = Stroke(
                            width = 1.4f * strokeCompensation,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * strokeCompensation, 8f * strokeCompensation))
                        )
                    )
                }
            }

            // Solid planetary disk
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(def.primaryColorHex), Color(def.shadeColorHex)),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                    radius = r * 1.25f
                ),
                radius = r,
                center = center
            )

            // Crisp rim highlight
            drawCircle(
                color = Color(0xFFF0EEE9).copy(alpha = if (def.isStar) 0.7f else 0.35f),
                radius = r,
                center = center,
                style = Stroke(width = 1.2f * strokeCompensation)
            )

            // Landing pad beacons on worlds
            if (!def.isStar) {
                val isTarget = state.contract?.targetBodyId == def.id
                def.padAnglesRad.forEach { pa ->
                    val pStart = pa - 0.14
                    val pEnd = pa + 0.14
                    val padPath = Path().apply {
                        for (i in 0..8) {
                            val a = pStart + (pEnd - pStart) * (i / 8.0)
                            val px = center.x + cos(a).toFloat() * (r + 1.4f)
                            val py = center.y + sin(a).toFloat() * (r + 1.4f)
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    drawPath(
                        padPath,
                        color = if (isTarget) Color(0xFF2DD4BF) else Color(0xFF38BDF8),
                        style = Stroke(width = maxOf(3.2f, 1.8f * strokeCompensation), cap = StrokeCap.Round)
                    )
                }
            }

            // Small visibility beacon ring when zoomed way out
            if (worldScale < 0.28f) {
                val isTarget = state.contract?.targetBodyId == def.id
                drawCircle(
                    color = if (isTarget) Color(0xFF2DD4BF) else Color(def.atmosphereColorHex),
                    radius = maxOf(r * 1.3f, 8f * strokeCompensation),
                    center = center,
                    style = Stroke(width = (if (isTarget) 2.2f else 1.3f) * strokeCompensation)
                )
            }
        }

        // 4. Relative-frame N-body forward trajectory arc + AP/PE/Impact markers
        val diag = state.diagnostics
        if (diag != null && state.trajectory.size >= 2 && state.phase == GamePhase.FLYING && state.landedOnBodyId == null) {
            val refBody = bodies.getValue(diag.refBodyId)
            val rx = refBody.x.toFloat()
            val ry = refBody.y.toFloat()
            val arcColor = when {
                diag.predictedImpactBody != null -> Color(0xFFFB7185)
                diag.soiInterceptBody != null -> Color(0xFFF59E0B)
                else -> Color(0xFF38BDF8)
            }
            val trajPath = Path().apply {
                moveTo(state.shipX.toFloat(), state.shipY.toFloat())
                state.trajectory.forEach { pt ->
                    lineTo(rx + pt.relX, ry + pt.relY)
                }
            }
            drawPath(
                path = trajPath,
                color = arcColor.copy(alpha = 0.78f),
                style = Stroke(
                    width = 1.9f * strokeCompensation,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * strokeCompensation, 7f * strokeCompensation))
                )
            )

            // AP marker (cyan diamond)
            diag.apoapsisRelPos?.let { ap ->
                val ax = rx + ap.x
                val ay = ry + ap.y
                drawCircle(Color(0xFF38BDF8), radius = 4.5f * strokeCompensation, center = Offset(ax, ay))
                drawCircle(Color(0xFFF0EEE9), radius = 2.0f * strokeCompensation, center = Offset(ax, ay))
            }
            // PE marker (mint dot)
            diag.periapsisRelPos?.let { pe ->
                val px = rx + pe.x
                val py = ry + pe.y
                drawCircle(Color(0xFF2DD4BF), radius = 4.5f * strokeCompensation, center = Offset(px, py))
                drawCircle(Color(0xFFF0EEE9), radius = 2.0f * strokeCompensation, center = Offset(px, py))
            }
            // Impact marker (coral X/ring)
            diag.predictedImpactRelPos?.let { imp ->
                val ix = rx + imp.x
                val iy = ry + imp.y
                val mr = 7f * strokeCompensation
                drawCircle(Color(0xFFFB7185), radius = mr, center = Offset(ix, iy), style = Stroke(2f * strokeCompensation))
                drawLine(Color(0xFFFB7185), Offset(ix - mr * 0.7f, iy - mr * 0.7f), Offset(ix + mr * 0.7f, iy + mr * 0.7f), 2f * strokeCompensation)
                drawLine(Color(0xFFFB7185), Offset(ix + mr * 0.7f, iy - mr * 0.7f), Offset(ix - mr * 0.7f, iy + mr * 0.7f), 2f * strokeCompensation)
            }
        }

        // 5. Particles
        state.particles.forEach { p ->
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = Color(p.colorHex).copy(alpha = alpha),
                radius = p.size * (0.5f + alpha * 0.6f) * (if (worldScale < 0.3f) strokeCompensation * 0.35f else 1f),
                center = Offset(p.x, p.y)
            )
        }

        // 6. Spacecraft or zoomed-out ship chevron beacon
        val shipCenter = Offset(state.shipX.toFloat(), state.shipY.toFloat())
        if (state.phase != GamePhase.CRASHED) {
            if (worldScale < 0.35f) {
                // High-visibility ship marker in orbital map view
                val pulse = 1f + 0.25f * sin(animTimeSec * 6f)
                drawCircle(
                    color = Color(0xFFFF5A26).copy(alpha = 0.28f),
                    radius = 12f * strokeCompensation * pulse,
                    center = shipCenter
                )
                drawCircle(
                    color = Color(0xFFF0EEE9),
                    radius = 5.5f * strokeCompensation,
                    center = shipCenter
                )
                drawCircle(
                    color = Color(0xFFFF5A26),
                    radius = 3.2f * strokeCompensation,
                    center = shipCenter
                )
            } else {
                // Draw subtle prograde velocity vector arrow when close
                if (diag != null && state.landedOnBodyId == null && diag.relSpeed > 1.2) {
                    val ref = bodies.getValue(diag.refBodyId)
                    val rvx = (state.shipVx - ref.vx).toFloat()
                    val rvy = (state.shipVy - ref.vy).toFloat()
                    val mag = hypot(rvx, rvy).coerceAtLeast(1f)
                    val vLen = (mag * 0.9f).coerceIn(22f, 60f)
                    drawLine(
                        color = Color(0xFF2DD4BF).copy(alpha = 0.65f),
                        start = shipCenter,
                        end = Offset(shipCenter.x + (rvx / mag) * vLen, shipCenter.y + (rvy / mag) * vLen),
                        strokeWidth = 2.0f * strokeCompensation,
                        cap = StrokeCap.Round
                    )
                }

                val flicker = 0.5f + 0.5f * sin(animTimeSec * 40f)
                drawLanderCraft(
                    center = shipCenter,
                    scale = 0.68f,
                    angleDeg = Math.toDegrees(state.angleRad.toDouble()).toFloat(),
                    livery = LiveryId.fromId(profile.equippedLivery),
                    thrusterLevel = profile.thrusterLevel,
                    fuelTankLevel = profile.fuelTankLevel,
                    hullGearLevel = profile.hullGearLevel,
                    stabilizerLevel = profile.stabilizerLevel,
                    thrustActive = state.phase == GamePhase.FLYING && state.controls.thrust && (state.infiniteFuel || state.fuel > 0.05f),
                    stabilizeActive = state.sasMode != com.example.domain.SasMode.OFF && state.phase == GamePhase.FLYING,
                    flameFlicker = flicker,
                    showMagnetRing = false
                )
            }
        }

        // Shockwave ring on touchdown / crash
        if (state.shockRingProgress in 0.01f..0.99f) {
            val sc = if (state.phase == GamePhase.CRASHED) Color(0xFFFF5A26) else Color(0xFF2DD4BF)
            drawCircle(
                color = sc.copy(alpha = (1f - state.shockRingProgress) * 0.8f),
                radius = 12f + state.shockRingProgress * 85f,
                center = shipCenter,
                style = Stroke(width = 2.5f * strokeCompensation * (1f - state.shockRingProgress))
            )
        }
    }
}
