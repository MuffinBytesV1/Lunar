package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ultra-realistic festive interactive ice overlay for Lunar's chat composer bar.
 * - Layered frosted ice with subsurface depth, Fresnel glass reflections, branching cracks,
 *   drifting cold mist wisps, diamond specular glints, sculpted snow drifts & multi-faceted icicles.
 * - 5 chunkier, dark-outlined 16-bit pixelated winter humans roaming ALL OVER the entire ice bar
 *   (2 figure-eight skaters leaving carve trails & snow spray, 2 walking/kneeling fork diggers
 *   chipping dents & flying pixel shards, and 1 golden-scarf walker with cold breath puffs).
 * - Multi-faceted tumbling ice shards with frost trails & shatter sparks dropping 3s after freezing.
 * - Pure non-blocking Canvas so taps pass straight through to the text field and slowly melt the ice.
 */
@Composable
fun IcyComposerOverlay(
    iceProgress: Float,
    shardsActive: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val shardsAlpha by animateFloatAsState(
        targetValue = if (shardsActive && iceProgress > 0.30f) 1f else 0f,
        animationSpec = tween(durationMillis = if (shardsActive) 350 else 700),
        label = "iceShardsAlpha",
    )

    if (iceProgress <= 0.01f && shardsAlpha <= 0.01f) return

    val infinite = rememberInfiniteTransition(label = "icyComposerAnim")
    val roamTick by if (reducedMotion) {
        animateFloatAsState(targetValue = 0.22f, label = "staticRoamTick")
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "iceRoamTick",
        )
    }
    val animTick by if (reducedMotion) {
        animateFloatAsState(targetValue = 0.25f, label = "staticIceTick")
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "iceTick",
        )
    }
    val fastTick by if (reducedMotion) {
        animateFloatAsState(targetValue = 0.3f, label = "staticFastIce")
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "iceFastTick",
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = 30.dp.toPx()
        val p = iceProgress.coerceIn(0f, 1f)
        val px = 2.75.dp.toPx()
        val tau = (2.0 * PI).toFloat()

        if (p > 0.01f) {
            // 1. Multi-layered translucent glacier ice shell with subsurface depth
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0xFFEAFBFF).copy(alpha = 0.44f * p),
                    0.26f to Color(0xFF9EE8FF).copy(alpha = 0.25f * p),
                    0.62f to Color(0xFF4CA8D8).copy(alpha = 0.26f * p),
                    1.00f to Color(0xFF1D6296).copy(alpha = 0.38f * p),
                ),
                cornerRadius = CornerRadius(corner, corner),
            )

            // Subtle internal crystalline facet triangles for glassy thickness
            drawIceFacets(w, h, p)

            // Sweeping dual diagonal Fresnel glass reflections
            val sweepX1 = w * ((animTick * 1.55f) % 1.55f - 0.28f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFE6FAFF).copy(alpha = 0.24f * p),
                        Color.White.copy(alpha = 0.40f * p),
                        Color(0xFF8BE2FF).copy(alpha = 0.16f * p),
                        Color.Transparent,
                    ),
                    start = Offset(sweepX1 - 56.dp.toPx(), 0f),
                    end = Offset(sweepX1 + 56.dp.toPx(), h),
                ),
                cornerRadius = CornerRadius(corner, corner),
            )
            val sweepX2 = w * (((animTick + 0.52f) * 1.3f) % 1.5f - 0.25f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.18f * p),
                        Color.Transparent,
                    ),
                    start = Offset(sweepX2 - 22.dp.toPx(), 0f),
                    end = Offset(sweepX2 + 22.dp.toPx(), h),
                ),
                cornerRadius = CornerRadius(corner, corner),
            )

            // Soft inner rime frost glow hugging top and bottom edges
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.52f * p),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.00f to Color(0xFFBCEEFF).copy(alpha = 0.42f * p),
                ),
                cornerRadius = CornerRadius(corner, corner),
            )

            // Crisp glowing frosted ice border rim (outer highlight + thin cyan refraction bevel)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.92f * p),
                        Color(0xFF67D5FF).copy(alpha = 0.85f * p),
                        Color(0xFFE8FAFF).copy(alpha = 0.94f * p),
                        Color(0xFF4FC3F7).copy(alpha = 0.82f * p),
                    )
                ),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 2.6.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFD6F7FF).copy(alpha = 0.48f * p),
                topLeft = Offset(2.5.dp.toPx(), 2.5.dp.toPx()),
                size = Size((w - 5.dp.toPx()).coerceAtLeast(1f), (h - 5.dp.toPx()).coerceAtLeast(1f)),
                cornerRadius = CornerRadius((corner - 2.5.dp.toPx()).coerceAtLeast(0f), (corner - 2.5.dp.toPx()).coerceAtLeast(0f)),
                style = Stroke(width = 1.dp.toPx()),
            )

            // 2. Jagged branching ice fractures with white ridge + dark shadow edge
            drawRealisticIceCracks(w, h, p)

            // 3. Drifting cold frost mist wisps gliding smoothly over the surface
            for (m in 0 until 5) {
                val mx = w * (((roamTick * (0.8f + (m % 2) * 0.3f) + m * 0.21f) % 1.24f) - 0.12f)
                val my = h * (0.18f + (m % 3) * 0.28f) + sin(animTick * tau + m * 1.4f) * 3.dp.toPx()
                val mw = (26f + (m % 3) * 14f).dp.toPx()
                val ma = (0.18f + 0.08f * sin(animTick * tau * 2f + m)) * p
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFEBFBFF).copy(alpha = ma), Color.Transparent),
                        center = Offset(mx, my),
                        radius = mw,
                    ),
                    topLeft = Offset(mx - mw, my - mw * 0.30f),
                    size = Size(mw * 2f, mw * 0.60f),
                )
            }

            // 4. Sculpted layered snow bank ridge along the top rim
            drawSnowDrifts(w, p)

            // 5. Sparkling diamond specular glints twinkling on the frozen crust
            val glintCount = 14
            for (g in 0 until glintCount) {
                val gx = w * (0.06f + (((g * 53 + 17) % 97) / 97f) * 0.88f)
                val gy = h * (0.06f + (((g * 31 + 13) % 83) / 83f) * 0.86f)
                val tw = ((sin(animTick * tau * 3f + g * 1.7f) + 1f) / 2f)
                val ga = (tw * tw * 0.92f * p).coerceIn(0f, 1f)
                if (ga > 0.22f) {
                    val gr = (1.6f + (g % 3) * 1.1f).dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = ga),
                        start = Offset(gx - gr * 1.8f, gy),
                        end = Offset(gx + gr * 1.8f, gy),
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFFD9F7FF).copy(alpha = ga),
                        start = Offset(gx, gy - gr * 1.8f),
                        end = Offset(gx, gy + gr * 1.8f),
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = Color.White.copy(alpha = ga), radius = gr * 0.48f, center = Offset(gx, gy))
                }
            }

            // 6. Glossy multi-faceted hanging icicles underneath the bar edge
            drawMultiFacetIcicles(w, h, p, animTick, tau)

            // 7. Faint carved skate loops & fork dents so the ice feels lived-in
            drawLingeringCarveMarks(w, h, p)

            // 8. 5 CHUNKIER OUTLINED 16-BIT PIXELATED WINTER HUMANS ROAMING ALL OVER THE ICE!
            // Sort by footY so humans closer to the bottom draw naturally in front of humans further up.
            val skaters = buildList {
                // Skater 1: Red beanie, teal parka, golden striped scarf — wide figure-eight across whole bar
                val t1 = roamTick * tau * 2f
                val s1x = w * (0.50f + 0.41f * sin(t1))
                val s1y = h * (0.36f + 0.34f * sin(t1 * 2f))
                val s1Dir = if (cos(t1) >= 0f) 1f else -1f
                add(
                    HumanDrawCall(s1y) {
                        val depth = 0.86f + (s1y / h.coerceAtLeast(1f)) * 0.24f
                        val lpx = px * depth
                        drawCarveTrail(
                            headX = s1x,
                            headY = s1y,
                            dir = s1Dir,
                            tick = t1,
                            trailLen = 30.dp.toPx(),
                            alpha = p,
                        )
                        drawPixelSkater(
                            footX = s1x,
                            footY = s1y,
                            px = lpx,
                            dir = s1Dir,
                            hatColor = Color(0xFFE53935),
                            coatColor = Color(0xFF00ACC1),
                            scarfA = Color(0xFFFFD54F),
                            scarfB = Color(0xFFFF7043),
                            pantsColor = Color(0xFF1A2942),
                            stride = fastTick,
                            blink = sin(animTick * tau * 0.9f + 0.5f) > 0.95f,
                            alpha = p,
                        )
                    }
                )

                // Skater 2: Royal blue beanie, crimson coat, mint-white striped scarf — sweeping oval
                val t2 = roamTick * tau * 2f + 2.35f
                val s2x = w * (0.50f + 0.42f * cos(t2))
                val s2y = h * (0.34f + 0.32f * sin(t2 * 1.5f + 0.6f))
                val s2Dir = if (-sin(t2) >= 0f) 1f else -1f
                add(
                    HumanDrawCall(s2y) {
                        val depth = 0.86f + (s2y / h.coerceAtLeast(1f)) * 0.24f
                        val lpx = px * depth
                        drawCarveTrail(
                            headX = s2x,
                            headY = s2y,
                            dir = s2Dir,
                            tick = t2,
                            trailLen = 28.dp.toPx(),
                            alpha = p,
                        )
                        drawPixelSkater(
                            footX = s2x,
                            footY = s2y,
                            px = lpx,
                            dir = s2Dir,
                            hatColor = Color(0xFF2979FF),
                            coatColor = Color(0xFFD81B60),
                            scarfA = Color.White,
                            scarfB = Color(0xFF80DEEA),
                            pantsColor = Color(0xFF263238),
                            stride = (fastTick + 0.45f) % 1f,
                            blink = sin(animTick * tau * 1.1f + 2.1f) > 0.95f,
                            alpha = p,
                        )
                    }
                )

                // Fork Digger 1: Walks between 3 spots across left-to-center ice, stops, kneels & slams silver fork!
                val d1 = computeDiggerState(
                    phase = (roamTick * 2f) % 1f,
                    spots = listOf(Offset(0.16f, 0.24f), Offset(0.36f, 0.72f), Offset(0.54f, 0.14f)),
                    w = w,
                    h = h,
                )
                add(
                    HumanDrawCall(d1.pos.y) {
                        val depth = 0.86f + (d1.pos.y / h.coerceAtLeast(1f)) * 0.24f
                        drawPixelForkDigger(
                            footX = d1.pos.x,
                            footY = d1.pos.y,
                            px = px * depth,
                            facing = d1.facing,
                            isWalking = d1.isWalking,
                            walkCycle = fastTick,
                            pokePhase = fastTick,
                            hatColor = Color(0xFF00C853),
                            coatColor = Color(0xFFFF7043),
                            scarfA = Color(0xFFFFF59D),
                            scarfB = Color(0xFF2E7D32),
                            blink = sin(animTick * tau * 0.8f + 1.2f) > 0.96f,
                            alpha = p,
                        )
                    }
                )

                // Fork Digger 2: Walks between 3 spots across right-to-center ice, kneels & digs!
                val d2 = computeDiggerState(
                    phase = (roamTick * 2f + 0.5f) % 1f,
                    spots = listOf(Offset(0.84f, 0.30f), Offset(0.65f, 0.76f), Offset(0.46f, 0.20f)),
                    w = w,
                    h = h,
                )
                add(
                    HumanDrawCall(d2.pos.y) {
                        val depth = 0.86f + (d2.pos.y / h.coerceAtLeast(1f)) * 0.24f
                        drawPixelForkDigger(
                            footX = d2.pos.x,
                            footY = d2.pos.y,
                            px = px * depth,
                            facing = d2.facing,
                            isWalking = d2.isWalking,
                            walkCycle = (fastTick + 0.3f) % 1f,
                            pokePhase = (fastTick + 0.52f) % 1f,
                            hatColor = Color(0xFF9C27B0),
                            coatColor = Color(0xFFEC407A),
                            scarfA = Color(0xFFB3E5FC),
                            scarfB = Color(0xFF4A148C),
                            blink = sin(animTick * tau * 1.0f + 3.4f) > 0.96f,
                            alpha = p,
                        )
                    }
                )

                // Golden-Scarf Walker: Waddles cheerfully across the FULL WIDTH (0.06..0.94) puffing cold breath!
                val wPhase = (roamTick * 2f) % 2f
                val wNorm = if (wPhase <= 1f) wPhase else 2f - wPhase
                val wDir = if (wPhase <= 1f) 1f else -1f
                val wx = w * (0.06f + wNorm * 0.88f)
                val wy = h * (0.12f + 0.06f * sin(wPhase * PI * 3.0).toFloat())
                add(
                    HumanDrawCall(wy) {
                        val depth = 0.88f + (wy / h.coerceAtLeast(1f)) * 0.22f
                        drawPixelWalker(
                            footX = wx,
                            footY = wy,
                            px = px * depth,
                            dir = wDir,
                            stride = fastTick,
                            breathPhase = (animTick * 2f) % 1f,
                            blink = sin(animTick * tau * 0.7f + 4.2f) > 0.95f,
                            alpha = p,
                        )
                    }
                )
            }

            skaters.sortedBy { it.sortY }.forEach { it.draw() }
        }

        // 9. Multi-faceted tumbling dropping ice shards with frost mist trails & shatter bursts (3s after freeze!)
        if (shardsAlpha > 0.01f) {
            drawDroppingIceShards(w, h, animTick, shardsAlpha)
        }
    }
}

