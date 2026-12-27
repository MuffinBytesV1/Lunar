package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.diagnostics.LocalDevicePerformance
import com.example.data.preferences.LunarBackdropTheme
import com.example.data.preferences.LunarVfxPreset
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeCore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ShootingStarSpec(
    val startX: Float,
    val startY: Float,
    val dx: Float,
    val dy: Float,
    val speed: Float,
    val phaseOffset: Float,
    val tailLength: Float,
    val thicknessDp: Float,
    val warmTint: Boolean,
)

private val MeteorShowerSpecs = listOf(
    ShootingStarSpec(0.18f, -0.04f, 0.44f, 0.56f, 2.0f, 0.00f, 0.40f, 2.4f, false),
    ShootingStarSpec(0.68f, -0.06f, 0.38f, 0.58f, 2.0f, 0.14f, 0.36f, 2.0f, true),
    ShootingStarSpec(0.06f, 0.14f, 0.52f, 0.54f, 2.0f, 0.28f, 0.42f, 2.6f, false),
    ShootingStarSpec(0.46f, -0.05f, 0.42f, 0.62f, 2.0f, 0.42f, 0.38f, 2.2f, true),
    ShootingStarSpec(0.84f, 0.06f, -0.36f, 0.52f, 2.0f, 0.56f, 0.35f, 1.9f, false),
    ShootingStarSpec(0.30f, 0.02f, 0.46f, 0.58f, 2.0f, 0.70f, 0.41f, 2.5f, true),
    ShootingStarSpec(0.58f, 0.18f, 0.38f, 0.50f, 2.0f, 0.84f, 0.36f, 2.0f, false),
    ShootingStarSpec(0.02f, 0.34f, 0.50f, 0.48f, 2.0f, 0.92f, 0.38f, 2.1f, true),
)

private data class TwinkleStar(
    val xFrac: Float,
    val yFrac: Float,
    val rDp: Float,
    val phase: Float,
    val isAmber: Boolean,
)

private val ForegroundTwinkles = listOf(
    TwinkleStar(0.12f, 0.16f, 1.4f, 0.2f, false),
    TwinkleStar(0.28f, 0.28f, 1.2f, 1.1f, true),
    TwinkleStar(0.42f, 0.11f, 1.6f, 2.0f, false),
    TwinkleStar(0.76f, 0.14f, 1.5f, 0.7f, true),
    TwinkleStar(0.88f, 0.38f, 1.3f, 2.8f, false),
    TwinkleStar(0.19f, 0.62f, 1.5f, 3.5f, true),
    TwinkleStar(0.64f, 0.74f, 1.2f, 1.6f, false),
    TwinkleStar(0.90f, 0.78f, 1.4f, 4.1f, true),
    TwinkleStar(0.35f, 0.84f, 1.3f, 2.4f, false),
    TwinkleStar(0.52f, 0.46f, 1.1f, 0.4f, true),
)

/**
 * Fully customizable full-bleed backdrop supporting 7 rich environments
 * (Andromeda, Milky Way, Rainy Night, Exoplanet Horizon, Aurora, Sunset Nebula, OLED Black)
 * and 6 live VFX particle presets (Shooting Stars, Rain, Warp Stars, Solar Embers, Fireflies, Minimal).
 */
