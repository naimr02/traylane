package com.naimr02.traylane.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// Material 3 Expressive 10-step corner radius scale (dp).
val ExpressiveCornerScale: List<Dp> = listOf(
    4.dp, 8.dp, 12.dp, 16.dp, 20.dp, 24.dp, 28.dp, 32.dp, 36.dp, 48.dp,
)

/** Named steps of [ExpressiveCornerScale] so call sites never hardcode a radius. */
@Immutable
data class ExpressiveCorners(
    val shape4: Shape = RoundedCornerShape(ExpressiveCornerScale[0]),
    val shape8: Shape = RoundedCornerShape(ExpressiveCornerScale[1]),
    val shape12: Shape = RoundedCornerShape(ExpressiveCornerScale[2]),
    val shape16: Shape = RoundedCornerShape(ExpressiveCornerScale[3]),
    val shape20: Shape = RoundedCornerShape(ExpressiveCornerScale[4]),
    val shape24: Shape = RoundedCornerShape(ExpressiveCornerScale[5]),
    val shape28: Shape = RoundedCornerShape(ExpressiveCornerScale[6]),
    val shape32: Shape = RoundedCornerShape(ExpressiveCornerScale[7]),
    val shape36: Shape = RoundedCornerShape(ExpressiveCornerScale[8]),
    val shape48: Shape = RoundedCornerShape(ExpressiveCornerScale[9]),
    val scale: List<Dp> = ExpressiveCornerScale,
)

val LocalExpressiveCorners = staticCompositionLocalOf { ExpressiveCorners() }

// Material 3 Expressive Shape System:
// Varied, purposeful corner radii across containers, cards, inputs, connected groups, cookies, and pills.
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(ExpressiveCornerScale[1]),
    small = RoundedCornerShape(ExpressiveCornerScale[2]),
    medium = RoundedCornerShape(ExpressiveCornerScale[3]),
    large = RoundedCornerShape(ExpressiveCornerScale[6]),
    extraLarge = RoundedCornerShape(ExpressiveCornerScale[8]),
)

/**
 * Material 3 Expressive scalloped / cookie shape for animated colour swatches whose wave depth
 * changes per-frame. Static badges use the stock MaterialShapes polygons below instead.
 */
class ScallopedCookieShape(
    private val lobes: Int = 8,
    private val waveDepthFraction: Float = 0.085f,
) : Shape {
    private val steps = lobes * 8
    private val unitX = FloatArray(steps + 1)
    private val unitY = FloatArray(steps + 1)
    private var cachedSize: Size = Size.Unspecified
    private var cachedOutline: Outline? = null

    init {
        val baseFraction = 1f - waveDepthFraction
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseFraction + waveDepthFraction * cos(lobes * theta).toFloat()
            unitX[i] = r * cos(theta).toFloat()
            unitY[i] = r * sin(theta).toFloat()
        }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val existing = cachedOutline
        if (existing != null && cachedSize == size) {
            return existing
        }
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxRadius = min(cx, cy)

        path.moveTo(cx + maxRadius * unitX[0], cy + maxRadius * unitY[0])
        for (i in 1..steps) {
            path.lineTo(cx + maxRadius * unitX[i], cy + maxRadius * unitY[i])
        }
        path.close()
        return Outline.Generic(path).also {
            cachedSize = size
            cachedOutline = it
        }
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is ScallopedCookieShape && lobes == other.lobes && waveDepthFraction == other.waveDepthFraction)

    override fun hashCode(): Int = 31 * lobes + waveDepthFraction.hashCode()
}

/**
 * Smoothly morphs between a multi-petal scalloped cookie ([progress] = 0f)
 * and a rounded squircle ([progress] = 1f) using precomputed unit-circle lookup tables.
 */
