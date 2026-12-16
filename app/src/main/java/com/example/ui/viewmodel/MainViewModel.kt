package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PendingSyncDao
import com.example.data.local.PreferencesManager
import com.example.data.remote.ActivityRepository
import com.example.data.remote.AiRepository
import com.example.data.remote.FacilityRepository
import com.example.data.remote.FacilitySubmitOutcome
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.EmergencyCategory
import com.example.domain.model.Facility
import com.example.domain.model.FacilitySubmissionInput
import com.example.domain.model.FacilityType
import com.example.domain.model.MapViewMode
import com.example.service.ActivityTrackingService
import com.example.ui.components.MapTileLoader
import com.example.util.GeoUtils
import com.example.util.NetworkMonitor
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TopSearchMode(val label: String, val placeholder: String) {
    FACILITIES("Search Facilities", "Search facilities..."),
    AI("Ask AI", "Ask AI anything...")
}

data class MainUiState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = true,
    val offlineCacheEnabled: Boolean = true,
    val manualOfflineMode: Boolean = false,
    val isNetworkConnected: Boolean = true,
    val pendingSyncCount: Int = 0,
    val cachedTileCount: Int = 0,
    val lastSyncTimestampMs: Long = 0L,
    val isSyncingOfflineData: Boolean = false,
    val isDownloadingMapPack: Boolean = false,
    val topSearchMode: TopSearchMode = TopSearchMode.FACILITIES,
    val topSearchQuery: String = "",
    val exploreSearchQuery: String = "",
    val selectedFacilityType: FacilityType? = null,
    val nearMeOnly: Boolean = false,
    val emergencyKeywordsOnly: Boolean = false,
    val emergencyMaternityOnly: Boolean = false,
    val userLat: Double? = null,
    val userLng: Double? = null,
    val hasLocationPermission: Boolean = false,
    val hasAutoRequestedLocation: Boolean = false,
    val isAcquiringLocation: Boolean = false,
    val locationError: String? = null,
    val mapViewMode: MapViewMode = MapViewMode.STANDARD_2D,
    val selectedFacility: Facility? = null,
    val routeDestinationFacility: Facility? = null,
    val showFacilitySubmissionSheet: Boolean = false,
    val showEmergencyDialog: Boolean = false,
    val emergencyStepResultCategory: EmergencyCategory? = null,
    val nearestEmergencyFacility: Facility? = null,
    val isEmergencySearching: Boolean = false,
    val snackbarMessage: String? = null
) {
    val isOfflineMode: Boolean
        get() = !isNetworkConnected || manualOfflineMode
}