@Composable
fun LunarSpaceBackdrop(
    energy: Float = 0f,
    scrimAlpha: Float = 0.34f,
    showMeteors: Boolean = true,
    forceBlackHole: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val extras = LocalNexisVisualExtras.current
    val perf = LocalDevicePerformance.current
    val visual = extras.visualState
    val theme = visual.backdropTheme
    val vfx = visual.vfxPreset
    val reduced = extras.reducedMotion
    val glowMult = extras.glowAlphaMultiplier

    val smoothEnergy by animateFloatAsState(
        targetValue = energy.coerceIn(0f, 1f),
        animationSpec = tween(240),
        label = "spaceGlowEnergy",
    )

    // Real-time monotonic clock for exact 5-min rotating galaxies -> 3-min Black Hole cycle (480s total loop)
    val startMs = remember { System.currentTimeMillis() }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    LaunchedEffect(theme, reduced) {
        if (theme == LunarBackdropTheme.CHRISTMAS_GALAXIES && !reduced) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L) % 480L
                delay(1000L)
            }
        }
    }

    val masterTick by if (reduced) {
        animateFloatAsState(targetValue = 0.32f, label = "staticSpace")
    } else {
        val infinite = rememberInfiniteTransition(label = "backdropMaster")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "backdropTick",
        )
    }

    val previewPainter = if (LocalInspectionMode.current && theme == LunarBackdropTheme.ANDROMEDA) {
        painterResource(R.drawable.img_andromeda_space)
    } else {
        null
    }

    Box(modifier = modifier.background(NexisBlack)) {
        // 1. Selected background theme layer
        if (theme == LunarBackdropTheme.ANDROMEDA) {
            AsyncImage(
                model = R.drawable.img_andromeda_space,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tau = (2.0 * PI).toFloat()
            val vfxScale = when {
                perf.flameLayerCount <= 6 -> 0.55f
                perf.flameLayerCount <= 10 -> 0.8f
                else -> 1f
            }

            when (theme) {
                LunarBackdropTheme.CHRISTMAS_GALAXIES -> drawChristmasGalaxiesTheme(
                    w = w,
                    h = h,
                    tick = masterTick,
                    cycleSec = if (forceBlackHole) 360f else elapsedSec.toFloat() + masterTick * 0.1f,
                    tau = tau,
                    scale = vfxScale,
                    smoothEnergy = smoothEnergy,
                )
                LunarBackdropTheme.ANDROMEDA -> Unit
                LunarBackdropTheme.MILKY_WAY -> drawMilkyWayTheme(w, h, masterTick, tau)
                LunarBackdropTheme.RAINY_NIGHT -> drawRainyNightTheme(w, h, masterTick, tau)
                LunarBackdropTheme.EXOPLANET_HORIZON -> drawExoplanetHorizonTheme(w, h, masterTick, tau)
                LunarBackdropTheme.AURORA -> drawAuroraTheme(w, h, masterTick, tau)
                LunarBackdropTheme.CRIMSON_NEBULA -> drawCrimsonNebulaTheme(w, h, masterTick, tau)
                LunarBackdropTheme.PURE_OBSIDIAN -> drawRect(color = Color.Black)
            }

            // 2. Adaptive readability scrim
            if (theme != LunarBackdropTheme.PURE_OBSIDIAN) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            NexisBlack.copy(alpha = (scrimAlpha * 0.85f).coerceIn(0.12f, 0.72f)),
                            NexisBlack.copy(alpha = (scrimAlpha * 0.45f).coerceIn(0.08f, 0.60f)),
                            NexisBlack.copy(alpha = (scrimAlpha * 0.92f).coerceIn(0.20f, 0.84f)),
                        )
                    )
                )
            }

            // 3. Reactive typing / speaking energy bloom & shockwave
            if (smoothEnergy > 0.02f && theme != LunarBackdropTheme.PURE_OBSIDIAN) {
                val topBloom = (smoothEnergy * 0.26f * glowMult).coerceIn(0f, 0.42f)
                val bottomBloom = (smoothEnergy * 0.30f * glowMult).coerceIn(0f, 0.46f)
                val accent = extras.visualState.orbStyle.accentColor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = topBloom * 0.6f),
                            NexisOrangeBright.copy(alpha = topBloom * 0.55f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.22f),
                        radius = w * 0.92f,
                    ),
                    radius = w * 0.92f,
                    center = Offset(w * 0.5f, h * 0.22f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = bottomBloom * 0.72f),
                            NexisOrange.copy(alpha = bottomBloom * 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.96f),
                        radius = w * 0.90f,
                    ),
                    radius = w * 0.90f,
                    center = Offset(w * 0.5f, h * 0.96f),
                )
                if (!reduced) {
                    val wavePos = (masterTick * 2.4f) % 1f
                    val waveRadius = size.minDimension * (0.18f + wavePos * 0.62f)
                    val waveAlpha = ((1f - wavePos) * smoothEnergy * 0.22f * glowMult).coerceIn(0f, 0.28f)
                    drawCircle(
                        color = accent.copy(alpha = waveAlpha),
                        radius = waveRadius,
                        center = Offset(w * 0.5f, h * 0.24f),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            // 4. Twinkling stars for space themes
            val isSpaceTheme = theme != LunarBackdropTheme.RAINY_NIGHT && theme != LunarBackdropTheme.PURE_OBSIDIAN
            if (isSpaceTheme && vfx != LunarVfxPreset.MINIMAL) {
                ForegroundTwinkles.take(perf.ambientMoteCount).forEachIndexed { idx, star ->
                    val pulse = 0.35f + 0.65f * sin(masterTick * tau * 3f + star.phase).let { (it + 1f) / 2f }
                    val alpha = (0.38f + pulse * 0.58f + smoothEnergy * 0.14f).coerceIn(0f, 1f)
                    val pos = Offset(star.xFrac * w, star.yFrac * h)
                    val r = star.rDp.dp.toPx() * (0.85f + pulse * 0.40f)
                    val color = if (star.isAmber) NexisOrangeCore else Color(0xFFFFFBF0)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = alpha * 0.7f), Color.Transparent),
                            center = pos,
                            radius = r * 3.6f,
                        ),
                        radius = r * 3.6f,
                        center = pos,
                    )
                    if (idx % 2 == 0 && pulse > 0.62f) {
                        val glintLen = r * (3.6f + pulse * 2.0f)
                        drawLine(
                            color = color.copy(alpha = alpha * 0.55f),
                            start = Offset(pos.x - glintLen, pos.y),
                            end = Offset(pos.x + glintLen, pos.y),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = color.copy(alpha = alpha * 0.55f),
                            start = Offset(pos.x, pos.y - glintLen),
                            end = Offset(pos.x, pos.y + glintLen),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(color = Color.White.copy(alpha = alpha), radius = r * 0.62f, center = pos)
                }
            }

            // 5. User-chosen live VFX layer (auto-scaled for low-end devices)
            if (showMeteors && !reduced && vfx != LunarVfxPreset.MINIMAL) {
                val scale = when {
                    perf.flameLayerCount <= 6 -> 0.55f
                    perf.flameLayerCount <= 10 -> 0.8f
                    else -> 1f
                }
                when (vfx) {
                    LunarVfxPreset.SNOWFLAKES -> drawSnowflakesVfx(w, h, masterTick, smoothEnergy, scale)
                    LunarVfxPreset.SHOOTING_STARS -> drawShootingStarsVfx(w, h, masterTick, smoothEnergy, scale)
                    LunarVfxPreset.RAIN -> drawRainVfx(w, h, masterTick, scale)
                    LunarVfxPreset.WARP_STARS -> drawWarpStarsVfx(w, h, masterTick, scale, smoothEnergy)
                    LunarVfxPreset.COSMIC_FIRE -> drawCosmicEmbersVfx(w, h, masterTick, tau, scale, smoothEnergy)
                    LunarVfxPreset.FIREFLIES -> drawFirefliesVfx(w, h, masterTick, tau, scale)
                    LunarVfxPreset.MINIMAL -> Unit
                }
            }
        }
    }
}

