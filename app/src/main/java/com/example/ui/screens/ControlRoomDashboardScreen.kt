package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ControlRoomModule
import com.example.data.model.LoggedInUser
import com.example.data.model.MODULES
import com.example.data.model.PortalLiveStats
import com.example.data.model.ThemeMode
import com.example.ui.components.PortalRadialCanvas
import com.example.ui.components.PortalSidebar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PortalBannerNavy = Color(0xFF07215C)
private val PortalBannerNavyLight = Color(0xFF0E3484)
private val PortalGold = Color(0xFFFFD600)
private val PortalFooterNavy = Color(0xFF061A48)

private val TrapezoidBannerShape = GenericShape { size, _ ->
    val inset = size.width * 0.045f
    moveTo(inset, 0f)
    lineTo(size.width - inset, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ControlRoomDashboardScreen(
    modules: List<ControlRoomModule> = MODULES,
    portalStats: PortalLiveStats,
    totalGplSets: Int,
    currentUser: LoggedInUser?,
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onOpenModule: (ControlRoomModule) -> Unit,
    onOpenGplLookup: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit,
    onManualRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var requestedOrientationState by remember {
        mutableIntStateOf(activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
    }

    fun applyOrientation(orientation: Int) {
        requestedOrientationState = orientation
        activity?.requestedOrientation = orientation
    }

    val emergencyModule = remember(modules) {
        modules.firstOrNull { it.id == "emergency" } ?: modules.first()
    }
    val breakdownModule = remember(modules) {
        modules.firstOrNull { it.id == "breakdown" } ?: modules.first()
    }
    val verificationModule = remember(modules) {
        modules.firstOrNull { it.id == "verification" } ?: modules.first()
    }

    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val formattedDate = remember(currentTimeMs) {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(currentTimeMs))
    }
    val formattedTime = remember(currentTimeMs) {
        SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(currentTimeMs))
    }

    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("control_room_dashboard_root")
    ) {
        val isLandscapeNow = maxWidth > maxHeight
        val isCompactLandscape = isLandscapeNow && maxHeight < 520.dp
        // Show the persistent left UP Police sidebar on ALL landscape phones (>= 580dp wide) and tablets
        val showPersistentSidebar = (isLandscapeNow && maxWidth >= 580.dp) || maxWidth >= 760.dp
        val sidebarWidth: Dp = if (isCompactLandscape) 174.dp else 214.dp

        val onToggleOrientation: () -> Unit = {
            if (!isLandscapeNow) {
                applyOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
            } else if (requestedOrientationState == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
                applyOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
            } else {
                applyOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT)
            }
        }

        val sidebarContent: @Composable (onDismissDrawer: () -> Unit) -> Unit = { dismiss ->
            PortalSidebar(
                activeAlertCount = portalStats.emergency.activeCount,
                currentUser = currentUser,
                compactMode = isCompactLandscape,
                onDashboardClick = { dismiss() },
                onGplHathrasClick = {
                    dismiss()
                    onOpenGplLookup()
                },
                onPhysicalVerificationClick = {
                    dismiss()
                    onOpenModule(verificationModule)
                },
                onBreakdownClick = {
                    dismiss()
                    onOpenModule(breakdownModule)
                },
                onEmergencyChecklistClick = {
                    dismiss()
                    onOpenModule(emergencyModule)
                },
                onReportsClick = {
                    dismiss()
                    onOpenReports()
                },
                onNotificationsClick = {
                    dismiss()
                    showNotificationsDialog = true
                },
                onSavedClick = {
                    dismiss()
                    onOpenSaved()
                },
                onSettingsClick = {
                    dismiss()
                    showSettingsDialog = true
                },
                onHelpClick = {
                    dismiss()
                    onOpenHelp()
                },
                onAdminPanelClick = {
                    dismiss()
                    onOpenAdminPanel()
                },
                onLogoutClick = {
                    dismiss()
                    onLogout()
                }
            )
        }

        val mainPortalCanvas: @Composable (showMenuButton: Boolean, onOpenMenu: () -> Unit) -> Unit =
            { showMenuButton, onOpenMenu ->
                PortalMainSurface(
                    isDark = isDark,
                    isCompactLandscape = isCompactLandscape,
                    screenHeight = maxHeight,
                    showMenuButton = showMenuButton,
                    onOpenMenu = onOpenMenu,
                    onToggleOrientation = onToggleOrientation,
                    formattedDate = formattedDate,
                    formattedTime = formattedTime,
                    totalGplSets = totalGplSets,
                    portalStats = portalStats,
                    onOpenGplLookup = onOpenGplLookup,
                    onOpenVerification = { onOpenModule(verificationModule) },
                    onOpenBreakdown = { onOpenModule(breakdownModule) },
                    onOpenEmergency = { onOpenModule(emergencyModule) },
                    onManualRefresh = onManualRefresh
                )
            }

        if (showPersistentSidebar) {
            // Landscape Phone / Tablet layout: Exact side-by-side persistent UP Police sidebar + radial portal
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight()
                ) {
                    sidebarContent {}
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    mainPortalCanvas(false) {}
                }
            }
        } else {
            // Mobile Portrait layout: Slide-out ModalNavigationDrawer with exact UP Police sidebar
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color(0xFF071A4B),
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.width(260.dp)
                    ) {
                        sidebarContent {
                            scope.launch { drawerState.close() }
                        }
                    }
                }
            ) {
                mainPortalCanvas(true) {
                    scope.launch { drawerState.open() }
                }
            }
        }
    }

    // Live Emergency Notifications & SLA Status Dialog
    if (showNotificationsDialog) {
        val em = portalStats.emergency
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = {
                Text(
                    text = "आपातकालीन नियंत्रण स्थिति (Live)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotificationStatRow("सक्रिय घटनाएँ (Active)", em.activeCount.toString(), em.activeCount > 0)
                    NotificationStatRow("देरी वाली घटनाएँ (SLA पार)", em.delayedCount.toString(), em.delayedCount > 0)
                    NotificationStatRow("आज की कुल घटनाएँ", em.todayCount.toString(), false)
                    NotificationStatRow("भौतिक सत्यापन रिकॉर्ड", portalStats.verifiedCount.toString(), false)
                    NotificationStatRow("ब्रेकडाउन प्रविष्टियाँ", portalStats.breakdownCount.toString(), false)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "स्वतः अद्यतन प्रत्येक 30 सेकंड में (High: 15 मि, Med: 30 मि, Low: 60 मि SLA)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationsDialog = false
                        onOpenModule(emergencyModule)
                    }
                ) {
                    Text("Emergency Check List खोलें")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text(stringResource(R.string.dialog_ok))
                }
            }
        )
    }

    // Functional Portal Settings Dialog (Screen Orientation + Theme Mode + Refresh)
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Text(
                    text = "पोर्टल सेटिंग्स (Settings)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "स्क्रीन ओरिएंटेशन (Screen Mode)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    listOf(
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED to stringResource(R.string.portal_orientation_auto),
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE to stringResource(R.string.portal_orientation_landscape),
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT to stringResource(R.string.portal_orientation_portrait)
                    ).forEach { (ori, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { applyOrientation(ori) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = requestedOrientationState == ori,
                                onClick = { applyOrientation(ori) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = "थीम चुनें (Theme Mode)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    listOf(
                        ThemeMode.SYSTEM to "सिस्टम डिफ़ॉल्ट (Auto)",
                        ThemeMode.LIGHT to "लाइट मोड (Light)",
                        ThemeMode.DARK to "डार्क मोड (Dark)"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onThemeModeChanged(mode) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChanged(mode) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onManualRefresh()
                        showSettingsDialog = false
                    }
                ) {
                    Text("डेटा ताज़ा करें")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(stringResource(R.string.dialog_ok))
                }
            }
        )
    }
}

