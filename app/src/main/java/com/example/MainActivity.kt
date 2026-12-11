package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.GplDeployment
import com.example.data.model.MODULES
import com.example.data.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.AdminPanelBottomSheet
import com.example.ui.components.DeploymentDetailBottomSheet
import com.example.ui.components.GplEditBottomSheet
import com.example.ui.components.ModuleWebViewHost
import com.example.ui.components.SetTransferBottomSheet
import com.example.ui.components.TransferHistoryBottomSheet
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.ControlRoomDashboardScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.LookupScreen
import com.example.ui.screens.RadioGuideScreen
import com.example.ui.theme.HathrasPoliceTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
            val transferHistory by viewModel.transferHistory.collectAsStateWithLifecycle()
            val userAccounts by viewModel.userAccounts.collectAsStateWithLifecycle()

            val useDarkTheme = when (uiState.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            HathrasPoliceTheme(darkTheme = useDarkTheme) {
                val snackbarHostState = remember { SnackbarHostState() }
                val context = LocalContext.current
                val clipboardManager = LocalClipboardManager.current

                // Show Snackbar when message is emitted
                LaunchedEffect(uiState.snackbarMessage) {
                    uiState.snackbarMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.dismissSnackbar()
                    }
                }

                val currentUser = uiState.currentUser
                if (!uiState.isAuthInitialized) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (currentUser == null) {
                    LoginScreen(
                        isLoading = uiState.isAuthenticating,
                        errorMessage = uiState.authError,
                        onLogin = viewModel::login,
                        onOfficerLogin = viewModel::loginAsOfficer,
                        onClearError = viewModel::clearAuthError
                    )
                } else {
                    val isAdmin = currentUser.isAdmin

                    // Handle Back Button across tabs and modals (ModuleWebViewHost has its own BackHandler)
                    BackHandler(
                        enabled = uiState.activeModule == null && (
                            uiState.showAdminPanel ||
                                uiState.showTransferHistory ||
                                uiState.transferringDeployment != null ||
                                uiState.editingDeployment != null ||
                                uiState.isCreatingNewDeployment ||
                                uiState.selectedDeploymentForDetail != null ||
                                uiState.activeTab != 0
                            )
                    ) {
                        when {
                            uiState.showAdminPanel -> viewModel.closeAdminPanel()
                            uiState.showTransferHistory -> viewModel.closeTransferHistory()
                            uiState.transferringDeployment != null -> viewModel.closeTransferSet()
                            uiState.editingDeployment != null || uiState.isCreatingNewDeployment -> viewModel.closeEditDeployment()
                            uiState.selectedDeploymentForDetail != null -> viewModel.onSelectDeployment(null)
                            uiState.activeTab == 5 -> viewModel.onTabSelected(1)
                            uiState.activeTab != 0 -> viewModel.onTabSelected(0)
                        }
                    }

                    val activeModule = uiState.activeModule
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (activeModule != null) {
                            // Full-screen hosted HTML module with slim "← डैशबोर्ड" top bar
                            ModuleWebViewHost(
                                module = activeModule,
                                onBackToDashboard = viewModel::closeModule,
                                onPortalStatsSnapshot = viewModel::onPortalStorageSnapshot
                            )
                        } else {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    // On Tab 0 (Governance Portal Dashboard), show full edge-to-edge portal without bottom nav bar
                                    if (uiState.activeTab != 0) {
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 4.dp,
                                            modifier = Modifier.testTag("bottom_nav_bar")
                                        ) {
                                            val items = listOf(
                                                Triple(0, stringResource(R.string.tab_dashboard), Icons.Default.Dashboard),
                                                Triple(1, stringResource(R.string.tab_search), Icons.Default.Radio),
                                                Triple(2, stringResource(R.string.tab_directory), Icons.Default.Phone),
                                                Triple(3, stringResource(R.string.tab_bookmarks), Icons.Default.Bookmark),
                                                Triple(4, stringResource(R.string.tab_guide), Icons.Default.MenuBook)
                                            )

                                            items.forEach { (index, title, icon) ->
                                                val isSelected = uiState.activeTab == index ||
                                                    (uiState.activeTab == 5 && index == 1)
                                                NavigationBarItem(
                                                    selected = isSelected,
                                                    onClick = { viewModel.onTabSelected(index) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = icon,
                                                            contentDescription = title
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = title,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = Color.White,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_item_$index")
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                val contentModifier = if (uiState.activeTab == 0) {
                                    // Governance Portal handles status bar & navigation bar insets edge-to-edge
                                    Modifier.fillMaxSize()
                                } else {
                                    // Secondary screens handle statusBarsPadding inside their navy headers
                                    Modifier
                                        .fillMaxSize()
                                        .padding(bottom = innerPadding.calculateBottomPadding())
                                }

                                Box(modifier = contentModifier) {
                                    when (uiState.activeTab) {
                                        0 -> ControlRoomDashboardScreen(
                                            modules = MODULES,
                                            portalStats = uiState.portalStats,
                                            totalGplSets = uiState.totalEquipmentCodes.takeIf { it > 0 }
                                                ?: uiState.totalDeployments,
                                            currentUser = currentUser,
                                            themeMode = uiState.themeMode,
                                            onThemeModeChanged = viewModel::onThemeModeChanged,
                                            onOpenModule = viewModel::openModule,
                                            onOpenGplLookup = { viewModel.onTabSelected(1) },
                                            onOpenReports = { viewModel.onTabSelected(2) },
                                            onOpenSaved = { viewModel.onTabSelected(3) },
                                            onOpenHelp = { viewModel.onTabSelected(4) },
                                            onOpenAdminPanel = viewModel::openAdminPanel,
                                            onLogout = viewModel::logout,
                                            onManualRefresh = viewModel::refreshPortalStats
                                        )

                                        1 -> LookupScreen(
                                            query = uiState.searchQuery,
                                            mode = uiState.searchMode,
                                            selectedCategory = uiState.selectedCategory,
                                            searchResults = uiState.searchResults,
                                            totalDeployments = uiState.totalDeployments,
                                            totalCodes = uiState.totalEquipmentCodes,
                                            isLoading = uiState.isLoading,
                                            recentSearches = recentSearches,
                                            bookmarks = bookmarks,
                                            onQueryChanged = viewModel::onQueryChanged,
                                            onModeChanged = viewModel::onModeChanged,
                                            onCategoryChanged = viewModel::onCategoryChanged,
                                            onClearSearch = viewModel::clearSearch,
                                            onRecentSearchClicked = viewModel::onRecentSearchClicked,
                                            onClearRecentSearches = viewModel::clearRecentSearches,
                                            onToggleBookmark = viewModel::toggleBookmark,
                                            onViewDetail = viewModel::onSelectDeployment,
                                            onOpenAbout = { viewModel.onTabSelected(5) },
                                            isAdmin = isAdmin,
                                            transferCount = transferHistory.size,
                                            onEditDeployment = viewModel::openEditDeployment,
                                            onTransferSet = viewModel::openTransferSet,
                                            onOpenAddDeployment = viewModel::openCreateNewDeployment,
                                            onOpenTransferHistory = viewModel::openTransferHistory,
                                            onOpenAdminPanel = viewModel::openAdminPanel
                                        )

                                        2 -> DirectoryScreen(
                                            contacts = viewModel.directoryContacts,
                                            stationDistances = viewModel.stationDistancesHeights
                                        )

                                        3 -> BookmarksScreen(
                                            bookmarks = bookmarks,
                                            noteDialogItem = uiState.noteDialogItem,
                                            onOpenNoteDialog = viewModel::openNoteDialog,
                                            onCloseNoteDialog = viewModel::closeNoteDialog,
                                            onSaveNote = viewModel::saveNote,
                                            onDeleteBookmark = viewModel::deleteBookmark
                                        )

                                        4 -> RadioGuideScreen(
                                            radioGuideItems = viewModel.radioGuideItems
                                        )

                                        5 -> AboutUsScreen(
                                            onNavigateToDirectory = { viewModel.onTabSelected(2) }
                                        )
                                    }
                                }
                            }

                            // Modal Bottom Sheet: Deployment Detail
                            uiState.selectedDeploymentForDetail?.let { deployment ->
                                val isBookmarked = bookmarks.any { it.recordKey == deployment.uniqueKey }
                                DeploymentDetailBottomSheet(
                                    deployment = deployment,
                                    isBookmarked = isBookmarked,
                                    onDismiss = { viewModel.onSelectDeployment(null) },
                                    onToggleBookmark = { viewModel.toggleBookmark(deployment) },
                                    onCopyCode = { code ->
                                        clipboardManager.setText(AnnotatedString(code))
                                        Toast.makeText(context, "Copied: $code", Toast.LENGTH_SHORT).show()
                                    },
                                    onShare = {
                                        val summary = buildDeploymentSummary(deployment)
                                        shareDeploymentText(context, summary, deployment.location ?: "Deployment Record")
                                    },
                                    onDialOrCopyAni = { ani ->
                                        clipboardManager.setText(AnnotatedString(ani))
                                        Toast.makeText(context, "Copied ANI: $ani", Toast.LENGTH_SHORT).show()
                                    },
                                    isAdmin = isAdmin,
                                    onEditDeployment = { viewModel.openEditDeployment(deployment) },
                                    onTransferSet = { viewModel.openTransferSet(deployment) }
                                )
                            }

                            // Modal Bottom Sheet: Admin Edit / Create GPL Deployment
                            if (isAdmin && (uiState.editingDeployment != null || uiState.isCreatingNewDeployment)) {
                                GplEditBottomSheet(
                                    deployment = uiState.editingDeployment,
                                    onDismiss = viewModel::closeEditDeployment,
                                    onSaveExisting = viewModel::saveDeploymentEdit,
                                    onCreateNew = viewModel::createNewDeployment,
                                    onResetToOriginal = viewModel::resetDeploymentToOriginal
                                )
                            }

                            // Modal Bottom Sheet: Admin Set Transfer
                            val transferSource = uiState.transferringDeployment
                            if (isAdmin && transferSource != null) {
                                SetTransferBottomSheet(
                                    sourceDeployment = transferSource,
                                    allDeployments = uiState.allDeployments,
                                    onDismiss = viewModel::closeTransferSet,
                                    onConfirmTransfer = viewModel::performSetTransfer
                                )
                            }

                            // Modal Bottom Sheet: Transfer History Audit Log
                            if (uiState.showTransferHistory) {
                                TransferHistoryBottomSheet(
                                    transfers = transferHistory,
                                    onDismiss = viewModel::closeTransferHistory,
                                    onShareReport = {
                                        shareDeploymentText(
                                            context,
                                            viewModel.buildTransferReport(),
                                            "GPL Set Transfer Report"
                                        )
                                    }
                                )
                            }

                            // Modal Bottom Sheet: Admin Control Panel
                            if (isAdmin && uiState.showAdminPanel) {
                                AdminPanelBottomSheet(
                                    currentUser = currentUser,
                                    modifiedRecordsCount = uiState.modifiedRecordsCount,
                                    transferCount = transferHistory.size,
                                    userAccounts = userAccounts,
                                    onDismiss = viewModel::closeAdminPanel,
                                    onCreateNewDeployment = viewModel::openCreateNewDeployment,
                                    onOpenTransferHistory = viewModel::openTransferHistory,
                                    onShareTransferReport = {
                                        shareDeploymentText(
                                            context,
                                            viewModel.buildTransferReport(),
                                            "GPL Set Transfer Report"
                                        )
                                    },
                                    onChangePin = viewModel::changeCurrentUserPin,
                                    onCreateUser = viewModel::createUserAccount,
                                    onDeleteUser = viewModel::deleteUserAccount
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun buildDeploymentSummary(d: GplDeployment): String {
        return buildString {
            append("Hathras Police Wireless Deployment\n")
            append("Location: ${d.location ?: "N/A"}\n")
            append("S.L. No: ${d.slNo} (PDF Page ${d.pdfPage})\n")
            if (d.equipmentCodes.isNotEmpty()) {
                append("Set Codes: ${d.equipmentCodes.joinToString(", ")}\n")
            }
            if (d.aniRecords.isNotEmpty()) {
                append("ANI Numbers: ${d.aniRecords.mapNotNull { it.ani }.joinToString(", ")}\n")
            }
            d.stMobSetNX3720?.let { append("NX3720 Base/Mob: $it\n") }
            d.hhSetNX3220?.let { append("NX3220 Handheld: $it\n") }
            d.distanceFromDcr?.let { append("Distance from DCR: $it\n") }
            d.antennaHeightFeet?.let { append("Antenna Height: $it\n") }
            d.powerSupply?.let { append("Power Supply: $it\n") }
            d.battery12V?.let { append("12V Battery: $it\n") }
            d.paSystem?.let { append("PA System: $it\n") }
            d.remarks?.let { append("Remarks: $it\n") }
        }
    }

    private fun shareDeploymentText(context: Context, text: String, title: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, title)
        context.startActivity(shareIntent)
    }
}
