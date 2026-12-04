package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Vertex layout for WorldShader:
 * pos(3) + norm(3) + uv(2) + color(4) = 12 floats (48 bytes) per vertex.
 */
class WorldMesh(
    vertices: FloatArray,
    indices: ShortArray
) {
    val vboId: Int
    val iboId: Int
    val indexCount: Int = indices.size

    init {
        val vbo = IntArray(1)
        val ibo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        GLES20.glGenBuffers(1, ibo, 0)
        vboId = vbo[0]
        iboId = ibo[0]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vBuf.position(0)

        val iBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
        iBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(shader: WorldShader) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)

        val stride = 48
        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, 0)

        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, 12)

        GLES20.glEnableVertexAttribArray(shader.aTexCoord)
        GLES20.glVertexAttribPointer(shader.aTexCoord, 2, GLES20.GL_FLOAT, false, stride, 24)

        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 4, GLES20.GL_FLOAT, false, stride, 32)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

        GLES20.glDisableVertexAttribArray(shader.aPosition)
        GLES20.glDisableVertexAttribArray(shader.aNormal)
        GLES20.glDisableVertexAttribArray(shader.aTexCoord)
        GLES20.glDisableVertexAttribArray(shader.aColor)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }
}

class WaterMesh(vertices: FloatArray, indices: ShortArray) {
    val vboId: Int
    val iboId: Int
    val indexCount: Int = indices.size

    init {
        val vbo = IntArray(1)
        val ibo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        GLES20.glGenBuffers(1, ibo, 0)
        vboId = vbo[0]
        iboId = ibo[0]

        val vBuf = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(vertices)
        vBuf.position(0)
        val iBuf = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().put(indices)
        iBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(shader: WaterShader) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        val stride = 16 // x, y, z, depth
        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(shader.aDepth)
        GLES20.glVertexAttribPointer(shader.aDepth, 1, GLES20.GL_FLOAT, false, stride, 12)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glDisableVertexAttribArray(shader.aPosition)
        GLES20.glDisableVertexAttribArray(shader.aDepth)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }
}

class SimplePosMesh(vertices: FloatArray, indices: ShortArray, private val drawMode: Int = GLES20.GL_TRIANGLES) {
    val vboId: Int
    val iboId: Int
    val indexCount: Int = indices.size