@Composable
private fun NotificationStatRow(
    label: String,
    value: String,
    highlightError: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun PortalMainSurface(
    isDark: Boolean,
    isCompactLandscape: Boolean,
    screenHeight: Dp,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onToggleOrientation: () -> Unit,
    formattedDate: String,
    formattedTime: String,
    totalGplSets: Int,
    portalStats: PortalLiveStats,
    onOpenGplLookup: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenBreakdown: () -> Unit,
    onOpenEmergency: () -> Unit,
    onManualRefresh: () -> Unit
) {
    val safeTopAndEnd = WindowInsets.statusBars
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.End + WindowInsetsSides.Top))

    // Estimate available height for radial constellation in compact landscape so the whole portal fits in one screen
    val radialHeightLimit: Dp? = if (isCompactLandscape) {
        (screenHeight - 134.dp).coerceAtLeast(188.dp)
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full scenic portal backdrop matching the reference mockup
        Image(
            painter = painterResource(id = R.drawable.img_portal_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Atmospheric readability gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC06142E),
                                Color(0xB8091B3C),
                                Color(0xE605122A)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x33D8EEFF),
                                Color(0x22FFFFFF),
                                Color(0xCCEDF5FF),
                                Color(0xF5F4F8FF)
                            )
                        )
                    }
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Scrollable main area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(safeTopAndEnd)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (isCompactLandscape) 8.dp else 10.dp,
                        vertical = if (isCompactLandscape) 4.dp else 8.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isCompactLandscape) Arrangement.SpaceBetween else Arrangement.Top
            ) {
                // Top Header Bar: Menu (on phone) + Center Navy Banner + Live Date/Time, Rotate & Refresh
                PortalTopHeaderBar(
                    isDark = isDark,
                    isCompactLandscape = isCompactLandscape,
                    showMenuButton = showMenuButton,
                    onOpenMenu = onOpenMenu,
                    onToggleOrientation = onToggleOrientation,
                    formattedDate = formattedDate,
                    formattedTime = formattedTime,
                    onManualRefresh = onManualRefresh
                )

                Spacer(modifier = Modifier.height(if (isCompactLandscape) 2.dp else 6.dp))

                // Main Radial Hub Constellation + Right-side "Duty First... Always..." motto
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                ) {
                    PortalRadialCanvas(
                        emergencyActiveCount = portalStats.emergency.activeCount,
                        onOpenGpl = onOpenGplLookup,
                        onOpenVerification = onOpenVerification,
                        onOpenBreakdown = onOpenBreakdown,
                        onOpenEmergency = onOpenEmergency,
                        maxCanvasHeight = radialHeightLimit
                    )

                    if (isCompactLandscape) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 6.dp, bottom = 2.dp)
                        ) {
                            DutyFirstMotto(isDark = isDark, compact = true)
                        }
                    }
                }

                if (!isCompactLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DutyFirstMotto(isDark = isDark, compact = false)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Bottom 4 Glassmorphic Live Stat Cards
                PortalBottomStatsRow(
                    totalGplSets = totalGplSets,
                    portalStats = portalStats,
                    isCompactLandscape = isCompactLandscape,
                    onOpenGplLookup = onOpenGplLookup,
                    onOpenVerification = onOpenVerification,
                    onOpenBreakdown = onOpenBreakdown,
                    onOpenEmergency = onOpenEmergency,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                        .padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(if (isCompactLandscape) 4.dp else 10.dp))
            }

            // Official Navy Footer Bar with Tricolor Curves & Location Pin
            PortalOfficialFooter(compact = isCompactLandscape)
        }
    }
}