private class HumanDrawCall(val sortY: Float, val draw: () -> Unit)

private data class DiggerState(
    val pos: Offset,
    val facing: Float,
    val isWalking: Boolean,
)

private fun computeDiggerState(
    phase: Float,
    spots: List<Offset>,
    w: Float,
    h: Float,
): DiggerState {
    val segCount = spots.size
    val scaled = phase * segCount
    val idx = scaled.toInt().coerceIn(0, segCount - 1)
    val nextIdx = (idx + 1) % segCount
    val local = scaled - idx
    val from = spots[idx]
    val to = spots[nextIdx]

    // First 68% of segment: stand & dig with silver fork. Last 32%: walk briskly to next spot!
    return if (local < 0.68f) {
        DiggerState(
            pos = Offset(from.x * w, from.y * h),
            facing = if (to.x >= from.x) 1f else -1f,
            isWalking = false,
        )
    } else {
        val walkT = ((local - 0.68f) / 0.32f).coerceIn(0f, 1f)
        val smooth = walkT * walkT * (3f - 2f * walkT)
        DiggerState(
            pos = Offset(
                x = (from.x + (to.x - from.x) * smooth) * w,
                y = (from.y + (to.y - from.y) * smooth) * h,
            ),
            facing = if (to.x >= from.x) 1f else -1f,
            isWalking = true,
        )
    }
}

