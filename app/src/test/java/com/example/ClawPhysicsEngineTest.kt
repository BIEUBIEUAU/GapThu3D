package com.example

import com.example.claw3d.data.ClawCatalog
import com.example.claw3d.game.ClawEngineEvent
import com.example.claw3d.game.ClawPhase
import com.example.claw3d.game.ClawPhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ClawPhysicsEngineTest {

    @Test
    fun catalogMachinesAllHaveValidPrizeIds() {
        val allIds = ClawCatalog.allPlushies.map { it.id }.toSet()
        for (machine in ClawCatalog.machines) {
            assertTrue("Machine ${machine.id} should have prizes", machine.prizeIds.isNotEmpty())
            for (pid in machine.prizeIds) {
                assertTrue("Unknown prizeId $pid in machine ${machine.id}", pid in allIds)
            }
            assertEquals(
                machine.prizeIds.size,
                ClawCatalog.prizesForMachine(machine).size
            )
        }
    }

    @Test
    fun loadMachineSpawnsPlushiesInsidePitAndOutsideChute() {
        val engine = ClawPhysicsEngine(Random(42))
        engine.loadMachine(ClawCatalog.machines.first())

        assertTrue("Expected plushies to spawn", engine.plushies.isNotEmpty())
        for (body in engine.plushies) {
            assertTrue("x out of bounds: ${body.x}", body.x in engine.pitMinX..engine.pitMaxX)
            assertTrue("z out of bounds: ${body.z}", body.z in engine.pitMinZ..engine.pitMaxZ)
            assertTrue("y below floor: ${body.y}", body.y >= engine.floorY)
            val insideChute = body.x < engine.chuteMaxX && body.z > engine.chuteMinZ
            assertFalse("Spawned plushie should not start inside chute: ${body.spec.id}", insideChute)
        }
    }

    @Test
    fun clawMovementStaysClampedWithinCabinetBounds() {
        val engine = ClawPhysicsEngine(Random(123))
        engine.loadMachine(ClawCatalog.machines.first())

        engine.inputX = 1f
        engine.inputZ = 1f
        repeat(240) { engine.step(0.016f) }
        assertTrue("clawX exceeded max: ${engine.clawX}", engine.clawX <= engine.clawMaxX + 0.001f)
        assertTrue("clawZ exceeded max: ${engine.clawZ}", engine.clawZ <= engine.clawMaxZ + 0.001f)

        engine.inputX = -1f
        engine.inputZ = -1f
        repeat(360) { engine.step(0.016f) }
        assertTrue("clawX below min: ${engine.clawX}", engine.clawX >= engine.clawMinX - 0.001f)
        assertTrue("clawZ below min: ${engine.clawZ}", engine.clawZ >= engine.clawMinZ - 0.001f)
    }

    @Test
    fun grabCycleRunsFullStateMachineAndReturnsToIdle() {
        val engine = ClawPhysicsEngine(Random(7))
        engine.loadMachine(ClawCatalog.machines.first())

        // Let pile settle slightly first
        repeat(40) { engine.step(0.016f) }

        val seenPhases = mutableSetOf(engine.phase)
        val events = mutableListOf<ClawEngineEvent>()

        assertTrue("tryStartGrab should succeed from IDLE", engine.tryStartGrab())
        assertFalse("Second tryStartGrab during active grab must fail", engine.tryStartGrab())

        var guard = 0
        while (guard < 900) {
            engine.step(0.016f)
            events.addAll(engine.consumeEvents())
            seenPhases += engine.phase
            if (engine.phase == ClawPhase.IDLE && guard > 10) break
            guard++
        }

        assertEquals("Engine should return to IDLE after cycle", ClawPhase.IDLE, engine.phase)
        assertTrue("Missing LOWERING phase", ClawPhase.LOWERING in seenPhases)
        assertTrue("Missing CLOSING phase", ClawPhase.CLOSING in seenPhases)
        assertTrue("Missing LIFTING phase", ClawPhase.LIFTING in seenPhases)
        assertTrue("Missing MOVING_TO_CHUTE phase", ClawPhase.MOVING_TO_CHUTE in seenPhases)
        assertTrue("Missing RELEASING phase", ClawPhase.RELEASING in seenPhases)
        assertTrue("Expected DropStarted event", events.any { it is ClawEngineEvent.DropStarted })
        assertTrue("Expected ProngsClosing event", events.any { it is ClawEngineEvent.ProngsClosing })
        assertTrue("Expected ProngsOpening event", events.any { it is ClawEngineEvent.ProngsOpening })
    }

    @Test
    fun physicsStaysFiniteAndAboveFloorDuringNudgeAndRestock() {
        val engine = ClawPhysicsEngine(Random(99))
        engine.loadMachine(ClawCatalog.machines.last())
        engine.nudgePile()

        repeat(150) { engine.step(0.016f) }
        for (p in engine.plushies) {
            assertTrue("Non-finite x", p.x.isFinite())
            assertTrue("Non-finite y", p.y.isFinite())
            assertTrue("Non-finite z", p.z.isFinite())
            assertTrue("Plush tunneled below floor: ${p.y}", p.y >= engine.floorY - 0.05f)
        }

        engine.respawnPlushPile(16)
        assertEquals(16, engine.plushies.size)
    }

    @Test
    fun plushDroppedIntoChuteTriggersPrizeWonAndParticles() {
        val engine = ClawPhysicsEngine(Random(11))
        engine.loadMachine(ClawCatalog.machines.first())

        val target = engine.plushies.first()
        target.x = engine.chuteTargetX
        target.z = engine.chuteTargetZ
        target.y = 0.85f
        target.vx = 0f
        target.vy = -1.5f
        target.vz = 0f

        val events = mutableListOf<ClawEngineEvent>()
        repeat(80) {
            engine.step(0.016f)
            events.addAll(engine.consumeEvents())
        }

        assertTrue(
            "Expected PrizeWon event for plush dropped into chute",
            events.any { it is ClawEngineEvent.PrizeWon && it.spec.id == target.spec.id }
        )
        assertTrue("Expected confetti particles spawned on win", engine.particles.isNotEmpty())
    }
}
