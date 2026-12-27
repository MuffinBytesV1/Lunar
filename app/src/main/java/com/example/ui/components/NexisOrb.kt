package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.diagnostics.LocalDevicePerformance
import com.example.data.preferences.LunarBackdropTheme
import com.example.data.preferences.LunarOrbStyle
import com.example.data.preferences.LunarVfxPreset
import com.example.data.voice.VoicePhase
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeCore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitSpark(
    val radiusFrac: Float,
    val speedMult: Float,
    val phaseOffset: Float,
    val tiltDeg: Float,
    val sizeDp: Float,
    val baseAlpha: Float,
)

private val StarOrbitSparks = listOf(
    OrbitSpark(1.26f, 1.0f, 0.0f, -18f, 2.3f, 0.90f),
    OrbitSpark(1.38f, -1.0f, 1.2f, 22f, 1.7f, 0.78f),
    OrbitSpark(1.44f, 1.0f, 2.4f, -14f, 2.0f, 0.82f),
    OrbitSpark(1.32f, -1.0f, 3.3f, 28f, 1.5f, 0.70f),
    OrbitSpark(1.50f, 1.0f, 4.1f, -24f, 2.5f, 0.74f),
    OrbitSpark(1.24f, -1.0f, 5.0f, 12f, 1.7f, 0.86f),
    OrbitSpark(1.55f, 1.0f, 5.6f, 34f, 1.5f, 0.62f),
    OrbitSpark(1.40f, -1.0f, 0.7f, -32f, 2.1f, 0.75f),
    OrbitSpark(1.60f, 1.0f, 2.9f, 8f, 1.8f, 0.58f),
    OrbitSpark(1.29f, 1.0f, 1.9f, 40f, 1.4f, 0.80f),
    OrbitSpark(1.48f, -1.0f, 4.7f, -8f, 2.2f, 0.68f),
    OrbitSpark(1.35f, 1.0f, 3.8f, -36f, 1.6f, 0.72f),
)

/**
 * Multi-world celestial orb centerpiece supporting the Blazing Star, Earth, Saturn (with 3D rings),
 * Mars, Jupiter (with Great Red Spot), Neptune, Amber Moon, and Lava Exoplanet — reacting live
 * to voice amplitude, typing energy, and user performance preferences.
 */
