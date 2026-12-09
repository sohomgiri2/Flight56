package com.example.engine

import com.example.domain.model.Camera3DMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.*

/**
 * Procedural 3D mesh builders & deterministic 3D camera pose solver for FLIGHT56 OpenGL ES 2.0.
 * Every mesh uses interleaved [px, py, pz, nx, ny, nz] triangles with counter-clockwise winding.
 */
data class MeshData(
    val vertices: FloatArray,
    val vertexCount: Int
) {
    fun toFloatBuffer(): FloatBuffer =
        ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
            .apply { position(0) }
}

data class CameraPose3D(
    val eyeX: Float,
    val eyeY: Float,
    val eyeZ: Float,
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
    val fovDeg: Float
)

object Flight3DMeshes {

    fun solveCameraPose(
        mode: Camera3DMode,
        birdWorldX: Float,
        birdWorldY: Float,
        birdAngleDeg: Float,
        birdVy: Float,
        dashActive: Boolean,
        skyTimeSec: Float,
        distanceMul: Float,
        customAngleDeg: Float,
        customFov: Float,
        isPhotoMode: Boolean,
        freeCamYawDeg: Float,
        freeCamPitchDeg: Float,
        photoZoom: Float
    ): CameraPose3D {
        val dist = distanceMul.coerceIn(0.6f, 1.85f)
        if (isPhotoMode) {
            val orbitRadius = (7.4f / photoZoom.coerceIn(0.65f, 2.2f)) * dist
            val yawRad = Math.toRadians(freeCamYawDeg.toDouble())
            val pitchRad = Math.toRadians(freeCamPitchDeg.coerceIn(-65f, 65f).toDouble())
            val horiz = cos(pitchRad) * orbitRadius
            val eyeX = birdWorldX + (sin(yawRad) * horiz).toFloat()
            val eyeZ = (cos(yawRad) * horiz).toFloat()
            val eyeY = birdWorldY + (sin(pitchRad) * orbitRadius).toFloat()
            return CameraPose3D(
                eyeX = eyeX,
                eyeY = eyeY.coerceIn(-9.2f, 9.6f),
                eyeZ = eyeZ,
                targetX = birdWorldX,
                targetY = birdWorldY,
                targetZ = 0f,
                fovDeg = 56f
            )
        }

        return when (mode) {
            Camera3DMode.CLASSIC_SIDE -> CameraPose3D(
                eyeX = birdWorldX + 5.2f,
                eyeY = 0.25f,
                eyeZ = 20.5f * dist,
                targetX = birdWorldX + 5.2f,
                targetY = 0f,
                targetZ = 0f,
                fovDeg = 60f
            )
            Camera3DMode.THIRD_PERSON_FOLLOW -> CameraPose3D(
                eyeX = birdWorldX - 6.6f * dist,
                eyeY = birdWorldY + 1.35f,
                eyeZ = 2.8f,
                targetX = birdWorldX + 9.2f,
                targetY = birdWorldY * 0.72f,
                targetZ = 0f,
                fovDeg = 64f
            )
            Camera3DMode.FIRST_PERSON_FLIGHT -> {
                val lookPitch = -(birdAngleDeg * 0.05f)
                CameraPose3D(
                    eyeX = birdWorldX + 0.55f,
                    eyeY = birdWorldY + 0.12f,
                    eyeZ = 0f,
                    targetX = birdWorldX + 14f,
                    targetY = birdWorldY + lookPitch,
                    targetZ = 0f,
                    fovDeg = 78f
                )
            }
            Camera3DMode.CINEMATIC_CAMERA -> {
                val swayZ = sin(skyTimeSec * 0.65f) * 4.8f + 10.2f
                val swayY = cos(skyTimeSec * 0.45f) * 2.2f + 1.4f
                CameraPose3D(
                    eyeX = birdWorldX - 3.8f,
                    eyeY = birdWorldY * 0.4f + swayY,
                    eyeZ = swayZ * dist,
                    targetX = birdWorldX + 7.0f,
                    targetY = birdWorldY * 0.5f,
                    targetZ = 0f,
                    fovDeg = 62f
                )
            }
            Camera3DMode.DYNAMIC_CAMERA -> {
                val speedPull = if (dashActive) 2.2f else 0f
                val dynFov = (62f + abs(birdVy) * 0.015f).coerceAtMost(80f)
                CameraPose3D(
                    eyeX = birdWorldX - (5.4f + speedPull) * dist,
                    eyeY = birdWorldY * 0.6f + 1.15f,
                    eyeZ = 9.2f,
                    targetX = birdWorldX + 7.5f,
                    targetY = birdWorldY * 0.6f,
                    targetZ = 0f,
                    fovDeg = dynFov
                )
            }
            Camera3DMode.CUSTOM_CAMERA -> {
                val rad = Math.toRadians(customAngleDeg.toDouble())
                val radius = 15.5f * dist
                val camZ = (cos(rad) * radius).toFloat()
                val camX = birdWorldX - (sin(rad) * radius).toFloat()
                CameraPose3D(
                    eyeX = camX,
                    eyeY = birdWorldY * 0.45f + 1.5f,
                    eyeZ = camZ,
                    targetX = birdWorldX + 4.8f,
                    targetY = birdWorldY * 0.45f,
                    targetZ = 0f,
                    fovDeg = customFov.coerceIn(45f, 92f)
                )
            }
        }
    }

