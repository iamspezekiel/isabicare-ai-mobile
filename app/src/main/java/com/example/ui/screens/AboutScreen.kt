package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.SubScreenTopBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SleepingStart
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WalkingStart
import java.util.Calendar

private data class SimpleFeatureCardItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: Color
)

private val AboutHeroNavy = Color(0xFF0F1A38)
private val AboutHeroBadgeSurface = Color(0xFF1D2C56)

fun launchShareIsabiCareApp(
    context: Context,
    shareText: String,
    chooserTitle: String = "Share IsabiCare AI"
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "IsabiCare AI")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to share right now", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDisclaimer: () -> Unit,
    onOpenCookies: () -> Unit,
    onOpenContactSupport: () -> Unit = {},
    onRateOnGooglePlay: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR).coerceAtLeast(2026) }

    val gridFeatures = remember {
        listOf(
            SimpleFeatureCardItem(
                icon = Icons.Rounded.Shield,
                title = "Emergency SOS",
                subtitle = "Reach 112 fast, alert contacts, and share your Medical ID.",
                accent = EmergencyRed
            ),
            SimpleFeatureCardItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "AI Health Guide",
                subtitle = "Get instant health guidance, symptom checks, and voice readouts.",
                accent = SleepingStart
            ),
            SimpleFeatureCardItem(
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                title = "Daily Activity",
                subtitle = "Track walks, runs, cycling, and restful sleep streaks.",
                accent = WalkingStart
            ),
            SimpleFeatureCardItem(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "Health Wallet",
                subtitle = "Keep emergency NGN and Solana funds ready anytime.",
                accent = SuccessGreen
            )
        )
    }

    Scaffold(
        topBar = { SubScreenTopBar(title = strings.aboutAppTitle(), onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .testTag("about_screen_list")
        ) {
            // 1. Flagship Brand Hero Card + Integrated 3-Action Dock
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Deep Navy Brand Showcase Header with subtle geometric pulse rings
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AboutHeroNavy)
                                .drawBehind {
                                    val center = Offset(size.width * 0.5f, size.height * 0.28f)
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.04f),
                                        radius = size.minDimension * 0.62f,
                                        center = center
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.05f),
                                        radius = size.minDimension * 0.42f,
                                        center = center,
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                }
                                .padding(horizontal = 24.dp, vertical = 28.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = AboutHeroBadgeSurface,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.size(76.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        AboutHeartPulseLogo(
                                            tint = Color.White,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "IsabiCare AI",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = (-0.4).sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier.testTag("about_version_badge")
                                ) {
                                    Text(
                                        text = "Version ${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Crisp 3-Column Quick Action Dock
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            AboutQuickActionButton(
                                icon = Icons.Rounded.Public,
                                label = "Website",
                                tag = "about_website_button",
                                onClick = {
                                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://care.isabi.cloud"))
                                    try {
                                        context.startActivity(webIntent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Visit https://care.isabi.cloud", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                modifier = Modifier.padding(vertical = 14.dp)
                            )
                            AboutQuickActionButton(
                                icon = Icons.Rounded.Email,
                                label = "Support",
                                tag = "about_email_support_button",
                                onClick = onOpenContactSupport,
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                modifier = Modifier.padding(vertical = 14.dp)
                            )
                            AboutQuickActionButton(
                                icon = Icons.Rounded.Share,
                                label = strings.shareAppTitle(),
                                tag = "about_share_button",
                                onClick = {
                                    launchShareIsabiCareApp(
                                        context = context,
                                        shareText = strings.shareAppMessage(),
                                        chooserTitle = strings.shareAppTitle()
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Trust & Readiness Highlights Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    AboutTrustPill(
                        icon = Icons.Rounded.SupportAgent,
                        label = "24/7 SOS",
                        tint = EmergencyRed,
                        modifier = Modifier.weight(1f)
                    )
                    AboutTrustPill(
                        icon = Icons.Rounded.CloudDone,
                        label = "Offline Ready",
                        tint = IndigoPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    AboutTrustPill(
                        icon = Icons.Rounded.Lock,
                        label = "Encrypted",
                        tint = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. "Core Capabilities" — Featured Map Card + 2x2 Feature Grid
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    AboutMinimalSectionHeading(text = "CORE CAPABILITIES")

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Find Care Nearby",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Locate verified hospitals, clinics, pharmacies, and diagnostic labs across Nigeria with instant directions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    gridFeatures.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            pair.forEach { feature ->
                                AboutFeatureTile(
                                    item = feature,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            // 4. Support & Feedback Card
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    AboutMinimalSectionHeading(text = "SUPPORT & FEEDBACK")

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            AboutLegalRow(
                                icon = Icons.Rounded.SupportAgent,
                                title = "Contact Support",
                                tag = "about_contact_support_row",
                                onClick = onOpenContactSupport
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                            )
                            AboutLegalRow(
                                icon = Icons.Rounded.StarRate,
                                title = "Rate us on Google Play",
                                tag = "about_rate_play_row",
                                onClick = onRateOnGooglePlay
                            )
                        }
                    }
                }
            }

            // 5. Legal & Privacy Card
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    AboutMinimalSectionHeading(text = "LEGAL & PRIVACY")

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            AboutLegalRow(
                                icon = Icons.Rounded.Gavel,
                                title = strings.termsOfUse,
                                tag = "about_legal_terms",
                                onClick = onOpenTerms
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                            )
                            AboutLegalRow(
                                icon = Icons.Rounded.PrivacyTip,
                                title = strings.privacyPolicy,
                                tag = "about_legal_privacy",
                                onClick = onOpenPrivacy
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                            )
                            AboutLegalRow(
                                icon = Icons.Rounded.WarningAmber,
                                title = strings.disclaimerTitle,
                                tag = "about_legal_disclaimer",
                                onClick = onOpenDisclaimer
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                            )
                            AboutLegalRow(
                                icon = Icons.Rounded.Cookie,
                                title = strings.cookiesTitle,
                                tag = "about_legal_cookies",
                                onClick = onOpenCookies
                            )
                        }
                    }
                }
            }

            // 5. Refined Footer
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                ) {
                    Text(
                        text = "Built for Accessible Emergency Healthcare",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Copyright © $currentYear IsabiCare AI • All Rights Reserved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutTrustPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AboutQuickActionButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 78.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AboutFeatureTile(
    item: SimpleFeatureCardItem,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.accent.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(item.accent.copy(alpha = 0.45f))
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutMinimalSectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun AboutLegalRow(
    icon: ImageVector,
    title: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AboutHeartPulseLogo(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val heartPath = Path().apply {
            moveTo(w * 0.50f, h * 0.86f)
            cubicTo(w * 0.14f, h * 0.62f, w * 0.06f, h * 0.34f, w * 0.24f, h * 0.19f)
            cubicTo(w * 0.36f, h * 0.10f, w * 0.47f, h * 0.18f, w * 0.50f, h * 0.28f)
            cubicTo(w * 0.53f, h * 0.18f, w * 0.64f, h * 0.10f, w * 0.76f, h * 0.19f)
            cubicTo(w * 0.94f, h * 0.34f, w * 0.86f, h * 0.62f, w * 0.50f, h * 0.86f)
            close()
        }
        drawPath(heartPath, color = tint, style = stroke)

        val pulsePath = Path().apply {
            moveTo(w * 0.17f, h * 0.49f)
            lineTo(w * 0.34f, h * 0.49f)
            lineTo(w * 0.43f, h * 0.32f)
            lineTo(w * 0.55f, h * 0.64f)
            lineTo(w * 0.64f, h * 0.49f)
            lineTo(w * 0.83f, h * 0.49f)
        }
        drawPath(pulsePath, color = tint, style = stroke)
    }
}
