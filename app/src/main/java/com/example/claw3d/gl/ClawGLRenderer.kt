package com.example.claw3d.gl

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.claw3d.game.ClawEngineEvent
import com.example.claw3d.game.ClawPhysicsEngine
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

enum class CameraPreset(val labelVi: String, val yawDeg: Float, val pitchDeg: Float, val distance: Float) {
    FRONT("Chính diện", 0f, 20f, 6.25f),
    ANGLE("Góc nghiêng", 28f, 22f, 6.45f),
    TOP("Nhìn từ trên", 0f, 52f, 6.0f),
}

/**
 * High-craft OpenGL ES 2.0 renderer for the 3D Claw Machine cabinet, animated LED marquee,
 * steel overhead gantry, braided cable, 3-prong articulated metallic claw, aiming ring,
 * grounded contact shadows, glass reflections, plush pile, and 3D celebration particles.
 */
class ClawGLRenderer(
    val engine: ClawPhysicsEngine,
    private val onEvents: (List<ClawEngineEvent>) -> Unit,
) : GLSurfaceView.Renderer {

    private var program = 0
    private var uMVP = 0
    private var uModel = 0
    private var uColor = 0
    private var uLightDir = 0
    private var uCameraPos = 0
    private var uAmbient = 0
    private var uSpecular = 0
    private var uShininess = 0
    private var uRim = 0
    private var uEmissive = 0
    private var aPosition = 0
    private var aNormal = 0

    private lateinit var boxMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var cylinderMesh: GlMesh
    private lateinit var coneMesh: GlMesh
    private lateinit var ringMesh: GlMesh
    private lateinit var discMesh: GlMesh
    private lateinit var prongMesh: GlMesh
    private lateinit var plushRenderer: PlushRenderer3D

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val childMatrix = FloatArray(16)

    // Smooth camera orbit controlled by preset or user drag
    @Volatile var targetYawDeg = CameraPreset.FRONT.yawDeg
    @Volatile var targetPitchDeg = CameraPreset.FRONT.pitchDeg
    @Volatile var targetDistance = CameraPreset.FRONT.distance
    @Volatile var showTargetRing = true
    private var currentYawDeg = CameraPreset.FRONT.yawDeg
    private var currentPitchDeg = CameraPreset.FRONT.pitchDeg
    private var currentDistance = CameraPreset.FRONT.distance

    private var camX = 0f
    private var camY = 3.2f
    private var camZ = 6.2f

    private var lastFrameNs = 0L

    fun applyPreset(preset: CameraPreset) {
        targetYawDeg = preset.yawDeg
        targetPitchDeg = preset.pitchDeg
        targetDistance = preset.distance
    }

    fun orbitBy(dxDeg: Float, dyDeg: Float) {
        targetYawDeg = (targetYawDeg + dxDeg).coerceIn(-48f, 48f)
        targetPitchDeg = (targetPitchDeg + dyDeg).coerceIn(8f, 62f)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = ClawShaders.createProgram()
        uMVP = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uAmbient = GLES20.glGetUniformLocation(program, "uAmbient")
        uSpecular = GLES20.glGetUniformLocation(program, "uSpecular")
        uShininess = GLES20.glGetUniformLocation(program, "uShininess")
        uRim = GLES20.glGetUniformLocation(program, "uRimStrength")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")

        boxMesh = MeshLibrary.createUnitBox()
        sphereMesh = MeshLibrary.createUnitSphere(12, 16)
        cylinderMesh = MeshLibrary.createUnitCylinder(16)
        coneMesh = MeshLibrary.createUnitCone(14)
        ringMesh = MeshLibrary.createFlatRing(0.70f, 1.0f, 28)
        discMesh = MeshLibrary.createFlatDisc(18)
        prongMesh = MeshLibrary.createClawProng()

        plushRenderer = PlushRenderer3D(
            sphere = sphereMesh,
            box = boxMesh,
            cylinder = cylinderMesh,
            cone = coneMesh,
            ring = ringMesh,
            drawMesh = ::drawMesh,
        )
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        // Wider FOV slightly in landscape for majestic full-cabinet framing
        val fov = if (aspect > 1.2f) 42f else 52f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.5f, 35f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
        lastFrameNs = now

        // Step physics & notify UI/audio listener of gameplay events
        val events = synchronized(engine) {
            engine.step(dt)
            engine.consumeEvents()
        }
        if (events.isNotEmpty()) {
            onEvents(events)
        }

        // Smooth camera interpolation + gentle celebration shake
        currentYawDeg += (targetYawDeg - currentYawDeg) * (dt * 7f).coerceAtMost(1f)
        currentPitchDeg += (targetPitchDeg - currentPitchDeg) * (dt * 7f).coerceAtMost(1f)
        currentDistance += (targetDistance - currentDistance) * (dt * 6f).coerceAtMost(1f)

        val lookY = 1.38f
        val yawRad = Math.toRadians(currentYawDeg.toDouble())
        val pitchRad = Math.toRadians(currentPitchDeg.toDouble())
        val shake = engine.cameraShake
        val sx = if (shake > 0.001f) (sin(now * 0.000045).toFloat() * shake) else 0f
        val sy = if (shake > 0.001f) (cos(now * 0.000053).toFloat() * shake) else 0f

        camX = (sin(yawRad) * cos(pitchRad) * currentDistance).toFloat() + sx
        camY = lookY + (sin(pitchRad) * currentDistance).toFloat() + sy
        camZ = (cos(yawRad) * cos(pitchRad) * currentDistance).toFloat()

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, lookY, 0.0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Rich midnight arcade background matching machine mood
        GLES20.glClearColor(0.06f, 0.04f, 0.14f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDir, 0.42f, 0.85f, 0.62f)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)

        synchronized(engine) {
            drawArcadeEnvironment()
            drawCabinetOpaque()
            drawShadowsAndTargetRing()
            drawPlushies()
            drawGantryAndClaw()
            drawTransparentGlassAndChuteWall()
            drawParticles()
        }
    }

    private fun drawArcadeEnvironment() {
        // Arcade room floor underneath cabinet
        drawBox(0f, -1.65f, 0f, 14f, 0.08f, 14f, Color.rgb(22, 16, 48), 0.25f, 0.35f, 20f, 0.05f, 0f)
        // Subtle glowing carpet ring
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -1.60f, 0.2f)
        Matrix.scaleM(modelMatrix, 0, 3.0f, 1f, 2.5f)
        val c = engine.machine.cabinetPrimary
        drawMesh(ringMesh, modelMatrix, r(c), g(c), b(c), 0.32f, 0.3f, 0.1f, 4f, 0f, 0.55f)
    }

    private fun drawCabinetOpaque() {
        val m = engine.machine
        val prim = m.cabinetPrimary
        val sec = m.cabinetSecondary
        val glow = m.interiorGlow
        val chrome = Color.rgb(218, 224, 236)
        val darkMetal = Color.rgb(42, 46, 62)

        // Heavy lower arcade cabinet base
        drawBox(0f, -0.82f, 0f, 3.60f, 1.62f, 2.72f, prim, 0.22f, 0.32f, 18f, 0.20f, 0.06f)
        // Decorative front trim skirt
        drawBox(0f, -1.52f, 0.02f, 3.74f, 0.22f, 2.84f, sec, 0.25f, 0.38f, 22f, 0.16f, 0.08f)
        // Front control ledge shelf (where joystick/buttons sit in real machines)
        drawBox(0f, -0.06f, 1.50f, 3.60f, 0.20f, 0.42f, sec, 0.25f, 0.45f, 26f, 0.18f, 0.08f)
        // Mini decorative joystick & coin slot on cabinet front
        drawCylinder(-0.18f, 0.14f, 1.50f, 0.035f, 0.24f, chrome, 0.2f, 0.9f, 48f, 0.2f, 0.05f)
        drawSphere(-0.18f, 0.28f, 1.50f, 0.085f, 0.085f, 0.085f, Color.rgb(255, 62, 100), 0.2f, 0.95f, 52f, 0.25f, 0.25f)
        drawBox(0.32f, 0.06f, 1.50f, 0.22f, 0.08f, 0.22f, Color.rgb(255, 210, 56), 0.3f, 0.7f, 28f, 0.2f, 0.35f)
        drawBox(0.68f, 0.06f, 1.50f, 0.22f, 0.08f, 0.22f, Color.rgb(72, 232, 255), 0.3f, 0.7f, 28f, 0.2f, 0.35f)

        // Recessed front-left Prize Retrieval Door ("NHẬN THƯỞNG")
        drawBox(-1.20f, -0.78f, 1.37f, 0.96f, 0.88f, 0.08f, darkMetal, 0.16f, 0.5f, 28f, 0.12f, 0.0f)
        drawBox(-1.20f, -0.30f, 1.39f, 1.04f, 0.10f, 0.10f, m.marqueeColorA, 0.35f, 0.5f, 20f, 0.2f, 0.65f)
        drawBox(-1.20f, -1.24f, 1.39f, 1.04f, 0.08f, 0.10f, m.marqueeColorA, 0.35f, 0.5f, 20f, 0.2f, 0.65f)

        // Interior checkerboard play floor (leaving cutout hole for prize chute front-left!)
        val tileA = glow
        val tileB = blend(glow, sec, 0.28f)
        val cols = 6
        val rows = 4
        val tileW = (engine.pitMaxX - engine.pitMinX) / cols
        val tileD = (engine.pitMaxZ - engine.pitMinZ) / rows
        for (ix in 0 until cols) {
            for (iz in 0 until rows) {
                val cx = engine.pitMinX + (ix + 0.5f) * tileW
                val cz = engine.pitMinZ + (iz + 0.5f) * tileD
                // Leave front-left prize chute open!
                if (cx < engine.chuteMaxX - 0.02f && cz > engine.chuteMinZ + 0.02f) continue
                val color = if ((ix + iz) % 2 == 0) tileA else tileB
                drawBox(cx, -0.05f, cz, tileW - 0.01f, 0.10f, tileD - 0.01f, color, 0.36f, 0.25f, 18f, 0.06f, 0.08f)
            }
        }
        // Dark chute well interior
        drawBox(-1.20f, -0.62f, 0.76f, 0.86f, 1.05f, 0.86f, Color.rgb(18, 16, 30), 0.1f, 0.1f, 6f, 0f, 0f)
        // Glowing rim outlining the drop chute opening so player clearly sees the target!
        drawBox(engine.chuteMaxX, 0.03f, 0.76f, 0.06f, 0.06f, 0.86f, m.marqueeColorA, 0.35f, 0.5f, 20f, 0.2f, 0.55f)
        drawBox(-1.20f, 0.03f, engine.chuteMinZ, 0.86f, 0.06f, 0.06f, m.marqueeColorA, 0.35f, 0.5f, 20f, 0.2f, 0.55f)

        // Glowing back cabinet wall with crisp vertical neon light ribs
        drawBox(0f, 1.56f, -1.26f, 3.44f, 3.12f, 0.14f, blend(prim, Color.rgb(24, 18, 52), 0.62f), 0.32f, 0.22f, 12f, 0.05f, 0.16f)
        for (i in -2..2) {
            val stripeCol = if (i % 2 == 0) m.marqueeColorA else m.marqueeColorB
            drawBox(i * 0.68f, 1.56f, -1.18f, 0.045f, 2.86f, 0.025f, stripeCol, 0.4f, 0.3f, 12f, 0f, 0.68f)
        }

        // 4 sturdy brushed aluminum + painted corner pillars
        val pillarCoords = arrayOf(
            -1.70f to -1.24f,
            1.70f to -1.24f,
            -1.70f to 1.24f,
            1.70f to 1.24f,
        )
        for ((px, pz) in pillarCoords) {
            drawBox(px, 1.56f, pz, 0.18f, 3.18f, 0.18f, prim, 0.24f, 0.58f, 30f, 0.22f, 0.10f)
            // Vertical LED strip facing inward
            val sxOff = if (px < 0) 0.10f else -0.10f
            drawBox(px + sxOff, 1.54f, pz, 0.025f, 2.86f, 0.045f, Color.rgb(255, 250, 232), 0.5f, 0.2f, 8f, 0f, 0.85f)
        }

        // Crown roof & marquee header
        drawBox(0f, 3.24f, 0f, 3.70f, 0.56f, 2.80f, prim, 0.24f, 0.42f, 22f, 0.20f, 0.10f)
        // Bright glowing front marquee panel
        drawBox(0f, 3.26f, 1.42f, 3.12f, 0.34f, 0.05f, blend(m.marqueeColorA, m.marqueeColorB, 0.5f), 0.45f, 0.4f, 18f, 0.2f, 0.72f)
        // Top rim cap
        drawBox(0f, 3.55f, 0f, 3.82f, 0.10f, 2.92f, sec, 0.25f, 0.45f, 24f, 0.18f, 0.08f)

        // Animated chasing marquee LED bulbs across the front header!
        val bulbCount = 11
        for (i in 0 until bulbCount) {
            val bx = -1.55f + i * (3.10f / (bulbCount - 1))
            val pulse = (sin(engine.marqueePhase + i * 0.75f) + 1f) * 0.5f
            val col = if (i % 2 == 0) m.marqueeColorA else m.marqueeColorB
            drawSphere(bx, 3.04f, 1.45f, 0.06f, 0.06f, 0.06f, col, 0.4f, 0.6f, 20f, 0.1f, 0.25f + pulse * 0.75f)
            drawSphere(bx, 3.49f, 1.45f, 0.06f, 0.06f, 0.06f, col, 0.4f, 0.6f, 20f, 0.1f, 0.25f + (1f - pulse) * 0.75f)
        }
    }

    private fun drawShadowsAndTargetRing() {
        GLES20.glDepthMask(false)

        // Grounded soft contact shadows beneath every plushie
        for (p in engine.plushies) {
            if (p.collected || p.inChute) continue
            val h = (p.y - p.radius).coerceAtLeast(0f)
            val sScale = (p.radius * (1.05f - h * 0.18f)).coerceAtLeast(0.12f)
            val alpha = (0.36f - h * 0.12f).coerceIn(0.06f, 0.36f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, 0.008f, p.z)
            Matrix.scaleM(modelMatrix, 0, sScale, 1f, sScale)
            drawMesh(discMesh, modelMatrix, 0.04f, 0.03f, 0.08f, alpha, 0.1f, 0f, 1f, 0f, 0f)
        }

        // Claw floor shadow + bright aiming laser ring for effortless 3D depth perception
        val targetY = engine.groundTargetYAtClaw()
        val pulse = 1f + 0.07f * sin(engine.marqueePhase * 2.5f)
        val isOverChute = engine.clawX < engine.chuteMaxX && engine.clawZ > engine.chuteMinZ

        if (showTargetRing && !isOverChute) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, engine.clawX, targetY + 0.025f, engine.clawZ)
            Matrix.scaleM(modelMatrix, 0, 0.34f * pulse, 1f, 0.34f * pulse)
            val ringCol = engine.machine.marqueeColorA
            drawMesh(ringMesh, modelMatrix, r(ringCol), g(ringCol), b(ringCol), 0.72f, 0.4f, 0f, 1f, 0f, 0.85f)

            // Center dot laser pip
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, engine.clawX, targetY + 0.028f, engine.clawZ)
            Matrix.scaleM(modelMatrix, 0, 0.065f, 1f, 0.065f)
            drawMesh(discMesh, modelMatrix, 1f, 1f, 1f, 0.85f, 0.5f, 0f, 1f, 0f, 0.9f)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawPlushies() {
        for (p in engine.plushies) {
            if (p.collected) continue
            val squashY = (1f + p.squash).coerceIn(0.75f, 1.25f)
            val squashXZ = (1f - p.squash * 0.5f).coerceIn(0.82f, 1.22f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, p.rotY, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, p.tiltX, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, p.tiltZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, squashXZ, squashY, squashXZ)
            plushRenderer.drawPlush(p.spec, modelMatrix, p.radius * 1.15f, engine.marqueePhase)
        }
    }

    private fun drawGantryAndClaw() {
        val steel = Color.rgb(198, 206, 224)
        val chrome = Color.rgb(236, 240, 248)
        val accent = engine.machine.cabinetPrimary

        // Side fixed Z-rails near ceiling
        drawBox(-1.46f, engine.railY, 0f, 0.09f, 0.08f, 2.38f, steel, 0.22f, 0.85f, 44f, 0.2f, 0.04f)
        drawBox(1.46f, engine.railY, 0f, 0.09f, 0.08f, 2.38f, steel, 0.22f, 0.85f, 44f, 0.2f, 0.04f)

        // Sliding X-bridge moving along Z with claw!
        drawBox(0f, engine.railY, engine.clawZ, 3.04f, 0.09f, 0.11f, steel, 0.22f, 0.88f, 48f, 0.2f, 0.05f)

        // Motorized trolley carriage riding along X-bridge
        drawBox(engine.clawX, engine.carriageY, engine.clawZ, 0.34f, 0.18f, 0.28f, accent, 0.24f, 0.72f, 36f, 0.22f, 0.10f)

        // Braided hanging steel cable stretching cleanly from carriage down to swaying claw housing
        val hangDx = engine.swayX
        val hangDz = engine.swayZ
        val topY = engine.carriageY - 0.08f
        val botY = engine.clawY + 0.14f
        val cableLen = (topY - botY).coerceAtLeast(0.08f)
        val midX = engine.clawX + hangDx * 0.35f
        val midZ = engine.clawZ + hangDz * 0.35f
        val midY = (topY + botY) * 0.5f

        drawCylinder(midX, midY, midZ, 0.022f, cableLen, Color.rgb(66, 72, 88), 0.18f, 0.6f, 24f, 0.12f, 0f)

        // Claw housing bell assembly with pendulum tilt!
        val headX = engine.clawX + hangDx * 0.55f
        val headZ = engine.clawZ + hangDz * 0.55f
        val headY = engine.clawY
        val tiltXDeg = (hangDz * 28f).coerceIn(-22f, 22f)
        val tiltZDeg = (-hangDx * 28f).coerceIn(-22f, 22f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, headX, headY, headZ)
        Matrix.rotateM(modelMatrix, 0, tiltXDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, tiltZDeg, 0f, 0f, 1f)

        // Chrome hub cylinder
        Matrix.setIdentityM(childMatrix, 0)
        Matrix.scaleM(childMatrix, 0, 0.15f, 0.24f, 0.15f)
        val hubMat = FloatArray(16)
        Matrix.multiplyMM(hubMat, 0, modelMatrix, 0, childMatrix, 0)
        drawMesh(cylinderMesh, hubMat, r(chrome), g(chrome), b(chrome), 1f, 0.22f, 0.96f, 64f, 0.32f, 0.06f)

        // Colored trim collar around claw hub
        Matrix.setIdentityM(childMatrix, 0)
        Matrix.translateM(childMatrix, 0, 0f, -0.05f, 0f)
        Matrix.scaleM(childMatrix, 0, 0.18f, 0.07f, 0.18f)
        Matrix.multiplyMM(hubMat, 0, modelMatrix, 0, childMatrix, 0)
        drawMesh(cylinderMesh, hubMat, r(accent), g(accent), b(accent), 1f, 0.25f, 0.72f, 36f, 0.24f, 0.18f)

        // 3 articulated curved metallic prongs pivoting smoothly between closed (-8°) and wide open (+38°)
        val pivotDeg = -10f + engine.prongOpen * 48f
        for (i in 0 until 3) {
            val yaw = i * 120f
            Matrix.setIdentityM(childMatrix, 0)
            Matrix.rotateM(childMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.translateM(childMatrix, 0, 0.11f, -0.10f, 0f)
            Matrix.rotateM(childMatrix, 0, pivotDeg, 0f, 0f, 1f)
            val pMat = FloatArray(16)
            Matrix.multiplyMM(pMat, 0, modelMatrix, 0, childMatrix, 0)
            drawMesh(prongMesh, pMat, r(chrome), g(chrome), b(chrome), 1f, 0.24f, 0.98f, 64f, 0.35f, 0.08f)
        }
    }

    private fun drawTransparentGlassAndChuteWall() {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Acrylic raised prize chute walls inside pit
        drawBox(engine.chuteMaxX, engine.chuteWallHeight * 0.5f, 0.76f, 0.04f, engine.chuteWallHeight, 0.86f, Color.rgb(180, 236, 255), 0.35f, 0.9f, 52f, 0.35f, 0.12f, 0.36f)
        drawBox(-1.20f, engine.chuteWallHeight * 0.5f, engine.chuteMinZ, 0.86f, engine.chuteWallHeight, 0.04f, Color.rgb(180, 236, 255), 0.35f, 0.9f, 52f, 0.35f, 0.12f, 0.36f)

        // Side transparent cabinet glass
        drawBox(-1.66f, 1.56f, 0f, 0.025f, 2.98f, 2.40f, Color.rgb(210, 238, 255), 0.2f, 0.85f, 60f, 0.25f, 0.08f, 0.11f)
        drawBox(1.66f, 1.56f, 0f, 0.025f, 2.98f, 2.40f, Color.rgb(210, 238, 255), 0.2f, 0.85f, 60f, 0.25f, 0.08f, 0.11f)

        // Subtle front glass sheen (very light alpha so 3D plushies stay super crisp!)
        drawBox(0f, 1.56f, 1.24f, 3.24f, 2.98f, 0.02f, Color.rgb(225, 244, 255), 0.2f, 0.9f, 64f, 0.22f, 0.10f, 0.07f)

        // Diagonal glossy glass reflection streak on top-right corner
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 1.05f, 2.15f, 1.255f)
        Matrix.rotateM(modelMatrix, 0, -28f, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.38f, 1.95f, 0.01f)
        drawMesh(boxMesh, modelMatrix, 1f, 1f, 1f, 0.085f, 0.5f, 0f, 1f, 0f, 0.85f)

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun drawParticles() {
        if (engine.particles.isEmpty()) return
        GLES20.glDepthMask(false)
        for (pt in engine.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pt.x, pt.y, pt.z)
            Matrix.rotateM(modelMatrix, 0, pt.rot, 0.3f, 1f, 0.2f)
            Matrix.scaleM(modelMatrix, 0, pt.size * 1.4f, pt.size * 0.6f, pt.size)
            drawMesh(boxMesh, modelMatrix, r(pt.colorInt), g(pt.colorInt), b(pt.colorInt), alpha, 0.5f, 0.4f, 12f, 0.2f, 0.85f)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        color: Int,
        ambient: Float, spec: Float, shininess: Float, rim: Float, emissive: Float,
        alpha: Float = 1f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(boxMesh, modelMatrix, r(color), g(color), b(color), alpha, ambient, spec, shininess, rim, emissive)
    }

    private fun drawCylinder(
        x: Float, y: Float, z: Float,
        radius: Float, height: Float,
        color: Int,
        ambient: Float, spec: Float, shininess: Float, rim: Float, emissive: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, height, radius)
        drawMesh(cylinderMesh, modelMatrix, r(color), g(color), b(color), 1f, ambient, spec, shininess, rim, emissive)
    }

    private fun drawSphere(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        color: Int,
        ambient: Float, spec: Float, shininess: Float, rim: Float, emissive: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(sphereMesh, modelMatrix, r(color), g(color), b(color), 1f, ambient, spec, shininess, rim, emissive)
    }

    private fun drawMesh(
        mesh: GlMesh,
        model: FloatArray,
        r: Float, g: Float, b: Float, a: Float,
        ambient: Float, spec: Float, shininess: Float, rim: Float, emissive: Float,
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform4f(uColor, r, g, b, a)
        GLES20.glUniform1f(uAmbient, ambient)
        GLES20.glUniform1f(uSpecular, spec)
        GLES20.glUniform1f(uShininess, shininess)
        GLES20.glUniform1f(uRim, rim)
        GLES20.glUniform1f(uEmissive, emissive)
        mesh.draw(aPosition, aNormal)
    }

    private fun blend(c1: Int, c2: Int, t: Float): Int {
        val inv = 1f - t
        return Color.rgb(
            (Color.red(c1) * inv + Color.red(c2) * t).toInt().coerceIn(0, 255),
            (Color.green(c1) * inv + Color.green(c2) * t).toInt().coerceIn(0, 255),
            (Color.blue(c1) * inv + Color.blue(c2) * t).toInt().coerceIn(0, 255),
        )
    }

    private fun r(c: Int) = Color.red(c) / 255f
    private fun g(c: Int) = Color.green(c) / 255f
    private fun b(c: Int) = Color.blue(c) / 255f
}
