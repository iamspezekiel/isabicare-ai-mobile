package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.model.EmergencyCategory
import com.example.domain.model.Facility
import com.example.domain.model.UserProfile
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.launchDialIntent
import com.example.ui.components.launchGoogleMapsDirections
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.MainUiState
import com.example.util.GeoUtils
import kotlinx.coroutines.delay

enum class SosTriggerPhase {
    IDLE,
    COUNTDOWN,
    ACTIVE
}

fun buildSosAlertMessage(
    senderName: String,
    userLat: Double?,
    userLng: Double?,
    shareLocation: Boolean,
    profile: UserProfile?,
    nearestFacility: Facility?
): String = buildString {
    val cleanName = senderName.trim().ifBlank { "IsabiCare User" }
    appendLine("SOS EMERGENCY ALERT from $cleanName")
    appendLine("Triggered via IsabiCare Health Companion.")

    if (shareLocation && userLat != null && userLng != null) {
        val latStr = "%.5f".format(userLat)
        val lngStr = "%.5f".format(userLng)
        appendLine("GPS Location: $latStr, $lngStr")
        appendLine("Maps: https://maps.google.com/?q=$latStr,$lngStr")
    } else {
        appendLine("GPS Location: Not locked on device — please call immediately.")
    }

    val blood = profile?.bloodType?.trim().orEmpty()
    val genotype = profile?.genotype?.trim().orEmpty()
    val height = profile?.height?.trim().orEmpty()
    val weight = profile?.weight?.trim().orEmpty()
    val organDonor = profile?.organDonor?.trim().orEmpty()
    val allergies = profile?.allergies?.trim().orEmpty()
    val conditions = profile?.medicalConditions?.trim().orEmpty()
    val medications = profile?.currentMedications?.trim().orEmpty()
    val primaryHospital = listOfNotNull(
        profile?.primaryHospitalName?.trim()?.takeIf { it.isNotBlank() },
        profile?.primaryHospitalNumber?.trim()?.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    if (blood.isNotEmpty() || genotype.isNotEmpty() || height.isNotEmpty() || weight.isNotEmpty() ||
        organDonor.isNotEmpty() || allergies.isNotEmpty() || conditions.isNotEmpty() ||
        medications.isNotEmpty() || primaryHospital.isNotEmpty()
    ) {
        append("Medical ID:")
        if (blood.isNotEmpty()) append(" Blood $blood.")
        if (genotype.isNotEmpty()) append(" Genotype: $genotype.")
        if (height.isNotEmpty()) append(" Height: $height.")
        if (weight.isNotEmpty()) append(" Weight: $weight.")
        if (organDonor.isNotEmpty()) append(" Organ Donor: $organDonor.")
        if (allergies.isNotEmpty()) append(" Allergies: $allergies.")
        if (conditions.isNotEmpty()) append(" Conditions: $conditions.")
        if (medications.isNotEmpty()) append(" Medications: $medications.")
        if (primaryHospital.isNotEmpty()) append(" Primary Hospital: $primaryHospital.")
        appendLine()
    }

    if (nearestFacility != null) {
        append("Nearest Care: ${nearestFacility.name} (${nearestFacility.address})")
        if (nearestFacility.phone.isNotBlank()) {
            append(" • Tel: ${nearestFacility.phone}")
        }
    }
}.trim()

fun launchSosSmsIntent(
    context: Context,
    phoneNumber: String,
    message: String,
    onError: ((String) -> Unit)? = null
) {
    val cleaned = phoneNumber.trim()
    val smsUri = if (cleaned.isNotBlank()) {
        Uri.parse("smsto:${Uri.encode(cleaned)}")
    } else {
        Uri.parse("smsto:")
    }
    val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
        putExtra("sms_body", message)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val msg = "No SMS messaging app found on this device."
        if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        val msg = "Unable to open SMS alert."
        if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}

fun launchSosShareIntent(
    context: Context,
    message: String,
    onError: ((String) -> Unit)? = null
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "EMERGENCY SOS ALERT")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, "Send SOS Alert via"))
    } catch (_: Exception) {
        val msg = "Unable to share SOS alert on this device."
        if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SosScreen(
    uiState: MainUiState,
    profile: UserProfile?,
    fallbackDisplayName: String,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onRefreshGpsAndNearest: (EmergencyCategory) -> Unit,
    onDrawRouteAndNavigate: (Facility) -> Unit,
    onOpenEmergencySetup: () -> Unit,
    onOpenAccountInfo: () -> Unit,
    onSignInRequested: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val strings = LocalAppStrings.current

    var phase by remember { mutableStateOf(SosTriggerPhase.IDLE) }
    var countdownSeconds by remember { mutableIntStateOf(5) }
    var selectedCategory by remember {
        mutableStateOf(uiState.emergencyStepResultCategory ?: EmergencyCategory.OTHER_MEDICAL)
    }

    val hasLocationPermission = remember(uiState.hasLocationPermission) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
        if (granted) {
            onRefreshGpsAndNearest(selectedCategory)
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            onRefreshGpsAndNearest(selectedCategory)
        }
    }

    LaunchedEffect(phase) {
        if (phase == SosTriggerPhase.COUNTDOWN) {
            countdownSeconds = 5
            while (countdownSeconds > 0 && phase == SosTriggerPhase.COUNTDOWN) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                delay(1000L)
                countdownSeconds -= 1
            }
            if (phase == SosTriggerPhase.COUNTDOWN) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                phase = SosTriggerPhase.ACTIVE
                onRefreshGpsAndNearest(selectedCategory)
            }
        }
    }

    val effectiveName = profile?.fullName?.takeIf { it.isNotBlank() }
        ?: fallbackDisplayName.takeIf { it.isNotBlank() }
        ?: "IsabiCare User"
    val shareLocation = profile?.shareLocationInSos ?: true
    val sosMessage = remember(
        effectiveName,
        uiState.userLat,
        uiState.userLng,
        shareLocation,
        profile,
        uiState.nearestEmergencyFacility
    ) {
        buildSosAlertMessage(
            senderName = effectiveName,
            userLat = uiState.userLat,
            userLng = uiState.userLng,
            shareLocation = shareLocation,
            profile = profile,
            nearestFacility = uiState.nearestEmergencyFacility
        )
    }

    val contactName = profile?.emergencyContactName?.trim().orEmpty()
    val contactPhone = profile?.emergencyContactPhone?.trim().orEmpty()
    val contactRelation = profile?.emergencyContactRelation?.trim().orEmpty()
    val hasTrustedContact = contactPhone.isNotBlank()

    val pulseTransition = rememberInfiniteTransition(label = "sos_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_ring_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_ring_alpha"
    )

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = strings.sosCenterTitle(),
                onBack = onBack,
                actions = {
                    if (isSignedIn) {
                        IconButton(
                            onClick = onOpenEmergencySetup,
                            modifier = Modifier.testTag("sos_topbar_setup")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = strings.emergencySetupTitle
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. Central One-Tap SOS Trigger Card
            item(key = "sos_hero") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (phase == SosTriggerPhase.ACTIVE) {
                            EmergencyRed.copy(alpha = 0.08f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (phase != SosTriggerPhase.IDLE) 1.5.dp else 1.dp,
                        color = EmergencyRed.copy(alpha = if (phase != SosTriggerPhase.IDLE) 0.55f else 0.28f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    ) {
                        Text(
                            text = when (phase) {
                                SosTriggerPhase.IDLE -> strings.sosCenterTitle()
                                SosTriggerPhase.COUNTDOWN -> strings.sosCountdownText(countdownSeconds.coerceAtLeast(1))
                                SosTriggerPhase.ACTIVE -> strings.sosAlertActiveTitle()
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (phase == SosTriggerPhase.IDLE) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                EmergencyRed
                            },
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.sosCenterSubtitle(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        if (phase != SosTriggerPhase.ACTIVE) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(168.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(156.dp)
                                        .scale(if (phase == SosTriggerPhase.COUNTDOWN) 1.14f else pulseScale)
                                        .clip(CircleShape)
                                        .background(
                                            EmergencyRed.copy(
                                                alpha = if (phase == SosTriggerPhase.COUNTDOWN) 0.24f else pulseAlpha
                                            )
                                        )
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = EmergencyRed,
                                    shadowElevation = 8.dp,
                                    modifier = Modifier
                                        .size(134.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            phase = if (phase == SosTriggerPhase.IDLE) {
                                                SosTriggerPhase.COUNTDOWN
                                            } else {
                                                SosTriggerPhase.ACTIVE
                                            }
                                            if (phase == SosTriggerPhase.ACTIVE) {
                                                onRefreshGpsAndNearest(selectedCategory)
                                            }
                                        }
                                        .testTag("sos_trigger_button")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Text(
                                            text = if (phase == SosTriggerPhase.COUNTDOWN) {
                                                countdownSeconds.coerceAtLeast(1).toString()
                                            } else {
                                                "SOS"
                                            },
                                            fontSize = if (phase == SosTriggerPhase.COUNTDOWN) 40.sp else 34.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            letterSpacing = 1.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (phase == SosTriggerPhase.COUNTDOWN) {
                                                strings.sosSendNowLabel()
                                            } else {
                                                strings.sosTapToActivateLabel()
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.92f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = phase == SosTriggerPhase.COUNTDOWN) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { phase = SosTriggerPhase.IDLE },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sos_cancel_countdown_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.cancelLabel)
                                }
                                Button(
                                    onClick = {
                                        phase = SosTriggerPhase.ACTIVE
                                        onRefreshGpsAndNearest(selectedCategory)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmergencyRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sos_send_now_button")
                                ) {
                                    Text(strings.sosSendNowLabel(), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        AnimatedVisibility(visible = phase == SosTriggerPhase.ACTIVE) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = if (uiState.userLat != null) SuccessGreen else EmergencyRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (uiState.userLat != null && uiState.userLng != null) {
                                                    "GPS Locked: ${"%.5f".format(uiState.userLat)}, ${"%.5f".format(uiState.userLng)}"
                                                } else if (uiState.isAcquiringLocation) {
                                                    strings.acquiringLocation
                                                } else {
                                                    "GPS not locked yet"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!hasLocationPermission) {
                                                TextButton(
                                                    onClick = {
                                                        permissionLauncher.launch(
                                                            arrayOf(
                                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                                            )
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Text(strings.allowLabel, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Text(
                                            text = sosMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            launchSosSmsIntent(
                                                context = context,
                                                phoneNumber = contactPhone,
                                                message = sosMessage,
                                                onError = onNotify
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmergencyRed,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sos_send_sms_button")
                                    ) {
                                        Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.sosSendSmsLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            launchSosShareIntent(
                                                context = context,
                                                message = sosMessage,
                                                onError = onNotify
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sos_share_alert_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.sosShareAlertLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { launchDialIntent(context, "112", onNotify) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.call112Label, fontWeight = FontWeight.Bold)
                                    }

                                    TextButton(
                                        onClick = { phase = SosTriggerPhase.IDLE },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text(strings.sosResetLabel(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Direct Emergency Hotlines
            item(key = "sos_hotlines") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = EmergencyRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.sosHotlinesHeader(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { launchDialIntent(context, "112", onNotify) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmergencyRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("sos_call_112_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("112 • National", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { launchDialIntent(context, "767", onNotify) },
                                border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("sos_call_767_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("767 • State EMS", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 3. Trusted Emergency Contact Card
            item(key = "sos_trusted_contact") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (hasTrustedContact) SuccessGreen else EmergencyRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.sosTrustedContactHeader(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isSignedIn) {
                                IconButton(
                                    onClick = onOpenEmergencySetup,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("sos_setup_contact_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = strings.emergencySetupTitle,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (hasTrustedContact) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contactName.ifBlank { "Emergency Contact" } +
                                            if (contactRelation.isNotBlank()) " ($contactRelation)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = contactPhone,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (shareLocation) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (shareLocation) "GPS auto-included in SOS alerts" else "GPS sharing disabled",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { launchDialIntent(context, contactPhone, onNotify) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SuccessGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.callLabel, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        launchSosSmsIntent(
                                            context = context,
                                            phoneNumber = contactPhone,
                                            message = sosMessage,
                                            onError = onNotify
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.sosSendSmsLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            Text(
                                text = if (isSignedIn) {
                                    "Add a trusted family member or friend so SOS SMS alerts pre-fill their number automatically."
                                } else {
                                    "Sign in to sync your trusted SOS contact, or still share alerts & call 112 immediately above."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { if (isSignedIn) onOpenEmergencySetup() else onSignInRequested() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sos_setup_contact_button")
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isSignedIn) strings.setupSosLabel else strings.signInWithGoogle)
                            }
                        }
                    }
                }
            }

            // 4. First-Responder Medical ID Card
            item(key = "sos_medical_id") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MedicalInformation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.sosMedicalCardHeader(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isSignedIn) {
                                TextButton(
                                    onClick = onOpenAccountInfo,
                                    modifier = Modifier.testTag("sos_medical_edit_button")
                                ) {
                                    Text("Edit")
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmergencyRed.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "BLOOD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmergencyRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = profile?.bloodType?.takeIf { it.isNotBlank() } ?: "--",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmergencyRed
                                    )
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = effectiveName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Allergies: ${profile?.allergies?.takeIf { it.isNotBlank() } ?: "None listed"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Conditions: ${profile?.medicalConditions?.takeIf { it.isNotBlank() } ?: "None listed"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                profile?.genotype?.takeIf { it.isNotBlank() }?.let { gt ->
                                    Text(
                                        text = "Genotype: $gt",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val bodyMetricsText = listOfNotNull(
                                    profile?.height?.takeIf { it.isNotBlank() }?.let { "Height: $it" },
                                    profile?.weight?.takeIf { it.isNotBlank() }?.let { "Weight: $it" }
                                ).joinToString(" • ")
                                if (bodyMetricsText.isNotBlank()) {
                                    Text(
                                        text = bodyMetricsText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                profile?.organDonor?.takeIf { it.isNotBlank() }?.let { donor ->
                                    Text(
                                        text = "Organ Donor: $donor",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                profile?.currentMedications?.takeIf { it.isNotBlank() }?.let { meds ->
                                    Text(
                                        text = "Medications: $meds",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        val extraMedicalRows = listOfNotNull(
                            profile?.primaryDoctorContact?.takeIf { it.isNotBlank() }?.let { "Primary Doctor" to it },
                            profile?.primaryHospitalName?.takeIf { it.isNotBlank() }?.let { "Primary Hospital" to it },
                            profile?.primaryHospitalNumber?.takeIf { it.isNotBlank() }?.let { "Hospital Number" to it },
                            profile?.insuranceProvider?.takeIf { it.isNotBlank() }?.let { "Insurance" to it },
                            profile?.policyNumber?.takeIf { it.isNotBlank() }?.let { "Policy Number" to it },
                            profile?.additionalMedicalNotes?.takeIf { it.isNotBlank() }?.let { "Medical Notes" to it },
                            profile?.otherMedicalInfo?.takeIf { it.isNotBlank() }?.let { "Other" to it }
                        )
                        if (extraMedicalRows.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                extraMedicalRows.forEach { (label, value) ->
                                    Text(
                                        text = "$label: $value",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Nearest Emergency Hospital Finder
            item(key = "sos_nearest_hospital") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalHospital,
                                contentDescription = null,
                                tint = EmergencyRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Nearest Emergency Care",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            EmergencyCategory.entries.forEach { category ->
                                val selected = selectedCategory == category
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategory = category
                                        if (hasLocationPermission) {
                                            onRefreshGpsAndNearest(category)
                                        } else {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    label = { Text(strings.emergencyCategoryLabel(category)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmergencyRed,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                        when {
                            uiState.isEmergencySearching -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(strings.acquiringLocation, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            uiState.nearestEmergencyFacility != null -> {
                                val facility = uiState.nearestEmergencyFacility
                                val distText = if (uiState.userLat != null && uiState.userLng != null) {
                                    val km = GeoUtils.haversineKm(
                                        uiState.userLat,
                                        uiState.userLng,
                                        facility.latitude,
                                        facility.longitude
                                    )
                                    " • ${"%.1f".format(km)} ${strings.kmAwaySuffix}"
                                } else ""
                                Text(
                                    text = facility.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${strings.facilityTypeLabel(facility.type)}$distText",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = facility.address,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            launchDialIntent(context, facility.phone.ifBlank { "112" }, onNotify)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SuccessGreen,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.callFacilityLabel, maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            onDrawRouteAndNavigate(facility)
                                            launchGoogleMapsDirections(context, facility, onNotify)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.directionsLabel, maxLines = 1)
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = uiState.locationError ?: "Enable GPS to pinpoint the closest verified hospital.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (hasLocationPermission) {
                                            onRefreshGpsAndNearest(selectedCategory)
                                        } else {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (hasLocationPermission) "Find Nearest Hospital" else "Allow GPS & Find Nearest")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