@Composable
fun NexisOrb(
    phase: VoicePhase,
    amplitude: Float = 0f,
    energy: Float = 0f,
    overrideStyle: LunarOrbStyle? = null,
    modifier: Modifier = Modifier,
) {
    val extras = LocalNexisVisualExtras.current
    val perf = LocalDevicePerformance.current
    val orbStyle = overrideStyle ?: extras.visualState.orbStyle
    val glowMult = extras.glowAlphaMultiplier
    val reduced = extras.reducedMotion

    val smoothedAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "starAmplitude",
    )

    val smoothedEnergy by animateFloatAsState(
        targetValue = energy.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 260f),
        label = "starEnergy",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "lunarOrbTransition")
    val slowSpin by if (reduced) {
        animateFloatAsState(targetValue = 0f, label = "staticSpin")
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 46000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "starSpin",
        )
    }

    val shimmer by if (reduced) {
        animateFloatAsState(targetValue = 0.25f, label = "reducedShimmer")
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (phase) {
                        VoicePhase.THINKING -> 950
                        VoicePhase.SPEAKING -> 1600
                        VoicePhase.LISTENING -> 2100
                        VoicePhase.ERROR -> 4800
                        VoicePhase.IDLE -> 6400
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "starShimmer",
        )
    }

    val flameTick by if (reduced) {
        animateFloatAsState(targetValue = 0.3f, label = "reducedFlame")
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1750, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "flameTick",
        )
    }

    val breathe by if (reduced) {
        animateFloatAsState(targetValue = 0.5f, label = "reducedBreathe")
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (phase) {
                        VoicePhase.SPEAKING -> 760
                        VoicePhase.LISTENING -> 900
                        VoicePhase.THINKING -> 1100
                        VoicePhase.ERROR -> 2400
                        VoicePhase.IDLE -> 2900
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "starBreathe",
        )
    }

    val scaleBoost = when (phase) {
        VoicePhase.LISTENING -> 1f + smoothedAmp * 0.13f + sin(breathe * PI).toFloat() * 0.03f
        VoicePhase.SPEAKING -> 1f + sin(breathe * PI).toFloat() * 0.08f + 0.03f
        VoicePhase.THINKING -> 0.99f + sin(breathe * PI).toFloat() * 0.04f
        VoicePhase.ERROR -> 0.95f
        VoicePhase.IDLE -> 1f + sin(breathe * PI).toFloat() * 0.025f + smoothedEnergy * 0.06f
    }

    val isError = phase == VoicePhase.ERROR
    val accent = if (isError) Color(0xFFE86A4A) else orbStyle.accentColor
    val litHighlight = if (isError) Color(0xFFFFB19A) else Color(0xFFFFFBE8)

    val previewPainter = if (LocalInspectionMode.current && orbStyle == LunarOrbStyle.STAR) {
        painterResource(R.drawable.img_solar_star)
    } else {
        null
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // 1. Atmosphere / corona / solar fire / Saturn back ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val tau = (2.0 * PI).toFloat()
            val starRadius = minDim * 0.285f * scaleBoost
            val coronaRadius = minDim * (0.56f + smoothedEnergy * 0.12f) * scaleBoost
            val coronaAlpha = (when (phase) {
                VoicePhase.LISTENING -> 0.60f + smoothedAmp * 0.18f
                VoicePhase.SPEAKING -> 0.56f + sin(breathe * PI).toFloat() * 0.14f
                VoicePhase.THINKING -> 0.52f + sin(breathe * PI).toFloat() * 0.08f
                VoicePhase.ERROR -> 0.34f
                VoicePhase.IDLE -> 0.44f + sin(breathe * PI).toFloat() * 0.06f + smoothedEnergy * 0.26f
            } * glowMult).coerceIn(0.16f, 0.90f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        litHighlight.copy(alpha = (coronaAlpha * 0.55f).coerceIn(0f, 0.65f)),
                        accent.copy(alpha = coronaAlpha),
                        accent.copy(alpha = (coronaAlpha * 0.38f).coerceIn(0.04f, 0.42f)),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = coronaRadius,
                ),
                radius = coronaRadius,
                center = center,
            )

            if (orbStyle == LunarOrbStyle.STAR) {
                drawSolarFireRing(
                    center = center,
                    starRadius = starRadius,
                    flamePhase = flameTick * tau,
                    flameCount = perf.flameLayerCount,
                    intensity = (0.62f + smoothedEnergy * 0.78f + smoothedAmp * 0.45f).coerceIn(0.50f, 1.50f),
                    outerColor = Color(0xFFE64300),
                    midColor = NexisOrange,
                    innerColor = Color(0xFFFFCB68),
                    coreColor = litHighlight,
                )
                drawDiffractionSpikes(
                    center = center,
                    reach = minDim * (0.48f + smoothedEnergy * 0.14f + sin(breathe * PI).toFloat() * 0.03f),
                    alpha = (0.42f + smoothedEnergy * 0.46f + smoothedAmp * 0.24f).coerceIn(0.28f, 0.95f),
                    coreColor = litHighlight,
                    tintColor = accent,
                )
            } else if (orbStyle == LunarOrbStyle.CHRISTMAS_MOON) {
                // Silvery-cyan frosted moonbeam diffraction rays that brighten dramatically while typing!
                drawDiffractionSpikes(
                    center = Offset(center.x, center.y + starRadius * 0.14f),
                    reach = minDim * (0.48f + smoothedEnergy * 0.18f + sin(breathe * PI).toFloat() * 0.03f),
                    alpha = (0.30f + smoothedEnergy * 0.56f + smoothedAmp * 0.28f).coerceIn(0.22f, 0.96f),
                    coreColor = Color(0xFFFFFFFF),
                    tintColor = Color(0xFF9BE7FF),
                )
            } else if (orbStyle == LunarOrbStyle.SATURN) {
                drawSaturnRingHalf(center, starRadius, isFront = false)
            } else if (orbStyle == LunarOrbStyle.EXOPLANET) {
                drawSolarFireRing(
                    center = center,
                    starRadius = starRadius * 0.96f,
                    flamePhase = flameTick * tau,
                    flameCount = perf.flameLayerCount.coerceAtMost(8),
                    intensity = (0.42f + smoothedEnergy * 0.55f).coerceIn(0.32f, 1.0f),
                    outerColor = Color(0xFF8E1B08),
                    midColor = Color(0xFFFF5722),
                    innerColor = Color(0xFFFFAB40),
                    coreColor = Color(0xFFFFE5B8),
                )
            }
        }

        // 2. Center celestial globe: Christmas Santa Moon, Solar Star, or custom planet globe
        if (orbStyle == LunarOrbStyle.STAR) {
            AsyncImage(
                model = R.drawable.img_solar_star,
                contentDescription = "Lunar blazing star",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize(0.76f)
                    .graphicsLayer {
                        scaleX = scaleBoost
                        scaleY = scaleBoost
                        rotationZ = slowSpin
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.radialGradient(
                                0.00f to Color.White,
                                0.62f to Color.White,
                                0.84f to Color.White.copy(alpha = 0.55f),
                                1.00f to Color.Transparent,
                                center = center,
                                radius = size.minDimension * 0.50f,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        } else if (orbStyle == LunarOrbStyle.CHRISTMAS_MOON) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.545f)
                val r = size.minDimension * 0.275f * scaleBoost
                drawChristmasMoonWithHat(
                    center = center,
                    r = r,
                    shimmer = shimmer,
                    energy = smoothedEnergy.coerceAtLeast(smoothedAmp * 0.8f),
                    glowMult = glowMult,
                    pomBob = sin(breathe * PI).toFloat(),
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.295f * scaleBoost
                drawPlanetGlobe(orbStyle, center, r, shimmer)
            }
        }

        // 3. Foreground rings (Saturn), shockwave pulse, core bloom, and orbiting embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val tau = (2.0 * PI).toFloat()
            val angle = shimmer * tau
            val starRadius = minDim * 0.285f * scaleBoost

            if (orbStyle == LunarOrbStyle.SATURN) {
                drawSaturnRingHalf(center, starRadius, isFront = true)
            }

            if (smoothedEnergy > 0.05f || smoothedAmp > 0.05f) {
                val coreBoost = (smoothedEnergy * 0.36f + smoothedAmp * 0.30f).coerceIn(0f, 0.62f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = coreBoost * 0.72f),
                            accent.copy(alpha = coreBoost * 0.35f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = starRadius * 0.85f,
                    ),
                    radius = starRadius * 0.85f,
                    center = center,
                )
                if (!reduced) {
                    val shockT = flameTick
                    val shockR = starRadius * (1.04f + shockT * 0.82f)
                    val shockAlpha = ((1f - shockT) * (0.26f + smoothedEnergy * 0.28f + smoothedAmp * 0.24f))
                        .coerceIn(0f, 0.54f)
                    drawCircle(
                        color = accent.copy(alpha = shockAlpha),
                        radius = shockR,
                        center = center,
                        style = Stroke(width = (1.5f + (1f - shockT) * 1.6f).dp.toPx()),
                    )
                }
            }

            val sparkIntensity = (0.58f + smoothedEnergy * 0.68f + smoothedAmp * 0.35f).coerceIn(0.45f, 1.40f)
            StarOrbitSparks.take(perf.sparkCount).forEach { spark ->
                val a = angle * spark.speedMult + spark.phaseOffset
                val tiltRad = spark.tiltDeg * (PI / 180.0).toFloat()
                val rx = starRadius * spark.radiusFrac * (1f + smoothedEnergy * 0.06f)
                val ry = rx * 0.42f
                val localX = cos(a) * rx
                val localY = sin(a) * ry
                val rotX = localX * cos(tiltRad) - localY * sin(tiltRad)
                val rotY = localX * sin(tiltRad) + localY * cos(tiltRad)
                val pos = Offset(center.x + rotX, center.y + rotY)
                val twinkle = 0.55f + 0.45f * sin(a * 2.5f + spark.phaseOffset)
                val sAlpha = (spark.baseAlpha * twinkle * sparkIntensity).coerceIn(0f, 1f)
                val dotR = (spark.sizeDp * (0.9f + smoothedEnergy * 0.35f)).dp.toPx()

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(litHighlight.copy(alpha = sAlpha), accent.copy(alpha = sAlpha * 0.55f), Color.Transparent),
                        center = pos,
                        radius = dotR * 2.9f,
                    ),
                    radius = dotR * 2.9f,
                    center = pos,
                )
                drawCircle(color = Color.White.copy(alpha = sAlpha * 0.94f), radius = dotR * 0.60f, center = pos)
            }
        }
    }
}

