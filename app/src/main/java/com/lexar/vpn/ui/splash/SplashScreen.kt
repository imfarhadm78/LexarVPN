package com.lexar.vpn.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.lexar.vpn.ui.theme.BackgroundGradientEnd
import com.lexar.vpn.ui.theme.BackgroundGradientStart
import com.lexar.vpn.ui.theme.Primary
import com.lexar.vpn.ui.theme.TextPrimary
import kotlinx.coroutines.delay

data class SplashMessage(
    val text: String,
    val duration: Long = 2000L
)

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    val messages = listOf(
        SplashMessage("Secure Connection", 2000L),
        SplashMessage("Lightning Fast", 2000L),
        SplashMessage("Your Privacy Matters", 2000L)
    )

    var currentIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        messages.forEachIndexed { index, message ->
            delay(message.duration)
            if (index < messages.size - 1) {
                currentIndex = index + 1
            }
        }
        delay(500L)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BackgroundGradientStart, BackgroundGradientEnd)
                )
            )
    ) {
        // Particle animation
        ParticleAnimation()

        // Message text
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(
                animationSpec = tween(500, easing = LinearEasing)
            ),
            exit = fadeOut(
                animationSpec = tween(500, easing = LinearEasing)
            ),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                text = messages[currentIndex].text,
                color = TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
fun ParticleAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "particle")

    val particles = remember {
        List(50) {
            Particle(
                x = (0..1000).random() / 1000f,
                y = (0..1000).random() / 1000f,
                size = (2..6).random().toFloat(),
                speed = (1..3).random().toFloat(),
                alpha = (0.2f..0.8f).random()
            )
        }
    }

    val animatedProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        particles.forEach { particle ->
            val x = particle.x * width
            val y = (particle.y * height + animatedProgress * particle.speed * height * 0.5f) % height
            val alpha = particle.alpha * (1f - (y / height))

            drawCircle(
                color = Primary.copy(alpha = alpha * 0.6f),
                radius = particle.size.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

private data class Particle(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val alpha: Float
)
