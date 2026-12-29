
package com.example.expensetrackerandroidapp.ui.screens.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.R
import com.example.expensetrackerandroidapp.data.remote.TokenManager
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
@Composable
fun SplashScreen(
    onNavigate: (Boolean) -> Unit
) {

    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    // Detect theme
    val isDark = colors.background == Color(0xFF080D2B) ||
            colors.background.luminance() < 0.5f

    // Animation start
    var startAnimation by remember {
        mutableStateOf(false)
    }

    // Logo zoom animation
    val logoScale by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.65f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        ),
        label = "LogoZoom"
    )

    // Logo fade animation
    val logoAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(1000),
        label = "LogoFade"
    )

    // Text fade animation
    val textAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(
            durationMillis = 900,
            delayMillis = 500
        ),
        label = "TextFade"
    )

    // Circular glow animation
    val infiniteTransition = rememberInfiniteTransition(
        label = "SplashGlow"
    )

    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1800,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "RingScale"
    )

    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1800,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "RingAlpha"
    )

    // Start animation and existing login navigation
    LaunchedEffect(Unit) {

        startAnimation = true

        delay(2800.milliseconds)

        val token = TokenManager.getValidToken(context)

        onNavigate(!token.isNullOrBlank())
    }

    // Main splash background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF080D2B),
                            Color(0xFF10194A),
                            Color(0xFF080D2B)
                        )
                    } else {
                        listOf(
                            Color.White,
                            Color(0xFFF7F8FF),
                            Color(0xFFEEF2FF)
                        )
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {

        // Bottom decorative gradient
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.30f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.primary.copy(alpha = 0.10f)
                        )
                    )
                )
        )

        // Center content
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Logo animation container
            Box(
                modifier = Modifier.size(250.dp),
                contentAlignment = Alignment.Center
            ) {

                // Outer animated ring
                Box(
                    modifier = Modifier
                        .size(205.dp)
                        .scale(ringScale)
                        .alpha(ringAlpha)
                        .border(
                            width = 2.dp,
                            color = colors.primary,
                            shape = CircleShape
                        )
                )

                // Inner static ring
                Box(
                    modifier = Modifier
                        .size(185.dp)
                        .border(
                            width = 1.dp,
                            color = colors.primary.copy(alpha = 0.18f),
                            shape = CircleShape
                        )
                )

                // App logo
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .scale(logoScale)
                        .clip(RoundedCornerShape(150.dp))
                        .background(Color(0xFF2457D6))
                        .border(
                            width = 1.dp,
                            Color(0xFF2457D6),
                            RoundedCornerShape(150.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.wallet_rupee),
                        contentDescription = "Expense Tracker Logo",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp)
                            .clip(RoundedCornerShape(150.dp))
                            .alpha(logoAlpha),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // App name
            Text(
                text = "Expense Tracker",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
                modifier = Modifier.alpha(textAlpha)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tagline
            Text(
                text = "Track  •  Share  •  Settle",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.alpha(textAlpha)
            )

            Spacer(modifier = Modifier.height(35.dp))
        }
    }
}