private fun DrawScope.drawPlanetGlobe(
    style: LunarOrbStyle,
    center: Offset,
    r: Float,
    spin: Float,
) {
    val clip = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = center.x - r,
                top = center.y - r,
                right = center.x + r,
                bottom = center.y + r,
            )
        )
    }
    val lightPos = Offset(center.x - r * 0.38f, center.y - r * 0.36f)
    val drift = (spin - 0.5f) * r * 0.45f

    clipPath(clip) {
        when (style) {
            LunarOrbStyle.EARTH -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF42A5F5), Color(0xFF1565C0), Color(0xFF0A2458)),
                        center = lightPos,
                        radius = r * 1.4f,
                    ),
                    radius = r,
                    center = center,
                )
                // Continents
                drawOval(Color(0xFF2E7D32).copy(alpha = 0.88f), Offset(center.x - r * 0.6f + drift, center.y - r * 0.35f), Size(r * 0.72f, r * 0.52f))
                drawOval(Color(0xFF43A047).copy(alpha = 0.82f), Offset(center.x + r * 0.1f + drift, center.y - r * 0.18f), Size(r * 0.62f, r * 0.58f))
                drawOval(Color(0xFF689F38).copy(alpha = 0.72f), Offset(center.x - r * 0.25f + drift, center.y + r * 0.28f), Size(r * 0.50f, r * 0.34f))
                // Swirling clouds
                drawOval(Color.White.copy(alpha = 0.46f), Offset(center.x - r * 0.85f - drift * 0.6f, center.y - r * 0.48f), Size(r * 1.2f, r * 0.18f))
                drawOval(Color.White.copy(alpha = 0.36f), Offset(center.x - r * 0.45f + drift * 0.5f, center.y + r * 0.18f), Size(r * 1.3f, r * 0.16f))
            }
            LunarOrbStyle.MARS -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF8A65), Color(0xFFD84315), Color(0xFF5A1A0B)),
                        center = lightPos,
                        radius = r * 1.45f,
                    ),
                    radius = r,
                    center = center,
                )
                drawOval(Color(0xFF8D3219).copy(alpha = 0.62f), Offset(center.x - r * 0.7f + drift, center.y - r * 0.12f), Size(r * 0.95f, r * 0.28f))
                drawOval(Color(0xFFA84224).copy(alpha = 0.50f), Offset(center.x - r * 0.15f + drift, center.y + r * 0.22f), Size(r * 0.85f, r * 0.25f))
                // Polar ice cap
                drawOval(Color(0xFFFFEFE6).copy(alpha = 0.72f), Offset(center.x - r * 0.32f, center.y - r * 0.98f), Size(r * 0.64f, r * 0.24f))
            }
            LunarOrbStyle.JUPITER -> {
                drawCircle(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFC4A181),
                            Color(0xFFE6C5A1),
                            Color(0xFFB86B43),
                            Color(0xFFF0D4B2),
                            Color(0xFF9E5A38),
                            Color(0xFFDAB998),
                            Color(0xFF8A5D44),
                        ),
                        startY = center.y - r,
                        endY = center.y + r,
                    ),
                    radius = r,
                    center = center,
                )
                // Great Red Spot
                drawOval(
                    color = Color(0xFFC84B31).copy(alpha = 0.92f),
                    topLeft = Offset(center.x + r * 0.05f + drift * 0.5f, center.y + r * 0.14f),
                    size = Size(r * 0.44f, r * 0.24f),
                )
            }
            LunarOrbStyle.SATURN -> {
                drawCircle(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFD8BE8F),
                            Color(0xFFF2DFB6),
                            Color(0xFFC9A66B),
                            Color(0xFFEDD6A3),
                            Color(0xFFAD8B58),
                            Color(0xFFD4BA88),
                        ),
                        startY = center.y - r,
                        endY = center.y + r,
                    ),
                    radius = r,
                    center = center,
                )
            }
            LunarOrbStyle.NEPTUNE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF64B5F6), Color(0xFF2855D6), Color(0xFF0A1652)),
                        center = lightPos,
                        radius = r * 1.45f,
                    ),
                    radius = r,
                    center = center,
                )
                drawOval(Color(0xFFB3E5FC).copy(alpha = 0.34f), Offset(center.x - r * 0.9f + drift, center.y - r * 0.35f), Size(r * 1.8f, r * 0.14f))
                drawOval(Color(0xFF1A237E).copy(alpha = 0.46f), Offset(center.x - r * 0.35f + drift, center.y + r * 0.12f), Size(r * 0.48f, r * 0.24f))
            }
            LunarOrbStyle.MOON -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFE5B8), Color(0xFFF5A65B), Color(0xFFB85C1C), Color(0xFF3E1907)),
                        center = lightPos,
                        radius = r * 1.45f,
                    ),
                    radius = r,
                    center = center,
                )
                val craters = listOf(
                    Triple(-0.34f, -0.20f, 0.18f),
                    Triple(0.24f, -0.30f, 0.13f),
                    Triple(0.18f, 0.26f, 0.21f),
                    Triple(-0.22f, 0.38f, 0.14f),
                    Triple(0.02f, -0.04f, 0.10f),
                )
                craters.forEach { (cx, cy, cr) ->
                    drawCircle(
                        color = Color(0xFF5A250A).copy(alpha = 0.38f),
                        radius = r * cr,
                        center = Offset(center.x + r * cx, center.y + r * cy),
                    )
                }
            }
            LunarOrbStyle.EXOPLANET -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF3A1A14), Color(0xFF1B0D0C), Color(0xFF0A0607)),
                        center = lightPos,
                        radius = r * 1.45f,
                    ),
                    radius = r,
                    center = center,
                )
                // Glowing molten lava rivers
                val lavaStroke = Stroke(width = (r * 0.055f).coerceAtLeast(2f))
                val vein1 = Path().apply {
                    moveTo(center.x - r * 0.8f, center.y - r * 0.1f)
                    quadraticTo(center.x - r * 0.1f, center.y - r * 0.4f, center.x + r * 0.7f, center.y + r * 0.2f)
                }
                val vein2 = Path().apply {
                    moveTo(center.x - r * 0.4f, center.y + r * 0.65f)
                    quadraticTo(center.x + r * 0.1f, center.y + r * 0.05f, center.x + r * 0.5f, center.y - r * 0.6f)
                }
                drawPath(vein1, color = Color(0xFFFF6D00), style = lavaStroke)
                drawPath(vein2, color = Color(0xFFFFAB00), style = lavaStroke)
            }
            LunarOrbStyle.STAR, LunarOrbStyle.CHRISTMAS_MOON -> Unit
        }

        // Realistic dark terminator shadow giving every planet crisp 3D sphere depth
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color.Transparent,
                0.56f to Color.Transparent,
                0.86f to Color.Black.copy(alpha = 0.46f),
                1.00f to Color.Black.copy(alpha = 0.78f),
                center = Offset(center.x - r * 0.26f, center.y - r * 0.26f),
                radius = r * 1.32f,
            ),
            radius = r,
            center = center,
        )
    }

    // Thin luminous atmospheric rim light
    drawCircle(
        color = style.accentColor.copy(alpha = 0.52f),
        radius = r,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
    )
}

