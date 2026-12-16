package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.billing.BillingConnectionState
import com.example.data.billing.PlayBillingUiState
import com.example.data.notifications.PushNotificationUiState
import com.example.data.update.AppUpdateUiState
import com.example.domain.model.AccountInfoUpdate
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.BodyMetricsHelper
import com.example.domain.model.SubscriptionTier
import com.example.domain.model.UserProfile
import com.example.domain.model.WalletAccount
import com.example.ui.components.AppUpdatesSettingsSection
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.components.IsabiModalDialog
import com.example.ui.components.PushNotificationsSettingsSection
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.WrapChipFlow
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MainUiState
import com.example.util.InputSanitizers
import java.util.Calendar

@Composable
fun YouTabLoggedOutScreen(
    isSigningIn: Boolean,
    authError: String?,
    onGoogleSignIn: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
            .padding(bottom = 24.dp)
    ) {
        ProfileHeroBanner(
            bubbleText = strings.welcomeBack,
            displayName = "IsabiCare Member",
            handleText = "@isabicare",
            photoUrl = null
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = strings.signInDashboardSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!authError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.signInFeatureSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onGoogleSignIn,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("you_google_signin_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.signingIn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    GoogleLogoIcon(badgeSize = 24.dp, withWhiteBadge = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("you_logged_out_about_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.aboutAppTitle(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = strings.byContinuingAgree,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenTerms,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = strings.termsOfUse,
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = strings.andWord,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onOpenPrivacy,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = strings.privacyPolicy,
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private data class ProfileMenuRow(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val highlighted: Boolean = false,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun YouDashboardScreen(
    displayName: String,
    email: String,
    photoUrl: String? = null,
    profile: UserProfile?,
    onOpenWallet: () -> Unit,
    onOpenAccountInfo: () -> Unit,
    onOpenEmergencySetup: () -> Unit,
    onOpenSosCenter: () -> Unit = {},
    onOpenSubscription: () -> Unit,
    onOpenDonate: () -> Unit = {},
    onOpenContribute: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLoginActivity: () -> Unit = {},
    onOpenContactSupport: () -> Unit = {},
    onRateOnGooglePlay: () -> Unit = {},
    onOpenDeleteAccount: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val effectiveName = profile?.fullName?.ifBlank { displayName } ?: displayName.ifBlank { "Member" }
    val firstName = remember(effectiveName) {
        effectiveName.trim().substringBefore(" ").ifBlank { "Member" }
    }
    val handleText = remember(email, firstName) {
        if (email.contains("@")) "@${email.substringBefore("@")}" else "@${firstName.lowercase()}"
    }
    val planTier = remember(profile?.subscriptionTier) {
        SubscriptionTier.fromId(profile?.subscriptionTier)
    }
    val hasEmergencyContact = !profile?.emergencyContactPhone.isNullOrBlank()
    val bloodTypeText = profile?.bloodType?.takeIf { it.isNotBlank() }

    var showProfileDetails by remember { mutableStateOf(false) }
    var showStatusPicker by remember { mutableStateOf(false) }
    var customStatusNote by remember { mutableStateOf<String?>(null) }

    val bubbleLabel = customStatusNote ?: strings.profileWelcomeGreeting(firstName)

    val menuItems = listOf(
        ProfileMenuRow(
            title = strings.emergencyWalletTitle,
            subtitle = strings.emergencyWalletSubtitle,
            icon = Icons.Outlined.AccountBalanceWallet,
            tag = "tile_wallet",
            onClick = onOpenWallet
        ),
        ProfileMenuRow(
            title = strings.accountInfoTitle,
            subtitle = strings.accountInfoSubtitle,
            icon = Icons.Outlined.Person,
            tag = "tile_account_info",
            onClick = onOpenAccountInfo
        ),
        ProfileMenuRow(
            title = strings.sosCenterTitle(),
            subtitle = strings.sosCenterSubtitle(),
            icon = Icons.Rounded.Shield,
            tag = "tile_sos_center",
            onClick = onOpenSosCenter
        ),
        ProfileMenuRow(
            title = strings.emergencySetupTitle,
            subtitle = strings.emergencySetupSubtitle,
            icon = Icons.Outlined.Shield,
            tag = "tile_emergency_setup",
            onClick = onOpenEmergencySetup
        ),
        ProfileMenuRow(
            title = strings.manageSubscriptionTitle,
            subtitle = strings.manageSubscriptionSubtitle,
            icon = Icons.Outlined.CreditCard,
            tag = "tile_subscription",
            onClick = onOpenSubscription
        ),
        ProfileMenuRow(
            title = "Donate",
            subtitle = "Support community emergency healthcare",
            icon = Icons.Rounded.VolunteerActivism,
            highlighted = true,
            tag = "tile_donate",
            onClick = onOpenDonate
        ),
        ProfileMenuRow(
            title = strings.contributeTitle,
            subtitle = strings.contributeSubtitle,
            icon = Icons.Outlined.CardGiftcard,
            tag = "tile_contribute",
            onClick = onOpenContribute
        ),
        ProfileMenuRow(
            title = strings.appSettingsTitle,
            subtitle = strings.appSettingsSubtitle,
            icon = Icons.Outlined.Settings,
            tag = "tile_settings",
            onClick = onOpenSettings
        ),
        ProfileMenuRow(
            title = "Login Activity",
            subtitle = "Review recent device sign-ins and account security",
            icon = Icons.Rounded.History,
            tag = "tile_login_activity",
            onClick = onOpenLoginActivity
        ),
        ProfileMenuRow(
            title = "Contact Support",
            subtitle = "Get help from care@isabi.cloud or visit Help Center",
            icon = Icons.Rounded.SupportAgent,
            tag = "tile_contact_support",
            onClick = onOpenContactSupport
        ),
        ProfileMenuRow(
            title = "Rate us on Google Play",
            subtitle = "Enjoying IsabiCare AI? Leave a quick Play Store review",
            icon = Icons.Rounded.StarRate,
            tag = "tile_rate_google_play",
            onClick = onRateOnGooglePlay
        ),
        ProfileMenuRow(
            title = strings.aboutAppTitle(),
            subtitle = strings.aboutAppSubtitle(),
            icon = Icons.Outlined.Info,
            tag = "tile_about_app",
            onClick = onOpenAbout
        )
    )

    LazyColumn(
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Doodle-Backdrop Hero Banner + Floating Welcome Bubble + Centered Circular Avatar + Name & @handle
        item {
            ProfileHeroBanner(
                bubbleText = bubbleLabel,
                displayName = effectiveName,
                handleText = handleText,
                photoUrl = photoUrl,
                showExpandChevron = true,
                expanded = showProfileDetails,
                onBubbleClick = { showStatusPicker = true },
                onNameClick = { showProfileDetails = !showProfileDetails }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    WrapChipFlow(
                        horizontalSpacing = 8.dp,
                        verticalSpacing = 8.dp,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProfileStatusPill(
                            label = planTier.title,
                            icon = Icons.Rounded.VerifiedUser,
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            onClick = onOpenSubscription
                        )
                        ProfileStatusPill(
                            label = bloodTypeText ?: strings.medicalIdLabel,
                            icon = Icons.Rounded.MedicalInformation,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenAccountInfo
                        )
                        ProfileStatusPill(
                            label = if (hasEmergencyContact) strings.sosReadyLabel else strings.setupSosLabel,
                            icon = Icons.Rounded.Shield,
                            containerColor = if (hasEmergencyContact) {
                                SuccessGreen.copy(alpha = 0.14f)
                            } else {
                                EmergencyRed.copy(alpha = 0.10f)
                            },
                            contentColor = if (hasEmergencyContact) SuccessGreen else EmergencyRed,
                            onClick = if (hasEmergencyContact) onOpenSosCenter else onOpenEmergencySetup
                        )
                    }
                }
            }
        }

        items(menuItems, key = { it.tag }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { item.onClick() }
                    .testTag(item.tag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (item.highlighted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            )
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = if (item.highlighted) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                if (email.isNotBlank() || effectiveName.isNotBlank()) {
                    Text(
                        text = buildString {
                            append(strings.signedInAs)
                            append(" ")
                            append(effectiveName)
                            if (email.isNotBlank()) append(" ($email)")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed),
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("you_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.logOut, fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = onOpenDeleteAccount,
                    colors = ButtonDefaults.textButtonColors(contentColor = EmergencyRed.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("you_delete_account_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Account", fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    if (showStatusPicker) {
        val quickNotes = listOf(
            strings.profileWelcomeGreeting(firstName),
            "Feeling great today!",
            "Staying hydrated",
            "Active & moving",
            "Taking it easy"
        )
        IsabiModalDialog(
            onDismissRequest = { showStatusPicker = false },
            title = "Profile Bubble",
            body = "Choose a quick status greeting shown on your profile header.",
            icon = Icons.Rounded.EditNote,
            confirmText = strings.closeLabel,
            onConfirm = { showStatusPicker = false }
        ) {
            quickNotes.forEachIndexed { index, note ->
                val selected = bubbleLabel == note
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            customStatusNote = if (index == 0) null else note
                            showStatusPicker = false
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeroBanner(
    bubbleText: String,
    displayName: String,
    handleText: String,
    photoUrl: String? = null,
    showExpandChevron: Boolean = false,
    expanded: Boolean = false,
    onBubbleClick: (() -> Unit)? = null,
    onNameClick: (() -> Unit)? = null,
    expandedContent: (@Composable () -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bannerBg = if (isDark) Color(0xFF1A2233) else Color(0xFFF3EFE6)
    val doodleColor = if (isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    } else {
        Color(0xFFD0C9B8)
    }
    val sheetBg = MaterialTheme.colorScheme.surface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_welcome_card")
    ) {
        // Solid Patterned Doodle Header (Zero Gradients)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(bannerBg)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val stepX = 64.dp.toPx()
                val stepY = 56.dp.toPx()
                val cols = (size.width / stepX).toInt() + 2
                val rows = (size.height / stepY).toInt() + 1

                for (r in 0..rows) {
                    for (c in 0..cols) {
                        val cx = c * stepX + if (r % 2 == 1) stepX * 0.45f else 18.dp.toPx()
                        val cy = r * stepY + 20.dp.toPx()
                        when ((r * 3 + c) % 6) {
                            0 -> {
                                // Subtle Heart outline
                                val s = 7.dp.toPx()
                                val path = Path().apply {
                                    moveTo(cx, cy + s * 0.8f)
                                    cubicTo(cx - s * 1.3f, cy - s * 0.1f, cx - s * 0.8f, cy - s * 1.1f, cx, cy - s * 0.35f)
                                    cubicTo(cx + s * 0.8f, cy - s * 1.1f, cx + s * 1.3f, cy - s * 0.1f, cx, cy + s * 0.8f)
                                }
                                drawPath(path, color = doodleColor, style = stroke)
                            }
                            1 -> {
                                // Medical Cross outline
                                val arm = 6.dp.toPx()
                                drawLine(doodleColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = stroke.width, cap = StrokeCap.Round)
                                drawLine(doodleColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = stroke.width, cap = StrokeCap.Round)
                            }
                            2 -> {
                                // Rounded Speech / Pill outline
                                drawRoundRect(
                                    color = doodleColor,
                                    topLeft = Offset(cx - 8.dp.toPx(), cy - 5.dp.toPx()),
                                    size = Size(16.dp.toPx(), 10.dp.toPx()),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                    style = stroke
                                )
                            }
                            3 -> {
                                // Circle Ring
                                drawCircle(
                                    color = doodleColor,
                                    radius = 6.5.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = stroke
                                )
                            }
                            4 -> {
                                // ECG Pulse Line
                                val w = 9.dp.toPx()
                                val h = 6.dp.toPx()
                                val path = Path().apply {
                                    moveTo(cx - w, cy)
                                    lineTo(cx - w * 0.4f, cy)
                                    lineTo(cx - w * 0.15f, cy - h)
                                    lineTo(cx + w * 0.2f, cy + h * 0.7f)
                                    lineTo(cx + w * 0.45f, cy)
                                    lineTo(cx + w, cy)
                                }
                                drawPath(path, color = doodleColor, style = stroke)
                            }
                            else -> {
                                // Sparkle / 4-point star
                                val d = 6.dp.toPx()
                                drawLine(doodleColor, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = stroke.width, cap = StrokeCap.Round)
                                drawLine(doodleColor, Offset(cx + d, cy - d), Offset(cx - d, cy + d), strokeWidth = stroke.width, cap = StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }

        // Overlapping Curved Surface Sheet
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = sheetBg,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 98.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 74.dp, bottom = 18.dp, start = 20.dp, end = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(if (onNameClick != null) Modifier.clickable { onNameClick() } else Modifier)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("profile_welcome_message")
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (showExpandChevron) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = handleText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                if (expandedContent != null) {
                    AnimatedVisibility(visible = expanded) {
                        expandedContent()
                    }
                }
            }
        }

        // Centered Circular Avatar + Floating Thought Bubble Pill Overlapping Header Boundary
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                Surface(
                    shape = CircleShape,
                    color = sheetBg,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .clip(CircleShape)
                        .then(if (onBubbleClick != null) Modifier.clickable { onBubbleClick() } else Modifier)
                        .testTag("profile_welcome_bubble")
                ) {
                    Text(
                        text = bubbleText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                // Thought bubble connector dot
                Surface(
                    shape = CircleShape,
                    color = sheetBg,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(10.dp)
                        .offset(y = 0.dp)
                ) {}
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 5.dp,
                border = BorderStroke(4.dp, sheetBg),
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .size(112.dp)
                    .testTag("profile_user_icon")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = displayName,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(54.dp)
                    )
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatusPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AccountQuickStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDropdownField(
    label: String,
    value: String,
    placeholder: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = leadingIcon?.let { icon ->
                { Icon(icon, contentDescription = null, tint = leadingIconTint) }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTagName)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                val isSelected = value.equals(option, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun AccountInfoScreen(
    profile: UserProfile?,
    wallet: WalletAccount?,
    photoUrl: String? = null,
    isSaving: Boolean,
    pinError: String? = null,
    isWalletProcessing: Boolean = false,
    pinResetVerified: Boolean = false,
    onBack: () -> Unit,
    onSaveProfile: (AccountInfoUpdate) -> Unit,
    onCreatePin: (String, String, () -> Unit) -> Unit,
    onChangePin: (String, String, String, () -> Unit) -> Unit,
    onVerifyGoogleForPinReset: ((Boolean, String?) -> Unit) -> Unit,
    onSetPinResetVerified: (Boolean) -> Unit,
    onResetPinAfterReauth: (String, String, () -> Unit) -> Unit,
    onClearPinError: () -> Unit = {},
    onOpenLoginActivity: () -> Unit = {},
    onOpenDeleteAccount: () -> Unit = {}
) {
    var fullName by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var dob by remember(profile?.dateOfBirth) { mutableStateOf(profile?.dateOfBirth.orEmpty()) }
    var gender by remember(profile?.gender) { mutableStateOf(profile?.gender.orEmpty()) }
    var height by remember(profile?.height) { mutableStateOf(profile?.height.orEmpty()) }
    var weight by remember(profile?.weight) { mutableStateOf(profile?.weight.orEmpty()) }
    var bloodType by remember(profile?.bloodType) { mutableStateOf(profile?.bloodType.orEmpty()) }
    var genotype by remember(profile?.genotype) { mutableStateOf(profile?.genotype.orEmpty()) }
    var organDonor by remember(profile?.organDonor) { mutableStateOf(profile?.organDonor.orEmpty()) }
    var allergies by remember(profile?.allergies) { mutableStateOf(profile?.allergies.orEmpty()) }
    var conditions by remember(profile?.medicalConditions) { mutableStateOf(profile?.medicalConditions.orEmpty()) }
    var currentMedications by remember(profile?.currentMedications) { mutableStateOf(profile?.currentMedications.orEmpty()) }
    var insuranceProvider by remember(profile?.insuranceProvider) { mutableStateOf(profile?.insuranceProvider.orEmpty()) }
    var policyNumber by remember(profile?.policyNumber) { mutableStateOf(profile?.policyNumber.orEmpty()) }
    var additionalMedicalNotes by remember(profile?.additionalMedicalNotes) { mutableStateOf(profile?.additionalMedicalNotes.orEmpty()) }
    var otherMedicalInfo by remember(profile?.otherMedicalInfo) { mutableStateOf(profile?.otherMedicalInfo.orEmpty()) }

    val bmiSummary = remember(height, weight) {
        BodyMetricsHelper.computeBmiSummary(height, weight)
    }

    var showPinDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val displayInitials = remember(fullName, profile?.email) {
        val parts = fullName.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> profile?.email?.take(2)?.uppercase() ?: "IC"
        }
    }
    val pinActive = wallet?.pinConfigured == true
    val strings = LocalAppStrings.current

    val buildUpdate: () -> AccountInfoUpdate = {
        val normalizedHeight = BodyMetricsHelper.normalizeHeightInput(height)
        val normalizedWeight = BodyMetricsHelper.normalizeWeightInput(weight)
        height = normalizedHeight
        weight = normalizedWeight
        AccountInfoUpdate(
            fullName = fullName,
            phone = phone,
            dateOfBirth = dob,
            gender = gender,
            height = normalizedHeight,
            weight = normalizedWeight,
            bloodType = bloodType,
            genotype = genotype,
            organDonor = organDonor,
            allergies = allergies,
            medicalConditions = conditions,
            currentMedications = currentMedications,
            primaryDoctorContact = profile?.primaryDoctorContact.orEmpty(),
            insuranceProvider = insuranceProvider,
            policyNumber = policyNumber,
            additionalMedicalNotes = additionalMedicalNotes,
            primaryHospitalName = profile?.primaryHospitalName.orEmpty(),
            primaryHospitalNumber = profile?.primaryHospitalNumber.orEmpty(),
            otherMedicalInfo = otherMedicalInfo
        )
    }

    Scaffold(
        topBar = { SubScreenTopBar(strings.accountInfoTitle, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                // 1. Profile Photo & Quick Medical Snapshot Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(88.dp)
                                .testTag("account_profile_avatar")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = displayInitials,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = fullName.ifBlank { "User profile photo" },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = fullName.ifBlank { "Account Information" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile?.email?.takeIf { it.isNotBlank() } ?: "Personal details & Emergency Medical ID",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        // 3-item quick medical vitals snapshot
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AccountQuickStatTile(
                                label = "Blood",
                                value = bloodType.ifBlank { "—" },
                                icon = Icons.Rounded.Bloodtype,
                                accent = EmergencyRed,
                                modifier = Modifier.weight(1f)
                            )
                            AccountQuickStatTile(
                                label = "Genotype",
                                value = genotype.ifBlank { "—" },
                                icon = Icons.Rounded.Science,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            AccountQuickStatTile(
                                label = "Donor",
                                value = organDonor.ifBlank { "—" },
                                icon = Icons.Rounded.FavoriteBorder,
                                accent = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Height, Weight & BMI snapshot
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AccountQuickStatTile(
                                label = "Height",
                                value = height.ifBlank { "—" },
                                icon = Icons.Rounded.Height,
                                accent = IndigoPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            AccountQuickStatTile(
                                label = "Weight",
                                value = weight.ifBlank { "—" },
                                icon = Icons.Rounded.MonitorWeight,
                                accent = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            AccountQuickStatTile(
                                label = "BMI",
                                value = bmiSummary?.formattedBmi ?: "—",
                                icon = Icons.Rounded.MonitorHeart,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 2. Personal Details Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.Person,
                            title = strings.personalDetailsTitle,
                            subtitle = strings.personalDetailsSubtitle,
                            accent = IndigoPrimary
                        )

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(strings.fullNameLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(strings.phoneNumberLabel) },
                            placeholder = { Text("+234 800 000 0000") },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it },
                                label = { Text(strings.dobLabel) },
                                placeholder = { Text("YYYY-MM-DD") },
                                leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier.weight(1.05f)
                            )
                            AccountDropdownField(
                                label = strings.genderLabel,
                                value = gender,
                                placeholder = "Select",
                                options = listOf("Male", "Female", "Other", "Prefer not to say"),
                                onSelect = { gender = it },
                                testTagName = "gender_dropdown",
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = height,
                                onValueChange = { if (it.length <= 32) height = it },
                                label = { Text("Height") },
                                placeholder = { Text("e.g., 175 cm") },
                                leadingIcon = { Icon(Icons.Rounded.Height, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("height_input")
                            )
                            OutlinedTextField(
                                value = weight,
                                onValueChange = { if (it.length <= 32) weight = it },
                                label = { Text("Weight") },
                                placeholder = { Text("e.g., 70 kg") },
                                leadingIcon = { Icon(Icons.Rounded.MonitorWeight, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("weight_input")
                            )
                        }
                        bmiSummary?.let { summary ->
                            val bmiAccent = when (summary.category) {
                                "Healthy" -> SuccessGreen
                                "Underweight", "Overweight" -> Color(0xFFD97706)
                                else -> EmergencyRed
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bmiAccent.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, bmiAccent.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_bmi_summary")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Body Mass Index (BMI)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${summary.formattedBmi} • ${summary.category}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = bmiAccent
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Emergency Medical ID Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.MedicalInformation,
                            title = strings.medicalIdTitle,
                            subtitle = strings.medicalIdSubtitle,
                            accent = EmergencyRed
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AccountDropdownField(
                                label = strings.bloodTypeLabel,
                                value = bloodType,
                                placeholder = "Select",
                                options = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-", "Unknown"),
                                onSelect = { bloodType = it },
                                leadingIcon = Icons.Rounded.Bloodtype,
                                leadingIconTint = EmergencyRed,
                                testTagName = "blood_type_input",
                                modifier = Modifier.weight(1f)
                            )
                            AccountDropdownField(
                                label = "Genotype",
                                value = genotype,
                                placeholder = "Select",
                                options = listOf("AA", "AS", "SS", "AC", "SC", "CC", "Unknown"),
                                onSelect = { genotype = it },
                                leadingIcon = Icons.Rounded.Science,
                                leadingIconTint = MaterialTheme.colorScheme.primary,
                                testTagName = "genotype_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        AccountDropdownField(
                            label = "Organ Donor",
                            value = organDonor,
                            placeholder = "Select organ donor status",
                            options = listOf("Yes", "No", "Not specified"),
                            onSelect = { organDonor = if (it == "Not specified") "" else it },
                            leadingIcon = Icons.Rounded.FavoriteBorder,
                            leadingIconTint = EmergencyRed,
                            testTagName = "organ_donor_selector",
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = allergies,
                            onValueChange = { allergies = it },
                            label = { Text(strings.allergiesLabel) },
                            placeholder = { Text("e.g., Penicillin, peanuts, latex") },
                            leadingIcon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("allergies_input")
                        )
                        OutlinedTextField(
                            value = conditions,
                            onValueChange = { conditions = it },
                            label = { Text(strings.conditionsLabel) },
                            placeholder = { Text("e.g., Asthma, hypertension, diabetes") },
                            leadingIcon = { Icon(Icons.Rounded.MonitorHeart, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("medical_conditions_input")
                        )
                        OutlinedTextField(
                            value = currentMedications,
                            onValueChange = { currentMedications = it },
                            label = { Text("Current Medications") },
                            placeholder = { Text("e.g., Metformin 500mg, Salbutamol inhaler") },
                            leadingIcon = { Icon(Icons.Rounded.Medication, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("current_medications_input")
                        )
                    }
                }

                // 4. Insurance & Additional Notes Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.HealthAndSafety,
                            title = "Insurance & Medical Notes",
                            subtitle = "HMO coverage and extra details for care teams",
                            accent = IndigoPrimary
                        )

                        OutlinedTextField(
                            value = insuranceProvider,
                            onValueChange = { insuranceProvider = it },
                            label = { Text("Insurance Provider") },
                            placeholder = { Text("e.g., Hygeia HMO, Reliance HMO, AXA Mansard") },
                            leadingIcon = { Icon(Icons.Rounded.HealthAndSafety, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("insurance_provider_input")
                        )
                        OutlinedTextField(
                            value = policyNumber,
                            onValueChange = { policyNumber = it },
                            label = { Text("Policy Number") },
                            placeholder = { Text("e.g., HMO-12345678") },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("policy_number_input")
                        )
                        OutlinedTextField(
                            value = additionalMedicalNotes,
                            onValueChange = { additionalMedicalNotes = it },
                            label = { Text("Additional Medical Notes") },
                            placeholder = { Text("Any important instructions for paramedics or doctors") },
                            leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("additional_medical_notes_input")
                        )
                        OutlinedTextField(
                            value = otherMedicalInfo,
                            onValueChange = { otherMedicalInfo = it },
                            label = { Text("Other") },
                            placeholder = { Text("e.g., Medical implants, preferred pharmacy, dietary needs") },
                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("other_medical_info_input")
                        )
                    }
                }

                Button(
                    onClick = { onSaveProfile(buildUpdate()) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_account_info_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.savingChanges, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.saveAccountInfo, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Wallet PIN Security Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SectionHeaderRow(
                                    icon = Icons.Rounded.Shield,
                                    title = strings.walletPinSecurityTitle,
                                    subtitle = if (pinActive) "4-digit transaction PIN enabled" else "Required for withdrawals & transfers",
                                    accent = SuccessGreen
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (pinActive) SuccessGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = if (pinActive) "Active" else "Unset",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pinActive) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onClearPinError()
                                    showPinDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (pinActive) strings.changePin else strings.createPin, fontWeight = FontWeight.SemiBold)
                            }
                            if (pinActive) {
                                OutlinedButton(
                                    onClick = {
                                        onSetPinResetVerified(false)
                                        showForgotDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.forgotPin, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Account Security & Deletion Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.History,
                            title = "Account Security & Privacy",
                            subtitle = "Review sign-in sessions or permanently remove your account",
                            accent = IndigoPrimary
                        )
                        LegalNavigationRow(
                            icon = Icons.Rounded.History,
                            title = "Login Activity",
                            subtitle = "View recent device sign-ins on your account",
                            tag = "account_info_login_activity_row",
                            onClick = onOpenLoginActivity
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        OutlinedButton(
                            onClick = onOpenDeleteAccount,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed),
                            border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_info_delete_account_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Account", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showPinDialog) {
        var currentPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var localError by remember { mutableStateOf<String?>(null) }
        val configured = wallet?.pinConfigured == true
        IsabiModalDialog(
            onDismissRequest = {
                onClearPinError()
                showPinDialog = false
            },
            title = if (configured) "Change Wallet PIN" else "Create Wallet PIN",
            body = if (configured) {
                "Enter your current 4-digit PIN and choose a new PIN to secure wallet transactions."
            } else {
                "Set a 4-digit security PIN to protect withdrawals, transfers, and sensitive wallet actions."
            },
            icon = Icons.Rounded.Key,
            confirmText = if (isWalletProcessing) "Saving..." else "Save PIN",
            confirmEnabled = !isWalletProcessing,
            onConfirm = {
                if (configured && !InputSanitizers.isValidPin(currentPin)) {
                    localError = "Enter your current 4-digit PIN."
                } else if (!InputSanitizers.isValidPin(newPin)) {
                    localError = "New PIN must be 4 digits."
                } else if (newPin != confirmPin) {
                    localError = "PINs do not match."
                } else {
                    if (configured) {
                        onChangePin(currentPin, newPin, confirmPin) { showPinDialog = false }
                    } else {
                        onCreatePin(newPin, confirmPin) { showPinDialog = false }
                    }
                }
            },
            dismissText = "Cancel",
            onDismissAction = {
                onClearPinError()
                showPinDialog = false
            }
        ) {
            if (configured) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        if (it.length <= 4) currentPin = it.filter(Char::isDigit)
                        localError = null
                    },
                    label = { Text("Current 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = newPin,
                onValueChange = {
                    if (it.length <= 4) newPin = it.filter(Char::isDigit)
                    localError = null
                },
                label = { Text("New 4-digit PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmPin,
                onValueChange = {
                    if (it.length <= 4) confirmPin = it.filter(Char::isDigit)
                    localError = null
                },
                label = { Text("Confirm 4-digit PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            val shownError = localError ?: pinError
            if (!shownError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmergencyRed.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = shownError,
                        color = EmergencyRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (showForgotDialog) {
        ResetWalletPinSheet(
            pinResetVerified = pinResetVerified,
            isProcessing = isWalletProcessing,
            pinError = pinError,
            onVerifyGoogleForPinReset = onVerifyGoogleForPinReset,
            onSubmitNewPin = { newPin, confirmPin ->
                onResetPinAfterReauth(newPin, confirmPin) {
                    showForgotDialog = false
                }
            },
            onDismiss = {
                onSetPinResetVerified(false)
                showForgotDialog = false
            }
        )
    }
}

@Composable
fun EmergencySetupScreen(
    profile: UserProfile?,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        relation: String,
        shareLocation: Boolean,
        primaryDoctorContact: String,
        primaryHospitalName: String,
        primaryHospitalNumber: String
    ) -> Unit,
    onOpenSosCenter: () -> Unit = {}
) {
    var contactName by remember(profile?.emergencyContactName) { mutableStateOf(profile?.emergencyContactName.orEmpty()) }
    var contactPhone by remember(profile?.emergencyContactPhone) { mutableStateOf(profile?.emergencyContactPhone.orEmpty()) }
    var contactRelation by remember(profile?.emergencyContactRelation) { mutableStateOf(profile?.emergencyContactRelation.orEmpty()) }
    var shareLocation by remember(profile?.shareLocationInSos) { mutableStateOf(profile?.shareLocationInSos ?: true) }
    var primaryDoctorContact by remember(profile?.primaryDoctorContact) { mutableStateOf(profile?.primaryDoctorContact.orEmpty()) }
    var primaryHospitalName by remember(profile?.primaryHospitalName) { mutableStateOf(profile?.primaryHospitalName.orEmpty()) }
    var primaryHospitalNumber by remember(profile?.primaryHospitalNumber) { mutableStateOf(profile?.primaryHospitalNumber.orEmpty()) }

    Scaffold(
        topBar = { SubScreenTopBar(LocalAppStrings.current.emergencySetupTitle, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Text("Trusted Emergency Contact", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = contactName,
                            onValueChange = { contactName = it },
                            label = { Text("Contact Name") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = { Text("Phone Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contactRelation,
                            onValueChange = { contactRelation = it },
                            label = { Text("Relationship (e.g. Spouse, Sibling)") },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-share GPS coordinates on SOS", style = MaterialTheme.typography.titleSmall)
                                Text("Includes nearest verified hospital in emergency alerts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = shareLocation, onCheckedChange = { shareLocation = it })
                        }
                    }
                }

                // Primary Care & Hospital Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.LocalHospital,
                            title = "Primary Care & Hospital",
                            subtitle = "Your preferred doctor and hospital for emergencies",
                            accent = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = primaryDoctorContact,
                            onValueChange = { primaryDoctorContact = it },
                            label = { Text("Primary Doctor Contact") },
                            placeholder = { Text("e.g., Dr. Adebayo • +234 800 000 0000") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("primary_doctor_contact_input")
                        )
                        OutlinedTextField(
                            value = primaryHospitalName,
                            onValueChange = { primaryHospitalName = it },
                            label = { Text("Primary Hospital Name") },
                            placeholder = { Text("e.g., Lagoon Hospital Ikoyi") },
                            leadingIcon = { Icon(Icons.Rounded.LocalHospital, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("primary_hospital_name_input")
                        )
                        OutlinedTextField(
                            value = primaryHospitalNumber,
                            onValueChange = { primaryHospitalNumber = it },
                            label = { Text("Primary Hospital Number") },
                            placeholder = { Text("+234 1 448 4500") },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("primary_hospital_number_input")
                        )
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            contactName,
                            contactPhone,
                            contactRelation,
                            shareLocation,
                            primaryDoctorContact,
                            primaryHospitalName,
                            primaryHospitalNumber
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_emergency_setup_button")
                ) {
                    Text(if (isSaving) "Saving..." else "Save Emergency Settings", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenSosCenter,
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("emergency_setup_open_sos_button")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(LocalAppStrings.current.sosOpenCenterLabel(), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SubscriptionScreen(
    currentTierId: String?,
    billingState: PlayBillingUiState,
    isSaving: Boolean,
    onBack: () -> Unit,
    onPurchaseTier: (SubscriptionTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onManageInGooglePlay: () -> Unit
) {
    val activePlayTier = SubscriptionTier.fromPlayProductId(billingState.activePlayProductId)
    val activeTier = activePlayTier ?: SubscriptionTier.fromId(currentTierId)
    val hasActivePlaySubscription = billingState.activePlayProductId != null

    val connectionStatusText = when (billingState.connectionState) {
        BillingConnectionState.CONNECTED -> "Connected to Google Play Billing"
        BillingConnectionState.CONNECTING -> "Connecting to Google Play..."
        BillingConnectionState.UNAVAILABLE -> "Google Play Billing unavailable on this device"
        BillingConnectionState.DISCONNECTED -> "Google Play Billing disconnected"
    }
    val connectionAccent = when (billingState.connectionState) {
        BillingConnectionState.CONNECTED -> SuccessGreen
        BillingConnectionState.CONNECTING -> MaterialTheme.colorScheme.primary
        BillingConnectionState.UNAVAILABLE,
        BillingConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Scaffold(
        topBar = { SubScreenTopBar(LocalAppStrings.current.manageSubscriptionTitle, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item(key = "play_billing_header") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Google Play Billing status",
                                tint = connectionAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google Play Billing",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = connectionStatusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (billingState.isLoadingProducts || billingState.isRestoring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onRestorePurchases,
                                enabled = !billingState.isRestoring,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("subscription_restore_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (billingState.isRestoring) "Restoring..." else "Restore",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onManageInGooglePlay,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("subscription_manage_play_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CreditCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Manage in Play",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (billingState.hasPendingPurchase) {
                item(key = "play_billing_pending") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Pending Google Play payment",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Your Google Play payment is pending confirmation. Your plan will activate automatically once payment settles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            SubscriptionTier.entries.forEach { tier ->
                item(key = tier.id) {
                    val isCurrent = tier == activeTier
                    val displayPrice = billingState.displayPriceFor(tier)
                    val buttonText = when {
                        isCurrent -> "Current Plan"
                        !tier.isPaid && hasActivePlaySubscription -> "Manage / Cancel in Google Play"
                        !tier.isPaid -> "Use Free Plan"
                        hasActivePlaySubscription -> "Switch Plan via Google Play"
                        else -> "Subscribe with Google Play"
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tier.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrent) SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = if (isCurrent) "Active Plan" else displayPrice,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrent) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (isCurrent) {
                                Text(
                                    text = displayPrice,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (tier.isPaid) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Billed securely via Google Play",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            tier.perks.forEach { perk ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(perk, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onPurchaseTier(tier) },
                                enabled = !isCurrent && !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("subscription_select_${tier.id}")
                            ) {
                                Text(buttonText)
                            }
                        }
                    }
                }
            }

            item(key = "play_billing_footer") {
                Text(
                    text = "Paid subscriptions renew automatically through your Google Play account unless cancelled at least 24 hours before the end of the billing period. Manage or cancel anytime in Google Play Store → Payments & subscriptions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun ContributeScreen(
    onBack: () -> Unit,
    onOpenFacilitySubmission: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenDonate: () -> Unit = {},
    onSubmitFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("") }
    Scaffold(
        topBar = { SubScreenTopBar(LocalAppStrings.current.contributeTitle, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Expand Verified Care Across Nigeria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Submit missing hospitals, clinics, or pharmacies, or donate to support community emergency care.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = onOpenDonate,
                        colors = ButtonDefaults.buttonColors(containerColor = NgnHeroNavy, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("contribute_donate_button")
                    ) {
                        Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Make a Donation", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onOpenFacilitySubmission,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Healthcare Facility")
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Report an Issue or Share Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = feedback,
                        onValueChange = { feedback = it },
                        label = { Text("Describe a bug, wrong phone number, or suggestion") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val trimmed = feedback.trim()
                            if (trimmed.isNotEmpty()) {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:care@isabi.cloud")
                                    putExtra(Intent.EXTRA_SUBJECT, "IsabiCare Feedback & Issue Report")
                                    putExtra(Intent.EXTRA_TEXT, trimmed)
                                }
                                try {
                                    context.startActivity(emailIntent)
                                } catch (_: Exception) {
                                    // Fallback handled by onSubmitFeedback message
                                }
                                onSubmitFeedback(trimmed)
                                feedback = ""
                            }
                        },
                        enabled = feedback.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Feedback")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    biometricEnabled: Boolean,
    cachedFacilityCount: Int = 0,
    pushState: PushNotificationUiState = PushNotificationUiState(),
    updateState: AppUpdateUiState = AppUpdateUiState(),
    onBack: () -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onPushEmergencyChange: (Boolean) -> Unit = {},
    onPushWalletChange: (Boolean) -> Unit = {},
    onPushHealthChange: (Boolean) -> Unit = {},
    onPushUpdatesChange: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onOpenSystemNotificationSettings: () -> Unit = {},
    onRefreshPushToken: () -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onStartInAppUpdate: () -> Unit = {},
    onRestartToInstallUpdate: () -> Unit = {},
    onOpenPlayStore: () -> Unit = {},
    onNotify: (String) -> Unit = {},
    onOfflineCacheChange: (Boolean) -> Unit,
    onManualOfflineChange: (Boolean) -> Unit = {},
    onDownloadOfflineMapPack: () -> Unit = {},
    onSyncOfflineNow: () -> Unit = {},
    onBiometricChange: (Boolean) -> Unit,
    onClearLocalCache: () -> Unit = {},
    isSignedIn: Boolean = false,
    onOpenLoginActivity: () -> Unit = {},
    onOpenContactSupport: () -> Unit = {},
    onRateOnGooglePlay: () -> Unit = {},
    onOpenDeleteAccount: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDisclaimer: () -> Unit = {},
    onOpenCookies: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { SubScreenTopBar(strings.appSettingsTitle, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                // Single unified settings card matching care.isabi.cloud/profile/settings
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        // Top Card Title & Subtitle
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.appSettingsTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = strings.settingsHeaderSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Push Notifications Section (FCM + Channels + Android 13+ Permission)
                        PushNotificationsSettingsSection(
                            pushState = pushState,
                            heading = strings.notificationsHeading,
                            masterTitle = strings.receiveNotificationsTitle,
                            masterSubtitle = strings.receiveNotificationsSubtitle,
                            onToggleMaster = onNotificationsChange,
                            onToggleEmergency = onPushEmergencyChange,
                            onToggleWallet = onPushWalletChange,
                            onToggleHealth = onPushHealthChange,
                            onToggleUpdates = onPushUpdatesChange,
                            onRequestPermission = onRequestNotificationPermission,
                            onOpenSystemSettings = onOpenSystemNotificationSettings,
                            onRefreshToken = onRefreshPushToken,
                            onSendTestNotification = onSendTestNotification,
                            onNotify = onNotify
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // Offline & Security Toggles Section
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Offline & Security",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            WebSettingToggleBox(
                                title = strings.manualOfflineTitle,
                                subtitle = strings.manualOfflineSubtitle,
                                checked = uiState.manualOfflineMode,
                                onCheckedChange = onManualOfflineChange
                            )
                            WebSettingToggleBox(
                                title = strings.offlineCacheTitle,
                                subtitle = strings.offlineCacheSubtitle,
                                checked = uiState.offlineCacheEnabled,
                                onCheckedChange = onOfflineCacheChange
                            )
                            WebSettingToggleBox(
                                title = strings.biometricUnlockTitle,
                                subtitle = strings.biometricUnlockSubtitle,
                                checked = biometricEnabled,
                                onCheckedChange = onBiometricChange
                            )
                            if (isSignedIn) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LegalNavigationRow(
                                        icon = Icons.Rounded.History,
                                        title = "Login Activity",
                                        subtitle = "Review recent sign-ins and active device sessions",
                                        tag = "settings_login_activity_row",
                                        onClick = onOpenLoginActivity
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // Appearance Section (Dropdown matching web UI)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.appearanceHeading,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                text = strings.themeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val currentThemeIcon = when (uiState.themeMode) {
                                AppThemeMode.SYSTEM -> Icons.Outlined.Computer
                                AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                                AppThemeMode.DARK -> Icons.Outlined.DarkMode
                            }
                            val currentThemeLabel = when (uiState.themeMode) {
                                AppThemeMode.SYSTEM -> strings.themeSystem
                                AppThemeMode.LIGHT -> strings.themeLight
                                AppThemeMode.DARK -> strings.themeDark
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { themeMenuExpanded = true }
                                        .testTag("settings_theme_dropdown")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = currentThemeIcon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = currentThemeLabel,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Choose Theme",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = themeMenuExpanded,
                                    onDismissRequest = { themeMenuExpanded = false }
                                ) {
                                    AppThemeMode.entries.forEach { mode ->
                                        val selected = uiState.themeMode == mode
                                        val icon = when (mode) {
                                            AppThemeMode.SYSTEM -> Icons.Outlined.Computer
                                            AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                                            AppThemeMode.DARK -> Icons.Outlined.DarkMode
                                        }
                                        val label = when (mode) {
                                            AppThemeMode.SYSTEM -> strings.themeSystem
                                            AppThemeMode.LIGHT -> strings.themeLight
                                            AppThemeMode.DARK -> strings.themeDark
                                        }
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = label,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            trailingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                onThemeChange(mode)
                                                themeMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Text(
                                text = strings.themeHelper,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // Language Section (Dropdown matching web UI)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.languageHeading,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                text = strings.appLanguageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { languageMenuExpanded = true }
                                        .testTag("settings_language_dropdown")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = uiState.language.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Choose Language",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = languageMenuExpanded,
                                    onDismissRequest = { languageMenuExpanded = false }
                                ) {
                                    AppLanguage.entries.forEach { lang ->
                                        val selected = uiState.language == lang
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = lang.label,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            trailingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                onLanguageChange(lang)
                                                languageMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Text(
                                text = strings.languageHelper,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // App Updates Section (Google Play In-App Updates)
                        AppUpdatesSettingsSection(
                            updateState = updateState,
                            onCheckForUpdates = onCheckForUpdates,
                            onStartInAppUpdate = onStartInAppUpdate,
                            onRestartToInstall = onRestartToInstallUpdate,
                            onOpenPlayStore = onOpenPlayStore
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // Support & Feedback Section
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Support & Feedback",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    LegalNavigationRow(
                                        icon = Icons.Rounded.SupportAgent,
                                        title = "Contact Support",
                                        subtitle = "Reach care@isabi.cloud or browse Help Center",
                                        tag = "settings_contact_support_row",
                                        onClick = onOpenContactSupport
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    LegalNavigationRow(
                                        icon = Icons.Rounded.StarRate,
                                        title = "Rate us on Google Play",
                                        subtitle = "Leave a rating & review on the Play Store",
                                        tag = "settings_rate_google_play_row",
                                        onClick = onRateOnGooglePlay
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // Data & Cache Section
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.dataCacheHeading,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Offline Storage & Sync Status Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (uiState.isOfflineMode) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = if (uiState.isOfflineMode) Color(0xFFB45309) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (uiState.isOfflineMode) {
                                                strings.offlineModeActiveStatus
                                            } else {
                                                strings.connectedSyncReadyStatus
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = onDownloadOfflineMapPack,
                                            enabled = !uiState.isDownloadingMapPack && !uiState.isOfflineMode,
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("settings_download_offline_pack")
                                        ) {
                                            if (uiState.isDownloadingMapPack) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (uiState.isDownloadingMapPack) strings.offlinePackDownloading else strings.offlinePackTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onSyncOfflineNow,
                                            enabled = !uiState.isSyncingOfflineData && !uiState.isOfflineMode,
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("settings_sync_offline_now")
                                        ) {
                                            if (uiState.isSyncingOfflineData) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.syncNowLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Polished Clear Local Cache Card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmergencyRed.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EmergencyRed.copy(alpha = 0.14f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteSweep,
                                                contentDescription = null,
                                                tint = EmergencyRed,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = strings.clearLocalCache,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = strings.dataCacheDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { showClearCacheDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmergencyRed,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("settings_clear_cache_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.clearLocalCache,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            if (isSignedIn) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = EmergencyRed.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(EmergencyRed.copy(alpha = 0.14f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteForever,
                                                    contentDescription = null,
                                                    tint = EmergencyRed,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = "Delete Account",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmergencyRed
                                                )
                                                Text(
                                                    text = "Permanently erase your profile, Medical ID, activity logs, and IsabiCare login.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onOpenDeleteAccount,
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed),
                                            border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("settings_delete_account_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteForever,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Delete Account", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearCacheDialog) {
        IsabiModalDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = "Clear Local Cache?",
            body = "This clears locally cached AI conversations, device preferences, offline facility submissions, and signs you out of your Google session.",
            icon = Icons.Rounded.DeleteSweep,
            accentColor = EmergencyRed,
            confirmText = "Clear & Sign Out",
            onConfirm = {
                showClearCacheDialog = false
                onClearLocalCache()
            },
            dismissText = "Cancel"
        )
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.13f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegalNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WebSettingToggleBox(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
