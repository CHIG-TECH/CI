package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CoapIdentity
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal
import kotlinx.coroutines.delay

/**
 * Branded cold-launch opening screen showcasing the transparent COAP | DA'AWATUL-RUSUL PNG logo.
 * Blends directly onto a clean light canvas in Light Mode, and uses a refined light halo card
 * in Dark Mode so the deep navy wordmark remains crisp and legible in both themes.
 */
@Composable
fun CoapLaunchSplash(
    visible: Boolean,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            revealed = true
            delay(1350L)
            onDismiss()
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.9f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "splash_logo_scale",
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "splash_logo_alpha",
    )

    val bgBrush = if (darkTheme) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF07131F), Color(0xFF0D233A), Color(0xFF0A323F)),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F8FA), Color(0xFFECF4F4)),
        )
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 360)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .testTag("launch_splash_overlay")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 32.dp)
                    .alpha(logoAlpha)
                    .scale(logoScale),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (darkTheme) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.5.dp, CoapGold.copy(alpha = 0.55f)),
                        shadowElevation = 12.dp,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.coap_logo_official),
                            contentDescription = "COAP DA’AWATUL-RUSUL official logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(horizontal = 24.dp, vertical = 20.dp)
                                .size(220.dp),
                        )
                    }
                } else {
                    Image(
                        painter = painterResource(R.drawable.coap_logo_official),
                        contentDescription = "COAP DA’AWATUL-RUSUL official logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(240.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = CoapIdentity.ORGANISATION,
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (darkTheme) CoapGold else CoapNavy,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Offline-First Islamic Da’wah & Education",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (darkTheme) Color.White.copy(alpha = 0.78f) else CoapTeal,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
