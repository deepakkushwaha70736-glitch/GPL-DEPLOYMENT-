package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LoggedInUser

private val SidebarNavyTop = Color(0xFF071A4B)
private val SidebarNavyMid = Color(0xFF0A2463)
private val SidebarNavyBottom = Color(0xFF05133B)
private val SidebarGold = Color(0xFFFFCA18)
private val SidebarGoldDark = Color(0xFFF2AE00)
private val SidebarPillFill = Color(0xFF10327A)
private val SidebarPillBorder = Color(0xFF2B60C7)
private val TricolorSaffron = Color(0xFFFF7A00)
private val TricolorGreen = Color(0xFF138808)

@Composable
fun PortalSidebar(
    activeAlertCount: Int,
    currentUser: LoggedInUser?,
    onDashboardClick: () -> Unit,
    onGplHathrasClick: () -> Unit,
    onPhysicalVerificationClick: () -> Unit,
    onBreakdownClick: () -> Unit,
    onEmergencyChecklistClick: () -> Unit,
    onReportsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSavedClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHelpClick: () -> Unit,
    onAdminPanelClick: () -> Unit,
    onLogoutClick: () -> Unit,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val safeStartTop = WindowInsets.statusBars
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Top))

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SidebarNavyTop, SidebarNavyMid, SidebarNavyBottom)
                )
            )
            .testTag("portal_sidebar")
    ) {
        // Decorative top-right red/saffron curve accent matching mockup
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = if (compactMode) 26.dp else 36.dp, height = if (compactMode) 96.dp else 140.dp)
        ) {
            val path = Path().apply {
                moveTo(size.width * 0.45f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                quadraticTo(
                    size.width * 0.15f,
                    size.height * 0.55f,
                    size.width * 0.45f,
                    0f
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF4B1F), Color(0xFFD91E18), Color.Transparent)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeStartTop)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (compactMode) 8.dp else 12.dp,
                        vertical = if (compactMode) 6.dp else 12.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // UP Police Crest Medallion
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compactMode) 48.dp else 72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFE57F), Color(0xFFD99B00))
                            )
                        )
                        .border(2.dp, Color(0xFFFFD54F), CircleShape)
                        .padding(3.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_up_telecom_emblem),
                        contentDescription = stringResource(R.string.portal_brand_top),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF8B0000), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(if (compactMode) 4.dp else 8.dp))

                // UP Police / GPL HATHRAS Brand Title
                Text(
                    text = stringResource(R.string.portal_brand_top),
                    color = Color.White,
                    fontSize = if (compactMode) 14.sp else 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = SidebarGold, fontWeight = FontWeight.ExtraBold)) {
                            append(stringResource(R.string.portal_brand_gpl))
                        }
                        append(" ")
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append(stringResource(R.string.portal_brand_hathras))
                        }
                    },
                    fontSize = if (compactMode) 13.5.sp else 17.sp,
                    letterSpacing = 0.4.sp
                )

                if (currentUser != null) {
                    Spacer(modifier = Modifier.height(if (compactMode) 4.dp else 6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (currentUser.isAdmin) Color(0xFFD97706) else Color(0xFF1D4ED8)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("sidebar_user_role_badge")
                    ) {
                        Text(
                            text = "${currentUser.role.badgeText} • ${currentUser.displayName}",
                            color = Color.White,
                            fontSize = if (compactMode) 9.sp else 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compactMode) 8.dp else 14.dp))

                // Active Dashboard Golden Pill
                Surface(
                    onClick = onDashboardClick,
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (compactMode) 38.dp else 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(SidebarGold, SidebarGoldDark)
                            )
                        )
                        .testTag("sidebar_dashboard")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compactMode) 10.dp else 14.dp,
                                vertical = if (compactMode) 6.dp else 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            tint = SidebarNavyTop,
                            modifier = Modifier.size(if (compactMode) 18.dp else 22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.portal_nav_dashboard),
                            color = SidebarNavyTop,
                            fontSize = if (compactMode) 12.5.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compactMode) 6.dp else 10.dp))

                val pillGap = if (compactMode) 5.dp else 8.dp

                // 4 Primary Glossy Module Pills
                SidebarModulePill(
                    label = stringResource(R.string.portal_nav_gpl),
                    icon = Icons.Default.Person,
                    badgeColor = Color(0xFF1D6CE0),
                    compactMode = compactMode,
                    onClick = onGplHathrasClick,
                    tag = "sidebar_gpl"
                )
                Spacer(modifier = Modifier.height(pillGap))

                SidebarModulePill(
                    label = stringResource(R.string.portal_nav_verification),
                    icon = Icons.Default.FactCheck,
                    badgeColor = Color(0xFF16A34A),
                    compactMode = compactMode,
                    onClick = onPhysicalVerificationClick,
                    tag = "sidebar_verification"
                )
                Spacer(modifier = Modifier.height(pillGap))

                SidebarModulePill(
                    label = stringResource(R.string.portal_nav_breakdown),
                    icon = Icons.Default.Build,
                    badgeColor = Color(0xFFE58E0B),
                    compactMode = compactMode,
                    onClick = onBreakdownClick,
                    tag = "sidebar_breakdown"
                )
                Spacer(modifier = Modifier.height(pillGap))

                SidebarModulePill(
                    label = stringResource(R.string.portal_nav_emergency),
                    icon = Icons.Default.NotificationsActive,
                    badgeColor = Color(0xFFDC2626),
                    compactMode = compactMode,
                    onClick = onEmergencyChecklistClick,
                    tag = "sidebar_emergency"
                )

                Spacer(modifier = Modifier.height(if (compactMode) 8.dp else 14.dp))

                // Secondary Clean Sidebar Links
                SidebarUtilityItem(
                    label = stringResource(R.string.portal_nav_reports),
                    icon = Icons.Default.Description,
                    compactMode = compactMode,
                    onClick = onReportsClick,
                    tag = "sidebar_reports"
                )

                SidebarUtilityItem(
                    label = stringResource(R.string.portal_nav_notifications),
                    icon = Icons.Default.Notifications,
                    badgeCount = activeAlertCount,
                    compactMode = compactMode,
                    onClick = onNotificationsClick,
                    tag = "sidebar_notifications"
                )

                SidebarUtilityItem(
                    label = stringResource(R.string.portal_nav_saved),
                    icon = Icons.Default.Bookmark,
                    compactMode = compactMode,
                    onClick = onSavedClick,
                    tag = "sidebar_saved"
                )

                SidebarUtilityItem(
                    label = stringResource(R.string.portal_nav_settings),
                    icon = Icons.Default.Settings,
                    compactMode = compactMode,
                    onClick = onSettingsClick,
                    tag = "sidebar_settings"
                )

                SidebarUtilityItem(
                    label = stringResource(R.string.portal_nav_help),
                    icon = Icons.Default.Help,
                    compactMode = compactMode,
                    onClick = onHelpClick,
                    tag = "sidebar_help"
                )

                if (currentUser?.isAdmin == true) {
                    SidebarUtilityItem(
                        label = stringResource(R.string.portal_nav_admin),
                        icon = Icons.Default.AdminPanelSettings,
                        compactMode = compactMode,
                        onClick = onAdminPanelClick,
                        tag = "sidebar_admin_panel"
                    )
                }

                SidebarUtilityItem(
                    label = stringResource(R.string.portal_nav_logout),
                    icon = Icons.AutoMirrored.Filled.Logout,
                    compactMode = compactMode,
                    onClick = onLogoutClick,
                    tag = "sidebar_logout"
                )

                Spacer(modifier = Modifier.height(if (compactMode) 6.dp else 12.dp))

                // Hindi Motto in Golden Yellow
                Text(
                    text = stringResource(R.string.portal_motto_hindi),
                    color = SidebarGold,
                    fontSize = if (compactMode) 11.5.sp else 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))
            }

            // Sweeping Indian Tricolor Ribbon Wave at bottom of sidebar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactMode) 26.dp else 42.dp)
            ) {
                val w = size.width
                val h = size.height

                val saffronPath = Path().apply {
                    moveTo(0f, h * 0.15f)
                    cubicTo(w * 0.35f, h * 0.65f, w * 0.65f, 0f, w, h * 0.25f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(saffronPath, color = TricolorSaffron)

                val whitePath = Path().apply {
                    moveTo(0f, h * 0.42f)
                    cubicTo(w * 0.35f, h * 0.88f, w * 0.65f, h * 0.22f, w, h * 0.48f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(whitePath, color = Color.White)

                val greenPath = Path().apply {
                    moveTo(0f, h * 0.68f)
                    cubicTo(w * 0.35f, h * 1.05f, w * 0.68f, h * 0.48f, w, h * 0.72f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(greenPath, color = TricolorGreen)
            }
        }
    }
}

@Composable
private fun SidebarModulePill(
    label: String,
    icon: ImageVector,
    badgeColor: Color,
    compactMode: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = SidebarPillFill,
        border = BorderStroke(1.dp, SidebarPillBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compactMode) 36.dp else 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactMode) 8.dp else 10.dp,
                    vertical = if (compactMode) 5.dp else 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compactMode) 22.dp else 28.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compactMode) 13.dp else 16.dp)
                )
            }
            Spacer(modifier = Modifier.width(if (compactMode) 7.dp else 10.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = if (compactMode) 11.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SidebarUtilityItem(
    label: String,
    icon: ImageVector,
    compactMode: Boolean,
    onClick: () -> Unit,
    tag: String,
    badgeCount: Int = 0
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compactMode) 34.dp else 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compactMode) 7.dp else 10.dp,
                vertical = if (compactMode) 4.dp else 6.dp
            )
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFDCE8FF),
                modifier = Modifier.size(if (compactMode) 16.dp else 20.dp)
            )
            Spacer(modifier = Modifier.width(if (compactMode) 8.dp else 12.dp))
            Text(
                text = label,
                color = Color(0xFFEAF2FF),
                fontSize = if (compactMode) 11.5.sp else 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compactMode) 18.dp else 22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE11D48))
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = if (compactMode) 9.5.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
