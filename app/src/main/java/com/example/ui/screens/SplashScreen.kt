package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GridmindLogo
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelLightGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class ParticleSeed(val xFrac: Float, val yFrac: Float, val radius: Float, val speed: Float, val phase: Float)

@Composable
fun SplashScreen(
    tagline: String,
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.45f) }
    val rotationY = remember { Animatable(if (reducedMotion) 0f else -55f) }
    val lettersVisible = remember { Animatable(if (reducedMotion) 8f else 0f) }
    val taglineAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val loaderProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val exitZoom = remember { Animatable(1f) }
    val screenAlpha = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loop")
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "particle_phase"
    )
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float_offset"
    )

    val particles = remember {
        List(26) { idx ->
            ParticleSeed(
                xFrac = ((idx * 37) % 100) / 100f,
                yFrac = ((idx * 53) % 100) / 100f,
                radius = 2.5f + (idx % 5) * 1.4f,
                speed = 0.7f + (idx % 4) * 0.35f,
                phase = idx * 0.45f
            )
        }
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(500L)
            onFinished()
            return@LaunchedEffect
        }
        launch { logoAlpha.animateTo(1f, tween(420)) }
        launch { logoScale.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch { rotationY.animateTo(360f, tween(1150, easing = FastOutSlowInEasing)) }
        delay(450L)
        launch { lettersVisible.animateTo(8f, tween(780, easing = LinearEasing)) }
        delay(550L)
        launch { taglineAlpha.animateTo(1f, tween(450)) }
        loaderProgress.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        // Step 11: Logo zooms forward + smooth transition
        launch { exitZoom.animateTo(2.4f, tween(360, easing = FastOutSlowInEasing)) }
        screenAlpha.animateTo(0f, tween(340))
        onFinished()
    }

    val density = LocalDensity.current.density
    val brandWord = "GRIDMIND"
    val shownCount = lettersVisible.value.toInt().coerceIn(0, brandWord.length)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(screenAlpha.value)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E3D23), ExcelDarkGreen, ExcelGreen)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Animated green particles + orbiting spreadsheet cells
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f - 48.dp.toPx()

                // Particle field
                for (p in particles) {
                    val px = (p.xFrac * w + cos(particlePhase * p.speed + p.phase) * 24.dp.toPx())
                    val py = (p.yFrac * h + sin(particlePhase * p.speed + p.phase) * 28.dp.toPx())
                    drawCircle(
                        color = ExcelLightGreen.copy(alpha = 0.28f),
                        radius = p.radius * density,
                        center = Offset(px, py)
                    )
                }

                // Orbiting mini spreadsheet cells around logo
                val orbitRadius = 92.dp.toPx()
                for (i in 0 until 6) {
                    val angle = particlePhase + (i * Math.PI.toFloat() / 3f)
                    val ox = cx + cos(angle) * orbitRadius - 14.dp.toPx()
                    val oy = cy + sin(angle) * (orbitRadius * 0.56f) - 9.dp.toPx()
                    drawRoundRect(
                        color = PureWhite.copy(alpha = 0.14f),
                        topLeft = Offset(ox, oy),
                        size = Size(28.dp.toPx(), 18.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = ExcelLightGreen.copy(alpha = 0.55f),
                        topLeft = Offset(ox, oy),
                        size = Size(28.dp.toPx(), 18.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = logoAlpha.value
                    val s = logoScale.value * exitZoom.value
                    scaleX = s
                    scaleY = s
                    translationY = if (reducedMotion) 0f else floatOffset * density
                    this.rotationY = rotationY.value
                    cameraDistance = 12f * density
                }
            ) {
                GridmindLogo(size = 104.dp, showGlow = !reducedMotion)
            }

            Spacer(Modifier.height(26.dp))

            // Letter-by-letter GRIDMIND reveal
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                brandWord.forEachIndexed { idx, ch ->
                    val visible = idx < shownCount
                    Text(
                        text = ch.toString(),
                        color = PureWhite,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        letterSpacing = 2.sp,
                        modifier = Modifier.alpha(if (visible) 1f else 0f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = tagline,
                color = PureWhite.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 1.6.sp,
                modifier = Modifier.alpha(taglineAlpha.value)
            )

            Spacer(Modifier.height(32.dp))

            LinearProgressIndicator(
                progress = { loaderProgress.value },
                color = ExcelLightGreen,
                trackColor = PureWhite.copy(alpha = 0.18f),
                modifier = Modifier
                    .width(180.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .alpha(taglineAlpha.value)
            )
        }
    }
}