private fun DrawScope.drawSaturnRingHalf(center: Offset, planetRadius: Float, isFront: Boolean) {
    val rx = planetRadius * 2.02f
    val ry = planetRadius * 0.52f
    rotate(degrees = -18f, pivot = center) {
        val startAngle = if (isFront) 0f else 180f
        val bands = listOf(
            Triple(1.00f, 11.dp.toPx(), Color(0xFFE7D0A0).copy(alpha = if (isFront) 0.72f else 0.42f)),
            Triple(0.86f, 7.dp.toPx(), Color(0xFFC4A574).copy(alpha = if (isFront) 0.64f else 0.36f)),
            Triple(0.74f, 4.dp.toPx(), Color(0xFFF5E6C4).copy(alpha = if (isFront) 0.50f else 0.28f)),
        )
        bands.forEach { (scale, strokeW, color) ->
            val w = rx * scale
            val h = ry * scale
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - w, center.y - h),
                size = Size(w * 2f, h * 2f),
                style = Stroke(width = strokeW),
            )
        }
    }
}

private fun DrawScope.drawDiffractionSpikes(
    center: Offset,
    reach: Float,
    alpha: Float,
    coreColor: Color,
    tintColor: Color,
) {
    val anglesDeg = listOf(0f, 90f, 45f, 135f)
    anglesDeg.forEachIndexed { idx, deg ->
        val isMajor = idx < 2
        val len = if (isMajor) reach else reach * 0.56f
        val halfThick = (if (isMajor) 2.2.dp else 1.2.dp).toPx()
        val aRad = deg * (PI / 180.0).toFloat()
        val dx = cos(aRad)
        val dy = sin(aRad)
        val nx = -dy * halfThick
        val ny = dx * halfThick

        val path = Path().apply {
            moveTo(center.x - dx * len, center.y - dy * len)
            lineTo(center.x + nx, center.y + ny)
            lineTo(center.x + dx * len, center.y + dy * len)
            lineTo(center.x - nx, center.y - ny)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(
                    coreColor.copy(alpha = alpha * (if (isMajor) 0.90f else 0.55f)),
                    tintColor.copy(alpha = alpha * (if (isMajor) 0.45f else 0.25f)),
                    Color.Transparent,
                ),
                center = center,
                radius = len,
            ),
        )
    }
}

private fun DrawScope.drawSolarFireRing(
    center: Offset,
    starRadius: Float,
    flamePhase: Float,
    flameCount: Int,
    intensity: Float,
    outerColor: Color,
    midColor: Color,
    innerColor: Color,
    coreColor: Color,
) {
    val tau = (2.0 * PI).toFloat()
    val count = flameCount.coerceAtLeast(5)
    for (i in 0 until count) {
        val baseAngle = (i.toFloat() / count.toFloat()) * tau
        val flicker = 0.5f + 0.5f * sin(flamePhase * 2f + i * 1.9f)
        val sway = sin(flamePhase + i * 1.3f) * 0.08f
        val flameAngle = baseAngle + sway
        val reach = starRadius * (0.30f + 0.24f * flicker) * intensity
        val spread = 0.27f + 0.09f * (i % 3) * 0.5f
        val tipDist = starRadius * 0.98f + reach
        val baseR = starRadius * 0.86f

        val flamePath = Path().apply {
            moveTo(center.x + cos(flameAngle - spread) * baseR, center.y + sin(flameAngle - spread) * baseR)
            quadraticTo(
                center.x + cos(flameAngle - spread * 0.72f) * (starRadius + reach * 0.58f),
                center.y + sin(flameAngle - spread * 0.72f) * (starRadius + reach * 0.58f),
                center.x + cos(flameAngle + sway * 1.6f) * tipDist,
                center.y + sin(flameAngle + sway * 1.6f) * tipDist,
            )
            quadraticTo(
                center.x + cos(flameAngle + spread * 0.72f) * (starRadius + reach * 0.58f),
                center.y + sin(flameAngle + spread * 0.72f) * (starRadius + reach * 0.58f),
                center.x + cos(flameAngle + spread) * baseR,
                center.y + sin(flameAngle + spread) * baseR,
            )
            close()
        }

        drawPath(
            path = flamePath,
            brush = Brush.radialGradient(
                colors = listOf(
                    coreColor.copy(alpha = (0.62f * intensity).coerceIn(0f, 0.88f)),
                    innerColor.copy(alpha = (0.68f * intensity).coerceIn(0f, 0.88f)),
                    midColor.copy(alpha = (0.58f * intensity).coerceIn(0f, 0.80f)),
                    outerColor.copy(alpha = (0.30f * intensity).coerceIn(0f, 0.48f)),
                    Color.Transparent,
                ),
                center = Offset(center.x + cos(flameAngle) * (starRadius * 0.94f), center.y + sin(flameAngle) * (starRadius * 0.94f)),
                radius = reach * 1.35f + starRadius * 0.25f,
            ),
        )
    }
}

/**
 * Extremely detailed procedural full moon wearing a plush red-velvet Santa hat with scalloped snow-white fur
 * trim and a softly bobbing pom-pom. Glows intensely with cool cyan-silver moonbeams while typing or speaking.
 */