private fun DrawScope.drawIceFacets(w: Float, h: Float, p: Float) {
    val facet1 = Path().apply {
        moveTo(w * 0.04f, h * 0.16f)
        lineTo(w * 0.19f, h * 0.05f)
        lineTo(w * 0.12f, h * 0.68f)
        close()
    }
    drawPath(facet1, color = Color(0xFFD6F9FF).copy(alpha = 0.12f * p))

    val facet2 = Path().apply {
        moveTo(w * 0.44f, h * 0.06f)
        lineTo(w * 0.64f, h * 0.12f)
        lineTo(w * 0.50f, h * 0.88f)
        close()
    }
    drawPath(facet2, color = Color(0xFF8BE2FF).copy(alpha = 0.10f * p))

    val facet3 = Path().apply {
        moveTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.95f, h * 0.44f)
        lineTo(w * 0.82f, h * 0.92f)
        close()
    }
    drawPath(facet3, color = Color(0xFFFFFFFF).copy(alpha = 0.09f * p))
}

private fun DrawScope.drawRealisticIceCracks(w: Float, h: Float, alpha: Float) {
    val shadowColor = Color(0xFF0A3A63).copy(alpha = 0.55f * alpha)
    val rimColor = Color(0xFFF4FDFF).copy(alpha = 0.72f * alpha)
    val mainW = 1.25.dp.toPx()
    val branchW = 0.8.dp.toPx()
    val shadowShift = Offset(0.9.dp.toPx(), 0.9.dp.toPx())

    val mainCracks = listOf(
        listOf(Offset(w * 0.11f, 2.dp.toPx()), Offset(w * 0.15f, h * 0.32f), Offset(w * 0.12f, h * 0.58f), Offset(w * 0.17f, h * 0.86f)),
        listOf(Offset(w * 0.86f, h - 2.dp.toPx()), Offset(w * 0.81f, h * 0.58f), Offset(w * 0.85f, h * 0.28f), Offset(w * 0.79f, h * 0.08f)),
        listOf(Offset(w * 0.47f, 2.dp.toPx()), Offset(w * 0.50f, h * 0.28f), Offset(w * 0.45f, h * 0.48f), Offset(w * 0.51f, h * 0.70f)),
        listOf(Offset(w * 0.66f, h - 2.dp.toPx()), Offset(w * 0.64f, h * 0.68f), Offset(w * 0.69f, h * 0.46f)),
    )
    val branches = listOf(
        listOf(Offset(w * 0.15f, h * 0.32f), Offset(w * 0.22f, h * 0.44f)),
        listOf(Offset(w * 0.12f, h * 0.58f), Offset(w * 0.07f, h * 0.70f)),
        listOf(Offset(w * 0.81f, h * 0.58f), Offset(w * 0.74f, h * 0.46f)),
        listOf(Offset(w * 0.85f, h * 0.28f), Offset(w * 0.92f, h * 0.36f)),
        listOf(Offset(w * 0.50f, h * 0.28f), Offset(w * 0.56f, h * 0.34f)),
        listOf(Offset(w * 0.45f, h * 0.48f), Offset(w * 0.39f, h * 0.54f)),
    )

    mainCracks.forEach { pts ->
        for (i in 0 until pts.size - 1) {
            drawLine(shadowColor, pts[i] + shadowShift, pts[i + 1] + shadowShift, strokeWidth = mainW * 1.25f, cap = StrokeCap.Round)
            drawLine(rimColor, pts[i], pts[i + 1], strokeWidth = mainW, cap = StrokeCap.Round)
        }
    }
    branches.forEach { pts ->
        for (i in 0 until pts.size - 1) {
            drawLine(shadowColor, pts[i] + shadowShift * 0.7f, pts[i + 1] + shadowShift * 0.7f, strokeWidth = branchW * 1.2f, cap = StrokeCap.Round)
            drawLine(rimColor.copy(alpha = 0.55f * alpha), pts[i], pts[i + 1], strokeWidth = branchW, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawSnowDrifts(w: Float, p: Float) {
    // Cool underside contour giving snow drifts rounded 3D volume
    val underPath = Path().apply {
        moveTo(14.dp.toPx(), 3.dp.toPx())
        quadraticTo(w * 0.20f, -6.dp.toPx(), w * 0.38f, 1.dp.toPx())
        quadraticTo(w * 0.56f, -7.dp.toPx(), w * 0.74f, 1.dp.toPx())
        quadraticTo(w * 0.88f, -5.dp.toPx(), w - 14.dp.toPx(), 4.dp.toPx())
        lineTo(w - 18.dp.toPx(), 10.dp.toPx())
        lineTo(18.dp.toPx(), 10.dp.toPx())
        close()
    }
    drawPath(
        path = underPath,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFBFE9FF).copy(alpha = 0.86f * p), Color(0xFF79C4EB).copy(alpha = 0.36f * p)),
            startY = -7.dp.toPx(),
            endY = 10.dp.toPx(),
        ),
    )

    // Bright sunlit powdery snow crest
    val crestPath = Path().apply {
        moveTo(16.dp.toPx(), 2.dp.toPx())
        quadraticTo(w * 0.22f, -7.dp.toPx(), w * 0.40f, 0.5.dp.toPx())
        quadraticTo(w * 0.58f, -8.dp.toPx(), w * 0.75f, 0.5.dp.toPx())
        quadraticTo(w * 0.89f, -6.dp.toPx(), w - 16.dp.toPx(), 3.dp.toPx())
        lineTo(w - 20.dp.toPx(), 6.5.dp.toPx())
        lineTo(20.dp.toPx(), 6.5.dp.toPx())
        close()
    }
    drawPath(
        path = crestPath,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.96f * p), Color(0xFFD9F3FF).copy(alpha = 0.90f * p)),
            startY = -8.dp.toPx(),
            endY = 7.dp.toPx(),
        ),
    )
}

