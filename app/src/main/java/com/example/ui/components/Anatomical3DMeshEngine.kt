package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MuscleGroup
import com.example.ui.haptics.LocalVeeryaHaptics
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// ═══════════════════════════════════════════════════════════════════════════
// VEERYA 3D VOLUMETRIC ANATOMICAL MESH ENGINE
// True 3D sculpted athletic human figure with perspective projection,
// back-face culling, Z-depth painter's sorting, 3-point studio lighting,
// anatomical muscle relief plates, and interactive 360° orbit controls.
// ═══════════════════════════════════════════════════════════════════════════

enum class AnatomyRegion {
    NEUTRAL,
    CHEST,
    UPPER_CHEST,
    MID_LOWER_CHEST,
    UPPER_BACK,
    LATS,
    LOWER_BACK,
    SHOULDERS,
    REAR_DELTS,
    BICEPS,
    TRICEPS,
    FOREARMS,
    CORE,
    GLUTES,
    QUADS,
    HAMSTRINGS,
    CALVES
}

internal data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
    }
}

internal data class Quad3D(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val p3: Vec3,
    val region: AnatomyRegion,
    val isMusclePlate: Boolean = false,
    val seamBias: Float = 0f
)

private data class ProjectedFace(
    val x0: Float, val y0: Float,
    val x1: Float, val y1: Float,
    val x2: Float, val y2: Float,
    val x3: Float, val y3: Float,
    val depth: Float,
    val region: AnatomyRegion,
    val fillColor: Color,
    val seamColor: Color?,
    val seamWidth: Float
)

private class HitTestFaceCache {
    var faces: List<ProjectedFace> = emptyList()
}

private data class RingSection(
    val cx: Float,
    val y: Float,
    val cz: Float,
    val rx: Float,
    val rz: Float,
    val frontRegion: AnatomyRegion = AnatomyRegion.NEUTRAL,
    val backRegion: AnatomyRegion = AnatomyRegion.NEUTRAL,
    val sideRegion: AnatomyRegion = AnatomyRegion.NEUTRAL
)

internal object Anatomical3DLibraryMesh {

    val fullBodyQuads: List<Quad3D> by lazy { buildSculptedHumanMesh() }