private fun DrawScope.drawMilkyWayTheme(w: Float, h: Float, tick: Float, tau: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF040716), Color(0xFF09142F), Color(0xFF050814))
        )
    )
    // Diagonal luminous galactic core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x99FFF2D6), Color(0x6684A8FF), Color(0x33472B7A), Color.Transparent),
            center = Offset(w * 0.52f, h * 0.44f),
            radius = w * 0.86f,
        ),
        radius = w * 0.86f,
        center = Offset(w * 0.52f, h * 0.44f),
    )
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color(0x5575B8FF), Color(0x77FFE9BF), Color(0x559268E6), Color.Transparent),
            start = Offset(-w * 0.1f, h * 0.88f),
            end = Offset(w * 1.1f, h * 0.08f),
        ),
        start = Offset(-w * 0.1f, h * 0.88f),
        end = Offset(w * 1.1f, h * 0.08f),
        strokeWidth = w * 0.52f,
        cap = StrokeCap.Round,
    )
    // Dense Milky Way star dust
    for (i in 0 until 68) {
        val sx = ((i * 53 + 17) % 100) / 100f
        val sy = (1f - sx * 0.78f + ((i * 29) % 34 - 17) / 100f).coerceIn(0f, 1f)
        val twinkle = 0.5f + 0.5f * sin(tick * tau * 2f + i)
        drawCircle(
            color = if (i % 4 == 0) Color(0xFFFFE6B5).copy(alpha = 0.55f + 0.35f * twinkle)
            else Color.White.copy(alpha = 0.45f + 0.45f * twinkle),
            radius = (0.9f + (i % 3) * 0.55f).dp.toPx(),
            center = Offset(sx * w, sy * h),
        )
    }
}

private fun DrawScope.drawRainyNightTheme(w: Float, h: Float, tick: Float, tau: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0A1420), Color(0xFF142433), Color(0xFF080D14))
        )
    )
    // Distant moody city bokeh lights through rain-softened night mist
    val bokeh = listOf(
        Triple(0.14f, 0.76f, Color(0xFFFFB74D)),
        Triple(0.28f, 0.82f, Color(0xFF4FC3F7)),
        Triple(0.45f, 0.74f, Color(0xFFFF7043)),
        Triple(0.62f, 0.80f, Color(0xFFFFD54F)),
        Triple(0.79f, 0.75f, Color(0xFF64B5F6)),
        Triple(0.88f, 0.84f, Color(0xFFFF8A65)),
    )
    bokeh.forEachIndexed { i, (bx, by, col) ->
        val pulse = 0.65f + 0.35f * sin(tick * tau + i * 1.4f)
        val c = Offset(bx * w, by * h)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(col.copy(alpha = 0.28f * pulse), Color.Transparent),
                center = c,
                radius = w * 0.22f,
            ),
            radius = w * 0.22f,
            center = c,
        )
    }
    // Soft overcast cloud sheen at top
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x337096B5), Color.Transparent),
            center = Offset(w * 0.4f, h * 0.10f),
            radius = w * 0.85f,
        ),
        radius = w * 0.85f,
        center = Offset(w * 0.4f, h * 0.10f),
    )
    // Subtle always-on moody rain streaks even if user picks another VFX
    drawRainVfx(w, h, tick, 0.55f)
}

private fun DrawScope.drawExoplanetHorizonTheme(w: Float, h: Float, tick: Float, tau: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0A0618), Color(0xFF281228), Color(0xFF3E1F2A), Color(0xFF06070D))
        )
    )
    // Giant ringed exoplanet rising on horizon
    val pc = Offset(w * 0.52f, h * 0.68f)
    val pr = w * 0.46f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x66FF9E64), Color(0x337E57C2), Color.Transparent),
            center = pc,
            radius = pr * 1.55f,
        ),
        radius = pr * 1.55f,
        center = pc,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF5D3A58), Color(0xFF23162D), Color(0xFF0B0A12)),
            center = Offset(pc.x - pr * 0.22f, pc.y - pr * 0.26f),
            radius = pr * 1.25f,
        ),
        radius = pr,
        center = pc,
    )
    // Twin distant moon
    val mc = Offset(w * 0.22f, h * 0.26f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFD8A8), Color(0xFF7B4F3A), Color(0xFF140D12)),
            center = Offset(mc.x - 10f, mc.y - 10f),
            radius = 28.dp.toPx(),
        ),
        radius = 22.dp.toPx(),
        center = mc,
    )
    // Dark alien ridge silhouette at bottom
    val ridge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.80f)
        quadraticTo(w * 0.22f, h * 0.72f, w * 0.44f, h * 0.82f)
        quadraticTo(w * 0.72f, h * 0.70f, w, h * 0.80f)
        lineTo(w, h)
        close()
    }
    drawPath(ridge, color = Color(0xFF050508))
    // Soft upper stars
    for (i in 0 until 32) {
        val alpha = 0.35f + 0.5f * ((sin(tick * tau * 2f + i) + 1f) / 2f)
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 1.2.dp.toPx(),
            center = Offset((((i * 47) % 97) / 97f) * w, (((i * 23) % 52) / 100f) * h),
        )
    }
}

private fun DrawScope.drawAuroraTheme(w: Float, h: Float, tick: Float, tau: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF030B14), Color(0xFF061B26), Color(0xFF040912))
        )
    )
    // Undulating Northern Lights ribbons
    val shift = sin(tick * tau) * 32.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x5500E5B0), Color(0x3300A8CC), Color.Transparent),
            center = Offset(w * 0.30f + shift, h * 0.30f),
            radius = w * 0.72f,
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.30f + shift, h * 0.30f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x447C4DFF), Color(0x2800E676), Color.Transparent),
            center = Offset(w * 0.74f - shift, h * 0.24f),
            radius = w * 0.68f,
        ),
        radius = w * 0.68f,
        center = Offset(w * 0.74f - shift, h * 0.24f),
    )
}

private fun DrawScope.drawCrimsonNebulaTheme(w: Float, h: Float, tick: Float, tau: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF14060E), Color(0xFF280D18), Color(0xFF09040A))
        )
    )
    val drift = sin(tick * tau) * 18.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x66FF6E40), Color(0x44D81B60), Color(0x224A148C), Color.Transparent),
            center = Offset(w * 0.45f + drift, h * 0.34f),
            radius = w * 0.85f,
        ),
        radius = w * 0.85f,
        center = Offset(w * 0.45f + drift, h * 0.34f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x55FFB74D), Color.Transparent),
            center = Offset(w * 0.72f - drift, h * 0.66f),
            radius = w * 0.62f,
        ),
        radius = w * 0.62f,
        center = Offset(w * 0.72f - drift, h * 0.66f),
    )
}