class MainViewModel(
    private val facilityRepository: FacilityRepository,
    private val aiRepository: AiRepository,
    private val activityRepository: ActivityRepository,
    private val preferencesManager: PreferencesManager,
    private val networkMonitor: NetworkMonitor? = null,
    private val pendingSyncDao: PendingSyncDao? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        MainUiState(isNetworkConnected = networkMonitor?.isCurrentlyConnected() ?: true)
    )
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    val allFacilities: StateFlow<List<Facility>> = facilityRepository.observeFacilities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredFacilities: StateFlow<List<Facility>> = combine(
        allFacilities,
        _state
    ) { facilities, ui ->
        facilities.filter { facility ->
            val q = ui.exploreSearchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                facility.name.contains(q, ignoreCase = true) ||
                facility.address.contains(q, ignoreCase = true) ||
                facility.type.displayName.contains(q, ignoreCase = true) ||
                facility.services.any { it.contains(q, ignoreCase = true) }

            val matchesType = ui.selectedFacilityType == null || facility.type == ui.selectedFacilityType

            val matchesNearMe = if (!ui.nearMeOnly) {
                true
            } else {
                val uLat = ui.userLat
                val uLng = ui.userLng
                if (uLat != null && uLng != null) {
                    GeoUtils.haversineKm(uLat, uLng, facility.latitude, facility.longitude) <= 10.0
                } else {
                    true
                }
            }

            val matchesEmergency = if (ui.emergencyMaternityOnly) {
                facility.type == FacilityType.HOSPITAL ||
                    facility.type == FacilityType.CLINIC ||
                    facility.services.any { it.contains("maternity", ignoreCase = true) || it.contains("labour", ignoreCase = true) }
            } else if (ui.emergencyKeywordsOnly) {
                facility.type == FacilityType.HOSPITAL ||
                    facility.type == FacilityType.SPECIALIST_CENTER ||
                    facility.services.any { it.contains("emergency", ignoreCase = true) || it.contains("trauma", ignoreCase = true) }
            } else {
                true
            }

            matchesQuery && matchesType && matchesNearMe && matchesEmergency
        }.let { list ->
            val uLat = ui.userLat
            val uLng = ui.userLng
            if (uLat != null && uLng != null) {
                list.sortedBy { GeoUtils.haversineKm(uLat, uLng, it.latitude, it.longitude) }
            } else {
                list
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            facilityRepository.ensureBundledFacilitiesLoaded()
        }
        viewModelScope.launch {
            preferencesManager.themeMode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            preferencesManager.language.collect { lang ->
                _state.update { it.copy(language = lang) }
            }
        }
        viewModelScope.launch {
            preferencesManager.notificationsEnabled.collect { enabled ->
                _state.update { it.copy(notificationsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            preferencesManager.offlineCacheEnabled.collect { enabled ->
                _state.update { it.copy(offlineCacheEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            preferencesManager.manualOfflineMode.collect { manual ->
                val wasOffline = _state.value.isOfflineMode
                _state.update { it.copy(manualOfflineMode = manual) }
                if (wasOffline && !manual && _state.value.isNetworkConnected) {
                    syncOfflineDataNow(silent = true)
                }
            }
        }
        viewModelScope.launch {
            preferencesManager.lastSyncTimestampMs.collect { ts ->
                _state.update { it.copy(lastSyncTimestampMs = ts) }
            }
        }
        if (networkMonitor != null) {
            viewModelScope.launch {
                networkMonitor.isOnline.collect { online ->
                    val wasConnected = _state.value.isNetworkConnected
                    _state.update { it.copy(isNetworkConnected = online) }
                    if (online && !wasConnected && !_state.value.manualOfflineMode) {
                        syncOfflineDataNow(silent = true)
                    }
                }
            }
        }
        if (pendingSyncDao != null) {
            viewModelScope.launch {
                pendingSyncDao.observeCount().collect { count ->
                    _state.update { it.copy(pendingSyncCount = count) }
                }
            }
        }
    }

    fun refreshCachedTileCount(context: Context) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                MapTileLoader.getCachedTileCount(context)
            }
            _state.update { it.copy(cachedTileCount = count) }
        }
    }

    fun markAutoLocationRequested() {
        _state.update { it.copy(hasAutoRequestedLocation = true) }
    }

    fun setTopSearchMode(mode: TopSearchMode) {
        _state.update { it.copy(topSearchMode = mode) }
    }

    fun updateTopSearchQuery(query: String) {
        _state.update { it.copy(topSearchQuery = query) }
    }

    fun applyExploreQuery(query: String) {
        _state.update {
            it.copy(
                exploreSearchQuery = query,
                emergencyKeywordsOnly = false,
                emergencyMaternityOnly = false
            )
        }
    }

    fun selectFacilityTypeFilter(type: FacilityType?) {
        _state.update { it.copy(selectedFacilityType = type) }
    }

    fun toggleNearMeFilter() {
        val current = _state.value
        if (!current.nearMeOnly && current.userLat == null) {
            _state.update { it.copy(snackbarMessage = "Enable GPS location to filter facilities within 10km.") }
            return
        }
        _state.update { it.copy(nearMeOnly = !it.nearMeOnly) }
    }

    fun clearAllExploreFilters() {
        _state.update {
            it.copy(
                exploreSearchQuery = "",
                selectedFacilityType = null,
                nearMeOnly = false,
                emergencyKeywordsOnly = false,
                emergencyMaternityOnly = false
            )
        }
    }

    fun cycleMapMode() {
        _state.update { current ->
            val modes = MapViewMode.entries
            val next = modes[(modes.indexOf(current.mapViewMode) + 1) % modes.size]
            current.copy(
                mapViewMode = next,
                snackbarMessage = "Map mode: ${next.label}"
            )
        }
    }

    fun selectFacility(facility: Facility?) {
        _state.update { it.copy(selectedFacility = facility) }
    }

    fun setRouteDestination(facility: Facility?) {
        _state.update { it.copy(routeDestinationFacility = facility) }
    }

    fun setShowFacilitySubmissionSheet(show: Boolean) {
        _state.update { it.copy(showFacilitySubmissionSheet = show) }
    }

    fun openEmergencyDialog() {
        _state.update {
            it.copy(
                showEmergencyDialog = true,
                emergencyStepResultCategory = null,
                nearestEmergencyFacility = null,
                isEmergencySearching = false
            )
        }
    }

    fun closeEmergencyDialog() {
        _state.update {
            it.copy(
                showEmergencyDialog = false,
                emergencyStepResultCategory = null,
                nearestEmergencyFacility = null,
                isEmergencySearching = false
            )
        }
    }

    fun triggerEmergencyCategoryTriage(
        category: EmergencyCategory,
        context: Context
    ) {
        _state.update {
            it.copy(
                emergencyStepResultCategory = category,
                isEmergencySearching = true,
                nearestEmergencyFacility = null
            )
        }
        val lat = _state.value.userLat
        val lng = _state.value.userLng
        if (lat != null && lng != null) {
            val nearest = facilityRepository.findNearestEmergencyFacility(
                facilities = allFacilities.value,
                userLat = lat,
                userLng = lng,
                category = category
            )
            _state.update {
                it.copy(
                    isEmergencySearching = false,
                    nearestEmergencyFacility = nearest
                )
            }
        } else {
            acquireLocation(context) { resolvedLat, resolvedLng ->
                val nearest = if (resolvedLat != null && resolvedLng != null) {
                    facilityRepository.findNearestEmergencyFacility(
                        facilities = allFacilities.value,
                        userLat = resolvedLat,
                        userLng = resolvedLng,
                        category = category
                    )
                } else null
                _state.update {
                    it.copy(
                        isEmergencySearching = false,
                        nearestEmergencyFacility = nearest
                    )
                }
            }
        }
    }

    fun filterExploreForEmergency(category: EmergencyCategory) {
        _state.update {
            it.copy(
                showEmergencyDialog = false,
                exploreSearchQuery = "",
                selectedFacilityType = null,
                nearMeOnly = it.userLat != null,
                emergencyMaternityOnly = category == EmergencyCategory.MATERNITY_LABOUR,
                emergencyKeywordsOnly = category != EmergencyCategory.MATERNITY_LABOUR
            )
        }
    }

    fun submitFacility(input: FacilitySubmissionInput, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = facilityRepository.submitFacility(
                input = input,
                fallbackLat = _state.value.userLat ?: 6.5244,
                fallbackLng = _state.value.userLng ?: 3.3792,
                cacheLocally = _state.value.offlineCacheEnabled,
                allowCloudSync = !_state.value.isOfflineMode
            )
            result.onSuccess { outcome ->
                val message = when (outcome) {
                    FacilitySubmitOutcome.SYNCED_TO_CLOUD ->
                        "Facility submitted for review and added to your directory!"
                    FacilitySubmitOutcome.QUEUED_FOR_SYNC ->
                        "Saved offline! Will auto-sync to cloud when internet is restored."
                    FacilitySubmitOutcome.SAVED_LOCALLY_ONLY ->
                        "Saved locally. Sign in with Google to submit to the public cloud queue."
                }
                _state.update {
                    it.copy(
                        showFacilitySubmissionSheet = false,
                        snackbarMessage = message
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _state.update {
                    it.copy(snackbarMessage = err.localizedMessage ?: "Failed to submit facility.")
                }
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean, context: Context) {
        _state.update { it.copy(hasLocationPermission = granted) }
        if (granted) {
            acquireLocation(context)
        }
    }

    @SuppressLint("MissingPermission")
    fun acquireLocation(context: Context, onResolved: ((Double?, Double?) -> Unit)? = null) {
        if (!_state.value.hasLocationPermission) {
            _state.update {
                it.copy(
                    isAcquiringLocation = false,
                    locationError = "Location permission not granted."
                )
            }
            onResolved?.invoke(null, null)
            return
        }
        _state.update { it.copy(isAcquiringLocation = true, locationError = null) }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    _state.update {
                        it.copy(
                            userLat = location.latitude,
                            userLng = location.longitude,
                            isAcquiringLocation = false,
                            locationError = null
                        )
                    }
                    onResolved?.invoke(location.latitude, location.longitude)
                } else {
                    client.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            _state.update {
                                it.copy(
                                    userLat = lastLoc.latitude,
                                    userLng = lastLoc.longitude,
                                    isAcquiringLocation = false,
                                    locationError = null
                                )
                            }
                            onResolved?.invoke(lastLoc.latitude, lastLoc.longitude)
                        } else {
                            _state.update {
                                it.copy(
                                    isAcquiringLocation = false,
                                    locationError = "Unable to determine GPS location. Ensure location services are enabled."
                                )
                            }
                            onResolved?.invoke(null, null)
                        }
                    }.addOnFailureListener {
                        _state.update {
                            it.copy(
                                isAcquiringLocation = false,
                                locationError = "GPS unavailable."
                            )
                        }
                        onResolved?.invoke(null, null)
                    }
                }
            }
            .addOnFailureListener {
                _state.update {
                    it.copy(
                        isAcquiringLocation = false,
                        locationError = "Failed to read GPS location."
                    )
                }
                onResolved?.invoke(null, null)
            }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesManager.setLanguage(language) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun setOfflineCacheEnabled(enabled: Boolean, context: Context? = null) {
        viewModelScope.launch {
            preferencesManager.setOfflineCacheEnabled(enabled)
            if (!enabled) {
                facilityRepository.clearLocalUserCache(clearPendingSyncQueue = false)
                if (context != null) {
                    withContext(Dispatchers.IO) { MapTileLoader.clearDiskCache(context) }
                    refreshCachedTileCount(context)
                }
            }
        }
    }

    fun setManualOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setManualOfflineMode(enabled)
            _state.update {
                it.copy(
                    snackbarMessage = if (enabled) {
                        "Offline Mode enabled. Using cached map, facilities & local tracking."
                    } else if (it.isNetworkConnected) {
                        "Online Mode restored."
                    } else {
                        "Manual Offline Mode off, waiting for internet connection."
                    }
                )
            }
        }
    }

    fun syncOfflineDataNow(silent: Boolean = false) {
        val current = _state.value
        if (current.isSyncingOfflineData) return
        if (current.isOfflineMode) {
            if (!silent) {
                _state.update {
                    it.copy(snackbarMessage = "Connect to the internet and turn off Offline Mode to sync.")
                }
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSyncingOfflineData = true) }
            try {
                facilityRepository.ensureBundledFacilitiesLoaded()
                val syncedFacilities = facilityRepository.syncPendingSubmissions()
                val allowActivityCloudSync = preferencesManager.cloudActivitySyncEnabled.first()
                val syncedActivities = activityRepository.syncPendingActivities(allowCloudSync = allowActivityCloudSync)
                val totalSynced = syncedFacilities + syncedActivities
                preferencesManager.setLastSyncTimestampMs(System.currentTimeMillis())
                if (!silent || totalSynced > 0) {
                    val msg = if (totalSynced > 0) {
                        "Synced $totalSynced pending offline update(s) to cloud."
                    } else {
                        "Offline directory & activity records are up to date."
                    }
                    _state.update { it.copy(snackbarMessage = msg) }
                }
            } finally {
                _state.update { it.copy(isSyncingOfflineData = false) }
            }
        }
    }

    fun downloadOfflineMapPack(context: Context) {
        val current = _state.value
        if (current.isDownloadingMapPack) return
        if (current.isOfflineMode) {
            _state.update {
                it.copy(snackbarMessage = "Connect to the internet and exit Offline Mode to download map tiles.")
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isDownloadingMapPack = true) }
            try {
                if (!current.offlineCacheEnabled) {
                    preferencesManager.setOfflineCacheEnabled(true)
                }
                val fetched = MapTileLoader.precacheOfflineMapPack(
                    context = context,
                    userLat = current.userLat,
                    userLng = current.userLng,
                    mode = MapViewMode.STANDARD_2D
                )
                val totalCount = withContext(Dispatchers.IO) {
                    MapTileLoader.getCachedTileCount(context)
                }
                preferencesManager.setLastSyncTimestampMs(System.currentTimeMillis())
                _state.update {
                    it.copy(
                        cachedTileCount = totalCount,
                        snackbarMessage = "Offline Nigeria map pack ready ($fetched tiles synced, $totalCount cached)."
                    )
                }
            } finally {
                _state.update { it.copy(isDownloadingMapPack = false) }
            }
        }
    }

    fun clearLocalCache(context: Context? = null, onAfterClear: suspend () -> Unit) {
        viewModelScope.launch {
            clearAllLocalDataForDeletion(context)
            onAfterClear()
            _state.update {
                it.copy(
                    cachedTileCount = 0,
                    snackbarMessage = "Local cache cleared, preferences reset, and signed out."
                )
            }
        }
    }

    suspend fun clearAllLocalDataForDeletion(context: Context? = null) {
        if (context != null) {
            ActivityTrackingService.stop(context)
        }
        aiRepository.clearAllLocalCache()
        activityRepository.clearAllLocalCache()
        facilityRepository.clearLocalUserCache(clearPendingSyncQueue = true)
        if (context != null) {
            withContext(Dispatchers.IO) { MapTileLoader.clearDiskCache(context) }
        }
        preferencesManager.clearLocalPreferences()
        _state.update { it.copy(cachedTileCount = 0) }
    }

    fun showMessage(message: String) {
        _state.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _state.update { it.copy(snackbarMessage = null) }
    }
}
