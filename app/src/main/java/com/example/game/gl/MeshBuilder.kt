package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved static mesh for world geometry:
 * [pos.x, pos.y, pos.z, norm.x, norm.y, norm.z, uv.u, uv.v, tan.x, tan.y, tan.z] (11 floats)
 */
class WorldMesh(vertices: FloatArray, indices: ShortArray) {
    val indexCount = indices.size
    val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
    val indexBuffer: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(indices); position(0) }

    fun draw(aPos: Int, aNorm: Int, aUv: Int, aTan: Int) {
        val stride = 11 * 4
        vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aPos)

        vertexBuffer.position(3)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aNorm)

        vertexBuffer.position(6)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aUv)

        vertexBuffer.position(8)
        GLES20.glVertexAttribPointer(aTan, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aTan)

        indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }
}

/**
 * Interleaved mesh for vertex-colored 3D weapons & operators:
 * [pos.x, pos.y, pos.z, norm.x, norm.y, norm.z, col.r, col.g, col.b] (9 floats)
 */
class ColorMesh(vertices: FloatArray, indices: ShortArray) {
    val indexCount = indices.size
    val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
    val indexBuffer: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(indices); position(0) }

    fun draw(aPos: Int, aNorm: Int, aCol: Int) {
        val stride = 9 * 4
        vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aPos)

        vertexBuffer.position(3)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aNorm)

        vertexBuffer.position(6)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        GLES20.glEnableVertexAttribArray(aCol)

        indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }
}

class WorldMeshBuilder {
    private val verts = ArrayList<Float>(1024)
    private val inds = ArrayList<Short>(1024)

    fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float, tx: Float, ty: Float, tz: Float): Short {
        val idx = (verts.size / 11).toShort()
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
        verts.add(tx); verts.add(ty); verts.add(tz)
        return idx
    }

    fun addQuad(
        p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray,
        nx: Float, ny: Float, nz: Float,
        u0: Float, v0: Float, u1: Float, v1: Float,
        tx: Float, ty: Float, tz: Float
    ) {
        val i0 = addVertex(p0[0], p0[1], p0[2], nx, ny, nz, u0, v1, tx, ty, tz)
        val i1 = addVertex(p1[0], p1[1], p1[2], nx, ny, nz, u1, v1, tx, ty, tz)
        val i2 = addVertex(p2[0], p2[1], p2[2], nx, ny, nz, u1, v0, tx, ty, tz)
        val i3 = addVertex(p3[0], p3[1], p3[2], nx, ny, nz, u0, v0, tx, ty, tz)
        inds.add(i0); inds.add(i1); inds.add(i2)
        inds.add(i0); inds.add(i2); inds.add(i3)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, uvScale: Float = 0.25f) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        val ux = sx * uvScale
        val uy = sy * uvScale
        val uz = sz * uvScale

        // Front (+Z)
        addQuad(floatArrayOf(x0, y0, z1), floatArrayOf(x1, y0, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x0, y1, z1), 0f, 0f, 1f, 0f, 0f, ux, uy, 1f, 0f, 0f)
        // Back (-Z)
        addQuad(floatArrayOf(x1, y0, z0), floatArrayOf(x0, y0, z0), floatArrayOf(x0, y1, z0), floatArrayOf(x1, y1, z0), 0f, 0f, -1f, 0f, 0f, ux, uy, -1f, 0f, 0f)
        // Right (+X)
        addQuad(floatArrayOf(x1, y0, z1), floatArrayOf(x1, y0, z0), floatArrayOf(x1, y1, z0), floatArrayOf(x1, y1, z1), 1f, 0f, 0f, 0f, 0f, uz, uy, 0f, 0f, -1f)
        // Left (-X)
        addQuad(floatArrayOf(x0, y0, z0), floatArrayOf(x0, y0, z1), floatArrayOf(x0, y1, z1), floatArrayOf(x0, y1, z0), -1f, 0f, 0f, 0f, 0f, uz, uy, 0f, 0f, 1f)
        // Top (+Y)
        addQuad(floatArrayOf(x0, y1, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x1, y1, z0), floatArrayOf(x0, y1, z0), 0f, 1f, 0f, 0f, 0f, ux, uz, 1f, 0f, 0f)
        // Bottom (-Y)
        addQuad(floatArrayOf(x0, y0, z0), floatArrayOf(x1, y0, z0), floatArrayOf(x1, y0, z1), floatArrayOf(x0, y0, z1), 0f, -1f, 0f, 0f, 0f, ux, uz, 1f, 0f, 0f)
    }

    fun addBoxFitUV(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        addQuad(floatArrayOf(x0, y0, z1), floatArrayOf(x1, y0, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x0, y1, z1), 0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f, 0f, 0f)
        addQuad(floatArrayOf(x1, y0, z0), floatArrayOf(x0, y0, z0), floatArrayOf(x0, y1, z0), floatArrayOf(x1, y1, z0), 0f, 0f, -1f, 0f, 0f, 1f, 1f, -1f, 0f, 0f)
        addQuad(floatArrayOf(x1, y0, z1), floatArrayOf(x1, y0, z0), floatArrayOf(x1, y1, z0), floatArrayOf(x1, y1, z1), 1f, 0f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, -1f)
        addQuad(floatArrayOf(x0, y0, z0), floatArrayOf(x0, y0, z1), floatArrayOf(x0, y1, z1), floatArrayOf(x0, y1, z0), -1f, 0f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, 1f)
        addQuad(floatArrayOf(x0, y1, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x1, y1, z0), floatArrayOf(x0, y1, z0), 0f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 0f, 0f)
    }

    fun addFloorPlane(cx: Float, cz: Float, y: Float, sx: Float, sz: Float, uvScale: Float = 0.25f) {
        val hx = sx * 0.5f; val hz = sz * 0.5f
        addQuad(
            floatArrayOf(cx - hx, y, cz + hz),
            floatArrayOf(cx + hx, y, cz + hz),
            floatArrayOf(cx + hx, y, cz - hz),
            floatArrayOf(cx - hx, y, cz - hz),
            0f, 1f, 0f,
            0f, 0f, sx * uvScale, sz * uvScale,
            1f, 0f, 0f
        )
    }

    fun addCylinder(cx: Float, y0: Float, cz: Float, radiusBottom: Float, radiusTop: Float, height: Float, segments: Int = 10) {
        val y1 = y0 + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            val p0 = floatArrayOf(cx + c0 * radiusBottom, y0, cz + s0 * radiusBottom)
            val p1 = floatArrayOf(cx + c1 * radiusBottom, y0, cz + s1 * radiusBottom)
            val p2 = floatArrayOf(cx + c1 * radiusTop, y1, cz + s1 * radiusTop)
            val p3 = floatArrayOf(cx + c0 * radiusTop, y1, cz + s0 * radiusTop)
            val nx = (c0 + c1) * 0.5f
            val nz = (s0 + s1) * 0.5f
            addQuad(p0, p1, p2, p3, nx, 0.1f, nz, u0, 0f, u1, height * 0.4f, -nz, 0f, nx)
        }
    }

    fun addPalmFronds(cx: Float, cy: Float, cz: Float, radius: Float = 3.2f, count: Int = 7) {
        for (i in 0 until count) {
            val a = (i.toFloat() / count) * (2f * PI.toFloat())
            val dx = cos(a); val dz = sin(a)
            val px = -dz * 0.55f; val pz = dx * 0.55f
            val midX = cx + dx * radius * 0.55f
            val midZ = cz + dz * radius * 0.55f
            val tipX = cx + dx * radius
            val tipZ = cz + dz * radius
            val midY = cy + 0.65f
            val tipY = cy - 0.85f

            // Double sided frond (2 segments)
            addQuad(
                floatArrayOf(cx - px * 0.35f, cy, cz - pz * 0.35f),
                floatArrayOf(cx + px * 0.35f, cy, cz + pz * 0.35f),
                floatArrayOf(midX + px, midY, midZ + pz),
                floatArrayOf(midX - px, midY, midZ - pz),
                0f, 1f, 0f, 0f, 0f, 1f, 0.5f, 1f, 0f, 0f
            )
            addQuad(
                floatArrayOf(midX - px, midY, midZ - pz),
                floatArrayOf(midX + px, midY, midZ + pz),
                floatArrayOf(tipX + px * 0.12f, tipY, tipZ + pz * 0.12f),
                floatArrayOf(tipX - px * 0.12f, tipY, tipZ - pz * 0.12f),
                0f, 0.8f, 0f, 0f, 0.5f, 1f, 1f, 1f, 0f, 0f
            )
            // Underside so visible from ground
            addQuad(
                floatArrayOf(midX - px, midY, midZ - pz),
                floatArrayOf(midX + px, midY, midZ + pz),
                floatArrayOf(cx + px * 0.35f, cy, cz + pz * 0.35f),
                floatArrayOf(cx - px * 0.35f, cy, cz - pz * 0.35f),
                0f, -1f, 0f, 0f, 0f, 1f, 0.5f, 1f, 0f, 0f
            )
            addQuad(
                floatArrayOf(tipX - px * 0.12f, tipY, tipZ - pz * 0.12f),
                floatArrayOf(tipX + px * 0.12f, tipY, tipZ + pz * 0.12f),
                floatArrayOf(midX + px, midY, midZ + pz),
                floatArrayOf(midX - px, midY, midZ - pz),
                0f, -0.8f, 0f, 0f, 0.5f, 1f, 1f, 1f, 0f, 0f
            )
        }
    }

    fun build(): WorldMesh = WorldMesh(verts.toFloatArray(), inds.toShortArray())
    fun isEmpty(): Boolean = inds.isEmpty()
}