    init {
        val vbo = IntArray(1)
        val ibo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        GLES20.glGenBuffers(1, ibo, 0)
        vboId = vbo[0]
        iboId = ibo[0]

        val vBuf = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(vertices)
        vBuf.position(0)
        val iBuf = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().put(indices)
        iBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(posAttribLocation: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glEnableVertexAttribArray(posAttribLocation)
        GLES20.glVertexAttribPointer(posAttribLocation, 3, GLES20.GL_FLOAT, false, 12, 0)
        GLES20.glDrawElements(drawMode, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glDisableVertexAttribArray(posAttribLocation)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }
}

class MeshBatchBuilder {
    private val verts = ArrayList<Float>(4096)
    private val inds = ArrayList<Short>(2048)

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ): Short {
        val idx = (verts.size / 12).toShort()
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
        verts.add(r); verts.add(g); verts.add(b); verts.add(a)
        return idx
    }

    fun addTriangle(i0: Short, i1: Short, i2: Short) {
        inds.add(i0); inds.add(i1); inds.add(i2)
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        uScale: Float, vScale: Float,
        r: Float, g: Float, b: Float
    ) {
        val a = addVertex(x0, y0, z0, nx, ny, nz, 0f, 0f, r, g, b)
        val bIdx = addVertex(x1, y1, z1, nx, ny, nz, uScale, 0f, r, g, b)
        val c = addVertex(x2, y2, z2, nx, ny, nz, uScale, vScale, r, g, b)
        val d = addVertex(x3, y3, z3, nx, ny, nz, 0f, vScale, r, g, b)
        addTriangle(a, bIdx, c)
        addTriangle(a, c, d)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
        uvScale: Float = 1f
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        // Front (+Z)
        addQuad(cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz, cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz, 0f, 0f, 1f, uvScale, uvScale, r, g, b)
        // Back (-Z)
        addQuad(cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz, cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz, 0f, 0f, -1f, uvScale, uvScale, r, g, b)
        // Right (+X)
        addQuad(cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz, cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz, 1f, 0f, 0f, uvScale, uvScale, r, g, b)
        // Left (-X)
        addQuad(cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz, cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz, -1f, 0f, 0f, uvScale, uvScale, r, g, b)
        // Top (+Y)
        addQuad(cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz, 0f, 1f, 0f, uvScale, uvScale, r, g, b)
        // Bottom (-Y)
        addQuad(cx - hx, cy - hy, cz - hz, cx + hx, cy - hy, cz - hz, cx + hx, cy - hy, cz + hz, cx - hx, cy - hy, cz + hz, 0f, -1f, 0f, uvScale, uvScale, r, g, b)
    }

    fun addCylinder(
        cx: Float, bottomY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        val topY = bottomY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (Math.PI * 2.0).toFloat()
            val a1 = ((i + 1).toFloat() / segments) * (Math.PI * 2.0).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nx = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)

            val v0 = addVertex(cx + c0 * radiusBottom, bottomY, cz + s0 * radiusBottom, nx, 0.1f, nz, i.toFloat() / segments, 0f, r, g, b)
            val v1 = addVertex(cx + c1 * radiusBottom, bottomY, cz + s1 * radiusBottom, nx, 0.1f, nz, (i + 1f) / segments, 0f, r, g, b)
            val v2 = addVertex(cx + c1 * radiusTop, topY, cz + s1 * radiusTop, nx, 0.1f, nz, (i + 1f) / segments, 1f, r, g, b)
            val v3 = addVertex(cx + c0 * radiusTop, topY, cz + s0 * radiusTop, nx, 0.1f, nz, i.toFloat() / segments, 1f, r, g, b)
            addTriangle(v0, v1, v2)
            addTriangle(v0, v2, v3)
        }
        // Top cap
        if (radiusTop > 0.01f) {
            val center = addVertex(cx, topY, cz, 0f, 1f, 0f, 0.5f, 0.5f, r, g, b)
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * (Math.PI * 2.0).toFloat()
                val a1 = ((i + 1).toFloat() / segments) * (Math.PI * 2.0).toFloat()
                val v0 = addVertex(cx + cos(a0) * radiusTop, topY, cz + sin(a0) * radiusTop, 0f, 1f, 0f, 0f, 0f, r, g, b)
                val v1 = addVertex(cx + cos(a1) * radiusTop, topY, cz + sin(a1) * radiusTop, 0f, 1f, 0f, 1f, 0f, r, g, b)
                addTriangle(center, v1, v0)
            }
        }
    }

    fun build(): WorldMesh {
        val vArr = FloatArray(verts.size) { verts[it] }
        val iArr = ShortArray(inds.size) { inds[it] }
        return WorldMesh(vArr, iArr)
    }
}

object MeshFactory {

    fun createUnitCube(): WorldMesh {
        val b = MeshBatchBuilder()
        b.addBox(0f, 0f, 0f, 1f, 1f, 1f)
        return b.build()
    }

    fun createUnitCylinder(segments: Int = 10): WorldMesh {
        val b = MeshBatchBuilder()
        b.addCylinder(0f, 0f, 0f, 0.5f, 0.5f, 1f, segments)
        return b.build()
    }