@Composable
private fun PortalTopHeaderBar(
    isDark: Boolean,
    isCompactLandscape: Boolean,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onToggleOrientation: () -> Unit,
    formattedDate: String,
    formattedTime: String,
    onManualRefresh: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compactPortrait = maxWidth < 480.dp && !isCompactLandscape

        if (compactPortrait) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (showMenuButton) {
                        Surface(
                            onClick = onOpenMenu,
                            shape = RoundedCornerShape(10.dp),
                            color = PortalBannerNavy,
                            border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("portal_menu_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = stringResource(R.string.portal_menu_cd),
                                    tint = PortalGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    DateTimeAndActionBadge(
                        isDark = isDark,
                        compact = false,
                        formattedDate = formattedDate,
                        formattedTime = formattedTime,
                        onToggleOrientation = onToggleOrientation,
                        onManualRefresh = onManualRefresh
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                GovernanceTitleBanner(
                    compact = true,
                    extraCompact = false,
                    modifier = Modifier
                        .fillMaxWidth(0.96f)
                        .testTag("dashboard_header")
                )
            }
        } else {
            // Landscape Phone / Tablet: 1-row exact layout matching reference mockup
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMenuButton) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PortalBannerNavy)
                            .testTag("portal_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = stringResource(R.string.portal_menu_cd),
                            tint = PortalGold
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    GovernanceTitleBanner(
                        compact = isCompactLandscape,
                        extraCompact = isCompactLandscape,
                        modifier = Modifier
                            .widthIn(
                                min = if (isCompactLandscape) 240.dp else 320.dp,
                                max = if (isCompactLandscape) 340.dp else 440.dp
                            )
                            .testTag("dashboard_header")
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                DateTimeAndActionBadge(
                    isDark = isDark,
                    compact = isCompactLandscape,
                    formattedDate = formattedDate,
                    formattedTime = formattedTime,
                    onToggleOrientation = onToggleOrientation,
                    onManualRefresh = onManualRefresh
                )
            }
        }
    }
}

