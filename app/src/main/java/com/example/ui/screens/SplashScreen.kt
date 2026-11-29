package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DancingScriptFontFamily
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(1300)
        onFinished()
    }

    val transition = rememberInfiniteTransition(label = "splash_pulse")
    val scale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE91E63),
                        Color(0xFF9B0A2B),
                        Color(0xFF420212)
                    )
                )
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle floating romantic hearts background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val positions = listOf(
                Triple(0.16f, 0.14f, 26f),
                Triple(0.84f, 0.18f, 32f),
                Triple(0.24f, 0.34f, 18f),
                Triple(0.78f, 0.42f, 22f),
                Triple(0.15f, 0.72f, 24f),
                Triple(0.86f, 0.78f, 28f)
            )
            positions.forEach { (fx, fy, s) ->
                val cx = size.width * fx
                val cy = size.height * fy
                val path = Path().apply {
                    moveTo(cx, cy + s * 0.35f)
                    cubicTo(cx - s, cy - s * 0.2f, cx - s * 0.55f, cy - s * 0.95f, cx, cy - s * 0.35f)
                    cubicTo(cx + s * 0.55f, cy - s * 0.95f, cx + s, cy - s * 0.2f, cx, cy + s * 0.35f)
                    close()
                }
                drawPath(path, color = Color.White.copy(alpha = 0.14f))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(scale)
                    .size(144.dp)
                    .shadow(24.dp, CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.lovechat_icon_fg),
                    contentDescription = "LoveChat romantic heart logo",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "LoveChat",
                fontFamily = DancingScriptFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Connect • Chat • Share Love",
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFFFD6E3),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(42.dp))

            CircularProgressIndicator(
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Starting your offline SMS messenger...",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f)
            )
        }
    }
}