    fun createTerrainMesh(): WorldMesh {
        val grid = 96
        val halfSpan = 96f
        val step = (halfSpan * 2f) / grid
        val builder = MeshBatchBuilder()

        val heights = Array(grid + 1) { FloatArray(grid + 1) }
        for (iz in 0..grid) {
            val z = -halfSpan + iz * step
            for (ix in 0..grid) {
                val x = -halfSpan + ix * step
                heights[iz][ix] = IslandWorld.getTerrainHeight(x, z)
            }
        }

        for (iz in 0..grid) {
            val z = -halfSpan + iz * step
            for (ix in 0..grid) {
                val x = -halfSpan + ix * step
                val y = heights[iz][ix]

                // Finite difference normal
                val hL = if (ix > 0) heights[iz][ix - 1] else y
                val hR = if (ix < grid) heights[iz][ix + 1] else y
                val hD = if (iz > 0) heights[iz - 1][ix] else y
                val hU = if (iz < grid) heights[iz + 1][ix] else y
                var nx = hL - hR
                var ny = 2f * step
                var nz = hD - hU
                val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                nx /= len; ny /= len; nz /= len

                // Biome vertex coloring (seabed -> sand -> lush grass -> cliff rock -> cobblestone road)
                var r: Float; var g: Float; var b: Float
                val slope = 1f - ny
                when {
                    y < -0.25f -> {
                        r = 0.72f; g = 0.68f; b = 0.48f
                    }
                    y < 1.35f -> {
                        val t = Math3D.smoothStep(-0.25f, 1.35f, y)
                        r = Math3D.lerp(0.76f, 0.94f, t)
                        g = Math3D.lerp(0.70f, 0.85f, t)
                        b = Math3D.lerp(0.48f, 0.56f, t)
                    }
                    y < 2.4f -> {
                        val t = Math3D.smoothStep(1.35f, 2.4f, y)
                        r = Math3D.lerp(0.94f, 0.25f, t)
                        g = Math3D.lerp(0.85f, 0.68f, t)
                        b = Math3D.lerp(0.56f, 0.26f, t)
                    }
                    else -> {
                        val rockBlend = Math3D.smoothStep(0.08f, 0.28f, slope) + Math3D.smoothStep(7.5f, 12.0f, y) * 0.45f
                        val rb = rockBlend.coerceIn(0f, 1f)
                        r = Math3D.lerp(0.24f, 0.48f, rb)
                        g = Math3D.lerp(0.66f, 0.46f, rb)
                        b = Math3D.lerp(0.25f, 0.44f, rb)
                    }
                }

                // Blend roads & central stone plaza
                val road = IslandWorld.getRoadFactor(x, z)
                if (road > 0.01f && y > 0.25f) {
                    val isPlaza = Math3D.dist2D(x, z, 0f, 0f) < 10.2f
                    val rr = if (isPlaza) 0.72f else 0.68f
                    val rg = if (isPlaza) 0.70f else 0.57f
                    val rb = if (isPlaza) 0.66f else 0.42f
                    r = Math3D.lerp(r, rr, road)
                    g = Math3D.lerp(g, rg, road)
                    b = Math3D.lerp(b, rb, road)
                }

                builder.addVertex(x, y, z, nx, ny, nz, x * 0.14f, z * 0.14f, r, g, b)
            }
        }

        val stride = grid + 1
        for (iz in 0 until grid) {
            for (ix in 0 until grid) {
                val i0 = (iz * stride + ix).toShort()
                val i1 = (iz * stride + ix + 1).toShort()
                val i2 = ((iz + 1) * stride + ix).toShort()
                val i3 = ((iz + 1) * stride + ix + 1).toShort()
                builder.addTriangle(i0, i2, i1)
                builder.addTriangle(i1, i2, i3)
            }
        }
        return builder.build()
    }

    fun createWaterMesh(): WaterMesh {
        val grid = 92
        val halfSpan = 340f
        val verts = FloatArray((grid + 1) * (grid + 1) * 4)
        val inds = ShortArray(grid * grid * 6)

        // Non-uniform spacing: dense near Starter Island, wider toward horizon
        val coords = FloatArray(grid + 1)
        for (i in 0..grid) {
            val u = (i.toFloat() / grid) * 2f - 1f // -1..1
            val sign = if (u < 0f) -1f else 1f
            val absU = kotlin.math.abs(u)
            // Cubic curve concentrates ~70% vertices near island
            coords[i] = sign * (absU * 0.35f + absU * absU * absU * 0.65f) * halfSpan
        }

        var vPtr = 0
        for (iz in 0..grid) {
            val z = coords[iz]
            for (ix in 0..grid) {
                val x = coords[ix]
                val terrainH = IslandWorld.getTerrainHeight(x, z)
                val depth = max(0f, IslandWorld.WATER_LEVEL - terrainH)
                verts[vPtr++] = x
                verts[vPtr++] = IslandWorld.WATER_LEVEL
                verts[vPtr++] = z
                verts[vPtr++] = depth
            }
        }

        var iPtr = 0
        val stride = grid + 1
        for (iz in 0 until grid) {
            for (ix in 0 until grid) {
                val i0 = (iz * stride + ix).toShort()
                val i1 = (iz * stride + ix + 1).toShort()
                val i2 = ((iz + 1) * stride + ix).toShort()
                val i3 = ((iz + 1) * stride + ix + 1).toShort()
                inds[iPtr++] = i0; inds[iPtr++] = i2; inds[iPtr++] = i1
                inds[iPtr++] = i1; inds[iPtr++] = i2; inds[iPtr++] = i3
            }
        }
        return WaterMesh(verts, inds)
    }