class MorphingCookieToSquircleShape(
    private val progress: Float,
    private val lobes: Int = 12,
    private val waveDepthFraction: Float = 0.075f,
    private val squircleExponent: Double = 3.3,
) : Shape {
    private class MorphLut(
        lobes: Int,
        waveDepthFraction: Float,
        squircleExponent: Double,
    ) {
        val steps = lobes * 8
        val cosLut = FloatArray(steps + 1)
        val sinLut = FloatArray(steps + 1)
        val cookieScale = FloatArray(steps + 1)
        val squircleDelta = FloatArray(steps + 1)

        init {
            val baseCookie = 1f - waveDepthFraction
            for (i in 0..steps) {
                val theta = (2.0 * PI * i) / steps
                val cosT = cos(theta)
                val sinT = sin(theta)
                cosLut[i] = cosT.toFloat()
                sinLut[i] = sinT.toFloat()

                val cookie = baseCookie + waveDepthFraction * cos(lobes * theta).toFloat()
                val norm = (abs(cosT).pow(squircleExponent) + abs(sinT).pow(squircleExponent))
                    .pow(1.0 / squircleExponent)
                    .toFloat()
                    .coerceAtLeast(0.0001f)
                val squircle = 1f / norm

                cookieScale[i] = cookie
                squircleDelta[i] = squircle - cookie
            }
        }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        buildMorphPath(
            path = path,
            size = size,
            progress = progress,
            lobes = lobes,
            waveDepthFraction = waveDepthFraction,
            squircleExponent = squircleExponent,
        )
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        this === other || (
            other is MorphingCookieToSquircleShape &&
                progress == other.progress &&
                lobes == other.lobes &&
                waveDepthFraction == other.waveDepthFraction &&
                squircleExponent == other.squircleExponent
            )

    override fun hashCode(): Int {
        var result = progress.hashCode()
        result = 31 * result + lobes
        result = 31 * result + waveDepthFraction.hashCode()
        result = 31 * result + squircleExponent.hashCode()
        return result
    }

    companion object {
        private val lutCache = HashMap<String, MorphLut>(4)

        fun buildMorphPath(
            path: Path,
            size: Size,
            progress: Float,
            lobes: Int = 12,
            waveDepthFraction: Float = 0.075f,
            squircleExponent: Double = 3.3,
        ) {
            val lut = getOrCreateLut(lobes, waveDepthFraction, squircleExponent)
            val clamped = progress.coerceIn(0f, 1f)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxRadius = min(cx, cy)

            path.rewind()
            val r0 = maxRadius * (lut.cookieScale[0] + lut.squircleDelta[0] * clamped)
            path.moveTo(cx + r0 * lut.cosLut[0], cy + r0 * lut.sinLut[0])
            for (i in 1..lut.steps) {
                val r = maxRadius * (lut.cookieScale[i] + lut.squircleDelta[i] * clamped)
                path.lineTo(cx + r * lut.cosLut[i], cy + r * lut.sinLut[i])
            }
            path.close()
        }

        private fun getOrCreateLut(
            lobes: Int,
            waveDepthFraction: Float,
            squircleExponent: Double,
        ): MorphLut {
            val key = "$lobes|$waveDepthFraction|$squircleExponent"
            return synchronized(lutCache) {
                lutCache.getOrPut(key) {
                    MorphLut(lobes, waveDepthFraction, squircleExponent)
                }
            }
        }
    }
}

/**
 * Material 3 Expressive stock badge polygons. These replace the hand-rolled scalloped path for
 * static (non-morphing) badges; the animated [MorphingCookieToSquircleShape] LUT is untouched.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun doneCookieBadgeShape(): Shape = MaterialShapes.Cookie9Sided.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun cloverBadgeShape(): Shape = MaterialShapes.Clover4Leaf.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun hubBadgeShape(): Shape = MaterialShapes.Cookie12Sided.toShape()

@Immutable
data class KanbanShapes(
    // Large organic 28dp container for Kanban columns
    val columnContainer: Shape = RoundedCornerShape(24.dp),
    // High-contrast 16dp task cards
    val taskCardDefault: Shape = RoundedCornerShape(16.dp),
    // Active / recently moved task card morphs to a much fuller 28dp corner (12dp delta)
    val taskCardEmphasized: Shape = RoundedCornerShape(28.dp),
    // Settings & Manage Columns grouped tonal cards
    val sectionCard: Shape = RoundedCornerShape(24.dp),
    // Segmented settings row grouping (top / middle / bottom of a group)
    val segmentedTop: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
    val segmentedMiddle: Shape = RoundedCornerShape(6.dp),
    val segmentedBottom: Shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
    // Distinct squircle for primary action buttons
    val primaryFab: Shape = RoundedCornerShape(20.dp),
    // Filled tonal borderless text fields
    val textField: Shape = RoundedCornerShape(18.dp),
    // Full pill for status badges, priority pills, tags, and counters
    val priorityBadge: Shape = CircleShape,
    val tagPill: Shape = CircleShape,
    // Expressive top-rounded modal bottom sheet
    val modalSheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    // Focused hero moment toast/banner
    val heroBanner: Shape = RoundedCornerShape(24.dp),
    // Bottom-anchored expressive toast container
    val toastContainer: Shape = RoundedCornerShape(24.dp),
    // Search bar full stadium pill
    val searchBar: Shape = CircleShape,
    // Quick action icon button
    val quickActionButton: Shape = CircleShape,
    // Connected button group radii
    val connectedOuterRadius: Dp = 24.dp,
    val connectedInnerRadius: Dp = 12.dp,
    val connectedSelectedRadius: Dp = 36.dp,
    // The 10-step M3E corner scale every new surface should pick from
    val corners: ExpressiveCorners = ExpressiveCorners(),
)

val LocalKanbanShapes = staticCompositionLocalOf { KanbanShapes() }