private fun DrawScope.drawShootingStarsVfx(w: Float, h: Float, tick: Float, smoothEnergy: Float, scale: Float) {
    val meteorCount = (MeteorShowerSpecs.size * scale).toInt().coerceAtLeast(3)
    val brightnessBoost = 1f + smoothEnergy * 0.45f

    MeteorShowerSpecs.take(meteorCount).forEachIndexed { idx, meteor ->
        val cyclePos = (tick * meteor.speed + meteor.phaseOffset) % 1f
        val activeWindow = 0.44f
        if (cyclePos <= activeWindow) {
            val t = (cyclePos / activeWindow).coerceIn(0f, 1f)
            val fadeEnv = sin(t * PI).toFloat().coerceIn(0f, 1f)
            val head = Offset((meteor.startX + meteor.dx * t) * w, (meteor.startY + meteor.dy * t) * h)
            val tailT = (t - meteor.tailLength).coerceAtLeast(0f)
            val tail = Offset((meteor.startX + meteor.dx * tailT) * w, (meteor.startY + meteor.dy * tailT) * h)
            val midColor = when {
                meteor.warmTint -> NexisOrangeBright
                idx % 3 == 0 -> Color(0xFFA8D8FF)
                else -> Color(0xFFFFE7B8)
            }
            val alpha = (fadeEnv * 0.95f * brightnessBoost).coerceIn(0f, 1f)
            val sw = meteor.thicknessDp.dp.toPx()

            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, midColor.copy(alpha = alpha * 0.42f), Color.White.copy(alpha = alpha * 0.65f)),
                    start = tail,
                    end = head,
                ),
                start = tail,
                end = head,
                strokeWidth = sw * 3.8f,
                cap = StrokeCap.Round,
            )
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, midColor.copy(alpha = alpha * 0.90f), Color.White.copy(alpha = alpha)),
                    start = tail,
                    end = head,
                ),
                start = tail,
                end = head,
                strokeWidth = sw * 1.15f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = alpha), midColor.copy(alpha = alpha * 0.78f), Color.Transparent),
                    center = head,
                    radius = sw * 5.0f,
                ),
                radius = sw * 5.0f,
                center = head,
            )
        }
    }
}

private fun DrawScope.drawRainVfx(w: Float, h: Float, tick: Float, scale: Float) {
    val dropCount = (46 * scale).toInt().coerceAtLeast(18)
    for (i in 0 until dropCount) {
        val speed = 3.2f + (i % 5) * 0.55f
        val xBase = ((i * 61 + 13) % 100) / 100f
        val progress = (tick * speed + (i * 0.17f)) % 1f
        val headX = xBase * w - progress * 48.dp.toPx()
        val headY = progress * (h + 80.dp.toPx()) - 40.dp.toPx()
        val len = (18f + (i % 4) * 9f).dp.toPx()
        val alpha = 0.22f + (i % 3) * 0.14f
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, Color(0xFFB3E5FC).copy(alpha = alpha)),
                start = Offset(headX + len * 0.22f, headY - len),
                end = Offset(headX, headY),
            ),
            start = Offset(headX + len * 0.22f, headY - len),
            end = Offset(headX, headY),
            strokeWidth = (1.1f + (i % 2) * 0.45f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawWarpStarsVfx(w: Float, h: Float, tick: Float, scale: Float, smoothEnergy: Float) {
    val center = Offset(w * 0.5f, h * 0.42f)
    val maxR = maxOf(w, h) * 0.68f
    val streakCount = (34 * scale).toInt().coerceAtLeast(14)
    val tau = (2.0 * PI).toFloat()
    for (i in 0 until streakCount) {
        val angle = (i.toFloat() / streakCount) * tau + (i % 3) * 0.12f
        val p = (tick * (1.8f + (i % 4) * 0.4f) + i * 0.09f) % 1f
        val r0 = p * p * maxR
        val r1 = (p * p + 0.05f + smoothEnergy * 0.06f) * maxR
        val dx = cos(angle)
        val dy = sin(angle)
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, Color(0xFFE0F2FE).copy(alpha = (p * 0.85f).coerceIn(0f, 0.9f))),
                start = Offset(center.x + dx * r0, center.y + dy * r0),
                end = Offset(center.x + dx * r1, center.y + dy * r1),
            ),
            start = Offset(center.x + dx * r0, center.y + dy * r0),
            end = Offset(center.x + dx * r1, center.y + dy * r1),
            strokeWidth = (1.0f + p * 1.6f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCosmicEmbersVfx(
    w: Float,
    h: Float,
    tick: Float,
    tau: Float,
    scale: Float,
    smoothEnergy: Float,
) {
    val count = (26 * scale).toInt().coerceAtLeast(10)
    for (i in 0 until count) {
        val p = (tick * (0.9f + (i % 4) * 0.25f) + i * 0.11f) % 1f
        val x = (((i * 71 + 19) % 97) / 97f) * w + sin(tick * tau * 2f + i) * 18.dp.toPx()
        val y = h * (1f - p)
        val alpha = (sin(p * PI).toFloat() * (0.68f + smoothEnergy * 0.3f)).coerceIn(0f, 1f)
        val col = if (i % 2 == 0) NexisOrangeCore else Color(0xFFFF5722)
        val r = (1.8f + (i % 3) * 1.1f).dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = alpha), col.copy(alpha = alpha * 0.65f), Color.Transparent),
                center = Offset(x, y),
                radius = r * 3.0f,
            ),
            radius = r * 3.0f,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawFirefliesVfx(w: Float, h: Float, tick: Float, tau: Float, scale: Float) {
    val count = (18 * scale).toInt().coerceAtLeast(8)
    for (i in 0 until count) {
        val bx = (((i * 59 + 11) % 93) / 93f) * w
        val by = (((i * 37 + 23) % 89) / 89f) * h
        val x = bx + sin(tick * tau * 1.2f + i * 1.3f) * 26.dp.toPx()
        val y = by + cos(tick * tau * 0.9f + i * 1.9f) * 22.dp.toPx()
        val pulse = 0.25f + 0.75f * ((sin(tick * tau * 2.5f + i * 1.7f) + 1f) / 2f)
        val col = if (i % 2 == 0) Color(0xFF69F0AE) else Color(0xFFFFE082)
        val r = (2.6f + (i % 3) * 1.2f).dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = pulse), col.copy(alpha = pulse * 0.55f), Color.Transparent),
                center = Offset(x, y),
                radius = r * 3.8f,
            ),
            radius = r * 3.8f,
            center = Offset(x, y),
        )
    }
}