    fun createDockMesh(): WorldMesh {
        val b = MeshBatchBuilder()
        val minX = IslandWorld.DOCK_MIN_X
        val maxX = IslandWorld.DOCK_MAX_X
        val minZ = IslandWorld.DOCK_MIN_Z
        val maxZ = IslandWorld.DOCK_MAX_Z
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val w = maxX - minX
        val d = maxZ - minZ
        val deckY = IslandWorld.DOCK_DECK_Y

        // Main plank deck
        b.addBox(cx, deckY - 0.18f, cz, w, 0.36f, d, 0.65f, 0.45f, 0.28f, uvScale = 4f)
        // Cross T-head at end of dock
        b.addBox(cx + 1.5f, deckY - 0.18f, maxZ - 2.2f, w + 5.5f, 0.36f, 4.4f, 0.68f, 0.47f, 0.29f, uvScale = 3f)

        // Wooden pilings & mooring posts
        var pz = minZ + 1.5f
        while (pz <= maxZ - 1f) {
            b.addCylinder(minX + 0.4f, -4.5f, pz, 0.28f, 0.26f, deckY + 5.6f, 7, 0.42f, 0.28f, 0.17f)
            b.addCylinder(maxX - 0.4f, -4.5f, pz, 0.28f, 0.26f, deckY + 5.6f, 7, 0.42f, 0.28f, 0.17f)
            pz += 4.5f
        }
        // Crates and barrel on the dock
        b.addBox(minX + 1.1f, deckY + 0.55f, maxZ - 5.5f, 1.1f, 1.1f, 1.1f, 0.72f, 0.52f, 0.30f, 1f)
        b.addBox(minX + 2.3f, deckY + 0.45f, maxZ - 5.2f, 0.9f, 0.9f, 0.9f, 0.64f, 0.46f, 0.26f, 1f)
        b.addCylinder(maxX - 1.2f, deckY, minZ + 3.0f, 0.45f, 0.45f, 1.05f, 8, 0.55f, 0.36f, 0.22f)

        return b.build()
    }

    fun createVillagePropsMesh(): WorldMesh {
        val b = MeshBatchBuilder()
        // Central Spawn Compass Monument
        val py = IslandWorld.getTerrainHeight(0f, 0f)
        b.addCylinder(0f, py, 0f, 1.5f, 1.3f, 0.45f, 12, 0.78f, 0.76f, 0.70f)
        b.addCylinder(0f, py + 0.45f, 0f, 0.55f, 0.42f, 2.2f, 10, 0.85f, 0.82f, 0.76f)
        b.addBox(0f, py + 2.95f, 0f, 0.85f, 0.85f, 0.85f, 1.0f, 0.78f, 0.27f)

        // Lantern posts around Central Plaza
        val lanternOffsets = listOf(-8f to -2f, 8f to -2f, -6f to 8f, 6f to 8f)
        for ((lx, lz) in lanternOffsets) {
            val ly = IslandWorld.getTerrainHeight(lx, lz)
            b.addCylinder(lx, ly, lz, 0.14f, 0.10f, 3.1f, 6, 0.26f, 0.22f, 0.18f)
            b.addBox(lx, ly + 3.15f, lz, 0.45f, 0.50f, 0.45f, 1.0f, 0.84f, 0.38f)
        }

        // Bandit Camp crates & campfire logs
        val campX = 35f; val campZ = 2f
        val campY = IslandWorld.getTerrainHeight(campX, campZ)
        b.addBox(campX - 2.5f, campY + 0.55f, campZ - 1.5f, 1.1f, 1.1f, 1.1f, 0.68f, 0.46f, 0.26f)
        b.addBox(campX + 2.8f, campY + 0.45f, campZ + 2.2f, 0.95f, 0.9f, 0.95f, 0.62f, 0.42f, 0.24f)
        b.addCylinder(campX, campY, campZ, 0.85f, 0.65f, 0.35f, 8, 0.40f, 0.35f, 0.32f)

        return b.build()
    }