    private fun buildSculptedHumanMesh(): List<Quad3D> {
        val quads = ArrayList<Quad3D>(1400)

        // 1. Sculpted Head (ovoid cranium + athletic jawline)
        addLoftedTube(
            out = quads,
            rings = listOf(
                RingSection(0f, -0.965f, 0.004f, 0.014f, 0.015f),
                RingSection(0f, -0.942f, 0.006f, 0.064f, 0.072f),
                RingSection(0f, -0.892f, 0.010f, 0.082f, 0.094f),
                RingSection(0f, -0.840f, 0.014f, 0.076f, 0.090f),
                RingSection(0f, -0.794f, 0.012f, 0.056f, 0.072f),
                RingSection(0f, -0.768f, 0.004f, 0.036f, 0.048f)
            ),
            segments = 14
        )

        // 2. Sculpted Neck
        addLoftedTube(
            out = quads,
            rings = listOf(
                RingSection(0f, -0.780f, -0.004f, 0.048f, 0.050f),
                RingSection(0f, -0.728f, -0.004f, 0.052f, 0.054f),
                RingSection(0f, -0.678f, -0.002f, 0.074f, 0.068f, backRegion = AnatomyRegion.UPPER_BACK)
            ),
            segments = 12
        )

        // 3. Athletic V-Taper Torso (Traps -> Chest/Back -> Abs -> Lower Back -> Pelvis)
        addLoftedTube(
            out = quads,
            rings = listOf(
                RingSection(0f, -0.688f, -0.004f, 0.072f, 0.064f, backRegion = AnatomyRegion.UPPER_BACK),
                RingSection(0f, -0.635f, -0.002f, 0.168f, 0.092f, backRegion = AnatomyRegion.UPPER_BACK),
                RingSection(0f, -0.575f, 0.008f, 0.228f, 0.120f, frontRegion = AnatomyRegion.UPPER_CHEST, backRegion = AnatomyRegion.UPPER_BACK),
                RingSection(0f, -0.495f, 0.014f, 0.222f, 0.128f, frontRegion = AnatomyRegion.MID_LOWER_CHEST, backRegion = AnatomyRegion.LATS),
                RingSection(0f, -0.405f, 0.010f, 0.194f, 0.114f, frontRegion = AnatomyRegion.MID_LOWER_CHEST, backRegion = AnatomyRegion.LATS),
                RingSection(0f, -0.325f, 0.008f, 0.168f, 0.102f, frontRegion = AnatomyRegion.CORE, backRegion = AnatomyRegion.LATS),
                RingSection(0f, -0.235f, 0.006f, 0.150f, 0.096f, frontRegion = AnatomyRegion.CORE, backRegion = AnatomyRegion.LOWER_BACK),
                RingSection(0f, -0.145f, 0.004f, 0.148f, 0.098f, frontRegion = AnatomyRegion.CORE, backRegion = AnatomyRegion.LOWER_BACK),
                RingSection(0f, -0.055f, 0.000f, 0.168f, 0.110f, frontRegion = AnatomyRegion.NEUTRAL, backRegion = AnatomyRegion.GLUTES),
                RingSection(0f, 0.032f, -0.006f, 0.172f, 0.114f, frontRegion = AnatomyRegion.NEUTRAL, backRegion = AnatomyRegion.GLUTES),
                RingSection(0f, 0.095f, -0.004f, 0.118f, 0.088f, frontRegion = AnatomyRegion.NEUTRAL, backRegion = AnatomyRegion.GLUTES)
            ),
            segments = 18
        )

        // 4. Sculpted Deltoid Caps (Front/Side Delts + Rear Delts split by posterior angle)
        for (side in listOf(-1f, 1f)) {
            addSculptedEllipsoid(
                out = quads,
                center = Vec3(side * 0.244f, -0.548f, -0.004f),
                rx = 0.072f,
                ry = 0.092f,
                rz = 0.078f,
                region = AnatomyRegion.SHOULDERS,
                backRegionOverride = AnatomyRegion.REAR_DELTS,
                latSegments = 6,
                lonSegments = 10,
                isMusclePlate = true
            )
        }

        // 5. Raised Anatomical Pectoral Plates split cleanly into Upper Chest (clavicular) & Mid/Lower Chest (sternal)
        for (side in listOf(-1f, 1f)) {
            addMusclePatchGrid(
                out = quads,
                region = AnatomyRegion.MID_LOWER_CHEST,
                regionAt = { _, v -> if (v < 0.45f) AnatomyRegion.UPPER_CHEST else AnatomyRegion.MID_LOWER_CHEST },
                uSteps = 5,
                vSteps = 4
            ) { u, v ->
                // u: 0 (sternum) -> 1 (lateral shoulder edge)
                // v: 0 (clavicle top) -> 1 (lower pec sweep)
                val xInner = 0.014f
                val xOuter = 0.194f - 0.016f * v * v
                val x = side * (xInner + (xOuter - xInner) * u)
                val yTop = -0.578f + 0.016f * u
                val yBot = -0.398f - 0.026f * u * u + 0.014f * sin(u * PI.toFloat())
                val y = yTop + (yBot - yTop) * v
                // Volumetric dome bulge outward in +Z
                val bulge = sin(u * PI.toFloat()).pow(0.75f) * sin(v * PI.toFloat()).pow(0.70f)
                val baseZ = 0.114f * cos((abs(x) / 0.24f).coerceIn(0f, 1f) * 1.15f)
                val z = baseZ + 0.024f + 0.032f * bulge
                Vec3(x, y, z)
            }
        }

        // 6. Raised Sculpted Abdominal & Core Plates (3 rows x 2 columns)
        for (side in listOf(-1f, 1f)) {
            val rowRanges = listOf(
                -0.376f to -0.312f,
                -0.302f to -0.236f,
                -0.226f to -0.156f
            )
            rowRanges.forEachIndexed { rowIdx, (y0, y1) ->
                val outerX = 0.092f - rowIdx * 0.008f
                addMusclePatchGrid(
                    out = quads,
                    region = AnatomyRegion.CORE,
                    uSteps = 3,
                    vSteps = 2
                ) { u, v ->
                    val x = side * (0.012f + (outerX - 0.012f) * u)
                    val y = y0 + (y1 - y0) * v
                    val bulge = sin(u * PI.toFloat()) * sin(v * PI.toFloat())
                    val z = 0.098f + 0.014f + 0.018f * bulge
                    Vec3(x, y, z)
                }
            }
        }

        // 7. Raised Posterior Back Anatomy (Traps Diamond + Broad Sculpted Lat Wings — matches reference Back)
        for (side in listOf(-1f, 1f)) {
            // Upper & Mid Trapezius / Rhomboids
            addMusclePatchGrid(
                out = quads,
                region = AnatomyRegion.UPPER_BACK,
                uSteps = 4,
                vSteps = 4,
                flipWinding = true
            ) { u, v ->
                // v: 0 (neck base) -> 1 (mid-back apex)
                val widthAtV = when {
                    v < 0.45f -> 0.055f + (v / 0.45f) * 0.135f
                    else -> 0.190f * (1f - ((v - 0.45f) / 0.55f) * 0.78f)
                }
                val x = side * (0.010f + widthAtV * u)
                val y = -0.680f + v * 0.345f
                val bulge = sin(u * PI.toFloat()).pow(0.8f) * sin(v * PI.toFloat()).pow(0.75f)
                val baseZ = -0.098f * cos((abs(x) / 0.25f).coerceIn(0f, 1f) * 1.1f)
                val z = baseZ - 0.018f - 0.026f * bulge
                Vec3(x, y, z)
            }

            // Sculpted Lat Wings sweeping down to mid-lower thoracic taper
            addMusclePatchGrid(
                out = quads,
                region = AnatomyRegion.LATS,
                uSteps = 4,
                vSteps = 4,
                flipWinding = true
            ) { u, v ->
                // v: 0 (rear armpit / teres major) -> 1 (mid-lower thoracic V-taper)
                val xInner = 0.020f + 0.026f * (1f - v)
                val xOuter = 0.214f * (1f - v * 0.36f)
                val x = side * (xInner + (xOuter - xInner) * u)
                val y = -0.525f + v * 0.265f
                val bulge = sin(u * PI.toFloat()).pow(0.75f) * sin(v * PI.toFloat()).pow(0.7f)
                val baseZ = -0.104f * cos((abs(x) / 0.25f).coerceIn(0f, 1f) * 1.15f)
                val z = baseZ - 0.015f - 0.025f * bulge
                Vec3(x, y, z)
            }

            // Sculpted Lumbar Erector Spinae (Lower Back) twin columns
            addMusclePatchGrid(
                out = quads,
                region = AnatomyRegion.LOWER_BACK,
                uSteps = 3,
                vSteps = 3,
                flipWinding = true
            ) { u, v ->
                val xInner = 0.012f
                val xOuter = 0.118f - 0.012f * v
                val x = side * (xInner + (xOuter - xInner) * u)
                val y = -0.265f + v * 0.185f
                val bulge = sin(u * PI.toFloat()).pow(0.8f) * sin(v * PI.toFloat()).pow(0.75f)
                val baseZ = -0.098f * cos((abs(x) / 0.22f).coerceIn(0f, 1f) * 1.05f)
                val z = baseZ - 0.014f - 0.020f * bulge
                Vec3(x, y, z)
            }

            // Sculpted Posterior Glute Domes
            addSculptedEllipsoid(
                out = quads,
                center = Vec3(side * 0.088f, -0.004f, -0.068f),
                rx = 0.084f,
                ry = 0.108f,
                rz = 0.068f,
                region = AnatomyRegion.GLUTES,
                latSegments = 5,
                lonSegments = 8,
                isMusclePlate = true
            )
        }

        // 8. Athletic Arms (Upper Arm: Biceps front / Triceps rear + Forearms + Relaxed Hands)
        for (side in listOf(-1f, 1f)) {
            addLoftedTube(
                out = quads,
                rings = listOf(
                    RingSection(side * 0.252f, -0.528f, -0.004f, 0.062f, 0.064f, frontRegion = AnatomyRegion.SHOULDERS, backRegion = AnatomyRegion.SHOULDERS, sideRegion = AnatomyRegion.SHOULDERS),
                    RingSection(side * 0.278f, -0.430f, -0.004f, 0.058f, 0.062f, frontRegion = AnatomyRegion.BICEPS, backRegion = AnatomyRegion.TRICEPS, sideRegion = AnatomyRegion.TRICEPS),
                    RingSection(side * 0.302f, -0.335f, -0.006f, 0.055f, 0.058f, frontRegion = AnatomyRegion.BICEPS, backRegion = AnatomyRegion.TRICEPS, sideRegion = AnatomyRegion.BICEPS),
                    RingSection(side * 0.320f, -0.250f, -0.004f, 0.046f, 0.048f, frontRegion = AnatomyRegion.FOREARMS, backRegion = AnatomyRegion.TRICEPS, sideRegion = AnatomyRegion.FOREARMS),
                    RingSection(side * 0.344f, -0.158f, 0.006f, 0.048f, 0.046f, frontRegion = AnatomyRegion.FOREARMS, backRegion = AnatomyRegion.FOREARMS, sideRegion = AnatomyRegion.FOREARMS),
                    RingSection(side * 0.368f, -0.056f, 0.016f, 0.036f, 0.035f, frontRegion = AnatomyRegion.FOREARMS, backRegion = AnatomyRegion.FOREARMS, sideRegion = AnatomyRegion.FOREARMS),
                    RingSection(side * 0.384f, 0.024f, 0.024f, 0.026f, 0.024f, frontRegion = AnatomyRegion.FOREARMS, backRegion = AnatomyRegion.FOREARMS, sideRegion = AnatomyRegion.FOREARMS),
                    // Relaxed Hand
                    RingSection(side * 0.396f, 0.075f, 0.028f, 0.032f, 0.018f),
                    RingSection(side * 0.392f, 0.135f, 0.030f, 0.022f, 0.012f),
                    RingSection(side * 0.382f, 0.154f, 0.028f, 0.008f, 0.006f)
                ),
                segments = 12
            )
        }

        // 9. Athletic Legs (Quads front / Hamstrings rear + Knees + Sculpted Calves + Feet)
        for (side in listOf(-1f, 1f)) {
            addLoftedTube(
                out = quads,
                rings = listOf(
                    RingSection(side * 0.102f, 0.030f, -0.004f, 0.092f, 0.096f, frontRegion = AnatomyRegion.QUADS, backRegion = AnatomyRegion.GLUTES, sideRegion = AnatomyRegion.QUADS),
                    RingSection(side * 0.112f, 0.155f, 0.004f, 0.090f, 0.094f, frontRegion = AnatomyRegion.QUADS, backRegion = AnatomyRegion.HAMSTRINGS, sideRegion = AnatomyRegion.QUADS),
                    RingSection(side * 0.118f, 0.295f, 0.008f, 0.080f, 0.084f, frontRegion = AnatomyRegion.QUADS, backRegion = AnatomyRegion.HAMSTRINGS, sideRegion = AnatomyRegion.QUADS),
                    RingSection(side * 0.118f, 0.420f, 0.006f, 0.064f, 0.066f, frontRegion = AnatomyRegion.QUADS, backRegion = AnatomyRegion.HAMSTRINGS, sideRegion = AnatomyRegion.QUADS),
                    // Knee
                    RingSection(side * 0.116f, 0.495f, 0.004f, 0.054f, 0.056f),
                    // Calf belly (gastrocnemius)
                    RingSection(side * 0.120f, 0.595f, -0.010f, 0.062f, 0.066f, frontRegion = AnatomyRegion.CALVES, backRegion = AnatomyRegion.CALVES, sideRegion = AnatomyRegion.CALVES),
                    RingSection(side * 0.118f, 0.715f, -0.012f, 0.052f, 0.056f, frontRegion = AnatomyRegion.CALVES, backRegion = AnatomyRegion.CALVES, sideRegion = AnatomyRegion.CALVES),
                    RingSection(side * 0.116f, 0.855f, -0.006f, 0.034f, 0.036f),
                    // Foot
                    RingSection(side * 0.122f, 0.922f, 0.024f, 0.036f, 0.064f),
                    RingSection(side * 0.126f, 0.955f, 0.034f, 0.024f, 0.046f)
                ),
                segments = 14
            )
        }

        return quads
    }