private fun DrawScope.drawMultiFacetIcicles(
    w: Float,
    h: Float,
    p: Float,
    animTick: Float,
    tau: Float,
) {
    val icicleCount = 15
    for (i in 0 until icicleCount) {
        val ix = w * (0.07f + (i.toFloat() / (icicleCount - 1)) * 0.86f)
        val ilen = (7f + ((i * 11) % 6) * 3.1f).dp.toPx() * p
        val ihalf = (2.4f + (i % 3) * 0.95f).dp.toPx()
        val topY = h - 1.5.dp.toPx()
        val tipY = h + ilen

        // Left bright crystalline facet
        val leftFacet = Path().apply {
            moveTo(ix - ihalf, topY)
            lineTo(ix, topY)
            lineTo(ix, tipY)
            close()
        }
        drawPath(
            path = leftFacet,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.94f * p), Color(0xFFB3EEFF).copy(alpha = 0.82f * p)),
                startY = topY,
                endY = tipY,
            ),
        )

        // Right deep glacier shadow facet
        val rightFacet = Path().apply {
            moveTo(ix, topY)
            lineTo(ix + ihalf, topY)
            lineTo(ix, tipY)
            close()
        }
        drawPath(
            path = rightFacet,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF7CD4FF).copy(alpha = 0.84f * p), Color(0xFF287DB3).copy(alpha = 0.72f * p)),
                startY = topY,
                endY = tipY,
            ),
        )

        // Crisp vertical specular reflection line
        drawLine(
            color = Color.White.copy(alpha = 0.86f * p),
            start = Offset(ix - ihalf * 0.25f, topY + 1.dp.toPx()),
            end = Offset(ix - ihalf * 0.08f, tipY - ilen * 0.28f),
            strokeWidth = 0.8.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Tiny glowing melt-bead glistening at tip
        val beadPulse = 0.55f + 0.45f * sin(animTick * tau * 2f + i * 1.1f)
        drawCircle(
            color = Color(0xFFE8FBFF).copy(alpha = 0.78f * p * beadPulse),
            radius = 1.25.dp.toPx(),
            center = Offset(ix, tipY),
        )
    }
}