@Composable
private fun GovernanceTitleBanner(
    compact: Boolean,
    extraCompact: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(6.dp, TrapezoidBannerShape)
            .clip(TrapezoidBannerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(PortalBannerNavyLight, PortalBannerNavy)
                )
            )
            .border(1.5.dp, Color(0xFF3B82F6), TrapezoidBannerShape)
            .padding(
                horizontal = if (extraCompact) 14.dp else if (compact) 16.dp else 24.dp,
                vertical = if (extraCompact) 4.dp else if (compact) 7.dp else 9.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.portal_banner_title),
                color = Color.White,
                fontSize = if (extraCompact) 11.sp else if (compact) 12.5.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("dashboard_header_title")
            )
            Spacer(modifier = Modifier.height(if (extraCompact) 1.dp else 2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(if (extraCompact) 20.dp else if (compact) 26.dp else 44.dp)
                        .height(1.5.dp)
                        .background(PortalGold)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.portal_banner_subtitle),
                    color = PortalGold,
                    fontSize = if (extraCompact) 13.5.sp else if (compact) 16.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(if (extraCompact) 20.dp else if (compact) 26.dp else 44.dp)
                        .height(1.5.dp)
                        .background(PortalGold)
                )
            }
        }
    }
}

@Composable
private fun DateTimeAndActionBadge(
    isDark: Boolean,
    compact: Boolean,
    formattedDate: String,
    formattedTime: String,
    onToggleOrientation: () -> Unit,
    onManualRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isDark) Color(0xCC0B1F46) else Color(0xE6FFFFFF),
        border = BorderStroke(
            1.dp,
            if (isDark) Color(0xFF284B8C) else Color(0xFFBFD7F7)
        ),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = if (isDark) PortalGold else PortalBannerNavy,
                modifier = Modifier.size(if (compact) 16.dp else 20.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = formattedDate,
                    color = if (isDark) Color.White else Color(0xFF0A1D42),
                    fontSize = if (compact) 10.sp else 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = if (compact) 11.sp else 13.sp,
                    modifier = Modifier.testTag("dashboard_footer_time")
                )
                Text(
                    text = formattedTime,
                    color = if (isDark) Color(0xFFC5D8FA) else Color(0xFF1E3A6D),
                    fontSize = if (compact) 9.5.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = if (compact) 11.sp else 13.sp
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(if (compact) 20.dp else 24.dp)
                    .background(if (isDark) Color(0xFF33528F) else Color(0xFFC5D5EA))
            )
            // 1-Tap Landscape / Portrait Toggle Button
            IconButton(
                onClick = onToggleOrientation,
                modifier = Modifier
                    .size(if (compact) 32.dp else 36.dp)
                    .testTag("dashboard_rotate_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ScreenRotation,
                    contentDescription = stringResource(R.string.portal_rotate_cd),
                    tint = if (isDark) PortalGold else PortalBannerNavy,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
            }
            // Manual Live Data Refresh Button
            IconButton(
                onClick = onManualRefresh,
                modifier = Modifier
                    .size(if (compact) 32.dp else 36.dp)
                    .testTag("dashboard_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.dashboard_refresh_cd),
                    tint = if (isDark) PortalGold else PortalBannerNavy,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
            }
        }
    }
}

