package com.example.claw3d.gl

import android.graphics.Color
import android.opengl.Matrix
import com.example.claw3d.data.PlushKind
import com.example.claw3d.data.PlushSpec
import com.example.claw3d.data.Rarity

/**
 * Draws adorable, multi-part 3D plushie characters using shared GPU primitives.
 * Each of the 16 PlushKind silhouettes has distinct ears, snout/bill, tail, crown, horn,
 * wings, or antenna geometry so players immediately spot rare prizes inside the glass cabinet.
 */
class PlushRenderer3D(
    private val sphere: GlMesh,
    private val box: GlMesh,
    private val cylinder: GlMesh,
    private val cone: GlMesh,
    private val ring: GlMesh,
    private val drawMesh: (
        mesh: GlMesh,
        model: FloatArray,
        r: Float, g: Float, b: Float, a: Float,
        ambient: Float, spec: Float, shininess: Float, rim: Float, emissive: Float
    ) -> Unit,
) {
    private val tmpMat = FloatArray(16)
    private val partMat = FloatArray(16)

    private val darkEye = Color.rgb(28, 22, 34)
    private val blushPink = Color.rgb(255, 130, 158)
    private val goldColor = Color.rgb(255, 210, 56)
    private val whiteColor = Color.rgb(252, 250, 255)

    fun drawPlush(
        spec: PlushSpec,
        parentMatrix: FloatArray,
        scale: Float,
        marqueePhase: Float,
    ) {
        val c1 = spec.primaryColor
        val c2 = spec.secondaryColor
        val c3 = spec.accentColor

        // Rare+ plushies emit a subtle magical halo glow ring around their base
        if (spec.rarity == Rarity.SUPER_RARE || spec.rarity == Rarity.LEGENDARY) {
            val pulse = 0.25f + 0.14f * kotlin.math.sin(marqueePhase * 2.2f)
            val rc = spec.rarity.colorInt
            part(parentMatrix, 0f, -0.56f * scale, 0f, 0f, 0f, 0f, 0.92f * scale, 1f, 0.92f * scale) { m ->
                drawMesh(
                    ring, m,
                    Color.red(rc) / 255f, Color.green(rc) / 255f, Color.blue(rc) / 255f,
                    pulse,
                    0.3f, 0.2f, 8f, 0.1f, 0.85f
                )
            }
        }

        when (spec.kind) {
            PlushKind.ROCKET -> drawRocket(parentMatrix, scale, c1, c2, c3)
            PlushKind.ROBOT -> drawRobot(parentMatrix, scale, c1, c2, c3)
            PlushKind.STAR_BUDDY -> drawStarBuddy(parentMatrix, scale, c1, c2, c3, marqueePhase)
            else -> drawCuteCreature(spec.kind, parentMatrix, scale, c1, c2, c3)
        }
    }

    private fun drawCuteCreature(
        kind: PlushKind,
        parent: FloatArray,
        s: Float,
        c1: Int,
        c2: Int,
        c3: Int,
    ) {
        // Plump body
        part(parent, 0f, -0.28f * s, 0f, 0f, 0f, 0f, 0.62f * s, 0.56f * s, 0.54f * s) { m ->
            plushSphere(m, c1)
        }
        // Soft belly patch
        part(parent, 0f, -0.30f * s, 0.34f * s, 0f, 0f, 0f, 0.38f * s, 0.36f * s, 0.28f * s) { m ->
            plushSphere(m, c2)
        }
        // Stubby feet
        part(parent, -0.32f * s, -0.74f * s, 0.18f * s, 0f, 0f, 0f, 0.22f * s, 0.17f * s, 0.28f * s) { m ->
            plushSphere(m, if (kind == PlushKind.PANDA) c2 else c1)
        }
        part(parent, 0.32f * s, -0.74f * s, 0.18f * s, 0f, 0f, 0f, 0.22f * s, 0.17f * s, 0.28f * s) { m ->
            plushSphere(m, if (kind == PlushKind.PANDA) c2 else c1)
        }
        // Stubby arms
        part(parent, -0.58f * s, -0.26f * s, 0.10f * s, 0f, 0f, 22f, 0.18f * s, 0.30f * s, 0.18f * s) { m ->
            plushSphere(m, if (kind == PlushKind.PANDA) c2 else c1)
        }
        part(parent, 0.58f * s, -0.26f * s, 0.10f * s, 0f, 0f, -22f, 0.18f * s, 0.30f * s, 0.18f * s) { m ->
            plushSphere(m, if (kind == PlushKind.PANDA) c2 else c1)
        }

        // Cute big round head
        part(parent, 0f, 0.38f * s, 0.04f * s, 0f, 0f, 0f, 0.64f * s, 0.56f * s, 0.58f * s) { m ->
            plushSphere(m, c1)
        }

        // Face eyes & cheeks (frog puts eyes on top!)
        if (kind == PlushKind.FROG) {
            part(parent, -0.34f * s, 0.84f * s, 0.22f * s, 0f, 0f, 0f, 0.24f * s, 0.24f * s, 0.22f * s) { m -> plushSphere(m, c1) }
            part(parent, 0.34f * s, 0.84f * s, 0.22f * s, 0f, 0f, 0f, 0.24f * s, 0.24f * s, 0.22f * s) { m -> plushSphere(m, c1) }
            drawGlossyEye(parent, -0.34f * s, 0.87f * s, 0.42f * s, 0.095f * s)
            drawGlossyEye(parent, 0.34f * s, 0.87f * s, 0.42f * s, 0.095f * s)
        } else if (kind == PlushKind.PANDA) {
            part(parent, -0.24f * s, 0.42f * s, 0.50f * s, 0f, 0f, -18f, 0.17f * s, 0.14f * s, 0.10f * s) { m -> plushSphere(m, c2) }
            part(parent, 0.24f * s, 0.42f * s, 0.50f * s, 0f, 0f, 18f, 0.17f * s, 0.14f * s, 0.10f * s) { m -> plushSphere(m, c2) }
            drawGlossyEye(parent, -0.23f * s, 0.44f * s, 0.58f * s, 0.075f * s)
            drawGlossyEye(parent, 0.23f * s, 0.44f * s, 0.58f * s, 0.075f * s)
        } else if (kind == PlushKind.ALIEN) {
            part(parent, -0.25f * s, 0.42f * s, 0.50f * s, 0f, 0f, 16f, 0.15f * s, 0.20f * s, 0.10f * s) { m -> glossySphere(m, darkEye) }
            part(parent, 0.25f * s, 0.42f * s, 0.50f * s, 0f, 0f, -16f, 0.15f * s, 0.20f * s, 0.10f * s) { m -> glossySphere(m, darkEye) }
            part(parent, -0.21f * s, 0.49f * s, 0.58f * s, 0f, 0f, 0f, 0.045f * s, 0.045f * s, 0.045f * s) { m -> emissiveSphere(m, whiteColor) }
            part(parent, 0.29f * s, 0.49f * s, 0.58f * s, 0f, 0f, 0f, 0.045f * s, 0.045f * s, 0.045f * s) { m -> emissiveSphere(m, whiteColor) }
        } else {
            drawGlossyEye(parent, -0.24f * s, 0.42f * s, 0.54f * s, 0.082f * s)
            drawGlossyEye(parent, 0.24f * s, 0.42f * s, 0.54f * s, 0.082f * s)
        }

        // Rosy cheeks
        part(parent, -0.38f * s, 0.26f * s, 0.49f * s, 0f, 0f, 0f, 0.11f * s, 0.07f * s, 0.06f * s) { m -> plushSphere(m, blushPink) }
        part(parent, 0.38f * s, 0.26f * s, 0.49f * s, 0f, 0f, 0f, 0.11f * s, 0.07f * s, 0.06f * s) { m -> plushSphere(m, blushPink) }

        // Snout / Bill / Nose
        when (kind) {
            PlushKind.DUCK -> {
                part(parent, 0f, 0.24f * s, 0.62f * s, 10f, 0f, 0f, 0.24f * s, 0.09f * s, 0.20f * s) { m ->
                    plushSphere(m, c3)
                }
            }
            PlushKind.ALIEN, PlushKind.FROG -> {
                // Cute tiny smile dot
                part(parent, 0f, 0.20f * s, 0.58f * s, 0f, 0f, 0f, 0.09f * s, 0.03f * s, 0.04f * s) { m ->
                    plushSphere(m, c3)
                }
            }
            else -> {
                part(parent, 0f, 0.25f * s, 0.55f * s, 0f, 0f, 0f, 0.22f * s, 0.16f * s, 0.16f * s) { m ->
                    plushSphere(m, c2)
                }
                part(parent, 0f, 0.30f * s, 0.69f * s, 0f, 0f, 0f, 0.075f * s, 0.055f * s, 0.055f * s) { m ->
                    glossySphere(m, c3)
                }
            }
        }

        // Species-specific silhouette features
        when (kind) {
            PlushKind.BEAR, PlushKind.PANDA, PlushKind.CROWN_BEAR -> {
                val earCol = if (kind == PlushKind.PANDA) c2 else c1
                part(parent, -0.44f * s, 0.84f * s, 0.02f * s, 0f, 0f, 0f, 0.22f * s, 0.22f * s, 0.16f * s) { m -> plushSphere(m, earCol) }
                part(parent, 0.44f * s, 0.84f * s, 0.02f * s, 0f, 0f, 0f, 0.22f * s, 0.22f * s, 0.16f * s) { m -> plushSphere(m, earCol) }
                if (kind != PlushKind.PANDA) {
                    part(parent, -0.44f * s, 0.84f * s, 0.12f * s, 0f, 0f, 0f, 0.12f * s, 0.12f * s, 0.09f * s) { m -> plushSphere(m, c2) }
                    part(parent, 0.44f * s, 0.84f * s, 0.12f * s, 0f, 0f, 0f, 0.12f * s, 0.12f * s, 0.09f * s) { m -> plushSphere(m, c2) }
                }
                if (kind == PlushKind.CROWN_BEAR) {
                    // Gleaming golden crown!
                    part(parent, 0f, 0.94f * s, 0.05f * s, 0f, 0f, 0f, 0.30f * s, 0.18f * s, 0.30f * s) { m -> metalMesh(cylinder, m, goldColor) }
                    part(parent, -0.18f * s, 1.08f * s, 0.18f * s, 0f, 0f, 0f, 0.11f * s, 0.18f * s, 0.11f * s) { m -> metalMesh(cone, m, goldColor) }
                    part(parent, 0f, 1.12f * s, 0.24f * s, 0f, 0f, 0f, 0.12f * s, 0.22f * s, 0.12f * s) { m -> metalMesh(cone, m, goldColor) }
                    part(parent, 0.18f * s, 1.08f * s, 0.18f * s, 0f, 0f, 0f, 0.11f * s, 0.18f * s, 0.11f * s) { m -> metalMesh(cone, m, goldColor) }
                }
            }
            PlushKind.BUNNY -> {
                part(parent, -0.26f * s, 1.12f * s, 0.0f, 6f, 0f, 12f, 0.16f * s, 0.50f * s, 0.13f * s) { m -> plushSphere(m, c1) }
                part(parent, 0.26f * s, 1.12f * s, 0.0f, 6f, 0f, -12f, 0.16f * s, 0.50f * s, 0.13f * s) { m -> plushSphere(m, c1) }
                part(parent, -0.26f * s, 1.10f * s, 0.09f * s, 6f, 0f, 12f, 0.08f * s, 0.34f * s, 0.06f * s) { m -> plushSphere(m, c3) }
                part(parent, 0.26f * s, 1.10f * s, 0.09f * s, 6f, 0f, -12f, 0.08f * s, 0.34f * s, 0.06f * s) { m -> plushSphere(m, c3) }
                // Fluffy cotton tail
                part(parent, 0f, -0.44f * s, -0.52f * s, 0f, 0f, 0f, 0.20f * s, 0.20f * s, 0.20f * s) { m -> plushSphere(m, whiteColor) }
            }
            PlushKind.CAT, PlushKind.FOX -> {
                part(parent, -0.38f * s, 0.88f * s, 0.02f * s, 0f, 0f, 16f, 0.26f * s, 0.42f * s, 0.22f * s) { m -> plushMesh(cone, m, c1) }
                part(parent, 0.38f * s, 0.88f * s, 0.02f * s, 0f, 0f, -16f, 0.26f * s, 0.42f * s, 0.22f * s) { m -> plushMesh(cone, m, c1) }
                part(parent, -0.38f * s, 0.84f * s, 0.10f * s, 0f, 0f, 16f, 0.13f * s, 0.24f * s, 0.10f * s) { m -> plushMesh(cone, m, c2) }
                part(parent, 0.38f * s, 0.84f * s, 0.10f * s, 0f, 0f, -16f, 0.13f * s, 0.24f * s, 0.10f * s) { m -> plushMesh(cone, m, c2) }
                // Fluffy tail
                part(parent, 0.38f * s, -0.42f * s, -0.44f * s, 28f, -25f, 20f, 0.20f * s, 0.46f * s, 0.20f * s) { m -> plushSphere(m, if (kind == PlushKind.FOX) c2 else c1) }
            }
            PlushKind.DOG -> {
                // Floppy drooping side ears
                part(parent, -0.60f * s, 0.34f * s, 0.04f * s, 0f, 0f, 24f, 0.17f * s, 0.38f * s, 0.24f * s) { m -> plushSphere(m, c3) }
                part(parent, 0.60f * s, 0.34f * s, 0.04f * s, 0f, 0f, -24f, 0.17f * s, 0.38f * s, 0.24f * s) { m -> plushSphere(m, c3) }
            }
            PlushKind.DUCK -> {
                // Head tuft
                part(parent, 0f, 0.96f * s, 0.0f, -14f, 0f, 0f, 0.12f * s, 0.24f * s, 0.12f * s) { m -> plushSphere(m, c1) }
                // Little side wings
                part(parent, -0.62f * s, -0.22f * s, -0.02f * s, 0f, 0f, 35f, 0.14f * s, 0.32f * s, 0.24f * s) { m -> plushSphere(m, c2) }
                part(parent, 0.62f * s, -0.22f * s, -0.02f * s, 0f, 0f, -35f, 0.14f * s, 0.32f * s, 0.24f * s) { m -> plushSphere(m, c2) }
            }
            PlushKind.DINO -> {
                // Dorsal ridge spikes
                for (i in 0 until 4) {
                    val ang = -20f + i * 32f
                    val yOff = 0.88f - i * 0.38f
                    val zOff = -0.10f - i * 0.18f
                    part(parent, 0f, yOff * s, zOff * s, ang, 0f, 0f, 0.14f * s, 0.28f * s, 0.18f * s) { m ->
                        plushMesh(cone, m, c3)
                    }
                }
                // Cute stubby dino tail
                part(parent, 0f, -0.50f * s, -0.66f * s, -48f, 0f, 0f, 0.24f * s, 0.44f * s, 0.24f * s) { m -> plushMesh(cone, m, c1) }
            }
            PlushKind.UNICORN -> {
                // Golden spiral horn!
                part(parent, 0f, 1.06f * s, 0.28f * s, 26f, 0f, 0f, 0.14f * s, 0.46f * s, 0.14f * s) { m -> metalMesh(cone, m, c3) }
                // Pointed ears
                part(parent, -0.36f * s, 0.86f * s, -0.02f * s, 0f, 0f, 18f, 0.18f * s, 0.32f * s, 0.16f * s) { m -> plushMesh(cone, m, c1) }
                part(parent, 0.36f * s, 0.86f * s, -0.02f * s, 0f, 0f, -18f, 0.18f * s, 0.32f * s, 0.16f * s) { m -> plushMesh(cone, m, c1) }
                // Pastel mane tuft
                part(parent, 0f, 0.86f * s, -0.22f * s, -15f, 0f, 0f, 0.22f * s, 0.26f * s, 0.24f * s) { m -> plushSphere(m, c2) }
                part(parent, 0f, 0.56f * s, -0.46f * s, 0f, 0f, 0f, 0.20f * s, 0.28f * s, 0.20f * s) { m -> plushSphere(m, c2) }
            }
            PlushKind.DRAGON -> {
                // Twin horns
                part(parent, -0.30f * s, 0.96f * s, -0.08f * s, -18f, 0f, 20f, 0.14f * s, 0.38f * s, 0.14f * s) { m -> metalMesh(cone, m, c3) }
                part(parent, 0.30f * s, 0.96f * s, -0.08f * s, -18f, 0f, -20f, 0.14f * s, 0.38f * s, 0.14f * s) { m -> metalMesh(cone, m, c3) }
                // Mini wings
                part(parent, -0.68f * s, -0.06f * s, -0.34f * s, 0f, 24f, 28f, 0.36f * s, 0.44f * s, 0.08f * s) { m -> plushSphere(m, c2) }
                part(parent, 0.68f * s, -0.06f * s, -0.34f * s, 0f, -24f, -28f, 0.36f * s, 0.44f * s, 0.08f * s) { m -> plushSphere(m, c2) }
                // Tail
                part(parent, 0f, -0.50f * s, -0.64f * s, -52f, 0f, 0f, 0.24f * s, 0.48f * s, 0.24f * s) { m -> plushMesh(cone, m, c1) }
            }
            PlushKind.ALIEN -> {
                // Twin antennae with glowing bulbs
                part(parent, -0.26f * s, 1.00f * s, 0f, 0f, 0f, 18f, 0.05f * s, 0.36f * s, 0.05f * s) { m -> plushMesh(cylinder, m, c1) }
                part(parent, 0.26f * s, 1.00f * s, 0f, 0f, 0f, -18f, 0.05f * s, 0.36f * s, 0.05f * s) { m -> plushMesh(cylinder, m, c1) }
                part(parent, -0.34f * s, 1.20f * s, 0f, 0f, 0f, 0f, 0.12f * s, 0.12f * s, 0.12f * s) { m -> emissiveSphere(m, c3) }
                part(parent, 0.34f * s, 1.20f * s, 0f, 0f, 0f, 0f, 0.12f * s, 0.12f * s, 0.12f * s) { m -> emissiveSphere(m, c3) }
            }
            else -> Unit
        }
    }

    private fun drawRobot(parent: FloatArray, s: Float, c1: Int, c2: Int, c3: Int) {
        // Boxy cute torso
        part(parent, 0f, -0.30f * s, 0f, 0f, 0f, 0f, 0.90f * s, 0.74f * s, 0.70f * s) { m -> metalMesh(box, m, c1) }
        // Chest power dial
        part(parent, 0f, -0.28f * s, 0.37f * s, 0f, 0f, 0f, 0.36f * s, 0.28f * s, 0.08f * s) { m -> emissiveMesh(box, m, c3) }
        // Legs & arms
        part(parent, -0.28f * s, -0.78f * s, 0f, 0f, 0f, 0f, 0.22f * s, 0.26f * s, 0.28f * s) { m -> metalMesh(box, m, c2) }
        part(parent, 0.28f * s, -0.78f * s, 0f, 0f, 0f, 0f, 0.22f * s, 0.26f * s, 0.28f * s) { m -> metalMesh(box, m, c2) }
        part(parent, -0.58f * s, -0.26f * s, 0f, 0f, 0f, 12f, 0.18f * s, 0.48f * s, 0.20f * s) { m -> metalMesh(cylinder, m, c2) }
        part(parent, 0.58f * s, -0.26f * s, 0f, 0f, 0f, -12f, 0.18f * s, 0.48f * s, 0.20f * s) { m -> metalMesh(cylinder, m, c2) }
        // Head
        part(parent, 0f, 0.42f * s, 0f, 0f, 0f, 0f, 0.98f * s, 0.74f * s, 0.76f * s) { m -> metalMesh(box, m, c1) }
        // Visor
        part(parent, 0f, 0.44f * s, 0.39f * s, 0f, 0f, 0f, 0.74f * s, 0.34f * s, 0.06f * s) { m -> glossyMesh(box, m, darkEye) }
        // Glowing robot eyes
        part(parent, -0.18f * s, 0.44f * s, 0.44f * s, 0f, 0f, 0f, 0.10f * s, 0.10f * s, 0.05f * s) { m -> emissiveSphere(m, c3) }
        part(parent, 0.18f * s, 0.44f * s, 0.44f * s, 0f, 0f, 0f, 0.10f * s, 0.10f * s, 0.05f * s) { m -> emissiveSphere(m, c3) }
        // Antenna
        part(parent, 0f, 0.94f * s, 0f, 0f, 0f, 0f, 0.07f * s, 0.34f * s, 0.07f * s) { m -> metalMesh(cylinder, m, c2) }
        part(parent, 0f, 1.14f * s, 0f, 0f, 0f, 0f, 0.14f * s, 0.14f * s, 0.14f * s) { m -> emissiveSphere(m, c3) }
    }

    private fun drawRocket(parent: FloatArray, s: Float, c1: Int, c2: Int, c3: Int) {
        // Fuselage
        part(parent, 0f, -0.06f * s, 0f, 0f, 0f, 0f, 0.44f * s, 1.05f * s, 0.44f * s) { m -> metalMesh(cylinder, m, c2) }
        // Nose cone
        part(parent, 0f, 0.76f * s, 0f, 0f, 0f, 0f, 0.46f * s, 0.62f * s, 0.46f * s) { m -> metalMesh(cone, m, c1) }
        // Glowing porthole window
        part(parent, 0f, 0.12f * s, 0.42f * s, 0f, 0f, 0f, 0.22f * s, 0.22f * s, 0.08f * s) { m -> emissiveSphere(m, c3) }
        // Side fins
        part(parent, -0.44f * s, -0.34f * s, 0f, 0f, 0f, 22f, 0.24f * s, 0.56f * s, 0.10f * s) { m -> metalMesh(box, m, c1) }
        part(parent, 0.44f * s, -0.34f * s, 0f, 0f, 0f, -22f, 0.24f * s, 0.56f * s, 0.10f * s) { m -> metalMesh(box, m, c1) }
        // Exhaust flame glow
        part(parent, 0f, -0.74f * s, 0f, 180f, 0f, 0f, 0.28f * s, 0.36f * s, 0.28f * s) { m -> emissiveMesh(cone, m, c3) }
    }

    private fun drawStarBuddy(parent: FloatArray, s: Float, c1: Int, c2: Int, c3: Int, marqueePhase: Float) {
        // Golden puffy star core
        part(parent, 0f, 0.0f, 0f, 0f, 0f, 0f, 0.60f * s, 0.60f * s, 0.42f * s) { m -> emissiveSphere(m, c1) }
        // 5 star points around perimeter
        for (i in 0 until 5) {
            val angleDeg = i * 72f
            val rad = Math.toRadians(angleDeg.toDouble())
            val px = (kotlin.math.sin(rad) * 0.56f * s).toFloat()
            val py = (kotlin.math.cos(rad) * 0.56f * s).toFloat()
            part(parent, px, py, 0f, 0f, 0f, -angleDeg, 0.28f * s, 0.52f * s, 0.24f * s) { m ->
                emissiveMesh(cone, m, if (i % 2 == 0) c1 else c2)
            }
        }
        // Halo ring
        part(parent, 0f, 0f, 0f, 65f, marqueePhase * 28f, 0f, 0.88f * s, 1f, 0.88f * s) { m ->
            drawMesh(
                ring, m,
                Color.red(c3) / 255f, Color.green(c3) / 255f, Color.blue(c3) / 255f, 0.85f,
                0.35f, 0.5f, 16f, 0.2f, 0.6f
            )
        }
        // Cute face
        drawGlossyEye(parent, -0.20f * s, 0.08f * s, 0.36f * s, 0.075f * s)
        drawGlossyEye(parent, 0.20f * s, 0.08f * s, 0.36f * s, 0.075f * s)
        part(parent, -0.32f * s, -0.06f * s, 0.34f * s, 0f, 0f, 0f, 0.10f * s, 0.06f * s, 0.05f * s) { m -> plushSphere(m, blushPink) }
        part(parent, 0.32f * s, -0.06f * s, 0.34f * s, 0f, 0f, 0f, 0.10f * s, 0.06f * s, 0.05f * s) { m -> plushSphere(m, blushPink) }
    }

    private fun drawGlossyEye(parent: FloatArray, x: Float, y: Float, z: Float, r: Float) {
        part(parent, x, y, z, 0f, 0f, 0f, r, r, r * 0.72f) { m -> glossySphere(m, darkEye) }
        part(parent, x + r * 0.28f, y + r * 0.30f, z + r * 0.56f, 0f, 0f, 0f, r * 0.34f, r * 0.34f, r * 0.28f) { m ->
            emissiveSphere(m, whiteColor)
        }
    }

    private inline fun part(
        parent: FloatArray,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
        draw: (FloatArray) -> Unit,
    ) {
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(tmpMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(tmpMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(tmpMat, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(tmpMat, 0, sx, sy, sz)
        Matrix.multiplyMM(partMat, 0, parent, 0, tmpMat, 0)
        draw(partMat)
    }

    private fun plushSphere(m: FloatArray, c: Int) = plushMesh(sphere, m, c)

    private fun plushMesh(mesh: GlMesh, m: FloatArray, c: Int) {
        drawMesh(mesh, m, Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f, 1f, 0.24f, 0.16f, 12f, 0.36f, 0.04f)
    }

    private fun glossySphere(m: FloatArray, c: Int) = glossyMesh(sphere, m, c)

    private fun glossyMesh(mesh: GlMesh, m: FloatArray, c: Int) {
        drawMesh(mesh, m, Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f, 1f, 0.15f, 0.90f, 48f, 0.20f, 0.0f)
    }

    private fun metalMesh(mesh: GlMesh, m: FloatArray, c: Int) {
        drawMesh(mesh, m, Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f, 1f, 0.20f, 0.78f, 36f, 0.28f, 0.08f)
    }

    private fun emissiveSphere(m: FloatArray, c: Int) = emissiveMesh(sphere, m, c)

    private fun emissiveMesh(mesh: GlMesh, m: FloatArray, c: Int) {
        drawMesh(mesh, m, Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f, 1f, 0.45f, 0.30f, 16f, 0.25f, 0.55f)
    }
}