    private fun addLoftedTube(
        out: MutableList<Quad3D>,
        rings: List<RingSection>,
        segments: Int
    ) {
        if (rings.size < 2) return
        val twoPi = (2.0 * PI).toFloat()
        for (r in 0 until rings.lastIndex) {
            val a = rings[r]
            val b = rings[r + 1]
            for (s in 0 until segments) {
                val t0 = (s.toFloat() / segments) * twoPi
                val t1 = ((s + 1).toFloat() / segments) * twoPi
                val tMid = (t0 + t1) * 0.5f

                // Angle convention: sin(t) -> X, cos(t) -> +Z (front)
                val p0 = Vec3(a.cx + a.rx * sin(t0), a.y, a.cz + a.rz * cos(t0))
                val p1 = Vec3(a.cx + a.rx * sin(t1), a.y, a.cz + a.rz * cos(t1))
                val p2 = Vec3(b.cx + b.rx * sin(t1), b.y, b.cz + b.rz * cos(t1))
                val p3 = Vec3(b.cx + b.rx * sin(t0), b.y, b.cz + b.rz * cos(t0))

                val cz = cos(tMid)
                val region = when {
                    cz > 0.25f -> if (b.frontRegion != AnatomyRegion.NEUTRAL) b.frontRegion else a.frontRegion
                    cz < -0.25f -> if (b.backRegion != AnatomyRegion.NEUTRAL) b.backRegion else a.backRegion
                    else -> {
                        val sideCandidate = if (b.sideRegion != AnatomyRegion.NEUTRAL) b.sideRegion else a.sideRegion
                        if (sideCandidate != AnatomyRegion.NEUTRAL) sideCandidate
                        else if (cz >= 0f) b.frontRegion else b.backRegion
                    }
                }
                out.add(Quad3D(p0, p1, p2, p3, region = region, isMusclePlate = false))
            }
        }
    }