private fun DrawScope.drawLingeringCarveMarks(w: Float, h: Float, p: Float) {
    // Faint persistent figure-eight skate track scars etched into the ice
    val scarColor = Color.White.copy(alpha = 0.24f * p)
    val pts = 24
    var prev = Offset(w * 0.50f, h * 0.36f)
    for (i in 1..pts) {
        val a = (i.toFloat() / pts) * (2.0 * PI).toFloat()
        val cur = Offset(w * (0.50f + 0.40f * sin(a)), h * (0.36f + 0.32f * sin(a * 2f)))
        if (i % 2 == 0) {
            drawLine(scarColor, prev, cur, strokeWidth = 0.9.dp.toPx(), cap = StrokeCap.Round)
        }
        prev = cur
    }
    // Tiny carved fork-dig dents across the ice
    listOf(Offset(0.16f, 0.24f), Offset(0.36f, 0.72f), Offset(0.54f, 0.14f), Offset(0.84f, 0.30f), Offset(0.65f, 0.76f), Offset(0.46f, 0.20f))
        .forEach { d ->
            val pos = Offset(d.x * w, d.y * h)
            drawCircle(color = Color(0xFF0B3E66).copy(alpha = 0.32f * p), radius = 2.6.dp.toPx(), center = pos)
            drawCircle(color = Color.White.copy(alpha = 0.42f * p), radius = 1.3.dp.toPx(), center = Offset(pos.x - 0.6.dp.toPx(), pos.y - 0.6.dp.toPx()))
        }
}

private fun DrawScope.drawCarveTrail(
    headX: Float,
    headY: Float,
    dir: Float,
    tick: Float,
    trailLen: Float,
    alpha: Float,
) {
    val startX = headX - dir * trailLen
    val startY = headY + sin(tick * 2f) * 2.dp.toPx()
    // Twin parallel steel skate blade grooves
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.74f * alpha)),
            start = Offset(startX, startY - 1.dp.toPx()),
            end = Offset(headX, headY - 1.dp.toPx()),
        ),
        start = Offset(startX, startY - 1.dp.toPx()),
        end = Offset(headX, headY - 1.dp.toPx()),
        strokeWidth = 1.3.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color.Transparent, Color(0xFFBCEEFF).copy(alpha = 0.62f * alpha)),
            start = Offset(startX, startY + 1.5.dp.toPx()),
            end = Offset(headX, headY + 1.5.dp.toPx()),
        ),
        start = Offset(startX, startY + 1.5.dp.toPx()),
        end = Offset(headX, headY + 1.5.dp.toPx()),
        strokeWidth = 1.1.dp.toPx(),
        cap = StrokeCap.Round,
    )
    // Tiny kicked-up pixel snow spray right behind the blades!
    val spray = abs(sin(tick * 6f))
    val sp = 2.dp.toPx()
    drawRect(Color.White.copy(alpha = 0.85f * alpha), Offset(headX - dir * 5.dp.toPx(), headY - (2f + spray * 4f).dp.toPx()), Size(sp, sp))
    drawRect(Color(0xFFD6F7FF).copy(alpha = 0.75f * alpha), Offset(headX - dir * 10.dp.toPx(), headY - (1f + (1f - spray) * 3f).dp.toPx()), Size(sp * 0.8f, sp * 0.8f))
}