class ColorMeshBuilder {
    private val verts = ArrayList<Float>(512)
    private val inds = ArrayList<Short>(512)

    private fun addVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float): Short {
        val idx = (verts.size / 9).toShort()
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(r); verts.add(g); verts.add(b)
        return idx
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        fun quad(p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray, nx: Float, ny: Float, nz: Float) {
            val i0 = addVert(p0[0], p0[1], p0[2], nx, ny, nz, r, g, b)
            val i1 = addVert(p1[0], p1[1], p1[2], nx, ny, nz, r, g, b)
            val i2 = addVert(p2[0], p2[1], p2[2], nx, ny, nz, r, g, b)
            val i3 = addVert(p3[0], p3[1], p3[2], nx, ny, nz, r, g, b)
            inds.add(i0); inds.add(i1); inds.add(i2)
            inds.add(i0); inds.add(i2); inds.add(i3)
        }
        quad(floatArrayOf(x0, y0, z1), floatArrayOf(x1, y0, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x0, y1, z1), 0f, 0f, 1f)
        quad(floatArrayOf(x1, y0, z0), floatArrayOf(x0, y0, z0), floatArrayOf(x0, y1, z0), floatArrayOf(x1, y1, z0), 0f, 0f, -1f)
        quad(floatArrayOf(x1, y0, z1), floatArrayOf(x1, y0, z0), floatArrayOf(x1, y1, z0), floatArrayOf(x1, y1, z1), 1f, 0f, 0f)
        quad(floatArrayOf(x0, y0, z0), floatArrayOf(x0, y0, z1), floatArrayOf(x0, y1, z1), floatArrayOf(x0, y1, z0), -1f, 0f, 0f)
        quad(floatArrayOf(x0, y1, z1), floatArrayOf(x1, y1, z1), floatArrayOf(x1, y1, z0), floatArrayOf(x0, y1, z0), 0f, 1f, 0f)
        quad(floatArrayOf(x0, y0, z0), floatArrayOf(x1, y0, z0), floatArrayOf(x1, y0, z1), floatArrayOf(x0, y0, z1), 0f, -1f, 0f)
    }

    fun addCylinderZ(cx: Float, cy: Float, z0: Float, z1: Float, radius: Float, r: Float, g: Float, b: Float, segs: Int = 10) {
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nx = (c0 + c1) * 0.5f; val ny = (s0 + s1) * 0.5f
            val i0 = addVert(cx + c0 * radius, cy + s0 * radius, z0, nx, ny, 0f, r, g, b)
            val i1 = addVert(cx + c1 * radius, cy + s1 * radius, z0, nx, ny, 0f, r, g, b)
            val i2 = addVert(cx + c1 * radius, cy + s1 * radius, z1, nx, ny, 0f, r, g, b)
            val i3 = addVert(cx + c0 * radius, cy + s0 * radius, z1, nx, ny, 0f, r, g, b)
            inds.add(i0); inds.add(i1); inds.add(i2)
            inds.add(i0); inds.add(i2); inds.add(i3)
        }
        // End caps
        val center0 = addVert(cx, cy, z0, 0f, 0f, -1f, r * 0.8f, g * 0.8f, b * 0.8f)
        val center1 = addVert(cx, cy, z1, 0f, 0f, 1f, r * 0.8f, g * 0.8f, b * 0.8f)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val v0 = addVert(cx + cos(a0) * radius, cy + sin(a0) * radius, z0, 0f, 0f, -1f, r * 0.85f, g * 0.85f, b * 0.85f)
            val v1 = addVert(cx + cos(a1) * radius, cy + sin(a1) * radius, z0, 0f, 0f, -1f, r * 0.85f, g * 0.85f, b * 0.85f)
            inds.add(center0); inds.add(v1); inds.add(v0)

            val w0 = addVert(cx + cos(a0) * radius, cy + sin(a0) * radius, z1, 0f, 0f, 1f, r * 0.85f, g * 0.85f, b * 0.85f)
            val w1 = addVert(cx + cos(a1) * radius, cy + sin(a1) * radius, z1, 0f, 0f, 1f, r * 0.85f, g * 0.85f, b * 0.85f)
            inds.add(center1); inds.add(w0); inds.add(w1)
        }
    }

    fun addSphere(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, r: Float, g: Float, b: Float, stacks: Int = 6, slices: Int = 8) {
        for (st in 0 until stacks) {
            val phi0 = (st.toFloat() / stacks - 0.5f) * PI.toFloat()
            val phi1 = ((st + 1).toFloat() / stacks - 0.5f) * PI.toFloat()
            for (sl in 0 until slices) {
                val th0 = (sl.toFloat() / slices) * 2f * PI.toFloat()
                val th1 = ((sl + 1).toFloat() / slices) * 2f * PI.toFloat()
                fun pt(p: Float, t: Float): Short {
                    val nx = cos(p) * cos(t)
                    val ny = sin(p)
                    val nz = cos(p) * sin(t)
                    return addVert(cx + nx * rx, cy + ny * ry, cz + nz * rz, nx, ny, nz, r, g, b)
                }
                val i0 = pt(phi0, th0)
                val i1 = pt(phi0, th1)
                val i2 = pt(phi1, th1)
                val i3 = pt(phi1, th0)
                inds.add(i0); inds.add(i2); inds.add(i1)
                inds.add(i0); inds.add(i3); inds.add(i2)
            }
        }
    }

    fun build(): ColorMesh = ColorMesh(verts.toFloatArray(), inds.toShortArray())
}