private fun DrawScope.drawChristmasMoonWithHat(
    center: Offset,
    r: Float,
    shimmer: Float,
    energy: Float,
    glowMult: Float,
    pomBob: Float,
) {
    val lightPos = Offset(center.x - r * 0.34f, center.y - r * 0.30f)
    val tau = (2.0 * PI).toFloat()

    // 1. Multi-layer frosty moonlight aura + authentic 22-degree atmospheric ice-crystal halo ring
    val auraAlpha = ((0.46f + energy * 0.46f) * glowMult).coerceIn(0.20f, 0.96f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = auraAlpha * 0.72f),
                Color(0xFF9BE7FF).copy(alpha = auraAlpha * 0.56f),
                Color(0xFF4C8EC9).copy(alpha = auraAlpha * 0.28f),
                Color.Transparent,
            ),
            center = center,
            radius = r * (1.88f + energy * 0.40f),
        ),
        radius = r * (1.88f + energy * 0.40f),
        center = center,
    )
    // Shimmering 22° ice-crystal halo arc framing the winter moon
    val haloRadius = r * (1.42f + energy * 0.14f)
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFFB3E5FC).copy(alpha = 0.08f + energy * 0.16f),
                Color(0xFFFFFFFF).copy(alpha = 0.26f + energy * 0.28f),
                Color(0xFF80DEEA).copy(alpha = 0.12f + energy * 0.18f),
                Color(0xFFD1C4E9).copy(alpha = 0.18f + energy * 0.20f),
                Color(0xFFB3E5FC).copy(alpha = 0.08f + energy * 0.16f),
            ),
            center = center,
        ),
        radius = haloRadius,
        center = center,
        style = Stroke(width = (1.6f + energy * 1.4f).dp.toPx()),
    )

    // Drifting diamond frost crystals orbiting outside the lunar halo
    for (i in 0 until 12) {
        val a = shimmer * tau * (if (i % 2 == 0) 0.5f else -0.35f) + i * (tau / 12f)
        val dist = r * (1.22f + (i % 3) * 0.16f)
        val px = center.x + cos(a) * dist
        val py = center.y + sin(a) * dist
        val tw = 0.35f + 0.65f * ((sin(shimmer * tau * 3f + i * 1.7f) + 1f) / 2f)
        val fa = (tw * (0.48f + energy * 0.45f)).coerceIn(0f, 1f)
        val cr = (1.8f + (i % 2) * 1.1f).dp.toPx()
        drawLine(Color.White.copy(alpha = fa), Offset(px - cr, py), Offset(px + cr, py), strokeWidth = 0.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color(0xFFB3EEFF).copy(alpha = fa), Offset(px, py - cr), Offset(px, py + cr), strokeWidth = 0.8.dp.toPx(), cap = StrokeCap.Round)
    }

    val moonClip = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = center.x - r,
                top = center.y - r,
                right = center.x + r,
                bottom = center.y + r,
            )
        )
    }

    clipPath(moonClip) {
        // 2. High-albedo pearlescent regolith base with nuanced silver-slate falloff
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color(0xFFFFFFFF),
                0.32f to Color(0xFFEEF3F9),
                0.62f to Color(0xFFC5D0DF),
                0.86f to Color(0xFF8A99AF),
                1.00f to Color(0xFF4A566B),
                center = lightPos,
                radius = r * 1.50f,
            ),
            radius = r,
            center = center,
        )

        // 3. 12 overlapping dark basalt lunar maria basins with feathered irregular shorelines
        val maria = listOf(
            Triple(Offset(-0.36f, -0.14f), Size(0.72f, 0.76f), 0.36f), // Oceanus Procellarum
            Triple(Offset(-0.56f, 0.08f), Size(0.42f, 0.48f), 0.28f),  // Procellarum west lobe
            Triple(Offset(-0.18f, -0.34f), Size(0.48f, 0.40f), 0.42f), // Mare Imbrium
            Triple(Offset(-0.04f, -0.18f), Size(0.32f, 0.26f), 0.25f), // Sinus Aestuum
            Triple(Offset(0.20f, -0.22f), Size(0.38f, 0.34f), 0.39f),  // Mare Serenitatis
            Triple(Offset(0.34f, 0.06f), Size(0.44f, 0.36f), 0.36f),   // Mare Tranquillitatis
            Triple(Offset(0.56f, 0.16f), Size(0.32f, 0.28f), 0.30f),   // Mare Fecunditatis
            Triple(Offset(0.62f, -0.18f), Size(0.24f, 0.30f), 0.44f),  // Mare Crisium
            Triple(Offset(0.20f, 0.34f), Size(0.34f, 0.26f), 0.31f),   // Mare Nectaris
            Triple(Offset(-0.24f, 0.26f), Size(0.36f, 0.30f), 0.29f),  // Mare Nubium
            Triple(Offset(-0.46f, 0.34f), Size(0.28f, 0.24f), 0.28f),  // Mare Humorum
            Triple(Offset(0.02f, -0.52f), Size(0.52f, 0.18f), 0.32f),  // Mare Frigoris
        )
        maria.forEach { (off, sz, a) ->
            val mCenter = Offset(center.x + off.x * r, center.y + off.y * r)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF47556B).copy(alpha = a),
                        Color(0xFF63728A).copy(alpha = a * 0.68f),
                        Color(0xFF7B8BA3).copy(alpha = a * 0.30f),
                        Color.Transparent,
                    ),
                    center = mCenter,
                    radius = r * maxOf(sz.width, sz.height) * 0.72f,
                ),
                topLeft = Offset(center.x + (off.x - sz.width / 2f) * r, center.y + (off.y - sz.height / 2f) * r),
                size = Size(sz.width * r, sz.height * r),
            )
        }

        // 4. Rugged lunar mountain range arcs (Apennines & Caucasus ridges) catching sunlit glints
        val mountainArc1 = Path().apply {
            moveTo(center.x - r * 0.08f, center.y - r * 0.08f)
            quadraticTo(center.x + r * 0.02f, center.y - r * 0.22f, center.x + r * 0.10f, center.y - r * 0.34f)
        }
        drawPath(mountainArc1, color = Color(0xFF3E4B5E).copy(alpha = 0.45f), style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(mountainArc1, color = Color.White.copy(alpha = 0.46f), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))

        val mountainArc2 = Path().apply {
            moveTo(center.x - r * 0.38f, center.y - r * 0.46f)
            quadraticTo(center.x - r * 0.24f, center.y - r * 0.56f, center.x - r * 0.08f, center.y - r * 0.50f)
        }
        drawPath(mountainArc2, color = Color.White.copy(alpha = 0.38f), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))

        // 5. Dual authentic ejecta ray systems (Tycho southern burst + Copernicus radial fan)
        val tycho = Offset(center.x - r * 0.08f, center.y + r * 0.56f)
        for (i in 0 until 14) {
            val rayA = -PI.toFloat() * 0.06f + (i / 13f) * (-PI.toFloat() * 0.88f)
            val rayLen = r * (0.38f + (i % 4) * 0.18f)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color(0xFFE3F2FD).copy(alpha = 0.14f), Color.Transparent),
                    start = tycho,
                    end = Offset(tycho.x + cos(rayA) * rayLen, tycho.y + sin(rayA) * rayLen),
                ),
                start = tycho,
                end = Offset(tycho.x + cos(rayA) * rayLen, tycho.y + sin(rayA) * rayLen),
                strokeWidth = (1.0f + (i % 3) * 0.65f).dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val copernicus = Offset(center.x - r * 0.32f, center.y - r * 0.02f)
        for (i in 0 until 10) {
            val rayA = i * (tau / 10f) + 0.2f
            val rayLen = r * (0.24f + (i % 3) * 0.09f)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    start = copernicus,
                    end = Offset(copernicus.x + cos(rayA) * rayLen, copernicus.y + sin(rayA) * rayLen),
                ),
                start = copernicus,
                end = Offset(copernicus.x + cos(rayA) * rayLen, copernicus.y + sin(rayA) * rayLen),
                strokeWidth = 1.0.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // 6. 28 multi-scale detailed impact craters (ejecta halos, sunlit walls, dark shadow bowls, central peaks)
        val craters = listOf(
            Triple(-0.08f, 0.56f, 0.108f), // Tycho
            Triple(-0.32f, -0.02f, 0.095f), // Copernicus
            Triple(-0.56f, 0.12f, 0.070f),  // Kepler
            Triple(0.06f, 0.10f, 0.074f),
            Triple(0.28f, -0.02f, 0.058f),
            Triple(-0.14f, -0.22f, 0.066f),
            Triple(0.46f, 0.22f, 0.080f),
            Triple(-0.42f, 0.42f, 0.084f),
            Triple(0.22f, 0.46f, 0.062f),
            Triple(-0.20f, 0.30f, 0.050f),
            Triple(0.40f, -0.32f, 0.054f),
            Triple(0.08f, -0.44f, 0.060f),
            Triple(0.62f, 0.04f, 0.044f),
            Triple(-0.62f, -0.22f, 0.046f),
            Triple(0.02f, 0.34f, 0.040f),
            Triple(-0.46f, -0.38f, 0.046f),
            Triple(-0.28f, 0.58f, 0.052f),
            Triple(0.14f, 0.66f, 0.048f),
            Triple(0.36f, 0.54f, 0.044f),
            Triple(-0.68f, 0.28f, 0.042f),
            Triple(0.54f, -0.08f, 0.036f),
            Triple(-0.02f, -0.08f, 0.034f),
            Triple(0.18f, 0.20f, 0.032f),
            Triple(-0.44f, 0.18f, 0.030f),
            Triple(0.30f, -0.46f, 0.035f),
            Triple(-0.56f, -0.06f, 0.028f),
            Triple(0.06f, 0.48f, 0.028f),
            Triple(-0.18f, 0.14f, 0.026f),
        )
        craters.forEach { (cx, cy, crFrac) ->
            val pos = Offset(center.x + cx * r, center.y + cy * r)
            val cr = crFrac * r
            // Soft outer bright ejecta halo on major craters
            if (crFrac >= 0.068f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        center = pos,
                        radius = cr * 1.95f,
                    ),
                    radius = cr * 1.95f,
                    center = pos,
                )
            }
            // Sunlit lower-right rim wall highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.52f),
                radius = cr * 1.07f,
                center = Offset(pos.x + cr * 0.14f, pos.y + cr * 0.14f),
                style = Stroke(width = (cr * 0.22f).coerceAtLeast(1f)),
            )
            // Deep directional shadow interior bowl
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3E4B60).copy(alpha = 0.62f),
                        Color(0xFF7D8BA2).copy(alpha = 0.28f),
                        Color.Transparent,
                    ),
                    center = Offset(pos.x - cr * 0.18f, pos.y - cr * 0.18f),
                    radius = cr * 1.12f,
                ),
                radius = cr,
                center = pos,
            )
            // Sharp sunlit central rebound peak on large craters
            if (crFrac >= 0.075f) {
                drawCircle(
                    color = Color(0xFFF6FAFF).copy(alpha = 0.74f),
                    radius = cr * 0.19f,
                    center = pos,
                )
            }
        }

        // 7. Frosted regolith sparkles drifting across the lunar highlands
        for (i in 0 until 32) {
            val sx = center.x + ((((i * 53 + 17) % 100) / 100f) - 0.5f) * r * 1.76f
            val sy = center.y + ((((i * 37 + 11) % 100) / 100f) - 0.5f) * r * 1.76f
            val twinkle = 0.2f + 0.8f * ((sin(shimmer * tau * 2f + i * 1.3f) + 1f) / 2f)
            drawCircle(
                color = Color(0xFFE0F7FA).copy(alpha = twinkle * (0.28f + energy * 0.44f)),
                radius = (0.75f + (i % 3) * 0.45f).dp.toPx(),
                center = Offset(sx, sy),
            )
        }

        // 8. 3D crescent terminator shadow + cool blue earthshine glow along dark limb
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color.Transparent,
                0.52f to Color.Transparent,
                0.82f to Color(0xFF1A2945).copy(alpha = 0.52f),
                0.96f to Color(0xFF0E1B33).copy(alpha = 0.78f),
                1.00f to Color(0xFF1D4E89).copy(alpha = 0.72f), // delicate blue earthshine bounce!
                center = Offset(center.x - r * 0.28f, center.y - r * 0.26f),
                radius = r * 1.36f,
            ),
            radius = r,
            center = center,
        )

        // Luminous frost glow boost inside the moon as the user types or speaks
        if (energy > 0.04f) {
            drawCircle(
                color = Color(0xFFD6F5FF).copy(alpha = (energy * 0.28f).coerceIn(0f, 0.34f)),
                radius = r,
                center = center,
            )
        }

        // Realistic cast shadow beneath the Santa hat fur brim for 3D grounding
        drawOval(
            color = Color(0xFF080E1C).copy(alpha = 0.48f),
            topLeft = Offset(center.x - r * 0.98f, center.y - r * 0.92f),
            size = Size(r * 1.96f, r * 0.58f),
        )
    }

    // Crisp luminous icy-silver lunar rim
    drawCircle(
        color = Color(0xFFC2F1FF).copy(alpha = (0.64f + energy * 0.34f).coerceIn(0.48f, 0.98f)),
        radius = r,
        center = center,
        style = Stroke(width = (2.1f + energy * 1.3f).dp.toPx()),
    )

    // --- PLUSH VELVET CHRISTMAS SANTA HAT ---
    val hatLeft = Offset(center.x - r * 0.91f, center.y - r * 0.60f)
    val hatRight = Offset(center.x + r * 0.87f, center.y - r * 0.54f)
    val hatTip = Offset(center.x + r * 1.20f, center.y - r * (0.28f - pomBob * 0.05f))

    val hatBodyPath = Path().apply {
        moveTo(hatLeft.x + r * 0.04f, hatLeft.y + r * 0.02f)
        cubicTo(
            center.x - r * 0.64f, center.y - r * 1.60f,
            center.x + r * 0.14f, center.y - r * 1.88f,
            center.x + r * 0.70f, center.y - r * 1.30f,
        )
        cubicTo(
            center.x + r * 1.02f, center.y - r * 0.99f,
            center.x + r * 1.16f, center.y - r * 0.60f,
            hatTip.x, hatTip.y,
        )
        cubicTo(
            center.x + r * 0.96f, center.y - r * 0.46f,
            center.x + r * 0.82f, center.y - r * 0.56f,
            hatRight.x - r * 0.04f, hatRight.y,
        )
        quadraticTo(center.x, center.y - r * 0.74f, hatLeft.x + r * 0.04f, hatLeft.y + r * 0.02f)
        close()
    }

    drawPath(
        path = hatBodyPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFF5A5A), // sunlit velvet highlight
                Color(0xFFD91E2A), // rich crimson midtone
                Color(0xFF9C0B16), // deep ruby fold
                Color(0xFF5D050B), // plush shadow crease
            ),
            start = Offset(center.x - r * 0.5f, center.y - r * 1.70f),
            end = Offset(center.x + r * 0.95f, center.y - r * 0.35f),
        ),
    )

    // Velvet crown sheen + subtle stitched seam arc + dual drapery folds
    val sheenPath = Path().apply {
        moveTo(center.x - r * 0.54f, center.y - r * 1.04f)
        quadraticTo(
            center.x - r * 0.10f, center.y - r * 1.60f,
            center.x + r * 0.44f, center.y - r * 1.28f,
        )
    }
    drawPath(
        path = sheenPath,
        brush = Brush.linearGradient(
            listOf(Color.Transparent, Color(0xFFFFB2B2).copy(alpha = 0.62f), Color.Transparent),
            start = Offset(center.x - r * 0.56f, center.y - r * 1.02f),
            end = Offset(center.x + r * 0.48f, center.y - r * 1.26f),
        ),
        style = Stroke(width = (r * 0.11f).coerceAtLeast(3f), cap = StrokeCap.Round),
    )
    // Secondary cloth fold shadows
    val fold1 = Path().apply {
        moveTo(center.x + r * 0.20f, center.y - r * 1.14f)
        quadraticTo(center.x + r * 0.48f, center.y - r * 0.90f, center.x + r * 0.74f, center.y - r * 0.62f)
    }
    val fold2 = Path().apply {
        moveTo(center.x - r * 0.26f, center.y - r * 0.88f)
        quadraticTo(center.x + r * 0.02f, center.y - r * 1.08f, center.x + r * 0.26f, center.y - r * 1.22f)
    }
    drawPath(fold1, color = Color(0xFF52040A).copy(alpha = 0.50f), style = Stroke(width = (r * 0.05f).coerceAtLeast(2f), cap = StrokeCap.Round))
    drawPath(fold2, color = Color(0xFF6B0810).copy(alpha = 0.34f), style = Stroke(width = (r * 0.036f).coerceAtLeast(1.4f), cap = StrokeCap.Round))

    // Delicate stitched white snowflakes settled gently onto the velvet Santa hat!
    listOf(Offset(-0.34f, -1.16f), Offset(0.08f, -1.42f), Offset(0.46f, -1.14f), Offset(0.76f, -0.82f), Offset(-0.08f, -1.10f))
        .forEachIndexed { idx, sp ->
            val pt = Offset(center.x + sp.x * r, center.y + sp.y * r)
            val tw = 0.55f + 0.45f * sin(shimmer * tau * 2f + idx * 1.4f)
            drawCircle(Color.White.copy(alpha = tw * 0.88f), radius = (1.1f + (idx % 2) * 0.7f).dp.toPx(), center = pt)
        }

    // Extra lush scalloped snow-white cotton fur brim hugging the moon
    val puffCount = 13
    for (i in 0 until puffCount) {
        val t = i.toFloat() / (puffCount - 1)
        val px = hatLeft.x + (hatRight.x - hatLeft.x) * t
        val archLift = sin(t * PI).toFloat() * r * 0.19f
        val py = (hatLeft.y * (1f - t) + hatRight.y * t) - archLift
        val puffR = r * (0.155f + (if (i == 0 || i == puffCount - 1) 0.028f else (i % 2) * 0.024f))

        drawCircle(
            color = Color(0xFFAEBFD4).copy(alpha = 0.92f),
            radius = puffR,
            center = Offset(px, py + puffR * 0.25f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFEEF5FD), Color(0xFFC8D8E8)),
                center = Offset(px - puffR * 0.24f, py - puffR * 0.26f),
                radius = puffR * 1.18f,
            ),
            radius = puffR,
            center = Offset(px, py),
        )
    }

    // Fluffy bobbing white pom-pom with radiant frost rim glow
    val pomR = r * 0.22f
    val pomCenter = Offset(hatTip.x + r * 0.02f, hatTip.y + r * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.72f + energy * 0.24f), Color(0xFFB3E5FC).copy(alpha = 0.35f), Color.Transparent),
            center = pomCenter,
            radius = pomR * 2.0f,
        ),
        radius = pomR * 2.0f,
        center = pomCenter,
    )
    drawCircle(color = Color(0xFFAEBFD4), radius = pomR, center = Offset(pomCenter.x, pomCenter.y + pomR * 0.18f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF2F7FC), Color(0xFFCBDCEB)),
            center = Offset(pomCenter.x - pomR * 0.28f, pomCenter.y - pomR * 0.28f),
            radius = pomR * 1.24f,
        ),
        radius = pomR,
        center = pomCenter,
    )
    // Bright sparkle glint on the pom-pom
    val sparkAlpha = (0.55f + energy * 0.45f).coerceIn(0.35f, 1f)
    val sPt = Offset(pomCenter.x + pomR * 0.58f, pomCenter.y - pomR * 0.68f)
    val sl = 3.2.dp.toPx()
    drawLine(Color.White.copy(alpha = sparkAlpha), Offset(sPt.x - sl, sPt.y), Offset(sPt.x + sl, sPt.y), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFFE0F7FA).copy(alpha = sparkAlpha), Offset(sPt.x, sPt.y - sl), Offset(sPt.x, sPt.y + sl), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
}

