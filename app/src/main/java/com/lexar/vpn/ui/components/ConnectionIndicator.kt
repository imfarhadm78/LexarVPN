package com.lexar.vpn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lexar.vpn.data.model.ConnectionState
import com.lexar.vpn.ui.theme.Connected
import com.lexar.vpn.ui.theme.Connecting
import com.lexar.vpn.ui.theme.Disconnected

/**
 * Animated connection status indicator.
 * Large circle with pulsing animation when connecting.
 */
@Composable
fun ConnectionIndicator(
    connectionState: ConnectionState,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp
) {
    val animatedSize by animateFloatAsState(
        targetValue = when (connectionState) {
            ConnectionState.CONNECTING -> 1.1f
            else -> 1.0f
        },
        animationSpec = tween(durationMillis = 500),
        label = "size"
    )

    val primaryColor by animateColorAsState(
        targetValue = when (connectionState) {
            ConnectionState.CONNECTED -> Connected
            ConnectionState.CONNECTING -> Connecting
            ConnectionState.DISCONNECTED -> Disconnected
            ConnectionState.ERROR -> Color.Red
        },
        animationSpec = tween(durationMillis = 300),
        label = "color"
    )

    val secondaryColor = primaryColor.copy(alpha = 0.3f)

    Canvas(
        modifier = modifier.size(size * animatedSize)
    ) {
        val centerX = this.size.width / 2
        val centerY = this.size.height / 2
        val radius = this.size.width / 2 - 8.dp.toPx()

        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.4f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY),
                radius = radius * 1.3f
            ),
            radius = radius * 1.3f
        )

        // Main circle background
        drawCircle(
            color = secondaryColor,
            radius = radius
        )

        // Main circle border
        drawCircle(
            color = primaryColor,
            radius = radius,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Inner circle
        drawCircle(
            color = primaryColor.copy(alpha = 0.6f),
            radius = radius * 0.4f
        )

        // Center dot
        drawCircle(
            color = Color.White,
            radius = 4.dp.toPx()
        )
    }
}