/**
 * Christmas Cosmic Sky: Milky Way beside Andromeda rotating in counter-directions.
 * Cycle (480s total):
 *  - 0..275s: Twin rotating spiral galaxies side-by-side with deep starfield
 *  - 275..300s (approaching 5 minutes): Smooth gravitational inspiral & luminous tidal merger
 *  - 300..462s (3 minutes!): Supermassive Black Hole with Doppler-beamed accretion disk & Einstein lensing arcs
 *  - 462..480s: Graceful bloom returning back to the normal rotating Milky Way & Andromeda pair
 */
private fun DrawScope.drawChristmasGalaxiesTheme(
    w: Float,
    h: Float,
    tick: Float,
    cycleSec: Float,
    tau: Float,
    scale: Float,
    smoothEnergy: Float,
) {
    // Deep crisp winter midnight-indigo cosmic canvas with faint nebula dust veil
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF020612), Color(0xFF081430), Color(0xFF050B1C), Color(0xFF02040A))
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x2838BDF8), Color(0x186366F1), Color.Transparent),
            center = Offset(w * 0.24f, h * 0.26f),
            radius = w * 0.75f,
        ),
        radius = w * 0.75f,
        center = Offset(w * 0.24f, h * 0.26f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0x24A855F7), Color(0x14F59E0B), Color.Transparent),
            center = Offset(w * 0.78f, h * 0.34f),
            radius = w * 0.72f,
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.78f, h * 0.34f),
    )

    // Distant faint background galaxy smudges for deep-field parallax
    val smudges = listOf(Triple(0.14f, 0.14f, 12f), Triple(0.86f, 0.18f, -18f), Triple(0.22f, 0.68f, 24f), Triple(0.82f, 0.62f, -12f))
    smudges.forEach { (sx, sy, tilt) ->
        val pt = Offset(sx * w, sy * h)
        rotate(tilt, pt) {
            drawOval(
                brush = Brush.radialGradient(listOf(Color(0x44DDEEFF), Color.Transparent), center = pt, radius = 16.dp.toPx()),
                topLeft = Offset(pt.x - 16.dp.toPx(), pt.y - 5.dp.toPx()),
                size = Size(32.dp.toPx(), 10.dp.toPx()),
            )
        }
    }

    // Rich multi-spectral deep-field star population (O/B blue-white, G gold, K amber, M ruby)
    val bgStars = (108 * scale).toInt().coerceAtLeast(48)
    for (i in 0 until bgStars) {
        val sx = (((i * 67 + 19) % 100) / 100f) * w
        val sy = (((i * 41 + 7) % 100) / 100f) * h
        val twinkle = 0.25f + 0.75f * ((sin(tick * tau * (1.5f + (i % 3) * 0.7f) + i * 0.9f) + 1f) / 2f)
        val starCol = when (i % 7) {
            0 -> Color(0xFF93C5FD) // O/B hot blue-white
            1 -> Color(0xFFBAE6FD) // A ice-blue
            2 -> Color(0xFFFFF3C4) // G warm solar gold
            3 -> Color(0xFFFED7AA) // K amber
            4 -> Color(0xFFFECACA) // M ruby tint
            else -> Color.White
        }
        val r = (0.7f + (i % 4) * 0.38f).dp.toPx()
        drawCircle(
            color = starCol.copy(alpha = twinkle * 0.80f),
            radius = r,
            center = Offset(sx, sy),
        )
        // Sharp cross-glint diffraction spikes on magnitude-1 hero stars!
        if (i % 13 == 0 && twinkle > 0.58f) {
            val glen = r * 4.8f
            drawLine(starCol.copy(alpha = twinkle * 0.65f), Offset(sx - glen, sy), Offset(sx + glen, sy), strokeWidth = 0.8.dp.toPx(), cap = StrokeCap.Round)
            drawLine(starCol.copy(alpha = twinkle * 0.65f), Offset(sx, sy - glen), Offset(sx, sy + glen), strokeWidth = 0.8.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    val c = cycleSec % 480f
    // mergerProgress: 0 = separate galaxies, 1 = full inspiral collision
    val merger = when {
        c < 275f -> 0f
        c < 300f -> ((c - 275f) / 25f).let { t -> t * t * (3f - 2f * t) }
        c < 462f -> 1f
        else -> (1f - (c - 462f) / 18f).let { t -> t * t * (3f - 2f * t) }
    }
    // blackHoleAlpha: fades in right at 5:00 (300s), holds for ~3 minutes, fades back at 8:00 (480s)
    val blackHoleAlpha = when {
        c < 292f -> 0f
        c < 304f -> (c - 292f) / 12f
        c < 462f -> 1f
        else -> (1f - (c - 462f) / 18f).coerceIn(0f, 1f)
    }

    val center = Offset(w * 0.50f, h * 0.34f)
    val galaxyAlpha = (1f - blackHoleAlpha * 0.88f).coerceIn(0.12f, 1f)

    // Left: Milky Way (cool sapphire / silver / aqua barred spiral)
    // Right: Andromeda (luminous gold / amber / violet / rose grand spiral)
    val sepX = w * (0.28f * (1f - merger * 0.92f))
    val sepY = h * (0.04f * (1f - merger))
    val mwCenter = Offset(center.x - sepX, center.y - sepY)
    val andCenter = Offset(center.x + sepX, center.y + sepY)
    val spinFast = (1f + merger * 3.5f) * tick * 360f

    // Luminous gravitational tidal bridge when approaching merger
    if (merger > 0.08f && blackHoleAlpha < 0.92f) {
        drawLine(
            brush = Brush.linearGradient(
                listOf(
                    Color(0xFF7CD4FF).copy(alpha = merger * 0.52f * galaxyAlpha),
                    Color.White.copy(alpha = merger * 0.78f * galaxyAlpha),
                    Color(0xFFFFCA8A).copy(alpha = merger * 0.52f * galaxyAlpha),
                ),
                start = mwCenter,
                end = andCenter,
            ),
            start = mwCenter,
            end = andCenter,
            strokeWidth = (22f + merger * 30f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    if (galaxyAlpha > 0.05f) {
        drawSpiralGalaxy(
            center = mwCenter,
            radius = minOf(w, h) * 0.31f * (1f + merger * 0.08f),
            rotationDeg = spinFast,
            armColorOuter = Color(0xFF3E8BFF).copy(alpha = 0.62f * galaxyAlpha),
            armColorInner = Color(0xFFB5ECFF).copy(alpha = 0.84f * galaxyAlpha),
            coreColor = Color(0xFFFFFFFF).copy(alpha = 0.96f * galaxyAlpha),
            arms = 4,
            scale = scale,
            squashY = 0.56f,
            tiltDeg = -22f,
        )
        drawSpiralGalaxy(
            center = andCenter,
            radius = minOf(w, h) * 0.34f * (1f + merger * 0.08f),
            rotationDeg = -spinFast * 0.85f + 45f,
            armColorOuter = Color(0xFFB366FF).copy(alpha = 0.56f * galaxyAlpha),
            armColorInner = Color(0xFFFFC987).copy(alpha = 0.82f * galaxyAlpha),
            coreColor = Color(0xFFFFF4DC).copy(alpha = 0.96f * galaxyAlpha),
            arms = 4,
            scale = scale,
            squashY = 0.46f,
            tiltDeg = 26f,
        )
    }

    // Supermassive Black Hole formed after 5 minutes (stays for 3 minutes!)
    if (blackHoleAlpha > 0.02f) {
        drawSupermassiveBlackHole(
            center = center,
            horizonR = minOf(w, h) * 0.108f * (0.65f + blackHoleAlpha * 0.35f + smoothEnergy * 0.07f),
            alpha = blackHoleAlpha,
            tick = tick,
            tau = tau,
        )
    }
}

private fun DrawScope.drawSpiralGalaxy(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    armColorOuter: Color,
    armColorInner: Color,
    coreColor: Color,
    arms: Int,
    scale: Float,
    squashY: Float,
    tiltDeg: Float,
) {
    // Broad soft galactic halo
    drawCircle(
        brush = Brush.radialGradient(
            listOf(coreColor.copy(alpha = coreColor.alpha * 0.50f), armColorInner.copy(alpha = armColorInner.alpha * 0.28f), armColorOuter.copy(alpha = armColorOuter.alpha * 0.20f), Color.Transparent),
            center = center,
            radius = radius * 1.40f,
        ),
        radius = radius * 1.40f,
        center = center,
    )

    val tiltRad = tiltDeg * (PI / 180.0).toFloat()
    val cosT = cos(tiltRad)
    val sinT = sin(tiltRad)
    val rotRad = rotationDeg * (PI / 180.0).toFloat()
    val stepsPerArm = (26 * scale).toInt().coerceAtLeast(14)

    for (arm in 0 until arms) {
        val baseAngle = rotRad + (arm * (2.0 * PI / arms)).toFloat()
        for (s in 1..stepsPerArm) {
            val t = s.toFloat() / stepsPerArm
            val theta = baseAngle + t * 3.25f
            val localR = t * radius
            val lx = cos(theta) * localR
            val ly = sin(theta) * localR * squashY
            val px = center.x + lx * cosT - ly * sinT
            val py = center.y + lx * sinT + ly * cosT
            val dotCol = if (t < 0.44f) armColorInner else armColorOuter
            val glowR = (radius * (0.145f - t * 0.08f)).coerceAtLeast(2.5.dp.toPx())
            // Subtle dark dust lane carving slightly inside each spiral arm for realistic 3D depth
            if (s % 3 == 0 && t in 0.20f..0.75f) {
                val dlx = cos(theta - 0.14f) * localR * 0.94f
                val dly = sin(theta - 0.14f) * localR * squashY * 0.94f
                drawCircle(
                    color = Color(0xFF060814).copy(alpha = 0.26f * coreColor.alpha),
                    radius = glowR * 0.55f,
                    center = Offset(center.x + dlx * cosT - dly * sinT, center.y + dlx * sinT + dly * cosT),
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(dotCol.copy(alpha = dotCol.alpha * (1f - t * 0.50f)), Color.Transparent),
                    center = Offset(px, py),
                    radius = glowR,
                ),
                radius = glowR,
                center = Offset(px, py),
            )
            // Sparkling embedded H-II star-forming knots
            if (s % 2 == 0) {
                val knotCol = if (s % 6 == 0) Color(0xFFFCA5A5) else Color.White
                drawCircle(
                    color = knotCol.copy(alpha = (0.76f - t * 0.42f) * coreColor.alpha),
                    radius = (1.15f + (1f - t) * 1.25f).dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }
    }

    // Blazing galactic bulge core
    drawCircle(
        brush = Brush.radialGradient(
            listOf(coreColor, armColorInner.copy(alpha = armColorInner.alpha * 0.70f), Color.Transparent),
            center = center,
            radius = radius * 0.36f,
        ),
        radius = radius * 0.36f,
        center = center,
    )
}

private fun DrawScope.drawSupermassiveBlackHole(
    center: Offset,
    horizonR: Float,
    alpha: Float,
    tick: Float,
    tau: Float,
) {
    val swirl = tick * tau

    // Dramatic relativistic polar plasma jets shooting above and below the Black Hole!
    rotate(degrees = -12f, pivot = center) {
        val jetLen = horizonR * 4.4f
        val jetPulse = 0.85f + 0.15f * sin(swirl * 3f)
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color(0xFF93C5FD).copy(alpha = 0.56f * alpha * jetPulse), Color(0xFFC084FC).copy(alpha = 0.24f * alpha), Color.Transparent),
                start = Offset(center.x, center.y - horizonR * 0.9f),
                end = Offset(center.x, center.y - jetLen),
            ),
            start = Offset(center.x, center.y - horizonR * 0.9f),
            end = Offset(center.x, center.y - jetLen),
            strokeWidth = (horizonR * 0.34f).coerceAtLeast(6f),
            cap = StrokeCap.Round,
        )
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color(0xFF93C5FD).copy(alpha = 0.56f * alpha * jetPulse), Color(0xFFC084FC).copy(alpha = 0.24f * alpha), Color.Transparent),
                start = Offset(center.x, center.y + horizonR * 0.9f),
                end = Offset(center.x, center.y + jetLen),
            ),
            start = Offset(center.x, center.y + horizonR * 0.9f),
            end = Offset(center.x, center.y + jetLen),
            strokeWidth = (horizonR * 0.34f).coerceAtLeast(6f),
            cap = StrokeCap.Round,
        )
    }

    // Deep curved Einstein gravitational lensing halo (upper & lower bent plasma arcs)
    val lensOuter = horizonR * 2.28f
    drawArc(
        brush = Brush.sweepGradient(
            listOf(
                Color(0xFFFFF4D6).copy(alpha = 0.92f * alpha), // Doppler-brightened approaching side!
                Color(0xFFFF9100).copy(alpha = 0.78f * alpha),
                Color(0xFF8BE9FD).copy(alpha = 0.52f * alpha),
                Color(0xFFFFD180).copy(alpha = 0.88f * alpha),
            ),
            center = center,
        ),
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(center.x - lensOuter * 0.78f, center.y - lensOuter * 0.68f),
        size = Size(lensOuter * 1.56f, lensOuter * 1.36f),
        style = Stroke(width = (horizonR * 0.26f).coerceAtLeast(4f), cap = StrokeCap.Round),
    )

    // Accretion disk bands with Doppler brightening asymmetry (brighter white-gold on left limb)
    rotate(degrees = -12f, pivot = center) {
        for (layer in 4 downTo 0) {
            val rx = horizonR * (2.50f + layer * 0.44f)
            val ry = horizonR * (0.46f + layer * 0.13f)
            val ringCol = when (layer) {
                0 -> Color(0xFFFFF7DC)
                1 -> Color(0xFFFFC14D)
                2 -> Color(0xFFFF6D00)
                3 -> Color(0xFF70D6FF)
                else -> Color(0xFF9333EA)
            }
            drawOval(
                color = ringCol.copy(alpha = (0.82f - layer * 0.14f) * alpha),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (horizonR * (0.20f - layer * 0.022f)).coerceAtLeast(2.4f)),
            )
        }
        // Relativistic Doppler hot-spot glow on the approaching left edge
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.86f * alpha), Color(0xFFFFD180).copy(alpha = 0.44f * alpha), Color.Transparent),
                center = Offset(center.x - horizonR * 2.15f, center.y),
                radius = horizonR * 0.95f,
            ),
            radius = horizonR * 0.95f,
            center = Offset(center.x - horizonR * 2.15f, center.y),
        )
        // Orbiting relativistic plasma knots
        for (k in 0 until 10) {
            val a = swirl * 2.2f + k * (tau / 10f)
            val px = center.x + cos(a) * horizonR * 2.48f
            val py = center.y + sin(a) * horizonR * 0.44f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.90f * alpha), Color(0xFFFFB74D).copy(alpha = 0.48f * alpha), Color.Transparent),
                    center = Offset(px, py),
                    radius = horizonR * 0.44f,
                ),
                radius = horizonR * 0.44f,
                center = Offset(px, py),
            )
        }
    }

    // Event horizon pure pitch-black shadow sphere
    drawCircle(color = Color.Black.copy(alpha = alpha), radius = horizonR, center = center)

    // Razor-sharp golden-white photon ring framing the event horizon
    drawCircle(
        color = Color(0xFFFFF8E2).copy(alpha = 0.96f * alpha),
        radius = horizonR * 1.03f,
        center = center,
        style = Stroke(width = 2.8.dp.toPx()),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.Transparent, Color(0xFFFFB74D).copy(alpha = 0.48f * alpha), Color.Transparent),
            center = center,
            radius = horizonR * 1.62f,
        ),
        radius = horizonR * 1.62f,
        center = center,
    )
}

