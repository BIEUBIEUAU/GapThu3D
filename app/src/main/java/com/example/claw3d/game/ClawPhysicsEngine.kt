package com.example.claw3d.game

import com.example.claw3d.data.ClawCatalog
import com.example.claw3d.data.MachineSpec
import com.example.claw3d.data.PlushSpec
import com.example.claw3d.data.Rarity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class ClawPhase(val statusVi: String) {
    IDLE("Dùng phím mũi tên để canh vị trí rồi bấm GẮP!"),
    LOWERING("Đang thả càng xuống..."),
    CLOSING("Đang khép càng gắp!"),
    LIFTING("Đang kéo lên — Hồi hộp quá!"),
    MOVING_TO_CHUTE("Đang đưa về cửa nhận thưởng..."),
    RELEASING("Mở càng thả thú!"),
    SETTLING("Đang chờ thú rơi vào khe..."),
}

sealed class ClawEngineEvent {
    data object DropStarted : ClawEngineEvent()
    data object ProngsClosing : ClawEngineEvent()
    data object ProngsOpening : ClawEngineEvent()
    data class PlushSlippedMidAir(val spec: PlushSpec) : ClawEngineEvent()
    data class PrizeWon(val spec: PlushSpec) : ClawEngineEvent()
    data object GrabMissed : ClawEngineEvent()
}

class PlushBody(
    val id: Int,
    val spec: PlushSpec,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var rotY: Float = 0f,
    var tiltX: Float = 0f,
    var tiltZ: Float = 0f,
    var angVelY: Float = 0f,
    var radius: Float = spec.radius,
    var grabbed: Boolean = false,
    var inChute: Boolean = false,
    var collected: Boolean = false,
    var squash: Float = 0f,
    var squashVel: Float = 0f,
)

class SparkParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    var colorInt: Int,
    var rot: Float,
    var rotSpeed: Float,
)

/**
 * Real-time 3D Claw Machine physics simulation (pure Kotlin, deterministic friendly for unit tests).
 * Handles overhead XY carriage movement, pendulum sway, 3-prong opening/closing,
 * gravity + bounce + wall/chute barrier + sphere-sphere plushie collisions,
 * realistic grab/slip probability, prize chute scoring, and 3D celebration particles.
 */
