package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.PlayerProfileEntity
import com.example.domain.ActiveGameState
import com.example.domain.GamePhase
import com.example.domain.LiveryId
import com.example.domain.PhysicsEngine
import com.example.domain.WorldMode
import com.example.ui.components.drawLanderCraft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val starCache: List<Triple<Float, Float, Float>> = run {
    val rnd = Random(1969)
    (0 until 85).map {
        Triple(rnd.nextFloat(), rnd.nextFloat(), 0.8f + rnd.nextFloat() * 1.9f)
    }
}

fun DrawScope.renderFlightWorld(
    state: ActiveGameState,
    profile: PlayerProfileEntity,
    animTimeSec: Float
) {
    val bp = state.blueprint
    val sec = bp.sector
    val skyTop = Color(sec.skyTopHex)
    val skyBottom = Color(sec.skyBottomHex)
    val glowColor = Color(sec.horizonGlowHex)
    val surfaceColor = Color(sec.surfaceColorHex)
    val surfaceShade = Color(sec.surfaceShadeHex)

    // 1. Sky gradient background
    drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBottom)),
        size = size
    )

    // 2. Subtle parallax starfield
    starCache.forEachIndexed { idx, (sx, sy, sr) ->
        val px = ((sx * size.width - state.cameraX * (0.04f + (idx % 3) * 0.02f)) % size.width + size.width) % size.width
        val py = ((sy * size.height - state.cameraY * (0.04f + (idx % 3) * 0.02f)) % size.height + size.height) % size.height
        val twinkle = 0.45f + 0.4f * sin(animTimeSec * (1.2f + (idx % 5) * 0.3f) + idx)
        drawCircle(
            color = Color(0xFFF0EEE9).copy(alpha = twinkle),
            radius = sr,
            center = Offset(px, py)
        )
    }

    // 3. Base fit scale so entire world reads cleanly on phones & tablets
    val baseFit = minOf(size.width / 760f, size.height / 1060f)
    val worldScale = baseFit * state.cameraZoom
    val shakeX = if (state.shakeIntensity > 0.2f) (sin(animTimeSec * 77f) * state.shakeIntensity) else 0f
    val shakeY = if (state.shakeIntensity > 0.2f) (cos(animTimeSec * 93f) * state.shakeIntensity) else 0f

    val readyColor = when (state.nearestPadReadyState) {
        1 -> Color(0xFF38BDF8) // Safe Cyan
        2 -> Color(0xFFF59E0B) // Caution Amber
        3 -> Color(0xFFFB7185) // Danger Coral
        else -> glowColor
    }

    withTransform({
        translate(left = size.width * 0.5f + shakeX, top = size.height * 0.47f + shakeY)
        scale(scaleX = worldScale, scaleY = worldScale, pivot = Offset.Zero)
        translate(left = -state.cameraX, top = -state.cameraY)
    }) {
        // 4. Wind zones (animated shear lines)
        bp.windZones.forEach { w ->
            drawRect(
                color = glowColor.copy(alpha = 0.045f),
                topLeft = Offset(w.x, w.y),
                size = Size(w.width, w.height)
            )
            val dir = if (w.forceX >= 0f) 1f else -1f
            for (row in 0..4) {
                val ry = w.y + 22f + row * (w.height / 5f)
                val offsetShift = ((animTimeSec * 120f * dir + row * 97f) % w.width + w.width) % w.width
                val startX = w.x + offsetShift
                val len = 62f
                drawLine(
                    color = glowColor.copy(alpha = 0.28f),
                    start = Offset(startX, ry),
                    end = Offset((startX + len * dir).coerceIn(w.x, w.x + w.width), ry),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 5. Geyser vents
        bp.geyserVents.forEach { v ->
            val active = PhysicsEngine.isGeyserActive(v, state.elapsedSec)
            val endX = v.x + v.dirX * v.length
            val endY = v.y + v.dirY * v.length
            if (active) {
                drawLine(
                    color = Color(0xFF2DD4BF).copy(alpha = 0.22f),
                    start = Offset(v.x, v.y),
                    end = Offset(endX, endY),
                    strokeWidth = v.halfWidth * 1.45f,
                    cap = StrokeCap.Round
                )
                for (i in 0..4) {
                    val frac = ((animTimeSec * 2.2f + i * 0.2f) % 1f)
                    val px = v.x + v.dirX * v.length * frac
                    val py = v.y + v.dirY * v.length * frac
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = (1f - frac) * 0.72f),
                        radius = 8f + frac * 14f,
                        center = Offset(px, py)
                    )
                }
            } else {
                // Subtle vent indicator line
                drawLine(
                    color = Color(0xFF2DD4BF).copy(alpha = 0.24f),
                    start = Offset(v.x, v.y),
                    end = Offset(v.x + v.dirX * 36f, v.y + v.dirY * 36f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 6. World geometry: Flat terrain OR Radial bodies
        if (bp.mode == WorldMode.FLAT_TERRAIN) {
            drawFlatTerrainWorld(state, surfaceColor, surfaceShade, glowColor, readyColor, animTimeSec)
        } else {
            drawRadialBodiesWorld(state, surfaceColor, surfaceShade, glowColor, readyColor, animTimeSec)
        }

        // 7. Trajectory prediction arc
        if (profile.showTrajectory && state.trajectoryPoints.size >= 2 && state.phase == GamePhase.FLYING) {
            val path = Path().apply {
                moveTo(state.shipX, state.shipY)
                state.trajectoryPoints.forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = path,
                color = readyColor.copy(alpha = 0.55f),
                style = Stroke(
                    width = 2.0f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 10f))
                )
            )
        }

        // 8. Tractor magnet tether
        val mag = state.magneticTarget
        if (mag != null && state.phase == GamePhase.FLYING) {
            drawLine(
                color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                start = Offset(state.shipX, state.shipY),
                end = Offset(mag.x, mag.y),
                strokeWidth = 2.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
        }

        // 9. Collectibles (Research Beacons & Fuel Canisters)
        bp.collectibles.forEach { c ->
            if (!state.collectedIds.contains(c.id)) {
                val pulse = 1f + 0.16f * sin(animTimeSec * 4.2f + c.id)
                val cColor = if (c.isFuel) Color(0xFF2DD4BF) else Color(0xFF38BDF8)
                drawCircle(
                    color = cColor.copy(alpha = 0.18f),
                    radius = 22f * pulse,
                    center = Offset(c.x, c.y)
                )
                drawCircle(
                    color = cColor.copy(alpha = 0.72f),
                    radius = 15f * pulse,
                    center = Offset(c.x, c.y),
                    style = Stroke(1.8f)
                )
                if (c.isFuel) {
                    drawRoundRect(
                        color = Color(0xFFF0EEE9),
                        topLeft = Offset(c.x - 6f, c.y - 9f),
                        size = Size(12f, 18f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRect(
                        color = cColor,
                        topLeft = Offset(c.x - 6f, c.y - 2f),
                        size = Size(12f, 5f)
                    )
                } else {
                    val diamond = Path().apply {
                        moveTo(c.x, c.y - 10f)
                        lineTo(c.x + 8.5f, c.y)
                        lineTo(c.x, c.y + 10f)
                        lineTo(c.x - 8.5f, c.y)
                        close()
                    }
                    drawPath(diamond, color = cColor)
                    drawCircle(Color(0xFFF0EEE9), radius = 3.2f, center = Offset(c.x, c.y))
                }
            }
        }

        // 10. Orbiting debris asteroids
        bp.debris.forEach { d ->
            val pos = PhysicsEngine.debrisPosition(d, state.elapsedSec)
            val rot = animTimeSec * 0.9f + d.id
            val rock = Path().apply {
                val verts = 7
                for (i in 0 until verts) {
                    val ang = rot + (i.toFloat() / verts) * (2f * PI.toFloat())
                    val r = d.radius * (0.82f + 0.24f * ((i * 3 + d.id) % 3) / 2f)
                    val vx = pos.x + cos(ang) * r
                    val vy = pos.y + sin(ang) * r
                    if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }
            drawPath(rock, color = surfaceShade)
            drawPath(rock, color = Color(0xFFF59E0B).copy(alpha = 0.72f), style = Stroke(2.0f))
        }

        // 11. Particles
        state.particles.forEach { p ->
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = Color(p.colorHex).copy(alpha = alpha),
                radius = p.size * (0.4f + alpha * 0.65f),
                center = Offset(p.x, p.y)
            )
        }

        // 12. Touchdown / crash shock ring
        if (state.shockRingProgress in 0.01f..0.99f) {
            val sr = 18f + state.shockRingProgress * 120f
            val sc = if (state.phase == GamePhase.CRASHED) Color(0xFFFF5A26) else Color(0xFF2DD4BF)
            drawCircle(
                color = sc.copy(alpha = (1f - state.shockRingProgress) * 0.8f),
                radius = sr,
                center = Offset(state.shipX, state.shipY),
                style = Stroke(width = 4f * (1f - state.shockRingProgress))
            )
        }

        // 13. Player spacecraft (hidden once obliterated)
        if (state.phase != GamePhase.CRASHED) {
            val flicker = 0.5f + 0.5f * sin(animTimeSec * 42f)
            drawLanderCraft(
                center = Offset(state.shipX, state.shipY),
                scale = 1.0f,
                angleDeg = Math.toDegrees(state.angleRad.toDouble()).toFloat(),
                livery = LiveryId.fromId(profile.equippedLivery),
                thrusterLevel = profile.thrusterLevel,
                fuelTankLevel = profile.fuelTankLevel,
                hullGearLevel = profile.hullGearLevel,
                stabilizerLevel = profile.stabilizerLevel,
                thrustActive = state.phase == GamePhase.FLYING && state.controls.thrust && state.fuel > 0.01f,
                stabilizeActive = state.phase == GamePhase.FLYING && state.controls.stabilize && profile.stabilizerLevel > 0 && state.fuel > 0.01f,
                flameFlicker = flicker,
                showMagnetRing = state.magneticTarget != null
            )
        }
    }
}

private fun DrawScope.drawFlatTerrainWorld(
    state: ActiveGameState,
    surfaceColor: Color,
    surfaceShade: Color,
    glowColor: Color,
    readyColor: Color,
    animTimeSec: Float
) {
    val bp = state.blueprint
    val pts = bp.terrainPoints
    if (pts.size < 2) return

    // Soft distant mountain parallax ridge
    val bgRidge = Path().apply {
        moveTo(-200f, bp.worldHeight + 400f)
        pts.forEachIndexed { idx, p ->
            lineTo(p.x, p.y - 68f - sin(idx * 0.6f) * 28f)
        }
        lineTo(bp.worldWidth + 200f, bp.worldHeight + 400f)
        close()
    }
    drawPath(bgRidge, color = surfaceShade.copy(alpha = 0.25f))

    // Foreground terrain polygon
    val terrainPath = Path().apply {
        moveTo(-200f, bp.worldHeight + 500f)
        lineTo(pts.first().x - 200f, pts.first().y)
        pts.forEach { lineTo(it.x, it.y) }
        lineTo(pts.last().x + 200f, pts.last().y)
        lineTo(bp.worldWidth + 200f, bp.worldHeight + 500f)
        close()
    }
    drawPath(
        path = terrainPath,
        brush = Brush.verticalGradient(
            listOf(surfaceColor, surfaceShade),
            startY = 820f,
            endY = bp.worldHeight + 120f
        )
    )

    // Crisp rim highlight line
    val ridgeLine = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        pts.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(ridgeLine, color = Color(0xFFF0EEE9).copy(alpha = 0.45f), style = Stroke(2.2f))

    // Landing Pads
    val pulse = 0.55f + 0.45f * sin(animTimeSec * 5f)
    val hasRelay = bp.flatPads.any { it.isRelayFirst }
    bp.flatPads.forEach { pad ->
        val px = PhysicsEngine.flatPadCurrentX(pad, state.elapsedSec)
        val isActiveTarget = (pad.isRelayFirst && !state.relayStageCompleted) ||
            (!pad.isRelayFirst && (!hasRelay || state.relayStageCompleted))
        val padColor = when {
            pad.isRelayFirst && state.relayStageCompleted -> Color(0xFF2DD4BF)
            pad.isRelayFirst -> Color(0xFFF59E0B)
            isActiveTarget -> readyColor
            else -> glowColor.copy(alpha = 0.5f)
        }
        val half = pad.width * 0.5f
        // Platform body
        drawRoundRect(
            color = Color(0xFF141C2B),
            topLeft = Offset(px - half, pad.y - 2f),
            size = Size(pad.width, 13f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Top illuminated landing bar
        drawLine(
            color = padColor,
            start = Offset(px - half + 2f, pad.y),
            end = Offset(px + half - 2f, pad.y),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        // Center bullseye marker
        drawLine(
            color = Color(0xFFF0EEE9).copy(alpha = 0.85f),
            start = Offset(px - 10f, pad.y),
            end = Offset(px + 10f, pad.y),
            strokeWidth = 3f
        )
        // Side beacons
        drawCircle(padColor.copy(alpha = pulse), radius = 5.5f, center = Offset(px - half + 5f, pad.y - 8f))
        drawCircle(padColor.copy(alpha = pulse), radius = 5.5f, center = Offset(px + half - 5f, pad.y - 8f))

        // Vertical guide beam when active target
        if (isActiveTarget && state.phase == GamePhase.FLYING) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, padColor.copy(alpha = 0.16f)),
                    startY = pad.y - 160f,
                    endY = pad.y
                ),
                topLeft = Offset(px - half + 4f, pad.y - 160f),
                size = Size(pad.width - 8f, 160f)
            )
        }
    }
}

private fun DrawScope.drawRadialBodiesWorld(
    state: ActiveGameState,
    surfaceColor: Color,
    surfaceShade: Color,
    glowColor: Color,
    readyColor: Color,
    animTimeSec: Float
) {
    val bp = state.blueprint
    val pulse = 0.55f + 0.45f * sin(animTimeSec * 5f)
    val hasRelay = bp.radialBodies.any { it.isRelayFirst }

    bp.radialBodies.forEach { body ->
        // Gravity well orbital rings
        drawCircle(
            color = glowColor.copy(alpha = 0.08f),
            radius = body.baseRadius + 150f,
            center = Offset(body.centerX, body.centerY),
            style = Stroke(1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f)))
        )
        drawCircle(
            color = glowColor.copy(alpha = 0.13f),
            radius = body.baseRadius + 75f,
            center = Offset(body.centerX, body.centerY),
            style = Stroke(1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 12f)))
        )

        // Atmosphere glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(glowColor.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(body.centerX, body.centerY),
                radius = body.baseRadius * 1.42f
            ),
            radius = body.baseRadius * 1.42f,
            center = Offset(body.centerX, body.centerY)
        )

        // Polar contour polygon
        val contour = body.contourRadii
        val poly = Path().apply {
            contour.forEachIndexed { idx, r ->
                val ang = (idx.toFloat() / contour.size) * (2f * PI.toFloat())
                val vx = body.centerX + cos(ang) * r
                val vy = body.centerY + sin(ang) * r
                if (idx == 0) moveTo(vx, vy) else lineTo(vx, vy)
            }
            close()
        }
        drawPath(
            path = poly,
            brush = Brush.radialGradient(
                listOf(surfaceColor, surfaceShade),
                center = Offset(body.centerX - body.baseRadius * 0.25f, body.centerY - body.baseRadius * 0.25f),
                radius = body.baseRadius * 1.35f
            )
        )
        drawPath(poly, color = Color(0xFFF0EEE9).copy(alpha = 0.45f), style = Stroke(2.2f))

        // Decorative geometric craters
        for (c in 0 until 5) {
            val ca = c * 1.25f + body.id
            val cr = body.baseRadius * (0.35f + (c % 2) * 0.22f)
            drawCircle(
                color = surfaceShade.copy(alpha = 0.55f),
                radius = 12f + (c % 3) * 7f,
                center = Offset(body.centerX + cos(ca) * cr, body.centerY + sin(ca) * cr)
            )
        }

        // Radial landing pad arc
        val padAng = body.padAngleRad
        if (padAng != null) {
            val isActiveTarget = (body.isRelayFirst && !state.relayStageCompleted) ||
                (!body.isRelayFirst && (!hasRelay || state.relayStageCompleted))
            val padColor = when {
                body.isRelayFirst && state.relayStageCompleted -> Color(0xFF2DD4BF)
                body.isRelayFirst -> Color(0xFFF59E0B)
                isActiveTarget -> readyColor
                else -> glowColor.copy(alpha = 0.5f)
            }
            val startAng = padAng - body.padArcRad * 0.5f
            val endAng = padAng + body.padArcRad * 0.5f
            val padPath = Path().apply {
                val steps = 16
                for (i in 0..steps) {
                    val a = startAng + (endAng - startAng) * (i.toFloat() / steps)
                    val r = body.baseRadius + 2f
                    val px = body.centerX + cos(a) * r
                    val py = body.centerY + sin(a) * r
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(padPath, color = padColor, style = Stroke(width = 7f, cap = StrokeCap.Round))

            // Outward beacon pylons
            val b1 = Offset(
                body.centerX + cos(startAng) * (body.baseRadius + 10f),
                body.centerY + sin(startAng) * (body.baseRadius + 10f)
            )
            val b2 = Offset(
                body.centerX + cos(endAng) * (body.baseRadius + 10f),
                body.centerY + sin(endAng) * (body.baseRadius + 10f)
            )
            drawCircle(padColor.copy(alpha = pulse), radius = 5.5f, center = b1)
            drawCircle(padColor.copy(alpha = pulse), radius = 5.5f, center = b2)

            // Center guide wedge pointing outward
            val cEnd = Offset(
                body.centerX + cos(padAng) * (body.baseRadius + 110f),
                body.centerY + sin(padAng) * (body.baseRadius + 110f)
            )
            val cStart = Offset(
                body.centerX + cos(padAng) * (body.baseRadius + 6f),
                body.centerY + sin(padAng) * (body.baseRadius + 6f)
            )
            if (isActiveTarget && state.phase == GamePhase.FLYING) {
                drawLine(
                    color = padColor.copy(alpha = 0.28f),
                    start = cStart,
                    end = cEnd,
                    strokeWidth = 22f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
