package com.example

import com.example.domain.GamePhase
import com.example.domain.HeliosSystem
import com.example.domain.RealisticBodyId
import com.example.domain.RealisticPhysicsEngine
import com.example.domain.ShipStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class RealisticPhysicsTest {

    @Test
    fun allSixHeliosBodiesOrbitContinuously() {
        val t0 = HeliosSystem.computeAllBodyStates(0.0)
        val t1 = HeliosSystem.computeAllBodyStates(15.0)
        assertEquals(6, t0.size)

        val terra0 = t0.getValue(RealisticBodyId.TERRA)
        val terra1 = t1.getValue(RealisticBodyId.TERRA)
        val movedDist = hypot(terra1.x - terra0.x, terra1.y - terra0.y)
        assertTrue("Expected Terra to orbit Solis, moved=$movedDist", movedDist > 100.0)

        val luna1 = t1.getValue(RealisticBodyId.LUNA)
        val lunaTerraDist = hypot(luna1.x - terra1.x, luna1.y - terra1.y)
        assertEquals(335.0, lunaTerraDist, 0.5)
    }

    @Test
    fun velocityVerletMaintainsStableOrbitAroundTerraAtHighWarp() {
        val stats = ShipStats.fromLevels(1, 1, 1, 1, 1, 0)
        val contract = HeliosSystem.getContract(2) // Starts in Terra orbit at alt 62
        var state = RealisticPhysicsEngine.createContractState(contract, stats)
            .copy(phase = GamePhase.FLYING, timeWarp = 10)

        val startAlt = state.diagnostics!!.altitude
        for (i in 0 until 120) {
            val (next, _) = RealisticPhysicsEngine.step(state, stats, 1f / 60f)
            state = next
            if (state.phase != GamePhase.FLYING) break
        }
        assertEquals("Ship should remain flying in orbit, got ${state.crashReason}", GamePhase.FLYING, state.phase)
        val endAlt = state.diagnostics!!.altitude
        assertTrue("Orbit drifted too far: start=$startAlt end=$endAlt", kotlin.math.abs(endAlt - startAlt) < 40.0)
    }

    @Test
    fun nBodyGravitySumsAllSixBodies() {
        val bodies = HeliosSystem.computeAllBodyStates(0.0)
        val terra = bodies.getValue(RealisticBodyId.TERRA)
        val (ax, ay) = RealisticPhysicsEngine.computeNBodyAccel(terra.x + 120.0, terra.y, bodies)
        val mag = hypot(ax, ay)
        assertTrue("Expected strong non-zero combined N-body acceleration, got $mag", mag > 10.0)
    }

    @Test
    fun allEightContractsInitializeWithValidDiagnostics() {
        val stats = ShipStats.fromLevels(1, 1, 1, 1, 1, 0)
        assertEquals(8, HeliosSystem.contracts.size)
        HeliosSystem.contracts.forEach { contract ->
            val state = RealisticPhysicsEngine.createContractState(contract, stats)
            assertTrue("Contract ${contract.id} missing bodies", state.bodies.size == 6)
            assertTrue("Contract ${contract.id} missing diagnostics", state.diagnostics != null)
            assertTrue("Contract ${contract.id} deltaV must be positive", state.deltaVRemaining > 500)
        }
    }

    @Test
    fun softTouchdownOnMovingLunaSucceedsAndCompletesContract() {
        val stats = ShipStats.fromLevels(2, 2, 2, 2, 1, 0)
        val contract = HeliosSystem.getContract(2) // Terra -> Luna landing
        val base = RealisticPhysicsEngine.createContractState(contract, stats)
        val luna = base.bodies.getValue(RealisticBodyId.LUNA)
        val lunaDef = HeliosSystem.getBody(RealisticBodyId.LUNA)
        val spawnR = lunaDef.visualRadius + 18.0
        var state = base.copy(
            phase = GamePhase.FLYING,
            departedStartBody = true,
            shipX = luna.x,
            shipY = luna.y - spawnR,
            shipVx = luna.vx,
            shipVy = luna.vy + 20.0,
            angleRad = 0f
        )
        var completed = false
        for (i in 0 until 60) {
            val (next, ev) = RealisticPhysicsEngine.step(state, stats, 1f / 60f)
            state = next
            if (ev.completedContract) {
                completed = true
                break
            }
            if (state.phase != GamePhase.FLYING) break
        }
        assertTrue("Expected Terra->Luna contract completion, got phase=${state.phase} reason=${state.crashReason}", completed)
        assertEquals(GamePhase.LANDED, state.phase)
    }
}
