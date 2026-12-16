package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.speechLocaleFor
import com.example.ui.theme.EmergencyRed
import com.example.ui.viewmodel.TopSearchMode
import java.util.Locale

enum class MainTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    AI("ai", "AI", Icons.Rounded.AutoAwesome, Icons.Rounded.AutoAwesome),
    ACTIVITIES("activities", "Activities", Icons.AutoMirrored.Rounded.DirectionsWalk, Icons.AutoMirrored.Outlined.DirectionsWalk),
    YOU("you", "You", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
private fun BrandHeartPulseMark(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)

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

@Composable
fun IsabiCareTopAppBar(
    searchMode: TopSearchMode,
    searchQuery: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    onSearchModeChange: (TopSearchMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onBrandClick: () -> Unit,
    onEmergencyClick: () -> Unit,
    onVoiceUnavailable: () -> Unit
) {
    val strings = LocalAppStrings.current
    var dropdownExpanded by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val transcript = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!transcript.isNullOrEmpty()) {
                onSearchQueryChange(transcript)
                onSearchSubmit(transcript)
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(60.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                val isWide = maxWidth >= 520.dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    // 1. Left Brand Mark (clean webapp Heart+Pulse outline)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onBrandClick() }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("top_brand_button")
                    ) {
                        BrandHeartPulseMark(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        if (isWide) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "IsabiCare",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // 2. Center Unified Search Bar (soft lavender surfaceVariant pill)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 6.dp)
                    ) {
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { dropdownExpanded = true }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("search_mode_selector")
                            ) {
                                Icon(
                                    imageVector = if (searchMode == TopSearchMode.FACILITIES) {
                                        Icons.Rounded.Search
                                    } else {
                                        Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = searchMode.label,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Switch search mode",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                TopSearchMode.entries.forEach { mode ->
                                    val modeLabel = if (mode == TopSearchMode.FACILITIES) {
                                        strings.searchModeFacilities
                                    } else {
                                        strings.searchModeAi
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = modeLabel,
                                                fontWeight = if (mode == searchMode) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (mode == TopSearchMode.FACILITIES) {
                                                    Icons.Rounded.Search
                                                } else {
                                                    Icons.Rounded.AutoAwesome
                                                },
                                                contentDescription = null,
                                                tint = if (mode == searchMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            dropdownExpanded = false
                                            onSearchModeChange(mode)
                                        }
                                    )
                                }
                            }
                        }

                        val activePlaceholder = if (searchMode == TopSearchMode.FACILITIES) {
                            strings.searchFacilitiesPlaceholder
                        } else {
                            strings.searchAiPlaceholder
                        }

                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = activePlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    onSearchSubmit(searchQuery)
                                }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("global_search_input")
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocaleFor(language))
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, activePlaceholder)
                                }
                                try {
                                    isListening = true
                                    speechLauncher.launch(intent)
                                } catch (_: Exception) {
                                    isListening = false
                                    onVoiceUnavailable()
                                }
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("global_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = if (isListening) EmergencyRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // 3. Right Emergency SOS Icon Button (icon-only, 48dp accessible hit target with 42dp visual badge)
                    IconButton(
                        onClick = onEmergencyClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("emergency_sos_button")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmergencyRed,
                            contentColor = Color.White,
                            shadowElevation = 1.dp,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MonitorHeart,
                                    contentDescription = "${strings.emergencyLabel} SOS",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
    }
}

@Composable
fun IsabiCareBottomBar(
    currentRoute: String?,
    onSelectTab: (MainTab) -> Unit
) {
    val strings = LocalAppStrings.current
    val aiSelected = currentRoute == MainTab.AI.route
    val aiScale by animateFloatAsState(
        targetValue = if (aiSelected) 1.06f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ai_fab_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    MainTab.entries.forEach { tab ->
                        val tabLabel = when (tab) {
                            MainTab.HOME -> strings.tabHome
                            MainTab.EXPLORE -> strings.tabExplore
                            MainTab.AI -> strings.tabAi
                            MainTab.ACTIVITIES -> strings.tabActivities
                            MainTab.YOU -> strings.tabYou
                        }
                        if (tab == MainTab.AI) {
                            // Reserve center slot and display crisp "AI" label beneath the protruding FAB
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .width(74.dp)
                                    .fillMaxHeight()
                                    .padding(bottom = 5.dp)
                            ) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    fontWeight = if (aiSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (aiSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val selected = currentRoute == tab.route
                            val tintColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                label = "tab_tint_${tab.route}"
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { onSelectTab(tab) }
                                    .testTag("bottom_tab_${tab.route}")
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                    contentDescription = tabLabel,
                                    tint = tintColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = tintColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Protruding Elevated AI Circle Anchor Button (solid IndigoPrimary matching webapp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .scale(aiScale)
                .size(58.dp)
                .then(
                    if (aiSelected) {
                        Modifier.border(
                            width = 3.dp,
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .shadow(elevation = 8.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable { onSelectTab(MainTab.AI) }
                .testTag("bottom_tab_ai")
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AI Health Assistant",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("subscreen_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
fun OfflineModeBanner(
    isOfflineMode: Boolean,
    isNetworkConnected: Boolean,
    manualOfflineMode: Boolean,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onDisableManualOffline: () -> Unit,
    onSyncNow: () -> Unit
) {
    val strings = LocalAppStrings.current
    val visible = isOfflineMode || pendingSyncCount > 0 || isSyncing
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        val bgColor = if (isOfflineMode) Color(0xFFFFF4E5) else MaterialTheme.colorScheme.primaryContainer
        val contentColor = if (isOfflineMode) Color(0xFF7A4100) else MaterialTheme.colorScheme.onPrimaryContainer

        Surface(
            color = bgColor,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offline_mode_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isOfflineMode) Icons.Rounded.CloudOff else Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        val headline = when {
                            !isNetworkConnected -> strings.offlineBannerNetworkLost
                            manualOfflineMode -> strings.offlineBannerManual
                            isSyncing -> strings.syncingOfflineUpdatesLabel
                            else -> "$pendingSyncCount pending update(s) ready to sync"
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isOfflineMode && pendingSyncCount > 0) {
                            Text(
                                text = "$pendingSyncCount queued for sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (manualOfflineMode && isNetworkConnected) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = contentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDisableManualOffline() }
                            .testTag("offline_banner_go_online")
                    ) {
                        Text(
                            text = strings.goOnlineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else if (!isOfflineMode && pendingSyncCount > 0 && !isSyncing) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = contentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSyncNow() }
                    ) {
                        Text(
                            text = strings.syncNowLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
