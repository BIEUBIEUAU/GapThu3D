package com.example.claw3d.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight GPU mesh holding interleaved position(3) + normal(3) float buffer.
 */
class GlMesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 6
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun draw(posHandle: Int, normHandle: Int) {
        buffer.position(0)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 24, buffer)
        GLES20.glEnableVertexAttribArray(posHandle)
        buffer.position(3)
        GLES20.glVertexAttribPointer(normHandle, 3, GLES20.GL_FLOAT, false, 24, buffer)
        GLES20.glEnableVertexAttribArray(normHandle)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

/**
 * Procedural 3D primitive library shared by the Claw Machine cabinet, gantry,
 * articulated metallic prongs, contact shadows, particles, and all 16 adorable plushie types.
 */
object MeshLibrary {

    fun createUnitBox(): GlMesh = build { addBox(0f, 0f, 0f, 1f, 1f, 1f) }

    fun createUnitSphere(latSegs: Int = 12, lonSegs: Int = 16): GlMesh = build {
        for (i in 0 until latSegs) {
            val t0 = PI.toFloat() * i / latSegs
            val t1 = PI.toFloat() * (i + 1) / latSegs
            val y0 = cos(t0)
            val r0 = sin(t0)
            val y1 = cos(t1)
            val r1 = sin(t1)
            for (j in 0 until lonSegs) {
                val p0 = 2f * PI.toFloat() * j / lonSegs
                val p1 = 2f * PI.toFloat() * (j + 1) / lonSegs

                val x00 = r0 * cos(p0); val z00 = r0 * sin(p0)
                val x10 = r0 * cos(p1); val z10 = r0 * sin(p1)
                val x01 = r1 * cos(p0); val z01 = r1 * sin(p0)
                val x11 = r1 * cos(p1); val z11 = r1 * sin(p1)

                addVert(x00, y0, z00, x00, y0, z00)
                addVert(x01, y1, z01, x01, y1, z01)
                addVert(x11, y1, z11, x11, y1, z11)

                addVert(x00, y0, z00, x00, y0, z00)
                addVert(x11, y1, z11, x11, y1, z11)
                addVert(x10, y0, z10, x10, y0, z10)
            }
        }
    }

    fun createUnitCylinder(segs: Int = 16): GlMesh = build {
        for (i in 0 until segs) {
            val a0 = 2f * PI.toFloat() * i / segs
            val a1 = 2f * PI.toFloat() * (i + 1) / segs
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Side quad
            addVert(c0, -0.5f, s0, c0, 0f, s0)
            addVert(c1, -0.5f, s1, c1, 0f, s1)
            addVert(c1, 0.5f, s1, c1, 0f, s1)

            addVert(c0, -0.5f, s0, c0, 0f, s0)
            addVert(c1, 0.5f, s1, c1, 0f, s1)
            addVert(c0, 0.5f, s0, c0, 0f, s0)

            // Top cap
            addVert(0f, 0.5f, 0f, 0f, 1f, 0f)
            addVert(c1, 0.5f, s1, 0f, 1f, 0f)
            addVert(c0, 0.5f, s0, 0f, 1f, 0f)

            // Bottom cap
            addVert(0f, -0.5f, 0f, 0f, -1f, 0f)
            addVert(c0, -0.5f, s0, 0f, -1f, 0f)
            addVert(c1, -0.5f, s1, 0f, -1f, 0f)
        }
    }

    fun createUnitCone(segs: Int = 14): GlMesh = build {
        for (i in 0 until segs) {
            val a0 = 2f * PI.toFloat() * i / segs
            val a1 = 2f * PI.toFloat() * (i + 1) / segs
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nx0 = c0 * 0.89f; val nz0 = s0 * 0.89f
            val nx1 = c1 * 0.89f; val nz1 = s1 * 0.89f
            val ny = 0.45f
            val midA = (a0 + a1) * 0.5f
            val mx = cos(midA) * 0.89f; val mz = sin(midA) * 0.89f
            addVert(0f, 0.5f, 0f, mx, ny, mz)
            addVert(c1, -0.5f, s1, nx1, ny, nz1)
            addVert(c0, -0.5f, s0, nx0, ny, nz0)

            addVert(0f, -0.5f, 0f, 0f, -1f, 0f)
            addVert(c0, -0.5f, s0, 0f, -1f, 0f)
            addVert(c1, -0.5f, s1, 0f, -1f, 0f)
        }
    }

