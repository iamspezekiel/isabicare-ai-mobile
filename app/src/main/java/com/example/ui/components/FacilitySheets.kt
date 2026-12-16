package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import com.example.domain.model.EmergencyCategory
import com.example.domain.model.Facility
import com.example.domain.model.FacilitySubmissionInput
import com.example.domain.model.FacilityType
import com.example.domain.model.UserProfile
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.buildSosAlertMessage
import com.example.ui.screens.launchSosSmsIntent
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen

fun launchGoogleMapsDirections(
    context: Context,
    facility: Facility,
    onError: ((String) -> Unit)? = null
) {
    val navUri = Uri.parse("google.navigation:q=${facility.latitude},${facility.longitude}")
    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(navIntent)
    } catch (_: Exception) {
        val geoUri = Uri.parse("geo:${facility.latitude},${facility.longitude}?q=${Uri.encode(facility.name)}")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
        } catch (_: Exception) {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${facility.latitude},${facility.longitude}")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: Exception) {
                val msg = "No maps or browser app available to open directions."
                if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun launchDialIntent(
    context: Context,
    phone: String,
    onError: ((String) -> Unit)? = null
) {
    val cleaned = phone.trim()
    if (cleaned.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val msg = "No phone dialer app available on this device."
        if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        val msg = "Unable to open phone dialer."
        if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}

fun launchShareFacilityIntent(
    context: Context,
    facility: Facility,
    onError: ((String) -> Unit)? = null
) {
    val text = buildString {
        appendLine(facility.name)
        appendLine("Type: ${facility.type.displayName}")
        appendLine("Address: ${facility.address}")
        appendLine("Hours: ${facility.openingHours}")
        if (facility.phone.isNotBlank()) appendLine("Phone: ${facility.phone}")
        append("Shared via IsabiCare")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, "Share Healthcare Facility"))
    } catch (_: Exception) {
        val msg = "No sharing app available on this device."
        if (onError != null) onError(msg) else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacilityDetailBottomSheet(
    facility: Facility,
    onDismiss: () -> Unit,
    onDrawDirections: (Facility) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // 3:2 Header Illustration with floating dark translucent X button
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = facility.type.illustrationRes),
                    contentDescription = facility.type.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.5f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("facility_detail_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close facility details",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = facility.name,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                InfoRow(icon = Icons.Rounded.MedicalServices, text = strings.facilityTypeLabel(facility.type))
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow(icon = Icons.Rounded.LocationOn, text = facility.address)
                if (facility.phone.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoRow(icon = Icons.Rounded.Phone, text = facility.phone)
                }
                if (facility.openingHours.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoRow(icon = Icons.Rounded.AccessTime, text = facility.openingHours)
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.servicesOfferedLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                facility.services.forEach { service ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = service,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 3-Button Action Bar: Directions, Call, Share
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            onDrawDirections(facility)
                            launchGoogleMapsDirections(context, facility)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_directions_button")
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.directionsLabel, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { launchDialIntent(context, facility.phone) },
                        enabled = facility.phone.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.callLabel, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { launchShareFacilityIntent(context, facility) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.shareLabel, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacilitySubmissionBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (FacilitySubmissionInput) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(FacilityType.CLINIC) }
    var typeExpanded by remember { mutableStateOf(false) }
    var services by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var openingHours by remember { mutableStateOf("24/7") }
    var submitterName by remember { mutableStateOf("") }
    var submitterEmail by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = strings.addFacilityTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.addFacilitySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Facility Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("submit_facility_name")
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Full Address *") },
                modifier = Modifier.fillMaxWidth().testTag("submit_facility_address")
            )
            Spacer(modifier = Modifier.height(10.dp))

            ExposedDropdownMenuBox(
                expanded = typeExpanded,
                onExpandedChange = { typeExpanded = it }
            ) {
                OutlinedTextField(
                    value = strings.facilityTypeLabel(selectedType),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Facility Type *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = typeExpanded,
                    onDismissRequest = { typeExpanded = false }
                ) {
                    FacilityType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(strings.facilityTypeLabel(type)) },
                            onClick = {
                                selectedType = type
                                typeExpanded = false
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = services,
                onValueChange = { services = it },
                label = { Text("Services Offered (comma-separated) *") },
                placeholder = { Text("Emergency, Maternity, Pediatrics") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = openingHours,
                    onValueChange = { openingHours = it },
                    label = { Text("Opening Hours") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = submitterName,
                onValueChange = { submitterName = it },
                label = { Text("Your Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = submitterEmail,
                onValueChange = { submitterEmail = it },
                label = { Text("Your Email *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationError!!,
                    color = EmergencyRed,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedAddress = address.trim()
                    val trimmedServices = services.trim()
                    val trimmedPhone = phone.trim()
                    val trimmedHours = openingHours.trim().ifBlank { "24/7" }
                    val trimmedSubmitter = submitterName.trim()
                    val trimmedEmail = submitterEmail.trim()

                    validationError = when {
                        trimmedName.length !in 3..140 -> "Facility name must be 3 to 140 characters."
                        trimmedAddress.length !in 10..300 -> "Full address must be 10 to 300 characters."
                        trimmedServices.length !in 1..500 -> "Services must be 1 to 500 characters."
                        trimmedPhone.length > 40 -> "Phone number must be 40 characters or fewer."
                        trimmedHours.length > 80 -> "Opening hours must be 80 characters or fewer."
                        trimmedSubmitter.length !in 2..100 -> "Your name must be 2 to 100 characters."
                        trimmedEmail.length !in 3..160 || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() ->
                            "Enter a valid email address (max 160 characters)."
                        else -> null
                    }
                    if (validationError == null) {
                        onSubmit(
                            FacilitySubmissionInput(
                                name = trimmedName,
                                address = trimmedAddress,
                                facilityType = selectedType,
                                services = trimmedServices,
                                phone = trimmedPhone,
                                openingHours = trimmedHours,
                                submitterName = trimmedSubmitter,
                                submitterEmail = trimmedEmail
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_facility_button")
            ) {
                Text(strings.submitFacilityLabel)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun EmergencyAssistanceDialog(
    selectedCategory: EmergencyCategory?,
    isSearching: Boolean,
    nearestFacility: Facility?,
    locationError: String?,
    profile: UserProfile? = null,
    userLat: Double? = null,
    userLng: Double? = null,
    onDismiss: () -> Unit,
    onLocationPermissionGranted: () -> Unit = {},
    onSelectCategoryForNearest: (EmergencyCategory) -> Unit,
    onViewNearbyInExplore: (EmergencyCategory) -> Unit,
    onDrawRouteAndNavigate: (Facility) -> Unit,
    onOpenSosCenter: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val hasLocationPermission = remember(selectedCategory, isSearching, nearestFacility, locationError) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val emergencyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onLocationPermissionGranted()
            selectedCategory?.let { onSelectCategoryForNearest(it) }
        }
    }
    val contactPhone = profile?.emergencyContactPhone?.trim().orEmpty()
    val contactName = profile?.emergencyContactName?.trim().orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
            tonalElevation = 4.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 440.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close emergency dialog",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 22.dp)
                ) {
                    if (selectedCategory == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(EmergencyRed.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Emergency Alert",
                                tint = EmergencyRed,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.emergencyTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.emergencySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { launchDialIntent(context, "112") },
                        colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("emergency_call_112")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.call112Directly, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenSosCenter()
                        },
                        border = BorderStroke(1.2.dp, EmergencyRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("emergency_open_sos_center")
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.sosOpenCenterLabel(),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (contactPhone.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { launchDialIntent(context, contactPhone) },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = contactName.ifBlank { "SOS Contact" },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val msg = buildSosAlertMessage(
                                        senderName = profile?.fullName.orEmpty(),
                                        userLat = userLat,
                                        userLng = userLng,
                                        shareLocation = profile?.shareLocationInSos ?: true,
                                        profile = profile,
                                        nearestFacility = nearestFacility
                                    )
                                    launchSosSmsIntent(context, contactPhone, msg)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.sosSendSmsLabel(),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    EmergencyCategory.entries.forEach { category ->
                        Button(
                            onClick = { onSelectCategoryForNearest(category) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(vertical = 2.dp)
                                .testTag("emergency_category_${category.name}")
                        ) {
                            Text(strings.emergencyCategoryLabel(category))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("emergency_cancel")
                    ) {
                        Text(strings.cancelLabel)
                    }
                } else {
                    // Step 2: Nearest Facility Result State
                    Text(
                        text = strings.emergencyCategoryLabel(selectedCategory),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    when {
                        isSearching -> {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.acquiringLocation,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        nearestFacility != null -> {
                            Image(
                                painter = painterResource(id = nearestFacility.type.illustrationRes),
                                contentDescription = strings.facilityTypeLabel(nearestFacility.type),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = nearestFacility.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${strings.facilityTypeLabel(nearestFacility.type)} • ${nearestFacility.openingHours}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = nearestFacility.address,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { launchDialIntent(context, nearestFacility.phone.ifBlank { "112" }) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(strings.callFacilityLabel, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        onDrawRouteAndNavigate(nearestFacility)
                                        launchGoogleMapsDirections(context, nearestFacility)
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(strings.directionsLabel, maxLines = 1)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onViewNearbyInExplore(selectedCategory) },
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text(strings.browseNearbyExplore)
                            }
                        }
                        else -> {
                            Text(
                                text = locationError ?: "Could not pinpoint your GPS coordinates to rank nearest care.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            if (!hasLocationPermission) {
                                Button(
                                    onClick = {
                                        emergencyPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Allow GPS & Find Nearest")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            OutlinedButton(
                                onClick = { onViewNearbyInExplore(selectedCategory) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(strings.browseNearbyExplore)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text(strings.closeLabel)
                    }
                }
            }
            }
        }
    }
}