/** Reactive emoji badge beside Lunar: shows glowing ❄️ snowflake in Christmas/Snow mode, or 🔥 in Blazing Star mode. */
@Composable
fun LunarFireBadge(
    energy: Float = 0f,
    sizeDp: Dp = 32.dp,
    fontSizeSp: Float = 22f,
    modifier: Modifier = Modifier,
) {
    val visual = LocalNexisVisualExtras.current.visualState
    val isSnowTheme = visual.orbStyle == LunarOrbStyle.CHRISTMAS_MOON ||
        visual.vfxPreset == LunarVfxPreset.SNOWFLAKES ||
        visual.backdropTheme == LunarBackdropTheme.CHRISTMAS_GALAXIES
    val reduced = LocalNexisVisualExtras.current.reducedMotion
    val smoothEnergy by animateFloatAsState(
        targetValue = energy.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 320f),
        label = "badgeEnergy",
    )
    val flicker by if (reduced) {
        animateFloatAsState(targetValue = 0.5f, label = "staticBadge")
    } else {
        val infinite = rememberInfiniteTransition(label = "emojiPulse")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isSnowTheme) 1150 else 480, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "badgePulse",
        )
    }
    val scale = 0.94f + flicker * 0.12f + smoothEnergy * 0.46f
    val tiltDeg = if (isSnowTheme) (flicker - 0.5f) * (16f + smoothEnergy * 28f) else (flicker - 0.5f) * (6f + smoothEnergy * 10f)

    Box(
        modifier = modifier
            .size(sizeDp)
            .drawBehind {
                val glowR = size.minDimension * (0.72f + smoothEnergy * 0.56f)
                val alpha = (0.38f + smoothEnergy * 0.56f + flicker * 0.14f).coerceIn(0f, 0.95f)
                val glowColors = if (isSnowTheme) {
                    listOf(
                        Color(0xFFFFFFFF).copy(alpha = alpha * 0.92f),
                        Color(0xFF9BE7FF).copy(alpha = alpha * 0.95f),
                        Color(0xFF29B6F6).copy(alpha = alpha * 0.45f),
                        Color.Transparent,
                    )
                } else {
                    listOf(
                        Color(0xFFFFF2B8).copy(alpha = alpha * 0.82f),
                        NexisOrangeBright.copy(alpha = alpha),
                        Color(0xFFFF3D00).copy(alpha = alpha * 0.46f),
                        Color.Transparent,
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = glowColors,
                        center = center,
                        radius = glowR,
                    ),
                    radius = glowR,
                    center = center,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isSnowTheme) "❄️" else "🔥",
            fontSize = fontSizeSp.sp,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = tiltDeg
            },
        )
    }
}