private fun DrawScope.drawDroppingIceShards(
    w: Float,
    h: Float,
    animTick: Float,
    shardsAlpha: Float,
) {
    val shardCount = 13
    for (i in 0 until shardCount) {
        val speed = 1.05f + (i % 4) * 0.28f
        val progress = (animTick * speed * 2.1f + i * 0.11f) % 1f
        val startX = w * (0.07f + (i.toFloat() / (shardCount - 1)) * 0.86f)
        val driftX = sin(progress * PI.toFloat() * 2f + i) * 4.dp.toPx()
        val x = startX + driftX
        val fallY = h + progress * progress * 82.dp.toPx()
        val shardAlpha = ((1f - progress * progress) * 0.96f * shardsAlpha).coerceIn(0f, 1f)
        val spinDeg = (if (i % 2 == 0) 1f else -1f) * progress * 145f
        val sw = (2.8f + (i % 3) * 0.9f).dp.toPx()
        val sh = (9.5f + (i % 4) * 2.8f).dp.toPx()

        // Delicate frost mist trail above each tumbling shard
        drawCircle(
            color = Color(0xFFD9F7FF).copy(alpha = shardAlpha * 0.36f),
            radius = 2.0.dp.toPx(),
            center = Offset(x - driftX * 0.3f, fallY - 10.dp.toPx()),
        )

        rotate(degrees = spinDeg, pivot = Offset(x, fallY)) {
            val leftHalf = Path().apply {
                moveTo(x, fallY - sh * 0.58f)
                lineTo(x + sw * 0.12f, fallY + sh * 0.68f)
                lineTo(x - sw * 0.85f, fallY + sh * 0.04f)
                close()
            }
            val rightHalf = Path().apply {
                moveTo(x, fallY - sh * 0.58f)
                lineTo(x + sw, fallY - sh * 0.08f)
                lineTo(x + sw * 0.12f, fallY + sh * 0.68f)
                close()
            }
            drawPath(
                path = leftHalf,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = shardAlpha), Color(0xFFB3EEFF).copy(alpha = shardAlpha * 0.9f)),
                    startY = fallY - sh * 0.58f,
                    endY = fallY + sh * 0.68f,
                ),
            )
            drawPath(
                path = rightHalf,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF7CD4FF).copy(alpha = shardAlpha * 0.92f), Color(0xFF287DB3).copy(alpha = shardAlpha * 0.78f)),
                    startY = fallY - sh * 0.58f,
                    endY = fallY + sh * 0.68f,
                ),
            )
        }

        // Tiny shatter burst sparkles right as the shard nears the bottom
        if (progress > 0.82f) {
            val bt = (progress - 0.82f) / 0.18f
            val ba = (1f - bt) * shardsAlpha
            val sp = 2.0.dp.toPx()
            drawRect(Color.White.copy(alpha = ba), Offset(x - bt * 9.dp.toPx(), fallY - bt * 5.dp.toPx()), Size(sp, sp))
            drawRect(Color(0xFF9EE8FF).copy(alpha = ba), Offset(x + bt * 9.dp.toPx(), fallY - bt * 4.dp.toPx()), Size(sp, sp))
            drawRect(Color.White.copy(alpha = ba), Offset(x + bt * 2.dp.toPx(), fallY + bt * 6.dp.toPx()), Size(sp * 0.8f, sp * 0.8f))
        }
    }
}

private val PixelOutlineColor = Color(0xFF10192A)

/** Draws a crisp retro pixel block with an ultra-subtle dark 16-bit outline so tiny humans pop sharply! */
private fun DrawScope.drawOutlinedPixel(
    originX: Float,
    originY: Float,
    col: Float,
    row: Float,
    cols: Float,
    rows: Float,
    px: Float,
    color: Color,
    alpha: Float,
) {
    val pad = px * 0.18f
    drawRect(
        color = PixelOutlineColor.copy(alpha = 0.78f * alpha),
        topLeft = Offset(originX + col * px - pad, originY + row * px - pad),
        size = Size(cols * px + pad * 2f, rows * px + pad * 2f),
    )
    drawRect(
        color = color.copy(alpha = color.alpha * alpha),
        topLeft = Offset(originX + col * px, originY + row * px),
        size = Size(cols * px, rows * px),
    )
}

private fun DrawScope.drawPixelRect(
    originX: Float,
    originY: Float,
    col: Float,
    row: Float,
    cols: Float,
    rows: Float,
    px: Float,
    color: Color,
    alpha: Float,
) {
    drawRect(
        color = color.copy(alpha = color.alpha * alpha),
        topLeft = Offset(originX + col * px, originY + row * px),
        size = Size(cols * px, rows * px),
    )
}

/** Crisp 16-bit dark-outlined pixelated human in winter gear gliding across the ice on skates! */
private fun DrawScope.drawPixelSkater(
    footX: Float,
    footY: Float,
    px: Float,
    dir: Float,
    hatColor: Color,
    coatColor: Color,
    scarfA: Color,
    scarfB: Color,
    pantsColor: Color,
    stride: Float,
    blink: Boolean,
    alpha: Float,
) {
    val bob = abs(sin(stride * 2.0 * PI)).toFloat() * 0.65f * px
    val ox = footX
    val oy = footY - 8.6f * px - bob
    val legSwing = sin(stride * 2.0 * PI).toFloat() * 1.25f

    // Soft pixel ground shadow on ice
    drawOval(
        color = Color(0xFF0A2E4C).copy(alpha = 0.36f * alpha),
        topLeft = Offset(footX - 2.6f * px, footY - 0.5f * px),
        size = Size(5.2f * px, 1.3f * px),
    )

    // Hat pom-pom & knit beanie (dark outlined)
    drawOutlinedPixel(ox, oy, -0.5f, -0.95f, 1.0f, 0.9f, px, Color.White, alpha)
    drawOutlinedPixel(ox, oy, -1.7f, 0f, 3.4f, 1.35f, px, hatColor, alpha)
    drawPixelRect(ox, oy, -1.2f, 0.2f, 1.0f, 0.6f, px, Color.White.copy(alpha = 0.35f), alpha) // highlight
    drawOutlinedPixel(ox, oy, -1.9f, 1.2f, 3.8f, 0.72f, px, Color.White, alpha)

    // Face, rosy cheek & blinking pixel eye
    drawOutlinedPixel(ox, oy, -1.4f, 1.9f, 2.8f, 1.75f, px, Color(0xFFFFDCB8), alpha)
    drawPixelRect(ox, oy, if (dir > 0f) 0.1f else -1.0f, 2.9f, 0.7f, 0.45f, px, Color(0xFFFF8A80), alpha * 0.75f)
    if (!blink) {
        drawPixelRect(ox, oy, if (dir > 0f) 0.45f else -1.0f, 2.25f, 0.55f, 0.6f, px, PixelOutlineColor, alpha)
    } else {
        drawPixelRect(ox, oy, if (dir > 0f) 0.35f else -1.05f, 2.55f, 0.75f, 0.22f, px, PixelOutlineColor, alpha)
    }

    // Striped fluttering scarf streaming behind skater!
    drawOutlinedPixel(ox, oy, -1.6f, 3.55f, 3.2f, 0.78f, px, scarfA, alpha)
    drawPixelRect(ox, oy, -0.4f, 3.55f, 0.7f, 0.78f, px, scarfB, alpha)
    val tailWave = if (stride > 0.5f) 0.4f else -0.1f
    val tailX = if (dir > 0f) -3.9f else 1.6f
    drawOutlinedPixel(ox, oy, tailX, 3.55f + tailWave, 2.3f, 0.75f, px, scarfA, alpha)
    drawPixelRect(ox, oy, tailX + (if (dir > 0f) 0.6f else 0.9f), 3.55f + tailWave, 0.75f, 0.75f, px, scarfB, alpha)

    // Puffer jacket with zipper & swinging arms/mittens
    drawOutlinedPixel(ox, oy, -1.7f, 4.3f, 3.4f, 2.3f, px, coatColor, alpha)
    drawPixelRect(ox, oy, -0.18f, 4.3f, 0.36f, 2.3f, px, Color.White.copy(alpha = 0.5f), alpha)
    val armSwing = legSwing * 0.8f
    drawOutlinedPixel(ox, oy, if (dir > 0f) 1.5f + armSwing * 0.4f else -2.5f - armSwing * 0.4f, 4.6f, 1.0f, 1.0f, px, Color(0xFFFFEB3B), alpha)

    // Swinging snow pants & gleaming silver skate blades
    drawOutlinedPixel(ox, oy, -1.3f + legSwing * 0.65f, 6.6f, 1.05f, 1.4f, px, pantsColor, alpha)
    drawOutlinedPixel(ox, oy, 0.25f - legSwing * 0.65f, 6.6f, 1.05f, 1.4f, px, pantsColor, alpha)
    drawPixelRect(ox, oy, -1.5f + legSwing * 0.65f, 8.05f, 1.95f, 0.48f, px, Color(0xFFE8FAFF), alpha)
    drawPixelRect(ox, oy, 0.05f - legSwing * 0.65f, 8.05f, 1.95f, 0.48f, px, Color(0xFFE8FAFF), alpha)
}

