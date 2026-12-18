package com.example

import com.example.domain.ActiveControls
import com.example.domain.CampaignGenerator
import com.example.domain.GamePhase
import com.example.domain.PhysicsEngine
import com.example.domain.ShipStats
import com.example.domain.WorldMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class ApogeePhysicsTest {

    @Test
    fun generatesAll50UniqueCampaignLevelsAcrossFlatAndRadial() {
        val levels = (1..50).map { CampaignGenerator.generateCampaignLevel(it) }
        assertEquals(50, levels.size)
        val flatCount = levels.count { it.mode == WorldMode.FLAT_TERRAIN }
        val radialCount = levels.count { it.mode == WorldMode.RADIAL_BODY }
        assertTrue("Expected mix of flat and radial levels, got flat=$flatCount radial=$radialCount", flatCount > 15 && radialCount > 10)

        levels.forEach { bp ->
            assertTrue("Level ${bp.levelNumber} missing title", bp.title.isNotBlank())
            assertTrue("Level ${bp.levelNumber} missing credits", bp.creditReward > 0)
            if (bp.mode == WorldMode.FLAT_TERRAIN) {
                assertTrue("Flat level ${bp.levelNumber} missing pads", bp.flatPads.isNotEmpty())
                assertTrue("Flat level ${bp.levelNumber} missing terrain", bp.terrainPoints.size >= 10)
            } else {
                assertTrue("Radial level ${bp.levelNumber} missing bodies", bp.radialBodies.isNotEmpty())
                assertTrue("Radial level ${bp.levelNumber} missing landing pad", bp.radialBodies.any { it.padAngleRad != null })
            }
        }
    }

    @Test
    fun endlessGeneratorProducesDistinctProceduralDrops() {
        val d1 = CampaignGenerator.generateEndlessLevel(streak = 0, runSeed = 12345)
        val d2 = CampaignGenerator.generateEndlessLevel(streak = 5, runSeed = 12345)
        val d3 = CampaignGenerator.generateEndlessLevel(streak = 10, runSeed = 99999)
        assertTrue(d1.isEndless && d2.isEndless && d3.isEndless)
        assertTrue(d1.title != d2.title)
        assertTrue(d2.creditReward >= d1.creditReward)
    }

    @Test
    fun flatTerrainGentleTouchdownSucceedsAndConsumesFuel() {
        val bp = CampaignGenerator.generateCampaignLevel(1)
        val pad = bp.flatPads.first()
        val stats = ShipStats.fromLevels(1, 1, 1, 1, 1, 0)
        val start = PhysicsEngine.createInitialState(bp, stats, GamePhase.FLYING).copy(
            shipX = pad.centerX,
            shipY = pad.y - PhysicsEngine.SHIP_FOOT_CLEARANCE - 60f,
            vx = 0f,
            vy = 45f,
            angleRad = 0f,
            controls = ActiveControls(thrust = false)
        )
        var state = start
        var landed = false
        for (i in 0 until 260) {
            // Simple pilot hover controller: fire thrust if descending faster than 42 units/s
            val needThrust = state.vy > 42f
            state = state.copy(controls = ActiveControls(thrust = needThrust))
            val (next, ev) = PhysicsEngine.step(state, stats, PhysicsEngine.FIXED_DT, showTrajectory = true)
            state = next
            if (ev.landedNow) {
                landed = true
                break
            }
        }
        assertTrue("Expected gentle landing on pad, ended in ${state.phase} (${state.crashReason})", landed || state.phase == GamePhase.LANDED)
        assertTrue("Fuel should have been consumed", state.fuel < start.fuel)
    }

    @Test
    fun highSpeedImpactTriggersCrash() {
        val bp = CampaignGenerator.generateCampaignLevel(1)
        val pad = bp.flatPads.first()
        val stats = ShipStats.fromLevels(1, 1, 1, 1, 1, 0)
        var state = PhysicsEngine.createInitialState(bp, stats, GamePhase.FLYING).copy(
            shipX = pad.centerX,
            shipY = pad.y - PhysicsEngine.SHIP_FOOT_CLEARANCE - 10f,
            vx = 0f,
            vy = 240f,
            angleRad = 0f
        )
        for (i in 0 until 20) {
            val (next, _) = PhysicsEngine.step(state, stats, PhysicsEngine.FIXED_DT, showTrajectory = false)
            state = next
            if (state.phase != GamePhase.FLYING) break
        }
        assertEquals(GamePhase.CRASHED, state.phase)
    }

    @Test
    fun radialBodySoftTouchdownSucceeds() {
        val bp = CampaignGenerator.generateCampaignLevel(9) // first radial moonlet
        assertEquals(WorldMode.RADIAL_BODY, bp.mode)
        val body = bp.radialBodies.first()
        val padAngle = body.padAngleRad!!
        val stats = ShipStats.fromLevels(2, 2, 2, 2, 1, 0)
        val spawnR = body.baseRadius + PhysicsEngine.SHIP_FOOT_CLEARANCE + 6f
        val nx = cos(padAngle)
        val ny = sin(padAngle)
        val upAngle = kotlin.math.atan2(nx, -ny)

        var state = PhysicsEngine.createInitialState(bp, stats, GamePhase.FLYING).copy(
            shipX = body.centerX + nx * spawnR,
            shipY = body.centerY + ny * spawnR,
            vx = -nx * 18f,
            vy = -ny * 18f,
            angleRad = upAngle,
            controls = ActiveControls()
        )
        for (i in 0 until 60) {
            val (next, _) = PhysicsEngine.step(state, stats, PhysicsEngine.FIXED_DT, showTrajectory = false)
            state = next
            if (state.phase != GamePhase.FLYING) break
        }
        assertEquals("Expected radial touchdown, got ${state.phase} (${state.crashReason})", GamePhase.LANDED, state.phase)
    }
}
