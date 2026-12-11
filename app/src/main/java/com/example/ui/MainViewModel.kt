package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.local.PoliceDatabase
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SetTransferEntity
import com.example.data.local.UserAccountEntity
import com.example.data.model.AniRecord
import com.example.data.model.ControlRoomModule
import com.example.data.model.DirectoryContact
import com.example.data.model.FilterCategory
import com.example.data.model.GplDeployment
import com.example.data.model.LoggedInUser
import com.example.data.model.PortalLiveStats
import com.example.data.model.RadioCodeItem
import com.example.data.model.SearchMode
import com.example.data.model.ThemeMode
import com.example.data.model.UserRole
import com.example.data.model.parsePortalLiveStats
import com.example.data.repository.AuthRepository
import com.example.data.repository.PoliceRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiState(
    val isAuthInitialized: Boolean = false,
    val currentUser: LoggedInUser? = null,
    val authError: String? = null,
    val isAuthenticating: Boolean = false,
    val searchQuery: String = "",
    val searchMode: SearchMode = SearchMode.SET,
    val selectedCategory: FilterCategory = FilterCategory.ALL,
    val searchResults: List<GplDeployment> = emptyList(),
    val allDeployments: List<GplDeployment> = emptyList(),
    val totalDeployments: Int = 0,
    val totalEquipmentCodes: Int = 0,
    val modifiedRecordsCount: Int = 0,
    val isLoading: Boolean = true,
    val activeTab: Int = 0, // 0 = Dashboard, 1 = Lookup, 2 = Directory/Reports, 3 = Saved, 4 = Radio Guide, 5 = About
    val activeModule: ControlRoomModule? = null,
    val portalStats: PortalLiveStats = PortalLiveStats(),
    val emergencyRefreshSignal: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedDeploymentForDetail: GplDeployment? = null,
    val editingDeployment: GplDeployment? = null,
    val isCreatingNewDeployment: Boolean = false,
    val transferringDeployment: GplDeployment? = null,
    val showTransferHistory: Boolean = false,
    val showAdminPanel: Boolean = false,
    val noteDialogItem: BookmarkEntity? = null,
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PoliceDatabase.getDatabase(application)
    private val dao = database.policeDao()
    private val repository = PoliceRepository(application, dao)
    private val authRepository = AuthRepository(application, dao)
    private val statsCachePrefs = application.applicationContext
        .getSharedPreferences("hathras_portal_stats_cache", Context.MODE_PRIVATE)

    @Volatile
    private var cachedPortalSnapshotJson: String? =
        statsCachePrefs.getString("combined_local_storage_json", null)

    private val _uiState = MutableStateFlow(
        UiState(portalStats = parsePortalLiveStats(cachedPortalSnapshotJson))
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<RecentSearchEntity>> = repository.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transferHistory: StateFlow<List<SetTransferEntity>> = repository.setTransfers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userAccounts: StateFlow<List<UserAccountEntity>> = authRepository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val directoryContacts: List<DirectoryContact> by lazy {
        repository.getDirectoryContacts()
    }

    val stationDistancesHeights: List<com.example.data.model.StationDistanceHeightItem> by lazy {
        repository.getStationDistancesHeights()
    }

    val radioGuideItems: List<RadioCodeItem> by lazy {
        repository.getRadioGuideItems()
    }

    init {
        viewModelScope.launch {
            val restoredUser = authRepository.restoreSavedSession()
            _uiState.value = _uiState.value.copy(
                currentUser = restoredUser,
                isAuthInitialized = true
            )
        }

        // Recompute live Emergency SLA delays every 30s in pure Kotlin (zero background WebView)
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                recomputePortalStatsFromCache()
            }
        }

        viewModelScope.launch {
            repository.initialize()
            refreshDataStatsAndSearch()

            // Continuously re-merge whenever Admin edits or transfers update gpl_overrides
            repository.gplOverrides.collectLatest { overrides ->
                repository.applyOverrides(overrides)
                _uiState.value = _uiState.value.copy(modifiedRecordsCount = overrides.size)
                refreshDataStatsAndSearch()
            }
        }
    }

    // --- Authentication Actions ---
    fun loginAsOfficer(rememberSession: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAuthenticating = true, authError = null)
            val result = authRepository.loginAsOfficer(rememberSession)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        currentUser = user,
                        isAuthenticating = false,
                        authError = null,
                        activeTab = 0,
                        activeModule = null
                    )
                    showSnackbar("स्वागत है, ${user.displayName} (View Only)")
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isAuthenticating = false,
                        authError = error.message ?: "प्रवेश असफल रहा"
                    )
                }
            )
        }
    }

    fun login(username: String, pin: String, rememberSession: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAuthenticating = true, authError = null)
            val result = authRepository.login(username, pin, rememberSession)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        currentUser = user,
                        isAuthenticating = false,
                        authError = null,
                        activeTab = 0,
                        activeModule = null
                    )
                    showSnackbar("स्वागत है, ${user.displayName} (${user.role.badgeText})")
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isAuthenticating = false,
                        authError = error.message ?: "लॉग-इन असफल रहा"
                    )
                }
            )
        }
    }

    fun clearAuthError() {
        _uiState.value = _uiState.value.copy(authError = null)
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = _uiState.value.copy(
                currentUser = null,
                activeTab = 0,
                activeModule = null,
                selectedDeploymentForDetail = null,
                editingDeployment = null,
                isCreatingNewDeployment = false,
                transferringDeployment = null,
                showTransferHistory = false,
                showAdminPanel = false
            )
        }
    }

    // --- Admin Account Management ---
    fun changeCurrentUserPin(currentPin: String, newPin: String, onDone: (Result<Unit>) -> Unit) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            val res = authRepository.changePassword(user.username, currentPin, newPin)
            if (res.isSuccess) {
                showSnackbar("पिन सफलतापूर्वक बदल दिया गया")
            }
            onDone(res)
        }
    }

    fun createUserAccount(
        username: String,
        displayName: String,
        role: UserRole,
        pin: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        if (_uiState.value.currentUser?.isAdmin != true) {
            onDone(Result.failure(IllegalAccessException("केवल एडमिन नए खाते बना सकते हैं")))
            return
        }
        viewModelScope.launch {
            val res = authRepository.createOrUpdateUserAccount(username, displayName, role, pin)
            if (res.isSuccess) {
                showSnackbar("यूज़र खाता '$username' सेव हो गया")
            }
            onDone(res)
        }
    }

    fun deleteUserAccount(username: String) {
        val user = _uiState.value.currentUser ?: return
        if (!user.isAdmin) {
            showSnackbar("केवल एडमिन को यह अधिकार है")
            return
        }
        viewModelScope.launch {
            val res = authRepository.deleteUserAccount(username, user.username)
            res.fold(
                onSuccess = { showSnackbar("खाता '$username' हटा दिया गया") },
                onFailure = { showSnackbar(it.message ?: "खाता हटाने में त्रुटि") }
            )
        }
    }

    // --- Admin GPL Edit, Create & Set Transfer ---
    fun openAdminPanel() {
        if (_uiState.value.currentUser?.isAdmin != true) {
            showSnackbar("एडमिन पैनल के लिए Admin Login आवश्यक है")
            return
        }
        _uiState.value = _uiState.value.copy(showAdminPanel = true)
    }

    fun closeAdminPanel() {
        _uiState.value = _uiState.value.copy(showAdminPanel = false)
    }

    fun openTransferHistory() {
        _uiState.value = _uiState.value.copy(showTransferHistory = true)
    }

    fun closeTransferHistory() {
        _uiState.value = _uiState.value.copy(showTransferHistory = false)
    }

    fun openEditDeployment(deployment: GplDeployment) {
        if (_uiState.value.currentUser?.isAdmin != true) {
            showSnackbar("सुधार के लिए Admin Login आवश्यक है")
            return
        }
        _uiState.value = _uiState.value.copy(
            selectedDeploymentForDetail = null,
            editingDeployment = deployment,
            isCreatingNewDeployment = false
        )
    }

    fun openCreateNewDeployment() {
        if (_uiState.value.currentUser?.isAdmin != true) {
            showSnackbar("नया स्टेशन जोड़ने के लिए Admin Login आवश्यक है")
            return
        }
        _uiState.value = _uiState.value.copy(
            editingDeployment = null,
            isCreatingNewDeployment = true
        )
    }

    fun closeEditDeployment() {
        _uiState.value = _uiState.value.copy(
            editingDeployment = null,
            isCreatingNewDeployment = false
        )
    }

    fun saveDeploymentEdit(updated: GplDeployment) {
        val admin = _uiState.value.currentUser
        if (admin == null || !admin.isAdmin) {
            showSnackbar("केवल एडमिन GPL रिकॉर्ड में सुधार कर सकते हैं")
            return
        }
        viewModelScope.launch {
            val result = repository.saveGplDeploymentEdit(updated, admin.displayName)
            result.fold(
                onSuccess = { saved ->
                    _uiState.value = _uiState.value.copy(
                        editingDeployment = null,
                        isCreatingNewDeployment = false,
                        selectedDeploymentForDetail = saved
                    )
                    refreshDataStatsAndSearch()
                    showSnackbar("GPL रिकॉर्ड सफलतापूर्वक अपडेट हो गया")
                },
                onFailure = { e ->
                    showSnackbar(e.message ?: "रिकॉर्ड सेव करने में त्रुटि")
                }
            )
        }
    }

    fun createNewDeployment(
        location: String,
        setCodes: List<String>,
        aniRecords: List<AniRecord>,
        nx3720: String?,
        nx3220: String?,
        remarks: String?
    ) {
        val admin = _uiState.value.currentUser
        if (admin == null || !admin.isAdmin) {
            showSnackbar("केवल एडमिन नया GPL रिकॉर्ड जोड़ सकते हैं")
            return
        }
        viewModelScope.launch {
            val result = repository.createNewDeployment(
                location = location,
                setCodes = setCodes,
                aniRecords = aniRecords,
                nx3720 = nx3720,
                nx3220 = nx3220,
                remarks = remarks,
                createdBy = admin.displayName
            )
            result.fold(
                onSuccess = { created ->
                    _uiState.value = _uiState.value.copy(
                        isCreatingNewDeployment = false,
                        editingDeployment = null,
                        selectedDeploymentForDetail = created
                    )
                    refreshDataStatsAndSearch()
                    showSnackbar("नया GPL रिकॉर्ड '${created.displayTitle}' जोड़ा गया")
                },
                onFailure = { e ->
                    showSnackbar(e.message ?: "रिकॉर्ड जोड़ने में त्रुटि")
                }
            )
        }
    }

    fun resetDeploymentToOriginal(recordId: String) {
        val admin = _uiState.value.currentUser
        if (admin == null || !admin.isAdmin) {
            showSnackbar("केवल एडमिन को यह अधिकार है")
            return
        }
        viewModelScope.launch {
            val res = repository.resetGplRecordToDefault(recordId)
            res.fold(
                onSuccess = { restored ->
                    _uiState.value = _uiState.value.copy(
                        editingDeployment = null,
                        selectedDeploymentForDetail = restored
                    )
                    refreshDataStatsAndSearch()
                    showSnackbar("मूल PDF डेटा बहाल कर दिया गया")
                },
                onFailure = { e ->
                    showSnackbar(e.message ?: "रीसेट करने में त्रुटि")
                }
            )
        }
    }

    fun openTransferSet(deployment: GplDeployment) {
        if (_uiState.value.currentUser?.isAdmin != true) {
            showSnackbar("सेट ट्रांसफर के लिए Admin Login आवश्यक है")
            return
        }
        _uiState.value = _uiState.value.copy(
            selectedDeploymentForDetail = null,
            transferringDeployment = deployment
        )
    }

    fun closeTransferSet() {
        _uiState.value = _uiState.value.copy(transferringDeployment = null)
    }

    fun performSetTransfer(
        sourceRecordId: String,
        setCode: String,
        transferMappedAni: Boolean,
        destinationRecordId: String?,
        newDestinationName: String?,
        reason: String
    ) {
        val admin = _uiState.value.currentUser
        if (admin == null || !admin.isAdmin) {
            showSnackbar("केवल एडमिन सेट ट्रांसफर कर सकते हैं")
            return
        }
        viewModelScope.launch {
            val result = repository.transferWirelessSet(
                sourceRecordId = sourceRecordId,
                setCodeToMove = setCode,
                transferMappedAni = transferMappedAni,
                destinationRecordId = destinationRecordId,
                newDestinationName = newDestinationName,
                reason = reason,
                transferredBy = admin.displayName
            )
            result.fold(
                onSuccess = { record ->
                    _uiState.value = _uiState.value.copy(transferringDeployment = null)
                    refreshDataStatsAndSearch()
                    showSnackbar("सेट ${record.setCode} → ${record.toLocation} में ट्रांसफर हो गया")
                },
                onFailure = { e ->
                    showSnackbar(e.message ?: "सेट ट्रांसफर असफल रहा")
                }
            )
        }
    }

    fun buildTransferReport(): String = repository.buildTransferReportText(transferHistory.value)

    // --- Existing Search, Navigation, Bookmarks & Portal Controls ---
    fun onQueryChanged(newQuery: String) {
        _uiState.value = _uiState.value.copy(searchQuery = newQuery)
        executeSearch()
    }

    fun onModeChanged(newMode: SearchMode) {
        _uiState.value = _uiState.value.copy(searchMode = newMode)
        executeSearch()
    }

    fun onCategoryChanged(newCategory: FilterCategory) {
        _uiState.value = _uiState.value.copy(selectedCategory = newCategory)
        executeSearch()
    }

    fun onTabSelected(tabIndex: Int) {
        _uiState.value = _uiState.value.copy(activeTab = tabIndex)
    }

    fun openModule(module: ControlRoomModule) {
        _uiState.value = _uiState.value.copy(activeModule = module)
    }

    fun closeModule() {
        _uiState.value = _uiState.value.copy(
            activeModule = null,
            emergencyRefreshSignal = _uiState.value.emergencyRefreshSignal + 1,
            portalStats = parsePortalLiveStats(cachedPortalSnapshotJson)
        )
    }

    fun onPortalStorageSnapshot(rawJson: String) {
        cachedPortalSnapshotJson = rawJson
        statsCachePrefs.edit().putString("combined_local_storage_json", rawJson).apply()
        _uiState.value = _uiState.value.copy(
            portalStats = parsePortalLiveStats(rawJson)
        )
    }

    fun onPortalStatsUpdated(stats: PortalLiveStats) {
        _uiState.value = _uiState.value.copy(portalStats = stats)
    }

    fun onThemeModeChanged(mode: ThemeMode) {
        _uiState.value = _uiState.value.copy(themeMode = mode)
    }

    fun refreshPortalStats() {
        recomputePortalStatsFromCache()
        _uiState.value = _uiState.value.copy(
            emergencyRefreshSignal = _uiState.value.emergencyRefreshSignal + 1
        )
    }

    private fun recomputePortalStatsFromCache() {
        _uiState.value = _uiState.value.copy(
            portalStats = parsePortalLiveStats(cachedPortalSnapshotJson)
        )
    }

    fun clearSearch() {
        _uiState.value = _uiState.value.copy(searchQuery = "")
        executeSearch()
    }

    fun onRecentSearchClicked(recent: RecentSearchEntity) {
        val mode = try {
            SearchMode.valueOf(recent.mode)
        } catch (e: Exception) {
            SearchMode.ALL
        }
        _uiState.value = _uiState.value.copy(
            searchQuery = recent.query,
            searchMode = mode
        )
        executeSearch()
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.clearRecentSearches()
        }
    }

    fun onSelectDeployment(deployment: GplDeployment?) {
        _uiState.value = _uiState.value.copy(selectedDeploymentForDetail = deployment)
    }

    fun toggleBookmark(deployment: GplDeployment) {
        viewModelScope.launch {
            repository.toggleBookmark(deployment)
            showSnackbar("Saved bookmark updated")
        }
    }

    fun openNoteDialog(bookmark: BookmarkEntity) {
        _uiState.value = _uiState.value.copy(noteDialogItem = bookmark)
    }

    fun closeNoteDialog() {
        _uiState.value = _uiState.value.copy(noteDialogItem = null)
    }

    fun saveNote(key: String, note: String) {
        viewModelScope.launch {
            repository.updateBookmarkNote(key, note)
            closeNoteDialog()
            showSnackbar("Note saved successfully")
        }
    }

    fun deleteBookmark(key: String) {
        viewModelScope.launch {
            repository.removeBookmark(key)
            showSnackbar("Bookmark removed")
        }
    }

    fun showSnackbar(message: String) {
        _uiState.value = _uiState.value.copy(snackbarMessage = message)
    }

    fun dismissSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    private fun refreshDataStatsAndSearch() {
        val all = repository.getAllDeployments()
        val total = repository.getTotalEntriesCount()
        val codes = repository.getTotalUniqueCodesCount()
        val currentlySelectedId = _uiState.value.selectedDeploymentForDetail?.recordId
        val refreshedDetail = currentlySelectedId?.let { repository.getDeploymentById(it) }

        _uiState.value = _uiState.value.copy(
            allDeployments = all,
            totalDeployments = total,
            totalEquipmentCodes = codes,
            isLoading = false,
            selectedDeploymentForDetail = refreshedDetail ?: _uiState.value.selectedDeploymentForDetail
        )
        executeSearch()
    }

    private fun executeSearch() {
        val query = _uiState.value.searchQuery
        val mode = _uiState.value.searchMode
        val category = _uiState.value.selectedCategory

        val results = repository.searchDeployments(query, mode, category)
        _uiState.value = _uiState.value.copy(searchResults = results)

        if (query.trim().length >= 2) {
            viewModelScope.launch {
                repository.saveRecentSearch(query, mode)
            }
        }
    }
}