object SkyGeometry {
    fun buildSkyDome(radius: Float = 260f, stacks: Int = 12, slices: Int = 24): Pair<FloatBuffer, ShortBuffer> {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (st in 0..stacks) {
            val phi = (st.toFloat() / stacks - 0.5f) * PI.toFloat()
            for (sl in 0..slices) {
                val theta = (sl.toFloat() / slices) * 2f * PI.toFloat()
                val x = radius * cos(phi) * cos(theta)
                val y = radius * sin(phi)
                val z = radius * cos(phi) * sin(theta)
                verts.add(x); verts.add(y); verts.add(z)
            }
        }
        val row = slices + 1
        for (st in 0 until stacks) {
            for (sl in 0 until slices) {
                val a = (st * row + sl).toShort()
                val b = (a + 1).toShort()
                val c = ((st + 1) * row + sl).toShort()
                val d = (c + 1).toShort()
                inds.add(a); inds.add(c); inds.add(b)
                inds.add(b); inds.add(c); inds.add(d)
            }
        }
        val vb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(verts.toFloatArray()); position(0)
        }
        val ib = ByteBuffer.allocateDirect(inds.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(inds.toShortArray()); position(0)
        }
        return vb to ib
    }

    fun buildUnitQuad(): Pair<FloatBuffer, ShortBuffer> {
        val v = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 1f,
             0.5f, -0.5f, 0f, 1f, 1f,
             0.5f,  0.5f, 0f, 1f, 0f,
            -0.5f,  0.5f, 0f, 0f, 0f
        )
        val i = shortArrayOf(0, 1, 2, 0, 2, 3)
        val vb = ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(v); position(0) }
        val ib = ByteBuffer.allocateDirect(i.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(i); position(0) }
        return vb to ib
    }

    fun normalizeVec(v: FloatArray): FloatArray {
        val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(0.0001f)
        return floatArrayOf(v[0] / len, v[1] / len, v[2] / len)
    }
}
