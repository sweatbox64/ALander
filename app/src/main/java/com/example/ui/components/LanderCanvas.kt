package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.domain.LiveryId

/**
 * Shared crisp retro-NASA Apollo-inspired lander vector renderer.
 * Draws identically in both live active flight and the Hangar blueprint preview.
 */
fun DrawScope.drawLanderCraft(
    center: Offset,
    scale: Float,
    angleDeg: Float,
    livery: LiveryId,
    thrusterLevel: Int,
    fuelTankLevel: Int,
    hullGearLevel: Int,
    stabilizerLevel: Int,
    thrustActive: Boolean = false,
    stabilizeActive: Boolean = false,
    flameFlicker: Float = 1f,
    showMagnetRing: Boolean = false
) {
    val hullColor = Color(livery.hullColorHex)
    val accentColor = Color(livery.accentColorHex)
    val foilColor = Color(livery.foilColorHex)
    val trimColor = Color(livery.trimColorHex)

    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = angleDeg, pivot = Offset.Zero)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        // Optional subtle magnet ring pulse
        if (showMagnetRing) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.22f),
                radius = 34f,
                center = Offset.Zero,
                style = Stroke(width = 1.4f)
            )
        }

        // Main thruster flame plume
        if (thrustActive) {
            val plumeLength = (24f + thrusterLevel * 5.5f) * (0.82f + flameFlicker * 0.34f)
            val outer = Path().apply {
                moveTo(-6.5f, 12f)
                quadraticTo(0f, 16f + plumeLength * 1.1f, 6.5f, 12f)
                close()
            }
            drawPath(outer, color = Color(0xFFFF5A26).copy(alpha = 0.92f))

            val inner = Path().apply {
                moveTo(-3.8f, 12f)
                quadraticTo(0f, 13f + plumeLength * 0.65f, 3.8f, 12f)
                close()
            }
            drawPath(inner, color = Color(0xFFFDE047))
        }

        // Stabilizer cyan halo jet
        if (stabilizeActive) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.45f),
                radius = 24f,
                center = Offset.Zero,
                style = Stroke(width = 2.0f)
            )
        }

        // Upgraded landing gear width scales slightly with hull level
        val strutSpread = 16.5f + (hullGearLevel - 1) * 1.4f
        val strutColor = if (hullGearLevel >= 4) accentColor else hullColor
        val strutStroke = if (hullGearLevel >= 3) 2.7f else 2.1f

        // Landing struts (left & right)
        drawLine(strutColor, Offset(-8f, 5f), Offset(-strutSpread, 20f), strokeWidth = strutStroke, cap = StrokeCap.Round)
        drawLine(strutColor, Offset(8f, 5f), Offset(strutSpread, 20f), strokeWidth = strutStroke, cap = StrokeCap.Round)
        // Cross braces
        drawLine(trimColor, Offset(-11f, 11f), Offset(-strutSpread * 0.72f, 11f), strokeWidth = 1.6f)
        drawLine(trimColor, Offset(11f, 11f), Offset(strutSpread * 0.72f, 11f), strokeWidth = 1.6f)
        // Foot pads
        drawLine(hullColor, Offset(-strutSpread - 4.5f, 20f), Offset(-strutSpread + 4.5f, 20f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        drawLine(hullColor, Offset(strutSpread - 4.5f, 20f), Offset(strutSpread + 4.5f, 20f), strokeWidth = 2.8f, cap = StrokeCap.Round)

        // Engine bell
        val bell = Path().apply {
            moveTo(-4.5f, 7f)
            lineTo(4.5f, 7f)
            lineTo(7f, 12.5f)
            lineTo(-7f, 12.5f)
            close()
        }
        drawPath(bell, color = trimColor)
        drawPath(bell, color = hullColor.copy(alpha = 0.7f), style = Stroke(width = 1.1f))

        // Descent stage octagonal thermal foil base
        drawRoundRect(
            color = foilColor,
            topLeft = Offset(-12f, 1f),
            size = Size(24f, 8.5f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = trimColor,
            topLeft = Offset(-12f, 1f),
            size = Size(24f, 8.5f),
            cornerRadius = CornerRadius(2f, 2f),
            style = Stroke(width = 1.2f)
        )

        // Side cryo fuel pods appear when Fuel Tank upgraded >= 2
        if (fuelTankLevel >= 2) {
            val podH = if (fuelTankLevel >= 4) 11f else 8f
            drawRoundRect(
                color = hullColor,
                topLeft = Offset(-16f, -3f),
                size = Size(4.2f, podH),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = hullColor,
                topLeft = Offset(11.8f, -3f),
                size = Size(4.2f, podH),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawLine(accentColor, Offset(-15.5f, 1.5f), Offset(-12.3f, 1.5f), strokeWidth = 1.5f)
            drawLine(accentColor, Offset(12.3f, 1.5f), Offset(15.5f, 1.5f), strokeWidth = 1.5f)
        }

        // Ascent cabin polygon
        val cabin = Path().apply {
            moveTo(-7.5f, -15.5f)
            lineTo(7.5f, -15.5f)
            lineTo(12f, -7f)
            lineTo(11f, 2f)
            lineTo(-11f, 2f)
            lineTo(-12f, -7f)
            close()
        }
        drawPath(cabin, color = hullColor)
        drawPath(cabin, color = trimColor, style = Stroke(width = 1.3f, join = StrokeJoin.Round))

        // Mission accent stripe
        drawRect(
            color = accentColor,
            topLeft = Offset(-10.5f, -1.5f),
            size = Size(21f, 3.0f)
        )

        // Triangular Apollo viewport windows
        val leftWin = Path().apply {
            moveTo(-6.5f, -10.5f)
            lineTo(-2f, -10.5f)
            lineTo(-2.8f, -6f)
            lineTo(-7.2f, -6f)
            close()
        }
        val rightWin = Path().apply {
            moveTo(2f, -10.5f)
            lineTo(6.5f, -10.5f)
            lineTo(7.2f, -6f)
            lineTo(2.8f, -6f)
            close()
        }
        drawPath(leftWin, color = Color(0xFF0B101A))
        drawPath(rightWin, color = Color(0xFF0B101A))
        drawLine(Color(0xFF38BDF8), Offset(-6f, -9.2f), Offset(-3f, -9.2f), strokeWidth = 1.1f)
        drawLine(Color(0xFF38BDF8), Offset(3f, -9.2f), Offset(6f, -9.2f), strokeWidth = 1.1f)

        // RCS pods on flanks
        drawCircle(color = trimColor, radius = 2.0f, center = Offset(-13.2f, -9.5f))
        drawCircle(color = trimColor, radius = 2.0f, center = Offset(13.2f, -9.5f))

        // Communications dish / stabilizer mast
        drawLine(hullColor, Offset(0f, -15.5f), Offset(0f, -21f), strokeWidth = 1.4f, cap = StrokeCap.Round)
        drawCircle(
            color = if (stabilizerLevel > 0) Color(0xFF38BDF8) else accentColor,
            radius = 2.1f,
            center = Offset(0f, -21.5f)
        )
        if (stabilizerLevel >= 2) {
            drawLine(hullColor, Offset(5f, -15.5f), Offset(9.5f, -19.5f), strokeWidth = 1.2f)
            drawCircle(color = Color(0xFF2DD4BF), radius = 1.7f, center = Offset(9.5f, -19.5f))
        }
    }
}