    fun buildUnitCube(): MeshData {
        val data = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f, 0f, 0f, 1f,
             0.5f, -0.5f,  0.5f, 0f, 0f, 1f,
             0.5f,  0.5f,  0.5f, 0f, 0f, 1f,
            -0.5f, -0.5f,  0.5f, 0f, 0f, 1f,
             0.5f,  0.5f,  0.5f, 0f, 0f, 1f,
            -0.5f,  0.5f,  0.5f, 0f, 0f, 1f,
            // Back (-Z)
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f,  0.5f, -0.5f, 0f, 0f, -1f,
             0.5f,  0.5f, -0.5f, 0f, 0f, -1f,
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
             0.5f,  0.5f, -0.5f, 0f, 0f, -1f,
             0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f,  0.5f, -1f, 0f, 0f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f,
            -0.5f,  0.5f, -0.5f, -1f, 0f, 0f,
            // Right (+X)
             0.5f, -0.5f, -0.5f, 1f, 0f, 0f,
             0.5f,  0.5f,  0.5f, 1f, 0f, 0f,
             0.5f, -0.5f,  0.5f, 1f, 0f, 0f,
             0.5f, -0.5f, -0.5f, 1f, 0f, 0f,
             0.5f,  0.5f, -0.5f, 1f, 0f, 0f,
             0.5f,  0.5f,  0.5f, 1f, 0f, 0f,
            // Top (+Y)
            -0.5f,  0.5f, -0.5f, 0f, 1f, 0f,
            -0.5f,  0.5f,  0.5f, 0f, 1f, 0f,
             0.5f,  0.5f,  0.5f, 0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f, 0f, 1f, 0f,
             0.5f,  0.5f,  0.5f, 0f, 1f, 0f,
             0.5f,  0.5f, -0.5f, 0f, 1f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
             0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
             0.5f, -0.5f,  0.5f, 0f, -1f, 0f,
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
             0.5f, -0.5f,  0.5f, 0f, -1f, 0f,
            -0.5f, -0.5f,  0.5f, 0f, -1f, 0f
        )
        return MeshData(data, data.size / 6)
    }

    fun buildSphere(stacks: Int = 8, slices: Int = 12): MeshData {
        val out = ArrayList<Float>(stacks * slices * 36)
        val r = 0.5f
        for (i in 0 until stacks) {
            val lat0 = PI * (-0.5 + i.toDouble() / stacks)
            val lat1 = PI * (-0.5 + (i + 1).toDouble() / stacks)
            val y0 = sin(lat0).toFloat()
            val y1 = sin(lat1).toFloat()
            val c0 = cos(lat0).toFloat()
            val c1 = cos(lat1).toFloat()

            for (j in 0 until slices) {
                val lon0 = 2.0 * PI * j.toDouble() / slices
                val lon1 = 2.0 * PI * (j + 1).toDouble() / slices
                val x00 = (cos(lon0) * c0).toFloat()
                val z00 = (sin(lon0) * c0).toFloat()
                val x10 = (cos(lon1) * c0).toFloat()
                val z10 = (sin(lon1) * c0).toFloat()
                val x01 = (cos(lon0) * c1).toFloat()
                val z01 = (sin(lon0) * c1).toFloat()
                val x11 = (cos(lon1) * c1).toFloat()
                val z11 = (sin(lon1) * c1).toFloat()

                // Triangle 1
                addV(out, x00 * r, y0 * r, z00 * r, x00, y0, z00)
                addV(out, x01 * r, y1 * r, z01 * r, x01, y1, z01)
                addV(out, x11 * r, y1 * r, z11 * r, x11, y1, z11)
                // Triangle 2
                addV(out, x00 * r, y0 * r, z00 * r, x00, y0, z00)
                addV(out, x11 * r, y1 * r, z11 * r, x11, y1, z11)
                addV(out, x10 * r, y0 * r, z10 * r, x10, y0, z10)
            }
        }
        val arr = out.toFloatArray()
        return MeshData(arr, arr.size / 6)
    }

    fun buildCylinder(segments: Int = 12): MeshData {
        val out = ArrayList<Float>(segments * 72)
        val r = 0.5f
        val halfH = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments)
            val a1 = (2.0 * PI * (i + 1) / segments)
            val c0 = cos(a0).toFloat()
            val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat()
            val s1 = sin(a1).toFloat()

            // Side quad
            addV(out, c0 * r, -halfH, s0 * r, c0, 0f, s0)
            addV(out, c0 * r,  halfH, s0 * r, c0, 0f, s0)
            addV(out, c1 * r,  halfH, s1 * r, c1, 0f, s1)

            addV(out, c0 * r, -halfH, s0 * r, c0, 0f, s0)
            addV(out, c1 * r,  halfH, s1 * r, c1, 0f, s1)
            addV(out, c1 * r, -halfH, s1 * r, c1, 0f, s1)

            // Top cap
            addV(out, 0f, halfH, 0f, 0f, 1f, 0f)
            addV(out, c1 * r, halfH, s1 * r, 0f, 1f, 0f)
            addV(out, c0 * r, halfH, s0 * r, 0f, 1f, 0f)

            // Bottom cap
            addV(out, 0f, -halfH, 0f, 0f, -1f, 0f)
            addV(out, c0 * r, -halfH, s0 * r, 0f, -1f, 0f)
            addV(out, c1 * r, -halfH, s1 * r, 0f, -1f, 0f)
        }
        val arr = out.toFloatArray()
        return MeshData(arr, arr.size / 6)
    }

    /** Upright cone along +Y (base y=-0.5, tip y=+0.5). */
    fun buildCone(segments: Int = 10): MeshData {
        val out = ArrayList<Float>(segments * 36)
        val r = 0.5f
        val slopeLen = hypot(r, 1f)
        val ny = r / slopeLen
        val nr = 1f / slopeLen
        for (i in 0 until segments) {
            val a0 = 2.0 * PI * i / segments
            val a1 = 2.0 * PI * (i + 1) / segments
            val c0 = cos(a0).toFloat()
            val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat()
            val s1 = sin(a1).toFloat()
            val cm = cos((a0 + a1) * 0.5).toFloat()
            val sm = sin((a0 + a1) * 0.5).toFloat()

            addV(out, c0 * r, -0.5f, s0 * r, c0 * nr, ny, s0 * nr)
            addV(out, 0f, 0.5f, 0f, cm * nr, ny, sm * nr)
            addV(out, c1 * r, -0.5f, s1 * r, c1 * nr, ny, s1 * nr)

            addV(out, 0f, -0.5f, 0f, 0f, -1f, 0f)
            addV(out, c0 * r, -0.5f, s0 * r, 0f, -1f, 0f)
            addV(out, c1 * r, -0.5f, s1 * r, 0f, -1f, 0f)
        }
        val arr = out.toFloatArray()
        return MeshData(arr, arr.size / 6)
    }

    /** Torus centered at origin facing +X (ring in YZ plane) for portals, speed rings, halos. */
    fun buildTorus(majorSegs: Int = 16, minorSegs: Int = 8, majorR: Float = 0.5f, minorR: Float = 0.11f): MeshData {
        val out = ArrayList<Float>(majorSegs * minorSegs * 36)
        for (i in 0 until majorSegs) {
            val u0 = 2.0 * PI * i / majorSegs
            val u1 = 2.0 * PI * (i + 1) / majorSegs
            val cu0 = cos(u0).toFloat()
            val su0 = sin(u0).toFloat()
            val cu1 = cos(u1).toFloat()
            val su1 = sin(u1).toFloat()

            for (j in 0 until minorSegs) {
                val v0 = 2.0 * PI * j / minorSegs
                val v1 = 2.0 * PI * (j + 1) / minorSegs
                val cv0 = cos(v0).toFloat()
                val sv0 = sin(v0).toFloat()
                val cv1 = cos(v1).toFloat()
                val sv1 = sin(v1).toFloat()

                fun torusVertex(cu: Float, su: Float, cv: Float, sv: Float): FloatArray {
                    val ring = majorR + minorR * cv
                    val x = minorR * sv
                    val y = ring * cu
                    val z = ring * su
                    return floatArrayOf(x, y, z, sv, cv * cu, cv * su)
                }

                val p00 = torusVertex(cu0, su0, cv0, sv0)
                val p10 = torusVertex(cu1, su1, cv0, sv0)
                val p11 = torusVertex(cu1, su1, cv1, sv1)
                val p01 = torusVertex(cu0, su0, cv1, sv1)

                addArr(out, p00); addArr(out, p10); addArr(out, p11)
                addArr(out, p00); addArr(out, p11); addArr(out, p01)
            }
        }
        val arr = out.toFloatArray()
        return MeshData(arr, arr.size / 6)
    }

    /** Tapered 3D wing blade extending along +Z from z=0 (hinge) to z=1 (wingtip). */
    fun buildWingBlade(): MeshData {
        val out = ArrayList<Float>(72)
        // Top airfoil face (swept backward at tip)
        addV(out,  0.30f,  0.07f, 0f, 0f, 1f, 0f)
        addV(out, -0.35f,  0.05f, 0f, 0f, 1f, 0f)
        addV(out, -0.45f,  0.02f, 1f, 0f, 1f, 0f)

        addV(out,  0.30f,  0.07f, 0f, 0f, 1f, 0f)
        addV(out, -0.45f,  0.02f, 1f, 0f, 1f, 0f)
        addV(out,  0.05f,  0.03f, 1f, 0f, 1f, 0f)

        // Bottom airfoil face
        addV(out,  0.30f, -0.07f, 0f, 0f, -1f, 0f)
        addV(out, -0.45f, -0.02f, 1f, 0f, -1f, 0f)
        addV(out, -0.35f, -0.05f, 0f, 0f, -1f, 0f)

        addV(out,  0.30f, -0.07f, 0f, 0f, -1f, 0f)
        addV(out,  0.05f, -0.03f, 1f, 0f, -1f, 0f)
        addV(out, -0.45f, -0.02f, 1f, 0f, -1f, 0f)

        // Leading edge (+X)
        addV(out, 0.30f, -0.07f, 0f, 0.9f, 0f, 0.3f)
        addV(out, 0.30f,  0.07f, 0f, 0.9f, 0f, 0.3f)
        addV(out, 0.05f,  0.03f, 1f, 0.9f, 0f, 0.3f)

        addV(out, 0.30f, -0.07f, 0f, 0.9f, 0f, 0.3f)
        addV(out, 0.05f,  0.03f, 1f, 0.9f, 0f, 0.3f)
        addV(out, 0.05f, -0.03f, 1f, 0.9f, 0f, 0.3f)

        // Trailing edge (-X)
        addV(out, -0.35f, -0.05f, 0f, -0.95f, 0f, -0.15f)
        addV(out, -0.45f,  0.02f, 1f, -0.95f, 0f, -0.15f)
        addV(out, -0.35f,  0.05f, 0f, -0.95f, 0f, -0.15f)

        addV(out, -0.35f, -0.05f, 0f, -0.95f, 0f, -0.15f)
        addV(out, -0.45f, -0.02f, 1f, -0.95f, 0f, -0.15f)
        addV(out, -0.45f,  0.02f, 1f, -0.95f, 0f, -0.15f)

        val arr = out.toFloatArray()
        return MeshData(arr, arr.size / 6)
    }

    private fun addV(out: MutableList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
    }

    private fun addArr(out: MutableList<Float>, v: FloatArray) {
        for (f in v) out.add(f)
    }
}