/**
 * 3-layer parallax falling crystalline Snowflakes VFX + subtle cold aurora shimmer ribbons when typing:
 *  1) Atmospheric distant snow mist
 *  2) Twinkling icy diamond specks
 *  3) Large sharp double-barbed 6-branch dendrite snowflakes with luminous glow halos
 */
private fun DrawScope.drawSnowflakesVfx(
    w: Float,
    h: Float,
    tick: Float,
    smoothEnergy: Float,
    scale: Float,
) {
    val tau = (2.0 * PI).toFloat()
    val boost = 1f + smoothEnergy * 0.48f

    // Subtle cold aurora shimmer ribbon near the top edge that intensifies when typing!
    if (smoothEnergy > 0.04f) {
        val shift = sin(tick * tau) * 32.dp.toPx()
        drawOval(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFF67E8F9).copy(alpha = (0.18f + smoothEnergy * 0.22f).coerceIn(0f, 0.36f)),
                    Color(0xFF818CF8).copy(alpha = (0.10f + smoothEnergy * 0.14f).coerceIn(0f, 0.24f)),
                    Color.Transparent,
                ),
                center = Offset(w * 0.50f + shift, h * 0.06f),
                radius = w * 0.68f,
            ),
            topLeft = Offset(-w * 0.18f + shift, -h * 0.10f),
            size = Size(w * 1.36f, h * 0.32f),
        )
    }

    // 1. Soft atmospheric background snow mist bokeh
    val softCount = (36 * scale).toInt().coerceAtLeast(16)
    for (i in 0 until softCount) {
        val speed = 0.65f + (i % 4) * 0.24f
        val progress = (tick * speed + i * 0.11f) % 1f
        val sway = sin(tick * tau * 1.4f + i * 1.7f) * 20.dp.toPx()
        val x = (((i * 61 + 29) % 100) / 100f) * w + sway
        val y = progress * (h + 44.dp.toPx()) - 22.dp.toPx()
        val r = (2.0f + (i % 3) * 1.5f).dp.toPx()
        val a = (0.28f + (i % 3) * 0.14f) * boost
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = a.coerceIn(0f, 0.9f)), Color(0xFFB3E5FC).copy(alpha = (a * 0.42f).coerceIn(0f, 0.5f)), Color.Transparent),
                center = Offset(x, y),
                radius = r * 2.4f,
            ),
            radius = r * 2.4f,
            center = Offset(x, y),
        )
    }

    // 2. Twinkling micro ice-diamond specks floating in mid-air
    val speckCount = (20 * scale).toInt().coerceAtLeast(10)
    for (i in 0 until speckCount) {
        val progress = (tick * (0.9f + (i % 3) * 0.3f) + i * 0.17f) % 1f
        val sx = (((i * 83 + 17) % 97) / 97f) * w + cos(tick * tau + i) * 14.dp.toPx()
        val sy = progress * h
        val tw = 0.3f + 0.7f * ((sin(tick * tau * 3f + i * 1.9f) + 1f) / 2f)
        val a = (tw * 0.75f * boost).coerceIn(0f, 1f)
        val sr = 1.6.dp.toPx()
        drawCircle(color = Color(0xFFE0F7FA).copy(alpha = a), radius = sr, center = Offset(sx, sy))
    }

    // 3. Large crisp rotating double-barbed 6-branch dendrite snowflakes with faint glow halos!
    val crystalCount = (22 * scale).toInt().coerceAtLeast(10)
    for (i in 0 until crystalCount) {
        val speed = 0.52f + (i % 5) * 0.18f
        val progress = (tick * speed + i * 0.19f) % 1f
        val sway = sin(tick * tau * 2.0f + i * 1.3f) * 30.dp.toPx()
        val cx = (((i * 73 + 11) % 97) / 97f) * w + sway
        val cy = progress * (h + 72.dp.toPx()) - 36.dp.toPx()
        val r = (5.4f + (i % 4) * 2.6f).dp.toPx()
        val rotRad = tick * tau * (if (i % 2 == 0) 1f else -1f) + i * 0.8f
        val alpha = ((0.60f + (i % 3) * 0.14f) * boost).coerceIn(0f, 0.96f)
        val strokeW = (1.15f + (i % 2) * 0.45f).dp.toPx()

        // Delicate luminous frost halo behind larger crystals
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFB3EEFF).copy(alpha = alpha * 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.45f,
            ),
            radius = r * 1.45f,
            center = Offset(cx, cy),
        )

        for (arm in 0 until 6) {
            val a = rotRad + arm * (PI / 3.0).toFloat()
            val dx = cos(a)
            val dy = sin(a)
            val end = Offset(cx + dx * r, cy + dy * r)
            // Main crystalline spine
            drawLine(
                color = Color(0xFFF0FAFF).copy(alpha = alpha),
                start = Offset(cx, cy),
                end = end,
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            // Outer V-shaped dendrite barbs
            val branchPt1 = Offset(cx + dx * r * 0.64f, cy + dy * r * 0.64f)
            val barbLen1 = r * 0.34f
            drawLine(Color(0xFFB3EEFF).copy(alpha = alpha * 0.90f), branchPt1, Offset(branchPt1.x + cos(a + 0.65f) * barbLen1, branchPt1.y + sin(a + 0.65f) * barbLen1), strokeWidth = strokeW * 0.78f, cap = StrokeCap.Round)
            drawLine(Color(0xFFB3EEFF).copy(alpha = alpha * 0.90f), branchPt1, Offset(branchPt1.x + cos(a - 0.65f) * barbLen1, branchPt1.y + sin(a - 0.65f) * barbLen1), strokeWidth = strokeW * 0.78f, cap = StrokeCap.Round)
            // Inner smaller dendrite barbs for authentic hexagonal geometry
            val branchPt2 = Offset(cx + dx * r * 0.36f, cy + dy * r * 0.36f)
            val barbLen2 = r * 0.22f
            drawLine(Color(0xFFE0F7FA).copy(alpha = alpha * 0.78f), branchPt2, Offset(branchPt2.x + cos(a + 0.72f) * barbLen2, branchPt2.y + sin(a + 0.72f) * barbLen2), strokeWidth = strokeW * 0.68f, cap = StrokeCap.Round)
            drawLine(Color(0xFFE0F7FA).copy(alpha = alpha * 0.78f), branchPt2, Offset(branchPt2.x + cos(a - 0.72f) * barbLen2, branchPt2.y + sin(a - 0.72f) * barbLen2), strokeWidth = strokeW * 0.68f, cap = StrokeCap.Round)
        }
        // Bright diamond center core
        drawCircle(
            color = Color.White.copy(alpha = (alpha + 0.16f).coerceIn(0f, 1f)),
            radius = strokeW * 1.25f,
            center = Offset(cx, cy),
        )
    }
}