class ClawPhysicsEngine(
    private val random: Random = Random.Default,
) {
    // Cabinet interior coordinates
    val pitMinX = -1.62f
    val pitMaxX = 1.62f
    val pitMinZ = -1.18f
    val pitMaxZ = 1.18f
    val floorY = 0.0f
    val railY = 2.92f
    val carriageY = 2.84f

    // Front-left prize chute opening
    val chuteMaxX = -0.78f
    val chuteMinZ = 0.34f
    val chuteWallHeight = 0.62f
    val chuteTargetX = -1.20f
    val chuteTargetZ = 0.76f

    // Claw carriage bounds
    val clawMinX = -1.36f
    val clawMaxX = 1.36f
    val clawMinZ = -0.94f
    val clawMaxZ = 0.94f
    val clawIdleY = 2.34f
    val clawHousingOffsetToTips = 0.50f

    var machine: MachineSpec = ClawCatalog.machines.first()
        private set

    var phase: ClawPhase = ClawPhase.IDLE
        private set

    // Claw state
    var clawX: Float = 0.25f
        private set
    var clawZ: Float = 0.0f
        private set
    var clawY: Float = clawIdleY
        private set
    var clawVx: Float = 0f
        private set
    var clawVz: Float = 0f
        private set
    // 0f = closed tightly, 1f = wide open
    var prongOpen: Float = 0.72f
        private set

    // Pendulum sway of hanging claw + cable
    var swayX: Float = 0f
        private set
    var swayZ: Float = 0f
        private set
    private var swayVx: Float = 0f
    private var swayVz: Float = 0f

    // Player movement input (-1..1)
    @Volatile var inputX: Float = 0f
    @Volatile var inputZ: Float = 0f

    // Internal timers & grab bookkeeping
    private var phaseTimer = 0f
    private var grabbedBody: PlushBody? = null
    private var grabOffsetX = 0f
    private var grabOffsetY = 0f
    private var grabOffsetZ = 0f
    private var grabGripQuality = 0f // 0..1
    private var slippedDuringCarry = false
    private var pendingWinReported = false
    private var grabActive = false
    private var nextId = 1

    val plushies: MutableList<PlushBody> = mutableListOf()
    val particles: MutableList<SparkParticle> = mutableListOf()
    private val eventsQueue: MutableList<ClawEngineEvent> = mutableListOf()

    var marqueePhase: Float = 0f
        private set
    var cameraShake: Float = 0f
        private set

    init {
        loadMachine(machine)
    }

    fun loadMachine(spec: MachineSpec) {
        machine = spec
        phase = ClawPhase.IDLE
        clawX = 0.32f
        clawZ = -0.05f
        clawY = clawIdleY
        clawVx = 0f
        clawVz = 0f
        prongOpen = 0.72f
        swayX = 0f
        swayZ = 0f
        swayVx = 0f
        swayVz = 0f
        grabbedBody = null
        grabActive = false
        slippedDuringCarry = false
        pendingWinReported = false
        particles.clear()
        eventsQueue.clear()
        respawnPlushPile(count = 18)
    }

    fun respawnPlushPile(count: Int = 18) {
        plushies.clear()
        grabbedBody = null
        val specs = machine.prizeIds.map { ClawCatalog.plushById(it) }
        if (specs.isEmpty()) return

        var spawned = 0
        var attempts = 0
        while (spawned < count && attempts < 240) {
            attempts++
            // Weighted pick favors lower rarity slightly so rare/legendary stay exciting
            val spec = pickWeightedSpec(specs)
            val r = spec.radius
            val px = randomRange(pitMinX + r + 0.08f, pitMaxX - r - 0.08f)
            val pz = randomRange(pitMinZ + r + 0.08f, pitMaxZ - r - 0.08f)
            // Keep chute clear on initial spawn!
            if (px < chuteMaxX + r + 0.08f && pz > chuteMinZ - r - 0.08f) continue

            val layer = spawned / 7
            val py = r + layer * 0.44f + randomRange(0.05f, 0.38f)

            plushies.add(
                PlushBody(
                    id = nextId++,
                    spec = spec,
                    x = px,
                    y = py,
                    z = pz,
                    rotY = randomRange(0f, 360f),
                    tiltX = randomRange(-10f, 10f),
                    tiltZ = randomRange(-10f, 10f),
                    radius = r,
                )
            )
            spawned++
        }
        // Pre-settle physics cleanly so pile rests naturally on launch
        repeat(90) { stepPhysicsBodies(1f / 60f) }
    }

    fun nudgePile() {
        if (phase != ClawPhase.IDLE) return
        for (p in plushies) {
            if (!p.inChute && !p.collected) {
                p.vy += randomRange(1.1f, 2.2f)
                p.vx += randomRange(-0.9f, 0.9f)
                p.vz += randomRange(-0.9f, 0.9f)
                p.angVelY += randomRange(-140f, 140f)
            }
        }
        cameraShake = 0.06f
    }

    fun tryStartGrab(): Boolean {
        if (phase != ClawPhase.IDLE) return false
        phase = ClawPhase.LOWERING
        phaseTimer = 0f
        prongOpen = 0.96f
        grabActive = true
        slippedDuringCarry = false
        pendingWinReported = false
        grabbedBody = null
        eventsQueue.add(ClawEngineEvent.DropStarted)
        return true
    }

    fun isClawMoving(): Boolean =
        (phase == ClawPhase.IDLE && (abs(inputX) > 0.05f || abs(inputZ) > 0.05f)) ||
            phase == ClawPhase.MOVING_TO_CHUTE

    fun consumeEvents(): List<ClawEngineEvent> {
        if (eventsQueue.isEmpty()) return emptyList()
        val copy = ArrayList(eventsQueue)
        eventsQueue.clear()
        return copy
    }

    fun groundTargetYAtClaw(): Float {
        var top = 0.02f
        for (p in plushies) {
            if (p.collected || p.inChute || p.grabbed) continue
            val dx = p.x - clawX
            val dz = p.z - clawZ
            if (dx * dx + dz * dz < (p.radius + 0.14f) * (p.radius + 0.14f)) {
                val cand = p.y + p.radius * 0.72f
                if (cand > top) top = cand
            }
        }
        return top
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        marqueePhase += dt * 3.8f
        cameraShake = (cameraShake - dt * 0.25f).coerceAtLeast(0f)

        updateClawState(dt)
        updatePendulumSway(dt)
        stepPhysicsBodies(dt)
        updateParticles(dt)
    }

    private fun updateClawState(dt: Float) {
        val moveSpeed = 1.65f
        val dropSpeed = 1.95f
        val liftSpeed = 1.38f

        when (phase) {
            ClawPhase.IDLE -> {
                val targetVx = inputX.coerceIn(-1f, 1f) * moveSpeed
                val targetVz = inputZ.coerceIn(-1f, 1f) * moveSpeed
                clawVx += (targetVx - clawVx) * (dt * 12f).coerceAtMost(1f)
                clawVz += (targetVz - clawVz) * (dt * 12f).coerceAtMost(1f)
                clawX = (clawX + clawVx * dt).coerceIn(clawMinX, clawMaxX)
                clawZ = (clawZ + clawVz * dt).coerceAtIn(clawMinZ, clawMaxZ)
                clawY += (clawIdleY - clawY) * (dt * 8f).coerceAtMost(1f)
                prongOpen += (0.72f - prongOpen) * (dt * 6f).coerceAtMost(1f)
                if (abs(clawX - clawMinX) < 0.001f && clawVx < 0f) clawVx = 0f
                if (abs(clawX - clawMaxX) < 0.001f && clawVx > 0f) clawVx = 0f
                if (abs(clawZ - clawMinZ) < 0.001f && clawVz < 0f) clawVz = 0f
                if (abs(clawZ - clawMaxZ) < 0.001f && clawVz > 0f) clawVz = 0f
            }

            ClawPhase.LOWERING -> {
                clawVx = 0f
                clawVz = 0f
                prongOpen += (0.98f - prongOpen) * (dt * 9f).coerceAtMost(1f)
                clawY -= dropSpeed * dt

                val tipX = clawX + swayX * 0.45f
                val tipZ = clawZ + swayZ * 0.45f
                val tipY = clawY - clawHousingOffsetToTips

                val hitPlush = plushies.any { p ->
                    if (p.collected || p.inChute) false else {
                        val dx = p.x - tipX
                        val dz = p.z - tipZ
                        val dy = (p.y + p.radius * 0.25f) - tipY
                        (dx * dx + dz * dz) <= (p.radius + 0.14f) * (p.radius + 0.14f) &&
                            dy >= -0.05f && dy <= p.radius + 0.16f
                    }
                }
                val hitFloor = tipY <= floorY + 0.08f
                if (hitPlush || hitFloor) {
                    if (hitFloor) clawY = floorY + 0.08f + clawHousingOffsetToTips
                    phase = ClawPhase.CLOSING
                    phaseTimer = 0f
                    eventsQueue.add(ClawEngineEvent.ProngsClosing)
                }
            }

            ClawPhase.CLOSING -> {
                phaseTimer += dt
                prongOpen = (0.98f - (phaseTimer / 0.58f) * 0.86f).coerceIn(0.12f, 1f)
                if (phaseTimer >= 0.62f) {
                    attemptCatch()
                    phase = ClawPhase.LIFTING
                    phaseTimer = 0f
                }
            }

            ClawPhase.LIFTING -> {
                phaseTimer += dt
                clawY += liftSpeed * dt
                val targetOpen = if (grabbedBody != null) 0.26f else 0.14f
                prongOpen += (targetOpen - prongOpen) * (dt * 7f).coerceAtMost(1f)

                val held = grabbedBody
                if (held != null) {
                    followClaw(held, dt)
                    // Small realistic chance to slip right on lift if weak/off-center grip
                    if (phaseTimer > 0.35f) {
                        val slipRate = held.spec.rarity.slipChancePerSec *
                            (1.32f - grabGripQuality) / machine.grabStrengthMultiplier
                        if (random.nextFloat() < slipRate * dt * 0.75f) {
                            releaseGrabbedPlush(slipped = true)
                        }
                    }
                }

                if (clawY >= clawIdleY) {
                    clawY = clawIdleY
                    phase = ClawPhase.MOVING_TO_CHUTE
                    phaseTimer = 0f
                }
            }

            ClawPhase.MOVING_TO_CHUTE -> {
                phaseTimer += dt
                val dx = chuteTargetX - clawX
                val dz = chuteTargetZ - clawZ
                val dist = sqrt(dx * dx + dz * dz)
                val carrySpeed = 1.28f
                if (dist > 0.03f) {
                    clawVx = (dx / dist) * carrySpeed
                    clawVz = (dz / dist) * carrySpeed
                    clawX += clawVx * dt
                    clawZ += clawVz * dt
                } else {
                    clawX = chuteTargetX
                    clawZ = chuteTargetZ
                    clawVx = 0f
                    clawVz = 0f
                    phase = ClawPhase.RELEASING
                    phaseTimer = 0f
                    eventsQueue.add(ClawEngineEvent.ProngsOpening)
                }

                val held = grabbedBody
                if (held != null) {
                    followClaw(held, dt)
                    // Natural mid-air wobble & drop suspense before reaching chute!
                    val notOverChuteYet = clawX > chuteMaxX + 0.12f || clawZ < chuteMinZ - 0.12f
                    if (notOverChuteYet && phaseTimer > 0.25f) {
                        val slipRate = held.spec.rarity.slipChancePerSec *
                            (1.22f - grabGripQuality) / machine.grabStrengthMultiplier
                        if (random.nextFloat() < slipRate * dt * 0.60f) {
                            releaseGrabbedPlush(slipped = true)
                        }
                    }
                }
            }

            ClawPhase.RELEASING -> {
                phaseTimer += dt
                prongOpen += (0.98f - prongOpen) * (dt * 10f).coerceAtMost(1f)
                if (grabbedBody != null && phaseTimer >= 0.14f) {
                    releaseGrabbedPlush(slipped = false)
                }
                if (phaseTimer >= 0.52f) {
                    phase = ClawPhase.SETTLING
                    phaseTimer = 0f
                }
            }

            ClawPhase.SETTLING -> {
                phaseTimer += dt
                prongOpen += (0.72f - prongOpen) * (dt * 6f).coerceAtMost(1f)
                if (phaseTimer >= 0.95f || pendingWinReported) {
                    if (grabActive && !pendingWinReported) {
                        eventsQueue.add(ClawEngineEvent.GrabMissed)
                    }
                    grabActive = false
                    phase = ClawPhase.IDLE
                    phaseTimer = 0f
                    // Keep pit stocked nicely if running low
                    if (plushies.count { !it.collected } < 10) {
                        topUpPlushPile(targetCount = 18)
                    }
                }
            }
        }
    }

    private fun attemptCatch() {
        val tipX = clawX + swayX * 0.35f
        val tipZ = clawZ + swayZ * 0.35f
        val tipY = clawY - clawHousingOffsetToTips + 0.08f

        var best: PlushBody? = null
        var bestHorizDist = Float.MAX_VALUE
        for (p in plushies) {
            if (p.collected || p.inChute) continue
            val dx = p.x - tipX
            val dz = p.z - tipZ
            val dy = abs(p.y - tipY)
            val horiz = sqrt(dx * dx + dz * dz)
            if (horiz <= p.radius + 0.17f && dy <= p.radius + 0.30f && horiz < bestHorizDist) {
                bestHorizDist = horiz
                best = p
            }
        }
        val candidate = best ?: return

        val accuracy = (1f - (bestHorizDist / (candidate.radius + 0.17f))).coerceIn(0f, 1f)
        val rawChance = (0.36f + accuracy * 0.62f) *
            machine.grabStrengthMultiplier / (candidate.spec.rarity.gripDifficulty * candidate.spec.weight * 0.95f)
        val finalChance = rawChance.coerceIn(0.18f, 0.92f)

        if (random.nextFloat() <= finalChance) {
            grabbedBody = candidate
            candidate.grabbed = true
            candidate.vx = 0f
            candidate.vy = 0f
            candidate.vz = 0f
            grabOffsetX = ((candidate.x - tipX) * 0.45f).coerceIn(-0.08f, 0.08f)
            grabOffsetZ = ((candidate.z - tipZ) * 0.45f).coerceIn(-0.08f, 0.08f)
            grabOffsetY = -candidate.radius * 0.20f
            grabGripQuality = (0.45f + accuracy * 0.55f).coerceIn(0.35f, 1.0f)
            candidate.squashVel = -1.6f
        } else {
            // Near miss bump — plush visibly jostles so grab feels tactile!
            val dx = candidate.x - tipX
            val dz = candidate.z - tipZ
            val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.05f)
            candidate.vx += (dx / len) * 0.85f
            candidate.vz += (dz / len) * 0.85f
            candidate.vy += 0.65f
            candidate.angVelY += randomRange(-110f, 110f)
        }
    }

    private fun followClaw(body: PlushBody, dt: Float) {
        val hangOffset = (clawIdleY - clawY).coerceAtLeast(0.35f)
        val swayScale = 0.55f + (hangOffset / 2.2f) * 0.35f
        val targetX = clawX + swayX * swayScale + grabOffsetX
        val targetZ = clawZ + swayZ * swayScale + grabOffsetZ
        val targetY = clawY - clawHousingOffsetToTips + grabOffsetY
        body.x = targetX
        body.y = targetY
        body.z = targetZ
        body.tiltX = (swayZ * 26f).coerceIn(-24f, 24f)
        body.tiltZ = (-swayX * 26f).coerceIn(-24f, 24f)
        body.rotY += sin(phaseTimer * 3.5f) * 20f * dt
    }

    private fun releaseGrabbedPlush(slipped: Boolean) {
        val held = grabbedBody ?: return
        held.grabbed = false
        held.vx = clawVx * 0.35f + swayVx * 0.18f + (if (slipped) randomRange(-0.22f, 0.22f) else 0f)
        held.vz = clawVz * 0.35f + swayVz * 0.18f + (if (slipped) randomRange(-0.22f, 0.22f) else 0f)
        held.vy = if (slipped) -0.35f else -0.1f
        held.angVelY = randomRange(-90f, 90f)
        grabbedBody = null
        if (slipped) {
            slippedDuringCarry = true
            eventsQueue.add(ClawEngineEvent.PlushSlippedMidAir(held.spec))
            cameraShake = 0.04f
        }
    }

    private fun updatePendulumSway(dt: Float) {
        val accelX = -clawVx * 0.32f
        val accelZ = -clawVz * 0.32f
        val springK = 18f
        val damping = 3.2f
        swayVx += (-springK * swayX + accelX - damping * swayVx) * dt
        swayVz += (-springK * swayZ + accelZ - damping * swayVz) * dt
        swayX = (swayX + swayVx * dt).coerceIn(-0.42f, 0.42f)
        swayZ = (swayZ + swayVz * dt).coerceIn(-0.42f, 0.42f)
    }

    private fun stepPhysicsBodies(dt: Float) {
        val gravity = -8.4f
        val active = plushies.filter { !it.collected }

        // Integrate gravity & velocity
        for (p in active) {
            // Spring squash bounce animation
            val sForce = -90f * p.squash - 10f * p.squashVel
            p.squashVel += sForce * dt
            p.squash = (p.squash + p.squashVel * dt).coerceIn(-0.24f, 0.24f)

            if (p.grabbed) continue

            p.vy += gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.rotY += p.angVelY * dt
            p.angVelY *= (1f - dt * 2.8f).coerceAtLeast(0f)

            val overChute = p.x < chuteMaxX && p.z > chuteMinZ
            if (!overChute && p.y - p.radius < floorY) {
                p.y = floorY + p.radius
                if (abs(p.vy) > 0.65f) {
                    p.squashVel = -abs(p.vy) * 0.32f
                    p.vy = -p.vy * 0.28f
                } else {
                    p.vy = 0f
                }
                p.vx *= (1f - dt * 4.8f).coerceAtLeast(0f)
                p.vz *= (1f - dt * 4.8f).coerceAtLeast(0f)
                p.tiltX *= (1f - dt * 4.5f).coerceAtLeast(0f)
                p.tiltZ *= (1f - dt * 4.5f).coerceAtLeast(0f)
            } else if (overChute) {
                p.inChute = true
                if (p.y < -0.58f && !p.collected) {
                    p.collected = true
                    pendingWinReported = true
                    eventsQueue.add(ClawEngineEvent.PrizeWon(p.spec))
                    spawnCelebrationParticles(p.spec.rarity)
                }
            }

            // Outer cabinet glass walls
            if (p.x - p.radius < pitMinX) {
                p.x = pitMinX + p.radius
                p.vx = abs(p.vx) * 0.35f
            } else if (p.x + p.radius > pitMaxX) {
                p.x = pitMaxX - p.radius
                p.vx = -abs(p.vx) * 0.35f
            }
            if (p.z - p.radius < pitMinZ) {
                p.z = pitMinZ + p.radius
                p.vz = abs(p.vz) * 0.35f
            } else if (p.z + p.radius > pitMaxZ) {
                p.z = pitMaxZ - p.radius
                p.vz = -abs(p.vz) * 0.35f
            }

            // Raised acrylic chute barrier walls (separates pit from chute!)
            if (!p.inChute && p.y - p.radius < chuteWallHeight) {
                // Wall along x = chuteMaxX for z >= chuteMinZ
                if (p.z > chuteMinZ - p.radius * 0.4f && p.x > chuteMaxX - 0.04f && p.x - p.radius < chuteMaxX + 0.04f) {
                    p.x = chuteMaxX + 0.04f + p.radius
                    p.vx = abs(p.vx) * 0.3f
                }
                // Wall along z = chuteMinZ for x <= chuteMaxX
                if (p.x < chuteMaxX + p.radius * 0.4f && p.z < chuteMinZ + 0.04f && p.z + p.radius > chuteMinZ - 0.04f) {
                    p.z = chuteMinZ - 0.04f - p.radius
                    p.vz = -abs(p.vz) * 0.3f
                }
            }
        }

        // Sphere-sphere collision iterations (2 passes for stable pile)
        repeat(2) {
            for (i in active.indices) {
                val a = active[i]
                if (a.grabbed || a.inChute) continue
                for (j in i + 1 until active.size) {
                    val b = active[j]
                    if (b.grabbed || b.inChute) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dz = b.z - a.z
                    val minDist = (a.radius + b.radius) * 0.94f
                    val distSq = dx * dx + dy * dy + dz * dz
                    if (distSq < minDist * minDist && distSq > 0.00001f) {
                        val dist = sqrt(distSq)
                        val nx = dx / dist
                        val ny = dy / dist
                        val nz = dz / dist
                        val overlap = (minDist - dist) * 0.5f

                        a.x -= nx * overlap
                        a.y -= ny * overlap
                        a.z -= nz * overlap
                        b.x += nx * overlap
                        b.y += ny * overlap
                        b.z += nz * overlap

                        // Relative velocity response along normal
                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val rvz = b.vz - a.vz
                        val vn = rvx * nx + rvy * ny + rvz * nz
                        if (vn < 0f) {
                            val impulse = -vn * 0.58f
                            a.vx -= nx * impulse
                            a.vy -= ny * impulse
                            a.vz -= nz * impulse
                            b.vx += nx * impulse
                            b.vy += ny * impulse
                            b.vz += nz * impulse
                        }

                        // Keep above floor
                        if (a.y < floorY + a.radius) a.y = floorY + a.radius
                        if (b.y < floorY + b.radius) b.y = floorY + b.radius
                    }
                }
            }
        }
    }

    private fun topUpPlushPile(targetCount: Int) {
        val specs = machine.prizeIds.map { ClawCatalog.plushById(it) }
        if (specs.isEmpty()) return
        var current = plushies.count { !it.collected }
        var attempts = 0
        while (current < targetCount && attempts < 40) {
            attempts++
            val spec = pickWeightedSpec(specs)
            val r = spec.radius
            val px = randomRange(pitMinX + r + 0.1f, pitMaxX - r - 0.1f)
            val pz = randomRange(pitMinZ + r + 0.1f, pitMaxZ - r - 0.1f)
            if (px < chuteMaxX + r + 0.1f && pz > chuteMinZ - r - 0.1f) continue
            plushies.add(
                PlushBody(
                    id = nextId++,
                    spec = spec,
                    x = px,
                    y = 2.0f + randomRange(0f, 0.5f),
                    z = pz,
                    rotY = randomRange(0f, 360f),
                    radius = r,
                )
            )
            current++
        }
    }

    fun spawnCelebrationParticles(rarity: Rarity) {
        val count = when (rarity) {
            Rarity.COMMON -> 26
            Rarity.RARE -> 42
            Rarity.SUPER_RARE -> 58
            Rarity.LEGENDARY -> 84
        }
        val palette = when (rarity) {
            Rarity.COMMON -> intArrayOf(rarity.colorInt, 0xFFFFFFFF.toInt(), 0xFFFFD864.toInt())
            Rarity.RARE -> intArrayOf(rarity.colorInt, 0xFFFFFFFF.toInt(), 0xFF7CF7FF.toInt(), 0xFFFFE066.toInt())
            Rarity.SUPER_RARE -> intArrayOf(rarity.colorInt, 0xFFFF6EC7.toInt(), 0xFF7CE8FF.toInt(), 0xFFFFE066.toInt())
            Rarity.LEGENDARY -> intArrayOf(0xFFFFD040.toInt(), 0xFFFFF59D.toInt(), 0xFFFF5C93.toInt(), 0xFF60F7FF.toInt(), 0xFFFFFFFF.toInt())
        }
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + randomRange(-0.2f, 0.2f)
            val speed = randomRange(1.2f, 3.6f)
            val maxLife = randomRange(0.9f, 2.0f)
            particles.add(
                SparkParticle(
                    x = chuteTargetX + randomRange(-0.22f, 0.22f),
                    y = randomRange(0.35f, 1.45f),
                    z = chuteTargetZ + randomRange(-0.22f, 0.22f),
                    vx = cos(angle) * speed,
                    vy = randomRange(1.6f, 4.4f),
                    vz = sin(angle) * speed,
                    life = maxLife,
                    maxLife = maxLife,
                    size = randomRange(0.045f, 0.11f),
                    colorInt = palette[i % palette.size],
                    rot = randomRange(0f, 360f),
                    rotSpeed = randomRange(-280f, 280f),
                )
            )
        }
        cameraShake = when (rarity) {
            Rarity.LEGENDARY -> 0.10f
            Rarity.SUPER_RARE -> 0.07f
            else -> 0.04f
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val pt = iter.next()
            pt.life -= dt
            if (pt.life <= 0f) {
                iter.remove()
                continue
            }
            pt.vy -= 4.8f * dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.z += pt.vz * dt
            pt.rot += pt.rotSpeed * dt
        }
    }

    private fun pickWeightedSpec(specs: List<PlushSpec>): PlushSpec {
        val weights = specs.map {
            when (it.rarity) {
                Rarity.COMMON -> 4.0f
                Rarity.RARE -> 2.7f
                Rarity.SUPER_RARE -> 1.8f
                Rarity.LEGENDARY -> 1.25f
            }
        }
        val total = weights.sum()
        var r = random.nextFloat() * total
        for (i in specs.indices) {
            r -= weights[i]
            if (r <= 0f) return specs[i]
        }
        return specs.first()
    }

    private fun randomRange(min: Float, max: Float): Float =
        min + random.nextFloat() * (max - min)

    private fun Float.coerceAtIn(min: Float, max: Float): Float =
        if (this < min) min else if (this > max) max else this
}