/** Crisp 16-bit dark-outlined pixelated human walking between spots and digging into the ice with a silver fork! */
private fun DrawScope.drawPixelForkDigger(
    footX: Float,
    footY: Float,
    px: Float,
    facing: Float,
    isWalking: Boolean,
    walkCycle: Float,
    pokePhase: Float,
    hatColor: Color,
    coatColor: Color,
    scarfA: Color,
    scarfB: Color,
    blink: Boolean,
    alpha: Float,
) {
    val strike = if (isWalking) 0f else (if (pokePhase < 0.45f) pokePhase / 0.45f else (1f - pokePhase) / 0.55f)
    val walkBob = if (isWalking) abs(sin(walkCycle * 2.0 * PI)).toFloat() * 0.7f * px else 0f
    val legWalk = if (isWalking) sin(walkCycle * 2.0 * PI).toFloat() * 0.9f else 0f
    val ox = footX
    val oy = footY - 8.2f * px + strike * 0.75f * px - walkBob

    // Soft pixel ground shadow
    drawOval(
        color = Color(0xFF0A2E4C).copy(alpha = 0.36f * alpha),
        topLeft = Offset(footX - 2.6f * px, footY - 0.5f * px),
        size = Size(5.2f * px, 1.3f * px),
    )

    // Beanie & face
    drawOutlinedPixel(ox, oy, -0.5f, -0.95f, 1.0f, 0.9f, px, Color.White, alpha)
    drawOutlinedPixel(ox, oy, -1.6f, 0f, 3.2f, 1.3f, px, hatColor, alpha)
    drawOutlinedPixel(ox, oy, -1.8f, 1.15f, 3.6f, 0.68f, px, Color.White, alpha)
    drawOutlinedPixel(ox, oy, -1.35f, 1.85f, 2.7f, 1.7f, px, Color(0xFFFFDCB8), alpha)
    drawPixelRect(ox, oy, if (facing > 0f) 0.1f else -0.9f, 2.8f, 0.65f, 0.4f, px, Color(0xFFFF8A80), alpha * 0.75f)
    if (!blink) {
        drawPixelRect(ox, oy, if (facing > 0f) 0.4f else -0.95f, 2.25f, 0.52f, 0.56f, px, PixelOutlineColor, alpha)
    } else {
        drawPixelRect(ox, oy, if (facing > 0f) 0.3f else -1.0f, 2.55f, 0.72f, 0.22f, px, PixelOutlineColor, alpha)
    }

    // Striped scarf & winter jacket
    drawOutlinedPixel(ox, oy, -1.5f, 3.45f, 3.0f, 0.72f, px, scarfA, alpha)
    drawPixelRect(ox, oy, -0.35f, 3.45f, 0.68f, 0.72f, px, scarfB, alpha)
    drawOutlinedPixel(ox, oy, -1.65f, 4.15f, 3.3f, 2.3f, px, coatColor, alpha)

    // Snow boots (animated when walking to next spot!)
    drawOutlinedPixel(ox, oy, -1.4f + legWalk, 6.45f, 1.15f, 1.45f, px, Color(0xFF4E342E), alpha)
    drawOutlinedPixel(ox, oy, 0.25f - legWalk, 6.45f, 1.15f, 1.45f, px, Color(0xFF4E342E), alpha)

    // Mittens & shiny detailed silver pixel fork
    val armCol = if (facing > 0f) 1.4f else -2.5f
    val forkX = ox + (if (facing > 0f) 2.75f else -2.75f) * px
    val forkTopY = oy + (if (isWalking) 2.0f else (1.9f + strike * 2.5f)) * px
    drawOutlinedPixel(ox, oy, armCol, 3.9f + strike * 1.1f, 1.15f, 1.0f, px, Color(0xFFFFEB3B), alpha)

    val silver = Color(0xFFEFF9FF)
    drawOutlinedPixel(forkX, forkTopY, -0.28f, 0f, 0.56f, 2.85f, px, silver, alpha) // handle
    drawOutlinedPixel(forkX, forkTopY, -1.0f, 2.75f, 2.0f, 0.48f, px, silver, alpha) // crossbar
    drawPixelRect(forkX, forkTopY, -1.0f, 3.2f, 0.42f, 1.15f, px, Color.White, alpha) // left tine
    drawPixelRect(forkX, forkTopY, -0.21f, 3.2f, 0.42f, 1.15f, px, Color.White, alpha) // middle tine
    drawPixelRect(forkX, forkTopY, 0.58f, 3.2f, 0.42f, 1.15f, px, Color.White, alpha) // right tine

    // Burst of pixel ice shards + frost puff on fork slam!
    if (!isWalking && strike > 0.52f) {
        val chipT = (strike - 0.52f) / 0.48f
        val ca = alpha * (1f - chipT)
        drawPixelRect(forkX, footY, -1.9f - chipT * 2.9f, -chipT * 3.8f, 0.95f, 0.95f, px, Color(0xFFE0F7FA), ca)
        drawPixelRect(forkX, footY, 1.1f + chipT * 3.1f, -chipT * 3.2f, 0.85f, 0.85f, px, Color.White, ca)
        drawPixelRect(forkX, footY, chipT * 0.9f, -chipT * 4.4f, 0.8f, 0.8f, px, Color(0xFF7CD4FF), ca)
        drawCircle(
            color = Color.White.copy(alpha = ca * 0.45f),
            radius = (1.5f + chipT * 3.2f) * px,
            center = Offset(forkX, footY - 0.4f * px),
        )
    }
}