@Composable
private fun DutyFirstMotto(isDark: Boolean, compact: Boolean) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = stringResource(R.string.portal_duty_line1),
            color = if (isDark) Color(0xFF7CC0FF) else Color(0xFF0A39A6),
            fontSize = if (compact) 11.sp else 15.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic
        )
        Text(
            text = stringResource(R.string.portal_duty_line2),
            color = Color(0xFFE50914),
            fontSize = if (compact) 13.sp else 18.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic
        )
        Canvas(
            modifier = Modifier
                .width(if (compact) 52.dp else 74.dp)
                .height(4.dp)
        ) {
            drawLine(
                color = if (isDark) Color(0xFF7CC0FF) else Color(0xFF0A39A6),
                start = Offset(0f, size.height),
                end = Offset(size.width, 0f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PortalBottomStatsRow(
    totalGplSets: Int,
    portalStats: PortalLiveStats,
    isCompactLandscape: Boolean,
    onOpenGplLookup: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenBreakdown: () -> Unit,
    onOpenEmergency: () -> Unit,
    modifier: Modifier = Modifier
) {
    val em = portalStats.emergency
    val pendingSubtext = if (em.delayedCount > 0) "देरी: ${em.delayedCount}" else null

    BoxWithConstraints(modifier = modifier) {
        val singleRow = maxWidth >= 460.dp || isCompactLandscape

        if (singleRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 10.dp)
            ) {
                GlassStatCard(
                    label = stringResource(R.string.portal_stat_gpl),
                    value = totalGplSets.toString(),
                    icon = Icons.Default.Groups,
                    gradientColors = listOf(Color(0xFFE6F1FF), Color(0xFF9AC5FF)),
                    borderColor = Color(0xFF3B82F6),
                    iconTint = Color(0xFF0B3EA8),
                    compact = isCompactLandscape,
                    onClick = onOpenGplLookup,
                    testTagName = "stat_card_gpl",
                    modifier = Modifier.weight(1f)
                )
                GlassStatCard(
                    label = stringResource(R.string.portal_stat_verified),
                    value = if (portalStats.isLoaded) portalStats.verifiedCount.toString() else "—",
                    icon = Icons.Default.CheckCircle,
                    gradientColors = listOf(Color(0xFFE4FCEB), Color(0xFF83EE9F)),
                    borderColor = Color(0xFF22C55E),
                    iconTint = Color(0xFF15803D),
                    compact = isCompactLandscape,
                    onClick = onOpenVerification,
                    testTagName = "stat_card_verified",
                    modifier = Modifier.weight(1f)
                )
                GlassStatCard(
                    label = stringResource(R.string.portal_stat_breakdown),
                    value = if (portalStats.isLoaded) portalStats.breakdownCount.toString() else "—",
                    icon = Icons.Default.Build,
                    gradientColors = listOf(Color(0xFFFFF4D6), Color(0xFFFFC14D)),
                    borderColor = Color(0xFFF59E0B),
                    iconTint = Color(0xFF78350F),
                    compact = isCompactLandscape,
                    onClick = onOpenBreakdown,
                    testTagName = "stat_card_breakdown",
                    modifier = Modifier.weight(1f)
                )
                GlassStatCard(
                    label = stringResource(R.string.portal_stat_pending),
                    value = if (em.isLoaded) em.activeCount.toString() else "—",
                    subBadge = pendingSubtext,
                    icon = Icons.Default.Warning,
                    gradientColors = listOf(Color(0xFFF5E6FF), Color(0xFFD59BFF)),
                    borderColor = Color(0xFFA855F7),
                    iconTint = Color(0xFF311B92),
                    compact = isCompactLandscape,
                    onClick = onOpenEmergency,
                    testTagName = "stat_card_pending",
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            // Mobile portrait: Crisp 2x2 grid of the 4 glassmorphic stat pills
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassStatCard(
                        label = stringResource(R.string.portal_stat_gpl),
                        value = totalGplSets.toString(),
                        icon = Icons.Default.Groups,
                        gradientColors = listOf(Color(0xFFE6F1FF), Color(0xFF9AC5FF)),
                        borderColor = Color(0xFF3B82F6),
                        iconTint = Color(0xFF0B3EA8),
                        compact = false,
                        onClick = onOpenGplLookup,
                        testTagName = "stat_card_gpl",
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatCard(
                        label = stringResource(R.string.portal_stat_verified),
                        value = if (portalStats.isLoaded) portalStats.verifiedCount.toString() else "—",
                        icon = Icons.Default.CheckCircle,
                        gradientColors = listOf(Color(0xFFE4FCEB), Color(0xFF83EE9F)),
                        borderColor = Color(0xFF22C55E),
                        iconTint = Color(0xFF15803D),
                        compact = false,
                        onClick = onOpenVerification,
                        testTagName = "stat_card_verified",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassStatCard(
                        label = stringResource(R.string.portal_stat_breakdown),
                        value = if (portalStats.isLoaded) portalStats.breakdownCount.toString() else "—",
                        icon = Icons.Default.Build,
                        gradientColors = listOf(Color(0xFFFFF4D6), Color(0xFFFFC14D)),
                        borderColor = Color(0xFFF59E0B),
                        iconTint = Color(0xFF78350F),
                        compact = false,
                        onClick = onOpenBreakdown,
                        testTagName = "stat_card_breakdown",
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatCard(
                        label = stringResource(R.string.portal_stat_pending),
                        value = if (em.isLoaded) em.activeCount.toString() else "—",
                        subBadge = pendingSubtext,
                        icon = Icons.Default.Warning,
                        gradientColors = listOf(Color(0xFFF5E6FF), Color(0xFFD59BFF)),
                        borderColor = Color(0xFFA855F7),
                        iconTint = Color(0xFF311B92),
                        compact = false,
                        onClick = onOpenEmergency,
                        testTagName = "stat_card_pending",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    borderColor: Color,
    iconTint: Color,
    compact: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    subBadge: String? = null
) {
    val shape = RoundedCornerShape(if (compact) 10.dp else 14.dp)
    Box(
        modifier = modifier
            .heightIn(min = if (compact) 46.dp else 66.dp)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(colors = gradientColors))
            .border(1.5.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                horizontal = if (compact) 7.dp else 12.dp,
                vertical = if (compact) 5.dp else 10.dp
            )
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(if (compact) 20.dp else 28.dp)
            )
            Spacer(modifier = Modifier.width(if (compact) 6.dp else 10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = Color(0xFF0F172A),
                    fontSize = if (compact) 9.5.sp else 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        color = Color(0xFF091534),
                        fontSize = if (compact) 15.5.sp else 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = if (compact) 18.sp else 24.sp
                    )
                    if (subBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFFDC2626)
                        ) {
                            Text(
                                text = subBadge,
                                color = Color.White,
                                fontSize = if (compact) 8.sp else 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalOfficialFooter(compact: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(PortalFooterNavy)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(if (compact) 30.dp else 42.dp)
            .testTag("dashboard_footer"),
        contentAlignment = Alignment.Center
    ) {
        // Sweeping tricolor accent on the right edge matching mockup
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val rightSaffron = Path().apply {
                moveTo(w * 0.84f, h)
                quadraticTo(w * 0.92f, h * 0.25f, w, 0f)
                lineTo(w, h * 0.35f)
                quadraticTo(w * 0.94f, h * 0.55f, w * 0.89f, h)
                close()
            }
            drawPath(rightSaffron, Color(0xFFFF7A00))

            val rightGreen = Path().apply {
                moveTo(w * 0.91f, h)
                quadraticTo(w * 0.96f, h * 0.65f, w, h * 0.5f)
                lineTo(w, h)
                close()
            }
            drawPath(rightGreen, Color(0xFF138808))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = PortalGold,
                modifier = Modifier.size(if (compact) 16.dp else 20.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.portal_footer_location),
                color = Color.White,
                fontSize = if (compact) 12.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            )
        }
    }
}