    fun createFlatRing(innerR: Float = 0.72f, outerR: Float = 1.0f, segs: Int = 28): GlMesh = build {
        for (i in 0 until segs) {
            val a0 = 2f * PI.toFloat() * i / segs
            val a1 = 2f * PI.toFloat() * (i + 1) / segs
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            addVert(c0 * innerR, 0f, s0 * innerR, 0f, 1f, 0f)
            addVert(c1 * outerR, 0f, s1 * outerR, 0f, 1f, 0f)
            addVert(c0 * outerR, 0f, s0 * outerR, 0f, 1f, 0f)

            addVert(c0 * innerR, 0f, s0 * innerR, 0f, 1f, 0f)
            addVert(c1 * innerR, 0f, s1 * innerR, 0f, 1f, 0f)
            addVert(c1 * outerR, 0f, s1 * outerR, 0f, 1f, 0f)
        }
    }

    fun createFlatDisc(segs: Int = 20): GlMesh = build {
        for (i in 0 until segs) {
            val a0 = 2f * PI.toFloat() * i / segs
            val a1 = 2f * PI.toFloat() * (i + 1) / segs
            addVert(0f, 0f, 0f, 0f, 1f, 0f)
            addVert(cos(a1), 0f, sin(a1), 0f, 1f, 0f)
            addVert(cos(a0), 0f, sin(a0), 0f, 1f, 0f)
        }
    }

    /**
     * Articulated curved metallic claw prong pivoting from local origin (0, 0, 0) downward in -Y/+X plane.
     */
    fun createClawProng(): GlMesh = build {
        val segs = 10
        val pts = Array(segs + 1) { i ->
            val t = i.toFloat() / segs
            // Graceful outward curve then hooked inward tip to cradle plushies
            val x = if (t < 0.55f) {
                val u = t / 0.55f
                sin(u * PI.toFloat() * 0.5f) * 0.25f
            } else {
                val u = (t - 0.55f) / 0.45f
                0.25f - u * u * 0.23f
            }
            val y = -t * 0.50f
            val thick = 0.036f * (1f - t * 0.42f)
            floatArrayOf(x, y, thick)
        }
        val ringSides = 8
        for (i in 0 until segs) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            val tx = p1[0] - p0[0]
            val ty = p1[1] - p0[1]
            val len = sqrt(tx * tx + ty * ty).coerceAtLeast(0.0001f)
            val ux = -ty / len
            val uy = tx / len
            for (s in 0 until ringSides) {
                val a0 = 2f * PI.toFloat() * s / ringSides
                val a1 = 2f * PI.toFloat() * (s + 1) / ringSides
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)

                val n0x = ux * c0; val n0y = uy * c0; val n0z = s0
                val n1x = ux * c1; val n1y = uy * c1; val n1z = s1

                val v00x = p0[0] + n0x * p0[2]; val v00y = p0[1] + n0y * p0[2]; val v00z = n0z * p0[2]
                val v01x = p0[0] + n1x * p0[2]; val v01y = p0[1] + n1y * p0[2]; val v01z = n1z * p0[2]
                val v10x = p1[0] + n0x * p1[2]; val v10y = p1[1] + n0y * p1[2]; val v10z = n0z * p1[2]
                val v11x = p1[0] + n1x * p1[2]; val v11y = p1[1] + n1y * p1[2]; val v11z = n1z * p1[2]

                addVert(v00x, v00y, v00z, n0x, n0y, n0z)
                addVert(v10x, v10y, v10z, n0x, n0y, n0z)
                addVert(v11x, v11y, v11z, n1x, n1y, n1z)

                addVert(v00x, v00y, v00z, n0x, n0y, n0z)
                addVert(v11x, v11y, v11z, n1x, n1y, n1z)
                addVert(v01x, v01y, v01z, n1x, n1y, n1z)
            }
        }
    }

    private fun build(block: Builder.() -> Unit): GlMesh {
        val b = Builder()
        b.block()
        return GlMesh(b.toArray())
    }

    private class Builder {
        private val data = ArrayList<Float>(1024)

        fun addVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
            data.add(x); data.add(y); data.add(z)
            data.add(nx); data.add(ny); data.add(nz)
        }

        fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
            val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz
            // Front (+Z)
            quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f)
            // Back (-Z)
            quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f)
            // Right (+X)
            quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f)
            // Left (-X)
            quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f)
            // Top (+Y)
            quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f)
            // Bottom (-Y)
            quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f)
        }

        private fun quad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float,
        ) {
            addVert(x0, y0, z0, nx, ny, nz)
            addVert(x1, y1, z1, nx, ny, nz)
            addVert(x2, y2, z2, nx, ny, nz)
            addVert(x0, y0, z0, nx, ny, nz)
            addVert(x2, y2, z2, nx, ny, nz)
            addVert(x3, y3, z3, nx, ny, nz)
        }

        fun toArray(): FloatArray = FloatArray(data.size) { data[it] }
    }
}