    fun createBuildingMesh(spec: BuildingSpec): Pair<WorldMesh, WorldMesh> {
        val walls = MeshBatchBuilder()
        val roof = MeshBatchBuilder()
        val hw = spec.width * 0.5f
        val hd = spec.depth * 0.5f
        val wh = spec.wallHeight

        val wr = ((spec.wallColorArgb ushr 16) and 0xFF) / 255f
        val wg = ((spec.wallColorArgb ushr 8) and 0xFF) / 255f
        val wb = (spec.wallColorArgb and 0xFF) / 255f

        val rr = ((spec.roofColorArgb ushr 16) and 0xFF) / 255f
        val rg = ((spec.roofColorArgb ushr 8) and 0xFF) / 255f
        val rb = (spec.roofColorArgb and 0xFF) / 255f

        // Stone foundation + timber-framed walls + door & windows
        walls.addBox(0f, 0.25f, 0f, spec.width + 0.4f, 0.5f, spec.depth + 0.4f, 0.56f, 0.54f, 0.52f)
        walls.addBox(0f, wh * 0.5f + 0.4f, 0f, spec.width, wh, spec.depth, wr, wg, wb, uvScale = 2f)
        // Corner timber beams
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                walls.addBox(sx * (hw - 0.1f), wh * 0.5f + 0.4f, sz * (hd - 0.1f), 0.32f, wh, 0.32f, 0.36f, 0.23f, 0.14f)
            }
        }
        // Wooden front door
        walls.addBox(0f, 1.4f, hd + 0.05f, 1.35f, 2.2f, 0.12f, 0.42f, 0.26f, 0.15f)
        // Glowing windows
        walls.addBox(-hw * 0.55f, 2.3f, hd + 0.05f, 1.0f, 0.95f, 0.1f, 1.0f, 0.88f, 0.55f)
        walls.addBox(hw * 0.55f, 2.3f, hd + 0.05f, 1.0f, 0.95f, 0.1f, 1.0f, 0.88f, 0.55f)

        // Pitched Gable Roof (2 sloped slabs + gable triangles)
        val eaveY = wh + 0.4f
        val peakY = eaveY + spec.roofHeight
        val oh = 0.55f // overhang

        // Left slope
        roof.addQuad(
            -hw - oh, eaveY, hd + oh,
            0f, peakY, hd + oh,
            0f, peakY, -hd - oh,
            -hw - oh, eaveY, -hd - oh,
            -0.6f, 0.8f, 0f, 3f, 3f, rr, rg, rb
        )
        // Right slope
        roof.addQuad(
            0f, peakY, hd + oh,
            hw + oh, eaveY, hd + oh,
            hw + oh, eaveY, -hd - oh,
            0f, peakY, -hd - oh,
            0.6f, 0.8f, 0f, 3f, 3f, rr, rg, rb
        )
        // Front gable
        val f0 = roof.addVertex(-hw, eaveY, hd, 0f, 0f, 1f, 0f, 0f, wr, wg, wb)
        val f1 = roof.addVertex(hw, eaveY, hd, 0f, 0f, 1f, 1f, 0f, wr, wg, wb)
        val f2 = roof.addVertex(0f, peakY, hd, 0f, 0f, 1f, 0.5f, 1f, wr, wg, wb)
        roof.addTriangle(f0, f1, f2)
        // Back gable
        val b0 = roof.addVertex(hw, eaveY, -hd, 0f, 0f, -1f, 0f, 0f, wr, wg, wb)
        val b1 = roof.addVertex(-hw, eaveY, -hd, 0f, 0f, -1f, 1f, 0f, wr, wg, wb)
        val b2 = roof.addVertex(0f, peakY, -hd, 0f, 0f, -1f, 0.5f, 1f, wr, wg, wb)
        roof.addTriangle(b0, b1, b2)

        if (spec.hasAwning) {
            val ar = ((spec.awningColorArgb ushr 16) and 0xFF) / 255f
            val ag = ((spec.awningColorArgb ushr 8) and 0xFF) / 255f
            val ab = (spec.awningColorArgb and 0xFF) / 255f
            roof.addQuad(
                -hw * 0.72f, 2.55f, hd + 1.4f,
                hw * 0.72f, 2.55f, hd + 1.4f,
                hw * 0.72f, 3.05f, hd,
                -hw * 0.72f, 3.05f, hd,
                0f, 0.85f, 0.52f, 2f, 1f, ar, ag, ab
            )
        }
        return walls.build() to roof.build()
    }

    fun createPalmTreeMesh(): Pair<WorldMesh, WorldMesh> {
        val trunk = MeshBatchBuilder()
        val leaves = MeshBatchBuilder()

        // Segmented slightly curved palm trunk (normalized height = ~1 unit per segment, total ~7 units)
        val segments = 6
        val segH = 1.15f
        var curX = 0f
        var curY = 0f
        for (i in 0 until segments) {
            val nextX = curX + 0.12f * (i + 1) * 0.45f
            val rBot = 0.42f - i * 0.035f
            val rTop = 0.385f - i * 0.035f
            trunk.addCylinder(curX, curY, 0f, rBot, rTop, segH, 7, 0.55f, 0.38f, 0.22f)
            curX = nextX
            curY += segH
        }
        // Coconuts under crown
        leaves.addBox(curX + 0.25f, curY - 0.15f, 0.25f, 0.4f, 0.4f, 0.4f, 0.38f, 0.25f, 0.12f)
        leaves.addBox(curX - 0.25f, curY - 0.2f, -0.2f, 0.4f, 0.4f, 0.4f, 0.38f, 0.25f, 0.12f)

        // 7 Lush drooping palm fronds
        val frondCount = 7
        for (f in 0 until frondCount) {
            val angle = (f.toFloat() / frondCount) * (Math.PI * 2.0).toFloat()
            val dirX = cos(angle)
            val dirZ = sin(angle)
            val perpX = -dirZ * 0.48f
            val perpZ = dirX * 0.48f

            val x1 = curX + dirX * 1.6f; val y1 = curY + 0.45f; val z1 = dirZ * 1.6f
            val x2 = curX + dirX * 3.1f; val y2 = curY - 0.55f; val z2 = dirZ * 3.1f

            // Inner frond segment
            leaves.addQuad(
                curX - perpX * 0.4f, curY + 0.05f, -perpZ * 0.4f,
                curX + perpX * 0.4f, curY + 0.05f, perpZ * 0.4f,
                x1 + perpX, y1, z1 + perpZ,
                x1 - perpX, y1, z1 - perpZ,
                0f, 1f, 0f, 1f, 1f, 0.18f, 0.66f, 0.24f
            )
            // Outer drooping frond tip
            leaves.addQuad(
                x1 - perpX, y1, z1 - perpZ,
                x1 + perpX, y1, z1 + perpZ,
                x2 + perpX * 0.2f, y2, z2 + perpZ * 0.2f,
                x2 - perpX * 0.2f, y2, z2 - perpZ * 0.2f,
                0f, 0.85f, 0f, 1f, 1f, 0.24f, 0.74f, 0.26f
            )
        }
        return trunk.build() to leaves.build()
    }

    fun createRockMesh(): WorldMesh {
        val b = MeshBatchBuilder()
        b.addCylinder(0f, 0f, 0f, 1.0f, 0.72f, 0.65f, 7, 0.52f, 0.52f, 0.54f)
        b.addCylinder(0.15f, 0.55f, -0.1f, 0.68f, 0.30f, 0.45f, 7, 0.58f, 0.57f, 0.58f)
        return b.build()
    }

    fun createBoatMesh(): Pair<WorldMesh, WorldMesh> {
        val hull = MeshBatchBuilder()
        val sail = MeshBatchBuilder()
        // Boat hull: deck + bow + stern + gunwales
        hull.addBox(0f, 0.35f, 0f, 2.2f, 0.7f, 4.4f, 0.88f, 0.72f, 0.55f, 2f)
        // Pointed bow (+Z)
        hull.addBox(0f, 0.45f, 2.5f, 1.3f, 0.65f, 1.2f, 0.85f, 0.70f, 0.52f, 1f)
        // Side rails
        hull.addBox(-1.05f, 0.88f, 0f, 0.18f, 0.42f, 4.4f, 0.68f, 0.50f, 0.35f)
        hull.addBox(1.05f, 0.88f, 0f, 0.18f, 0.42f, 4.4f, 0.68f, 0.50f, 0.35f)
        // Mast
        hull.addCylinder(0f, 0.7f, 0.1f, 0.14f, 0.10f, 3.6f, 7, 0.55f, 0.40f, 0.25f)

        // Sail
        sail.addBox(0f, 2.65f, 0.24f, 2.3f, 1.9f, 0.12f, 1f, 1f, 1f)
        return hull.build() to sail.build()
    }

    fun createSkyDomeMesh(): SimplePosMesh {
        val rings = 10
        val sectors = 20
        val radius = 380f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (r in 0..rings) {
            val phi = (r.toFloat() / rings) * (Math.PI * 0.52).toFloat() // slightly below horizon
            val y = sin(phi) * radius
            val ringR = cos(phi) * radius
            for (s in 0..sectors) {
                val theta = (s.toFloat() / sectors) * (Math.PI * 2.0).toFloat()
                verts.add(cos(theta) * ringR)
                verts.add(y - 12f)
                verts.add(sin(theta) * ringR)
            }
        }
        val stride = sectors + 1
        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val i0 = (r * stride + s).toShort()
                val i1 = (r * stride + s + 1).toShort()
                val i2 = ((r + 1) * stride + s).toShort()
                val i3 = ((r + 1) * stride + s + 1).toShort()
                inds.add(i0); inds.add(i1); inds.add(i2)
                inds.add(i1); inds.add(i3); inds.add(i2)
            }
        }
        return SimplePosMesh(verts.toFloatArray(), inds.toShortArray())
    }

    fun createDiscMesh(segments: Int = 18): SimplePosMesh {
        val verts = FloatArray((segments + 2) * 3)
        val inds = ShortArray(segments * 3)
        verts[0] = 0f; verts[1] = 0f; verts[2] = 0f
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * (Math.PI * 2.0).toFloat()
            val idx = (i + 1) * 3
            verts[idx] = cos(a)
            verts[idx + 1] = 0f
            verts[idx + 2] = sin(a)
        }
        for (i in 0 until segments) {
            inds[i * 3] = 0
            inds[i * 3 + 1] = (i + 1).toShort()
            inds[i * 3 + 2] = (i + 2).toShort()
        }
        return SimplePosMesh(verts, inds)
    }

    fun createRingMesh(segments: Int = 24, innerR: Float = 0.78f, outerR: Float = 1.0f): SimplePosMesh {
        val verts = FloatArray((segments + 1) * 2 * 3)
        val inds = ShortArray(segments * 6)
        var vPtr = 0
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * (Math.PI * 2.0).toFloat()
            val c = cos(a); val s = sin(a)
            verts[vPtr++] = c * innerR; verts[vPtr++] = 0f; verts[vPtr++] = s * innerR
            verts[vPtr++] = c * outerR; verts[vPtr++] = 0f; verts[vPtr++] = s * outerR
        }
        var iPtr = 0
        for (i in 0 until segments) {
            val b = (i * 2).toShort()
            inds[iPtr++] = b
            inds[iPtr++] = (b + 1).toShort()
            inds[iPtr++] = (b + 2).toShort()
            inds[iPtr++] = (b + 1).toShort()
            inds[iPtr++] = (b + 3).toShort()
            inds[iPtr++] = (b + 2).toShort()
        }
        return SimplePosMesh(verts, inds)
    }
}
