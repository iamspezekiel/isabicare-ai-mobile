package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SolanaPurple
import com.example.ui.theme.SolanaTeal

// Solid flat brand colors (no gradients)
internal val NgnHeroNavy = Color(0xFF1D2B64)
internal val NgnHeroTileBg = Color(0xFF2B3B7D)
internal val NigeriaGreen = Color(0xFF008751)
internal val CryptoHeroObsidian = Color(0xFF141824)
internal val CryptoHeroTileBg = Color(0xFF21273A)
internal val UsdcBlue = Color(0xFF2775CA)
internal val FlutterwaveAmber = Color(0xFFF5A623)
internal val FlutterwaveCoral = Color(0xFFFB4E20)
internal val FlutterwaveInk = Color(0xFF1D222C)

/**
 * Crisp flat Solana emblem (three stacked slanted bars in solid Solana Teal & Purple).
 */
@Composable
fun SolanaLogoBadge(
    size: Dp = 36.dp,
    containerColor: Color = Color(0xFF1C2133),
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, SolanaPurple.copy(alpha = 0.55f), CircleShape)
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            val slant = w * 0.16f
            val barH = h * 0.20f

            fun drawBar(topY: Float, leanRight: Boolean, color: Color) {
                val path = Path().apply {
                    if (leanRight) {
                        moveTo(slant, topY)
                        lineTo(w, topY)
                        lineTo(w - slant, topY + barH)
                        lineTo(0f, topY + barH)
                    } else {
                        moveTo(0f, topY)
                        lineTo(w - slant, topY)
                        lineTo(w, topY + barH)
                        lineTo(slant, topY + barH)
                    }
                    close()
                }
                drawPath(path = path, color = color)
            }

            drawBar(topY = h * 0.08f, leanRight = true, color = SolanaTeal)
            drawBar(topY = h * 0.40f, leanRight = false, color = Color(0xFF5D9DF5))
            drawBar(topY = h * 0.72f, leanRight = true, color = SolanaPurple)
        }
    }
}

/**
 * Crisp flat USD Coin (USDC) emblem in signature solid USDC Blue with white brackets and $ mark.
 */
@Composable
fun UsdcLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(UsdcBlue)
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = this.size.width * 0.16f
            val strokeW = (this.size.width * 0.065f).coerceAtLeast(1.4f)
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            drawArc(
                color = Color.White,
                startAngle = 128f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White,
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.44f).sp
        )
    }
}

/**
 * Clean flat Naira (₦) monogram badge without flag stripes or gradients.
 */
@Composable
fun NgnMonogramBadge(
    size: Dp = 36.dp,
    containerColor: Color = NgnHeroTileBg,
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
    ) {
        Text(
            text = "₦",
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.48f).sp
        )
    }
}

/**
 * Solid flat shield + wallet emblem for PIN setup & lock screens.
 */
@Composable
fun IsabiWalletShieldLogo(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, IndigoPrimary.copy(alpha = 0.35f)),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.50f)
            )
        }
    }
}
