package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.JarvisEngineState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShieldEmerald

@Composable
fun JarvisVoiceOrb(
    engineState: JarvisEngineState,
    soundLevelDb: Float,
    hasMicPermission: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 172.dp
) {
    val targetColor = when (engineState) {
        JarvisEngineState.IDLE -> if (hasMicPermission) CobaltBlue.copy(alpha = 0.75f) else AmberPulse
        JarvisEngineState.WAKE_STANDBY -> ArcCyan.copy(alpha = 0.85f)
        JarvisEngineState.LISTENING_COMMAND -> ArcCyan
        JarvisEngineState.THINKING -> AmberPulse
        JarvisEngineState.SPEAKING -> ShieldEmerald
        JarvisEngineState.ERROR -> AlertCrimson
    }
    val activeColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 280),
        label = "orb_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_anim")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (engineState == JarvisEngineState.THINKING) 2200 else 9000,
                easing = LinearEasing
            )
        ),
        label = "outer_rotation"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (engineState == JarvisEngineState.LISTENING_COMMAND) 3200 else 12000,
                easing = LinearEasing
            )
        ),
        label = "inner_rotation"
    )
    val breathePulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val rmsScale by animateFloatAsState(
        targetValue = 1f + (soundLevelDb / 35f).coerceIn(0f, 0.25f),
        animationSpec = spring(stiffness = 450f),
        label = "rms_scale"
    )

    val description = when (engineState) {
        JarvisEngineState.IDLE -> "Jarvis kutish holati o‘chiq, tinglashni boshlash uchun bosing"
        JarvisEngineState.WAKE_STANDBY -> "Jarvis so‘zini kutmoqda, hozir buyruq berish uchun bosing"
        JarvisEngineState.LISTENING_COMMAND -> "Jarvis buyruqni tinglamoqda"
        JarvisEngineState.THINKING -> "Jarvis buyruqni tahlil qilmoqda"
        JarvisEngineState.SPEAKING -> "Jarvis javob bermoqda"
        JarvisEngineState.ERROR -> "Xatolik yuz berdi, qayta urinish uchun bosing"
    }

    Box(
        modifier = modifier
            .size(orbSize)
            .testTag("jarvis_orb_button")
            .semantics { contentDescription = description }
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = activeColor),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (minDim / 2f) * 0.78f * breathePulse * rmsScale

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.34f),
                        activeColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (minDim / 2f)
                ),
                radius = minDim / 2f,
                center = center
            )

            // Outer rotating segmented HUD arc
            rotate(degrees = outerAngle, pivot = center) {
                val arcRadius = minDim * 0.44f
                val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = activeColor.copy(alpha = 0.85f),
                    startAngle = 0f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                drawArc(
                    color = activeColor.copy(alpha = 0.45f),
                    startAngle = 110f,
                    sweepAngle = 54f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                drawArc(
                    color = activeColor.copy(alpha = 0.85f),
                    startAngle = 195f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                drawArc(
                    color = activeColor.copy(alpha = 0.35f),
                    startAngle = 300f,
                    sweepAngle = 38f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
            }

            // Inner counter-rotating arc ring
            rotate(degrees = innerAngle, pivot = center) {
                val innerRadius = minDim * 0.34f
                val topLeft = Offset(center.x - innerRadius, center.y - innerRadius)
                val arcSize = Size(innerRadius * 2f, innerRadius * 2f)
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = activeColor.copy(alpha = 0.65f),
                    startAngle = 30f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                drawArc(
                    color = activeColor.copy(alpha = 0.65f),
                    startAngle = 210f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
            }

            // Core reactor disc
            drawCircle(
                color = ObsidianBg,
                radius = (baseRadius * 0.54f).coerceAtMost(minDim * 0.28f),
                center = center
            )
            drawCircle(
                color = activeColor.copy(alpha = 0.9f),
                radius = (baseRadius * 0.54f).coerceAtMost(minDim * 0.28f),
                center = center,
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        val centerIcon = when (engineState) {
            JarvisEngineState.LISTENING_COMMAND -> Icons.Rounded.GraphicEq
            JarvisEngineState.THINKING -> Icons.Rounded.Psychology
            JarvisEngineState.SPEAKING -> Icons.AutoMirrored.Rounded.VolumeUp
            JarvisEngineState.ERROR -> Icons.Rounded.ErrorOutline
            else -> Icons.Rounded.Mic
        }

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(activeColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = centerIcon,
                contentDescription = null,
                tint = activeColor,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