/** Cheerful golden-scarf pixelated walker waddling across the entire bar puffing cold breath clouds! */
private fun DrawScope.drawPixelWalker(
    footX: Float,
    footY: Float,
    px: Float,
    dir: Float,
    stride: Float,
    breathPhase: Float,
    blink: Boolean,
    alpha: Float,
) {
    val bob = abs(sin(stride * 2.0 * PI)).toFloat() * 0.65f * px
    val leg = sin(stride * 2.0 * PI).toFloat() * 1.0f
    val ox = footX
    val oy = footY - 8.4f * px - bob

    drawOval(
        color = Color(0xFF0A2E4C).copy(alpha = 0.34f * alpha),
        topLeft = Offset(footX - 2.4f * px, footY - 0.5f * px),
        size = Size(4.8f * px, 1.2f * px),
    )

    // Mustard knit beanie & pom-pom
    drawOutlinedPixel(ox, oy, -0.5f, -0.95f, 1.0f, 0.9f, px, Color.White, alpha)
    drawOutlinedPixel(ox, oy, -1.6f, 0f, 3.2f, 1.3f, px, Color(0xFFFFB300), alpha)
    drawOutlinedPixel(ox, oy, -1.8f, 1.15f, 3.6f, 0.68f, px, Color.White, alpha)

    // Face & blinking eye
    drawOutlinedPixel(ox, oy, -1.35f, 1.85f, 2.7f, 1.7f, px, Color(0xFFFFDCB8), alpha)
    drawPixelRect(ox, oy, if (dir > 0f) 0.1f else -0.9f, 2.8f, 0.65f, 0.4f, px, Color(0xFFFF8A80), alpha * 0.72f)
    if (!blink) {
        drawPixelRect(ox, oy, if (dir > 0f) 0.45f else -1.0f, 2.25f, 0.52f, 0.56f, px, PixelOutlineColor, alpha)
    }

    // Bright gold striped scarf trailing behind
    drawOutlinedPixel(ox, oy, -1.55f, 3.45f, 3.1f, 0.78f, px, Color(0xFFFFD54F), alpha)
    val tx = if (dir > 0f) -3.4f else 1.5f
    drawOutlinedPixel(ox, oy, tx, 3.55f + (if (stride > 0.5f) 0.35f else 0f), 1.9f, 0.72f, px, Color(0xFFFFCA28), alpha)

    // Forest green winter parka + swinging mittens
    drawOutlinedPixel(ox, oy, -1.6f, 4.2f, 3.2f, 2.3f, px, Color(0xFF2E7D32), alpha)
    drawOutlinedPixel(ox, oy, if (dir > 0f) 1.4f + leg * 0.4f else -2.35f - leg * 0.4f, 4.6f, 0.95f, 0.95f, px, Color(0xFFE53935), alpha)

    // Alternating boots
    drawOutlinedPixel(ox, oy, -1.35f + leg, 6.5f, 1.1f, 1.4f, px, Color(0xFF3E2723), alpha)
    drawOutlinedPixel(ox, oy, 0.25f - leg, 6.5f, 1.1f, 1.4f, px, Color(0xFF3E2723), alpha)

    // Little drifting white breath puff in the freezing winter air!
    val bp = breathPhase
    val bx = ox + dir * (1.8f + bp * 3.8f) * px
    val by = oy + (2.6f - bp * 2.2f) * px
    val ba = (1f - bp) * 0.78f * alpha
    drawCircle(color = Color.White.copy(alpha = ba), radius = (0.7f + bp * 0.9f) * px, center = Offset(bx, by))
}