/** Compact glowing golden-orange 4-point star brand mark used in top bars and reply headers. */
@Composable
fun NexisBrandMark(
    size: Dp = 24.dp,
    glowEnergy: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val accent = LocalNexisVisualExtras.current.visualState.orbStyle.accentColor
    val boost by animateFloatAsState(
        targetValue = glowEnergy.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 280f),
        label = "brandStarGlow",
    )

    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val haloR = d * (0.58f + boost * 0.28f)
        val haloAlpha = (0.54f + boost * 0.40f).coerceIn(0f, 0.94f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBE8).copy(alpha = haloAlpha),
                    accent.copy(alpha = haloAlpha * 0.72f),
                    NexisOrange.copy(alpha = haloAlpha * 0.26f),
                    Color.Transparent,
                ),
                center = c,
                radius = haloR,
            ),
            radius = haloR,
            center = c,
        )

        val outerR = d * (0.44f + boost * 0.06f)
        val innerR = d * 0.14f
        val starPath = Path().apply {
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = (i * PI / 4.0).toFloat() - (PI / 2.0).toFloat()
                val pt = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colors = listOf(Color.White, accent, NexisOrangeBright),
                center = c,
                radius = outerR,
            ),
        )
    }
}

/** Ultra-snappy luminous warm-orange typing dots for instant Lunar feedback. */
@Composable
fun NexisTypingDots(
    modifier: Modifier = Modifier,
    dotSize: Dp = 7.dp,
) {
    val reduced = LocalNexisVisualExtras.current.reducedMotion
    val accent = LocalNexisVisualExtras.current.visualState.orbStyle.accentColor
    val infiniteTransition = rememberInfiniteTransition(label = "fastTypingDots")
    val phase by if (reduced) {
        animateFloatAsState(targetValue = 0.5f, label = "reducedDots")
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 660, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dotsPhase",
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val shifted = (phase + index * 0.24f) % 1f
            val wave = sin(shifted * PI).toFloat().coerceIn(0f, 1f)
            val alpha = if (reduced) 0.78f else 0.38f + wave * 0.62f
            val scale = if (reduced) 1f else 0.80f + wave * 0.40f
            Canvas(modifier = Modifier.size(dotSize * 1.45f)) {
                val r = (size.minDimension / 2.6f) * scale
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = alpha * 0.7f),
                            NexisOrangeBright.copy(alpha = alpha * 0.32f),
                            Color.Transparent,
                        ),
                        center = c,
                        radius = r * 1.85f,
                    ),
                    radius = r * 1.85f,
                    center = c,
                )
                drawCircle(
                    color = accent.copy(alpha = alpha),
                    radius = r,
                    center = c,
                )
            }
        }
    }
}