    private fun addSculptedEllipsoid(
        out: MutableList<Quad3D>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        region: AnatomyRegion,
        backRegionOverride: AnatomyRegion? = null,
        latSegments: Int,
        lonSegments: Int,
        isMusclePlate: Boolean
    ) {
        val pi = PI.toFloat()
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until latSegments) {
            val phi0 = -pi * 0.5f + (i.toFloat() / latSegments) * pi
            val phi1 = -pi * 0.5f + ((i + 1).toFloat() / latSegments) * pi
            for (j in 0 until lonSegments) {
                val th0 = (j.toFloat() / lonSegments) * twoPi
                val th1 = ((j + 1).toFloat() / lonSegments) * twoPi
                val thMid = (th0 + th1) * 0.5f

                fun pt(phi: Float, th: Float): Vec3 {
                    val cp = cos(phi)
                    return Vec3(
                        center.x + rx * cp * sin(th),
                        center.y + ry * sin(phi),
                        center.z + rz * cp * cos(th)
                    )
                }

                val p0 = pt(phi0, th0)
                val p1 = pt(phi0, th1)
                val p2 = pt(phi1, th1)
                val p3 = pt(phi1, th0)
                val faceRegion = if (backRegionOverride != null && cos(thMid) < -0.20f) {
                    backRegionOverride
                } else {
                    region
                }
                out.add(Quad3D(p0, p1, p2, p3, region = faceRegion, isMusclePlate = isMusclePlate))
            }
        }
    }

    private fun addMusclePatchGrid(
        out: MutableList<Quad3D>,
        region: AnatomyRegion,
        uSteps: Int,
        vSteps: Int,
        flipWinding: Boolean = false,
        regionAt: ((uMid: Float, vMid: Float) -> AnatomyRegion)? = null,
        pointAt: (u: Float, v: Float) -> Vec3
    ) {
        for (iu in 0 until uSteps) {
            val u0 = iu.toFloat() / uSteps
            val u1 = (iu + 1).toFloat() / uSteps
            val uMid = (u0 + u1) * 0.5f
            for (iv in 0 until vSteps) {
                val v0 = iv.toFloat() / vSteps
                val v1 = (iv + 1).toFloat() / vSteps
                val vMid = (v0 + v1) * 0.5f
                val a = pointAt(u0, v0)
                val b = pointAt(u1, v0)
                val c = pointAt(u1, v1)
                val d = pointAt(u0, v1)
                val quadRegion = regionAt?.invoke(uMid, vMid) ?: region
                // Ensure outward-facing normal based on sign of X/Z
                val quad = if (flipWinding) {
                    Quad3D(a, d, c, b, region = quadRegion, isMusclePlate = true, seamBias = 0.35f)
                } else {
                    Quad3D(a, b, c, d, region = quadRegion, isMusclePlate = true, seamBias = 0.35f)
                }
                out.add(quad)
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// MUSCLE MAPPING HELPERS
// ═══════════════════════════════════════════════════════════════════════════

fun filterCategoryToRegions(category: String): Set<AnatomyRegion> = when (category.lowercase()) {
    "chest" -> setOf(AnatomyRegion.UPPER_CHEST, AnatomyRegion.MID_LOWER_CHEST, AnatomyRegion.CHEST)
    "back" -> setOf(AnatomyRegion.UPPER_BACK, AnatomyRegion.LATS, AnatomyRegion.LOWER_BACK)
    "shoulders" -> setOf(AnatomyRegion.SHOULDERS, AnatomyRegion.REAR_DELTS)
    "arms" -> setOf(AnatomyRegion.BICEPS, AnatomyRegion.TRICEPS, AnatomyRegion.FOREARMS)
    "legs" -> setOf(AnatomyRegion.QUADS, AnatomyRegion.HAMSTRINGS, AnatomyRegion.GLUTES, AnatomyRegion.CALVES)
    "core" -> setOf(AnatomyRegion.CORE)
    else -> emptySet()
}

fun subRegionsForCategory(category: String): List<AnatomyRegion> = when (category.lowercase()) {
    "chest" -> listOf(AnatomyRegion.UPPER_CHEST, AnatomyRegion.MID_LOWER_CHEST)
    "back" -> listOf(AnatomyRegion.UPPER_BACK, AnatomyRegion.LATS, AnatomyRegion.LOWER_BACK)
    "shoulders" -> listOf(AnatomyRegion.SHOULDERS, AnatomyRegion.REAR_DELTS)
    "arms" -> listOf(AnatomyRegion.BICEPS, AnatomyRegion.TRICEPS, AnatomyRegion.FOREARMS)
    "legs" -> listOf(AnatomyRegion.QUADS, AnatomyRegion.HAMSTRINGS, AnatomyRegion.GLUTES, AnatomyRegion.CALVES)
    "core" -> listOf(AnatomyRegion.CORE)
    else -> emptyList()
}

fun AnatomyRegion.displayLabel(): String = when (this) {
    AnatomyRegion.UPPER_CHEST -> "Upper Chest"
    AnatomyRegion.MID_LOWER_CHEST -> "Mid & Lower Chest"
    AnatomyRegion.CHEST -> "Chest"
    AnatomyRegion.UPPER_BACK -> "Traps & Upper Back"
    AnatomyRegion.LATS -> "Lats"
    AnatomyRegion.LOWER_BACK -> "Lower Back"
    AnatomyRegion.SHOULDERS -> "Front & Side Delts"
    AnatomyRegion.REAR_DELTS -> "Rear Delts"
    AnatomyRegion.BICEPS -> "Biceps"
    AnatomyRegion.TRICEPS -> "Triceps"
    AnatomyRegion.FOREARMS -> "Forearms"
    AnatomyRegion.CORE -> "Core & Abs"
    AnatomyRegion.QUADS -> "Quads"
    AnatomyRegion.HAMSTRINGS -> "Hamstrings"
    AnatomyRegion.GLUTES -> "Glutes"
    AnatomyRegion.CALVES -> "Calves"
    AnatomyRegion.NEUTRAL -> "Full Body"
}

fun AnatomyRegion.parentCategoryLabel(): String = when (this) {
    AnatomyRegion.UPPER_CHEST, AnatomyRegion.MID_LOWER_CHEST, AnatomyRegion.CHEST -> "Chest"
    AnatomyRegion.UPPER_BACK, AnatomyRegion.LATS, AnatomyRegion.LOWER_BACK -> "Back"
    AnatomyRegion.SHOULDERS, AnatomyRegion.REAR_DELTS -> "Shoulders"
    AnatomyRegion.BICEPS, AnatomyRegion.TRICEPS, AnatomyRegion.FOREARMS -> "Arms"
    AnatomyRegion.QUADS, AnatomyRegion.HAMSTRINGS, AnatomyRegion.GLUTES, AnatomyRegion.CALVES -> "Legs"
    AnatomyRegion.CORE -> "Core"
    AnatomyRegion.NEUTRAL -> "All"
}

fun AnatomyRegion.preferredYawDegrees(): Float = when (this) {
    AnatomyRegion.UPPER_BACK,
    AnatomyRegion.LATS,
    AnatomyRegion.LOWER_BACK,
    AnatomyRegion.REAR_DELTS,
    AnatomyRegion.TRICEPS,
    AnatomyRegion.HAMSTRINGS,
    AnatomyRegion.GLUTES,
    AnatomyRegion.CALVES -> 180f
    else -> 0f
}

fun muscleGroupsToRegions(groups: List<MuscleGroup>): Set<AnatomyRegion> = buildSet {
    groups.forEach { g ->
        when (g) {
            MuscleGroup.CHEST -> {
                add(AnatomyRegion.CHEST)
                add(AnatomyRegion.UPPER_CHEST)
                add(AnatomyRegion.MID_LOWER_CHEST)
            }
            MuscleGroup.SHOULDERS -> {
                add(AnatomyRegion.SHOULDERS)
                add(AnatomyRegion.REAR_DELTS)
            }
            MuscleGroup.BICEPS -> {
                add(AnatomyRegion.BICEPS)
                add(AnatomyRegion.FOREARMS)
            }
            MuscleGroup.TRICEPS -> {
                add(AnatomyRegion.TRICEPS)
                add(AnatomyRegion.FOREARMS)
            }
            MuscleGroup.UPPER_BACK -> {
                add(AnatomyRegion.UPPER_BACK)
                add(AnatomyRegion.LOWER_BACK)
            }
            MuscleGroup.LATS -> add(AnatomyRegion.LATS)
            MuscleGroup.CORE -> add(AnatomyRegion.CORE)
            MuscleGroup.QUADS -> add(AnatomyRegion.QUADS)
            MuscleGroup.HAMSTRINGS -> add(AnatomyRegion.HAMSTRINGS)
            MuscleGroup.GLUTES -> add(AnatomyRegion.GLUTES)
            MuscleGroup.CALVES -> add(AnatomyRegion.CALVES)
        }
    }
}

fun defaultYawForCategory(category: String): Float = when (category.lowercase()) {
    "back" -> 180f
    "arms" -> 180f // Posterior view like the reference image showing triceps/forearms clearly
    else -> 0f
}

fun defaultYawForMuscles(primary: List<MuscleGroup>): Float {
    val first = primary.firstOrNull() ?: return 0f
    return if (first.isBackSide) 180f else 0f
}

// ═══════════════════════════════════════════════════════════════════════════
// CORE 3D RENDERER COMPOSABLE
// ═══════════════════════════════════════════════════════════════════════════

private val MatteSlateDeep = com.example.ui.theme.StudioPalette.StageMatteSlateDeep
private val MatteSlateMid = com.example.ui.theme.StudioPalette.StageMatteSlateMid
private val MatteSlateLit = com.example.ui.theme.StudioPalette.StageMatteSlateLit
private val MatteSeamLine = com.example.ui.theme.StudioPalette.StageSeamLine

private val ActiveCrimsonDeep = com.example.ui.theme.StudioPalette.EmberCrimsonDeep
private val ActiveCrimsonCore = com.example.ui.theme.CrimsonAccent
private val ActiveCrimsonHot = com.example.ui.theme.StudioPalette.MannequinCrimsonSoft

private val SecondaryEmberDeep = com.example.ui.theme.StudioPalette.EmberSecondaryDeep
private val SecondaryEmberCore = com.example.ui.theme.StudioPalette.EmberSecondaryCore
private val SecondaryEmberHot = com.example.ui.theme.StudioPalette.EmberSecondaryHot

@Composable
fun Anatomical3DMannequinCanvas(
    primaryRegions: Set<AnatomyRegion>,
    secondaryRegions: Set<AnatomyRegion> = emptySet(),
    yawDegrees: Float = 0f,
    pitchDegrees: Float = 4f,
    activeGlowIntensity: Float = 1f,
    showFloorShadow: Boolean = false,
    showStudioBackdropGlow: Boolean = false,
    onRegionTapped: ((AnatomyRegion) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val quads = remember { Anatomical3DLibraryMesh.fullBodyQuads }
    val hitCache = remember { HitTestFaceCache() }

    val tapModifier = if (onRegionTapped != null) {
        Modifier.pointerInput(onRegionTapped) {
            detectTapGestures { offset ->
                val hit = hitTestProjectedFaces(
                    faces = hitCache.faces,
                    tapX = offset.x,
                    tapY = offset.y,
                    snapRadiusPx = 24f * density
                )
                if (hit != null) {
                    onRegionTapped(hit)
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(tapModifier)) {
        drawSculpted3DMannequin(
            quads = quads,
            primaryRegions = primaryRegions,
            secondaryRegions = secondaryRegions,
            yawDegrees = yawDegrees,
            pitchDegrees = pitchDegrees,
            activeGlowIntensity = activeGlowIntensity,
            showFloorShadow = showFloorShadow,
            showStudioBackdropGlow = showStudioBackdropGlow,
            hitCache = if (onRegionTapped != null) hitCache else null
        )
    }
}

private fun hitTestProjectedFaces(
    faces: List<ProjectedFace>,
    tapX: Float,
    tapY: Float,
    snapRadiusPx: Float
): AnatomyRegion? {
    if (faces.isEmpty()) return null
    // Pass 1: exact front-to-back polygon hit-test (nearest Z first)
    for (i in faces.lastIndex downTo 0) {
        val f = faces[i]
        if (f.region == AnatomyRegion.NEUTRAL) continue
        val minX = min(min(f.x0, f.x1), min(f.x2, f.x3))
        val maxX = max(max(f.x0, f.x1), max(f.x2, f.x3))
        if (tapX < minX || tapX > maxX) continue
        val minY = min(min(f.y0, f.y1), min(f.y2, f.y3))
        val maxY = max(max(f.y0, f.y1), max(f.y2, f.y3))
        if (tapY < minY || tapY > maxY) continue
        if (pointInTriangle(tapX, tapY, f.x0, f.y0, f.x1, f.y1, f.x2, f.y2) ||
            pointInTriangle(tapX, tapY, f.x0, f.y0, f.x2, f.y2, f.x3, f.y3)
        ) {
            return f.region
        }
    }
    // Pass 2: forgiving mobile-finger snap to nearest visible muscle plate centroid within radius
    val maxDistSq = snapRadiusPx * snapRadiusPx
    var bestRegion: AnatomyRegion? = null
    var bestScore = Float.MAX_VALUE
    for (i in faces.lastIndex downTo 0) {
        val f = faces[i]
        if (f.region == AnatomyRegion.NEUTRAL) continue
        val cx = (f.x0 + f.x1 + f.x2 + f.x3) * 0.25f
        val cy = (f.y0 + f.y1 + f.y2 + f.y3) * 0.25f
        val dx = tapX - cx
        val dy = tapY - cy
        val distSq = dx * dx + dy * dy
        if (distSq <= maxDistSq && distSq < bestScore) {
            bestScore = distSq
            bestRegion = f.region
        }
    }
    return bestRegion
}

private fun pointInTriangle(
    px: Float, py: Float,
    ax: Float, ay: Float,
    bx: Float, by: Float,
    cx: Float, cy: Float
): Boolean {
    val d1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
    val d2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
    val d3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
    val hasNeg = (d1 < 0f) || (d2 < 0f) || (d3 < 0f)
    val hasPos = (d1 > 0f) || (d2 > 0f) || (d3 > 0f)
    return !(hasNeg && hasPos)
}

private fun DrawScope.drawSculpted3DMannequin(
    quads: List<Quad3D>,
    primaryRegions: Set<AnatomyRegion>,
    secondaryRegions: Set<AnatomyRegion>,
    yawDegrees: Float,
    pitchDegrees: Float,
    activeGlowIntensity: Float,
    showFloorShadow: Boolean,
    showStudioBackdropGlow: Boolean,
    hitCache: HitTestFaceCache? = null
) {
    val w = size.width
    val h = size.height
    if (w <= 2f || h <= 2f) return

    val cx = w * 0.5f
    val cy = h * 0.505f

    // Fit full height (y in [-0.97..0.96]) cleanly with comfortable padding
    val cameraDist = 4.35f
    val scale = min(h * 0.455f, w * 0.92f) * (cameraDist / 2.25f)

    // Optional studio ambient aura behind active region
    if (showStudioBackdropGlow && primaryRegions.isNotEmpty() && activeGlowIntensity > 0.05f) {
        val focusY = when {
            AnatomyRegion.SHOULDERS in primaryRegions || AnatomyRegion.REAR_DELTS in primaryRegions -> h * 0.28f
            AnatomyRegion.UPPER_CHEST in primaryRegions -> h * 0.31f
            AnatomyRegion.CHEST in primaryRegions || AnatomyRegion.MID_LOWER_CHEST in primaryRegions || AnatomyRegion.UPPER_BACK in primaryRegions || AnatomyRegion.LATS in primaryRegions -> h * 0.35f
            AnatomyRegion.BICEPS in primaryRegions || AnatomyRegion.TRICEPS in primaryRegions || AnatomyRegion.FOREARMS in primaryRegions -> h * 0.40f
            AnatomyRegion.CORE in primaryRegions || AnatomyRegion.LOWER_BACK in primaryRegions -> h * 0.45f
            AnatomyRegion.GLUTES in primaryRegions -> h * 0.53f
            AnatomyRegion.QUADS in primaryRegions || AnatomyRegion.HAMSTRINGS in primaryRegions || AnatomyRegion.CALVES in primaryRegions -> h * 0.70f
            else -> h * 0.45f
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ActiveCrimsonCore.copy(alpha = 0.24f * activeGlowIntensity),
                    ActiveCrimsonCore.copy(alpha = 0.06f * activeGlowIntensity),
                    Color.Transparent
                ),
                center = Offset(cx, focusY),
                radius = min(w, h) * 0.54f
            ),
            radius = min(w, h) * 0.54f,
            center = Offset(cx, focusY)
        )
    }

    // Optional volumetric ground shadow ellipse
    if (showFloorShadow) {
        val shadowY = h * 0.925f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    com.example.ui.theme.PureOledBlack.copy(alpha = 0.78f),
                    com.example.ui.theme.StudioPalette.StageShadowEmber.copy(alpha = 0.26f),
                    Color.Transparent
                ),
                center = Offset(cx, shadowY),
                radius = w * 0.30f
            ),
            topLeft = Offset(cx - w * 0.28f, shadowY - h * 0.038f),
            size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.076f)
        )
    }

    val yawRad = (yawDegrees * PI / 180.0).toFloat()
    val pitchRad = (pitchDegrees * PI / 180.0).toFloat()
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)

    fun rotate(v: Vec3): Vec3 {
        // Rotate around Y (yaw)
        val x1 = v.x * cosY + v.z * sinY
        val z1 = -v.x * sinY + v.z * cosY
        // Rotate around X (pitch)
        val y2 = v.y * cosP - z1 * sinP
        val z2 = v.y * sinP + z1 * cosP
        return Vec3(x1, y2, z2)
    }

    // 3-point studio lights (camera looks down -Z from +Z)
    val keyLight = Vec3(-0.38f, -0.52f, 0.76f).normalized()
    val fillLight = Vec3(0.68f, -0.10f, 0.48f).normalized()
    val viewDir = Vec3(0f, 0f, 1f)
    val halfVec = (keyLight + viewDir).normalized()

    val projected = ArrayList<ProjectedFace>(quads.size / 2)

    for (q in quads) {
        val r0 = rotate(q.p0)
        val r1 = rotate(q.p1)
        val r2 = rotate(q.p2)
        val r3 = rotate(q.p3)

        val e1 = r1 - r0
        val e2 = r3 - r0
        var n = e1.cross(e2).normalized()

        // Ensure outward normal points toward viewer for visible front-facing surfaces
        val faceCenter = (r0 + r1 + r2 + r3) * 0.25f
        val toCamera = Vec3(-faceCenter.x, -faceCenter.y, cameraDist - faceCenter.z).normalized()
        val facing = n.dot(toCamera)
        if (!q.isMusclePlate && facing < -0.04f) continue
        if (q.isMusclePlate) {
            // Muscle plates are single-sided shells; cull when facing away from camera
            val radialOut = Vec3(faceCenter.x * 0.35f, 0f, faceCenter.z).normalized()
            if (n.dot(radialOut) < 0f) n = n * -1f
            if (n.dot(toCamera) < 0.04f) continue
        } else if (facing < 0f) {
            n = n * -1f
        }

        // Studio lighting intensity
        val diffKey = max(0f, n.dot(keyLight))
        val diffFill = max(0f, n.dot(fillLight))
        val rim = (1f - max(0f, n.dot(toCamera))).pow(2.4f)
        val spec = max(0f, n.dot(halfVec)).pow(18f)
        val light = (0.20f + 0.62f * diffKey + 0.20f * diffFill + 0.14f * rim).coerceIn(0f, 1.15f)

        val isPrimary = q.region != AnatomyRegion.NEUTRAL && q.region in primaryRegions
        val isSecondary = !isPrimary && q.region != AnatomyRegion.NEUTRAL && q.region in secondaryRegions

        val shadedColor = when {
            isPrimary -> {
                val base = if (light < 0.58f) {
                    lerp(ActiveCrimsonDeep, ActiveCrimsonCore, (light / 0.58f).coerceIn(0f, 1f))
                } else {
                    lerp(ActiveCrimsonCore, ActiveCrimsonHot, ((light - 0.58f) / 0.57f).coerceIn(0f, 1f))
                }
                val glowBoost = lerp(MatteSlateMid, base, activeGlowIntensity.coerceIn(0.35f, 1f))
                if (spec > 0.04f) lerp(glowBoost, com.example.ui.theme.StudioPalette.EmberSpecularPeak, (spec * 0.55f).coerceIn(0f, 0.55f))
                else glowBoost
            }
            isSecondary -> {
                val base = if (light < 0.58f) {
                    lerp(SecondaryEmberDeep, SecondaryEmberCore, (light / 0.58f).coerceIn(0f, 1f))
                } else {
                    lerp(SecondaryEmberCore, SecondaryEmberHot, ((light - 0.58f) / 0.57f).coerceIn(0f, 1f))
                }
                if (spec > 0.05f) lerp(base, com.example.ui.theme.StudioPalette.EmberSpecularSoft, (spec * 0.32f).coerceIn(0f, 0.32f)) else base
            }
            else -> {
                val base = if (light < 0.56f) {
                    lerp(MatteSlateDeep, MatteSlateMid, (light / 0.56f).coerceIn(0f, 1f))
                } else {
                    lerp(MatteSlateMid, MatteSlateLit, ((light - 0.56f) / 0.59f).coerceIn(0f, 1f))
                }
                if (spec > 0.05f) lerp(base, com.example.ui.theme.StudioPalette.StageSpecSlate, (spec * 0.34f).coerceIn(0f, 0.34f)) else base
            }
        }

        // Perspective projection
        fun projX(v: Vec3) = cx + (v.x / (cameraDist - v.z)) * scale
        fun projY(v: Vec3) = cy + (v.y / (cameraDist - v.z)) * scale

        val zBias = if (q.isMusclePlate) 0.022f else 0f
        val avgDepth = faceCenter.z + zBias

        // Subtle anatomical seam highlight on muscle plates & crisp anti-crack hairline fill
        val seamColor = when {
            q.isMusclePlate && isPrimary -> ActiveCrimsonDeep.copy(alpha = 0.28f)
            q.isMusclePlate -> MatteSeamLine.copy(alpha = 0.22f)
            else -> shadedColor
        }
        val seamWidth = if (q.isMusclePlate) 0.85f else 0.75f

        projected.add(
            ProjectedFace(
                x0 = projX(r0), y0 = projY(r0),
                x1 = projX(r1), y1 = projY(r1),
                x2 = projX(r2), y2 = projY(r2),
                x3 = projX(r3), y3 = projY(r3),
                depth = avgDepth,
                region = q.region,
                fillColor = shadedColor,
                seamColor = seamColor,
                seamWidth = seamWidth
            )
        )
    }

    // Painter's algorithm: farthest Z drawn first, nearest Z drawn on top
    projected.sortBy { it.depth }
    hitCache?.faces = projected

    val path = Path()
    for (f in projected) {
        path.reset()
        path.moveTo(f.x0, f.y0)
        path.lineTo(f.x1, f.y1)
        path.lineTo(f.x2, f.y2)
        path.lineTo(f.x3, f.y3)
        path.close()
        drawPath(path = path, color = f.fillColor, style = Fill)
        if (f.seamColor != null) {
            drawPath(
                path = path,
                color = f.seamColor,
                style = Stroke(width = f.seamWidth, join = StrokeJoin.Round)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// INTERACTIVE 360° ROTATABLE 3D ANATOMY STUDIO VIEWER
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun Interactive3DAnatomyViewer(
    primaryRegions: Set<AnatomyRegion>,
    secondaryRegions: Set<AnatomyRegion> = emptySet(),
    targetYawDegrees: Float = 0f,
    titleBadge: String? = null,
    secondaryLegend: String? = null,
    compactControls: Boolean = false,
    onRegionTapped: ((AnatomyRegion) -> Unit)? = null,
    activeSelectionLabel: String? = null,
    onClearSelection: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalVeeryaHaptics.current
    val scope = rememberCoroutineScope()

    val yawAnim = remember { Animatable(targetYawDegrees) }
    val pitchAnim = remember { Animatable(5f) }
    var activePreset by remember(targetYawDegrees) {
        mutableStateOf(
            when {
                abs(targetYawDegrees - 180f) < 25f -> "Back"
                abs(targetYawDegrees) < 25f -> "Front"
                else -> "3/4"
            }
        )
    }

    LaunchedEffect(targetYawDegrees) {
        yawAnim.animateTo(
            targetValue = targetYawDegrees,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    val stageShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(stageShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        com.example.ui.theme.StudioPalette.StageSurfaceAlt,
                        com.example.ui.theme.StudioPalette.StageBackdrop,
                        com.example.ui.theme.StudioPalette.StageElevatedCool
                    )
                )
            )
            .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderStage), stageShape)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        yawAnim.snapTo((yawAnim.value + dragAmount.x * 0.72f) % 360f)
                        pitchAnim.snapTo((pitchAnim.value - dragAmount.y * 0.22f).coerceIn(-22f, 24f))
                    }
                    activePreset = "Free"
                }
            }
            .testTag("interactive_3d_anatomy_viewer")
    ) {
        // Subtle radial studio spotlight floor & horizon ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val floorY = size.height * 0.90f
            drawOval(
                color = com.example.ui.theme.StudioPalette.StageRingSlate.copy(alpha = 0.40f),
                topLeft = Offset(cx - size.width * 0.30f, floorY - 12f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.60f, 24f),
                style = Stroke(width = 1.2f)
            )
            drawOval(
                color = ActiveCrimsonCore.copy(alpha = 0.16f),
                topLeft = Offset(cx - size.width * 0.19f, floorY - 7f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.38f, 14f),
                style = Stroke(width = 1f)
            )
        }

        // The Real 3D Mannequin with optional direct sub-muscle tap hit-testing
        Anatomical3DMannequinCanvas(
            primaryRegions = primaryRegions,
            secondaryRegions = secondaryRegions,
            yawDegrees = yawAnim.value,
            pitchDegrees = pitchAnim.value,
            activeGlowIntensity = 1f,
            showFloorShadow = true,
            showStudioBackdropGlow = true,
            onRegionTapped = if (onRegionTapped != null) {
                { tapped ->
                    haptics.select()
                    onRegionTapped(tapped)
                }
            } else null,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp, bottom = if (compactControls) 34.dp else 44.dp)
        )

        // Top-Left 360° Drag / Tap Muscle Hint Pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(com.example.ui.theme.StudioPalette.StageOverlayPill)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderPill), RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (onRegionTapped != null) Icons.Filled.TouchApp else Icons.Filled.Refresh,
                contentDescription = if (onRegionTapped != null) "Tap a sub-muscle or drag to spin" else "Drag to rotate 3D model",
                tint = ActiveCrimsonCore,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = titleBadge ?: if (onRegionTapped != null) "Tap Muscle · Drag to Spin" else "3D · Drag to Spin",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = com.example.ui.theme.StudioPalette.TextSilver
            )
        }

        // Top-Right Active Sub-Muscle Target Chip (when tappable) OR Primary/Secondary Legend
        if (activeSelectionLabel != null && onClearSelection != null) {
            Surface(
                onClick = {
                    haptics.tap()
                    onClearSelection()
                },
                shape = RoundedCornerShape(999.dp),
                color = ActiveCrimsonCore.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, ActiveCrimsonCore.copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .testTag("anatomy_3d_clear_submuscle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = activeSelectionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.ObsidianForeground
                    )
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear sub-muscle filter",
                        tint = com.example.ui.theme.ObsidianForeground,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        } else if (secondaryLegend != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(com.example.ui.theme.StudioPalette.StageOverlayPill)
                    .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderPill), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ActiveCrimsonCore)
                    )
                    Text(
                        text = "Primary",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.ObsidianForeground
                    )
                }
                if (secondaryRegions.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SecondaryEmberCore)
                        )
                        Text(
                            text = secondaryLegend,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = com.example.ui.theme.StudioPalette.TextMutedSoft
                        )
                    }
                }
            }
        }

        // Bottom Camera Angle Presets (Front · 3/4 · Back)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(com.example.ui.theme.StudioPalette.StagePillScrim)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderPill), RoundedCornerShape(999.dp))
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "Front" to 0f,
                "3/4" to 38f,
                "Back" to 180f
            ).forEach { (label, deg) ->
                val chosen = activePreset == label
                Surface(
                    onClick = {
                        haptics.select()
                        activePreset = label
                        scope.launch {
                            yawAnim.animateTo(
                                targetValue = deg,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                            pitchAnim.animateTo(5f, spring(stiffness = Spring.StiffnessLow))
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) ActiveCrimsonCore else Color.Transparent,
                    modifier = Modifier.testTag("anatomy_3d_cam_${label.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                        color = if (chosen) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedSoft,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}
