package com.example.ui.components

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

private val HubBlueGlow = Color(0xFF0084FF)
private val HubGreenGlow = Color(0xFF16C64F)
private val HubAmberGlow = Color(0xFFFF9E00)
private val HubPurpleGlow = Color(0xFFB326FF)
private val HubBannerNavyTop = Color(0xFF0C2E7A)
private val HubBannerNavyBottom = Color(0xFF04143B)

@Composable
fun PortalRadialCanvas(
    emergencyActiveCount: Int,
    onOpenGpl: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenBreakdown: () -> Unit,
    onOpenEmergency: () -> Unit,
    maxCanvasHeight: Dp? = null,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 420.dp
        val heightBound = maxCanvasHeight
        val isShortLandscape = heightBound != null && heightBound < 330.dp && isWide

        val rawHubSize: Dp = if (isWide) {
            min(maxWidth * 0.27f, 184.dp)
        } else {
            min(maxWidth * 0.44f, 166.dp)
        }
        val hubSize: Dp = if (isShortLandscape && heightBound != null) {
            // Fit 2 stacked hubs cleanly inside available landscape height
            min(rawHubSize, (heightBound * 0.46f).coerceIn(88.dp, 152.dp))
        } else {
            rawHubSize
        }

        val rawCenterSize: Dp = if (isWide) {
            min(maxWidth * 0.30f, 208.dp)
        } else {
            min(maxWidth * 0.38f, 148.dp)
        }
        val centerSize: Dp = if (isShortLandscape && heightBound != null) {
            min(rawCenterSize, (heightBound * 0.56f).coerceIn(104.dp, 174.dp))
        } else {
            rawCenterSize
        }

        // Horizontal and vertical radial offsets from canvas center to each hub's center
        val dx: Dp = if (isWide) {
            (centerSize * 0.56f + hubSize * 0.48f).coerceAtMost((maxWidth - hubSize) / 2f - 8.dp)
        } else {
            hubSize * 0.54f
        }
        val dy: Dp = if (isShortLandscape) {
            hubSize * 0.52f
        } else if (isWide) {
            hubSize * 0.57f
        } else {
            hubSize * 0.62f + centerSize * 0.33f
        }
        val totalHeight: Dp = dy * 2f + hubSize + if (isShortLandscape) 8.dp else 16.dp
        val density = LocalDensity.current

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight),
            contentAlignment = Alignment.Center
        ) {
            // Glowing radial spokes connecting center emblem to all 4 outer hubs
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dxPx = with(density) { dx.toPx() }
                val dyPx = with(density) { dy.toPx() }
                val spokeWidth = with(density) { if (isWide) 10.dp.toPx() else 7.dp.toPx() }

                val spokes = listOf(
                    Offset(cx - dxPx, cy - dyPx) to HubBlueGlow,
                    Offset(cx + dxPx, cy - dyPx) to HubGreenGlow,
                    Offset(cx - dxPx, cy + dyPx) to HubAmberGlow,
                    Offset(cx + dxPx, cy + dyPx) to HubPurpleGlow
                )

                spokes.forEach { (target, color) ->
                    // Soft outer glow spoke
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFCA18).copy(alpha = 0.7f), color.copy(alpha = 0.75f)),
                            start = Offset(cx, cy),
                            end = target
                        ),
                        start = Offset(cx, cy),
                        end = target,
                        strokeWidth = spokeWidth * 1.9f,
                        cap = StrokeCap.Round
                    )
                    // Bright crisp white core spoke
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.92f), color.copy(alpha = 0.95f)),
                            start = Offset(cx, cy),
                            end = target
                        ),
                        start = Offset(cx, cy),
                        end = target,
                        strokeWidth = spokeWidth * 0.68f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Top-Left Hub: GPL HATHRAS (Electric Blue)
            PortalHubCircle(
                title = stringResource(R.string.portal_hub_gpl),
                glowColor = HubBlueGlow,
                badgeIcon = Icons.Default.Groups,
                imageRes = R.drawable.img_hub_gpl_hathras,
                size = hubSize,
                onClick = onOpenGpl,
                testTagName = "hub_gpl_hathras",
                modifier = Modifier.offset(x = -dx, y = -dy)
            )

            // Top-Right Hub: Physical Verification (Neon Green)
            PortalHubCircle(
                title = stringResource(R.string.portal_hub_verification),
                glowColor = HubGreenGlow,
                badgeIcon = Icons.Default.Verified,
                imageRes = R.drawable.img_hub_verification,
                size = hubSize,
                onClick = onOpenVerification,
                testTagName = "hub_physical_verification",
                modifier = Modifier.offset(x = dx, y = -dy)
            )

            // Bottom-Left Hub: Breakdown Registration (Warm Amber/Gold)
            PortalHubCircle(
                title = stringResource(R.string.portal_hub_breakdown),
                glowColor = HubAmberGlow,
                badgeIcon = Icons.Default.Build,
                imageRes = R.drawable.img_hub_breakdown,
                size = hubSize,
                onClick = onOpenBreakdown,
                testTagName = "hub_breakdown_registration",
                modifier = Modifier.offset(x = -dx, y = dy)
            )

            // Bottom-Right Hub: Emergency Check List (Vibrant Purple + Glowing Red Siren)
            PortalHubCircle(
                title = stringResource(R.string.portal_hub_emergency),
                glowColor = HubPurpleGlow,
                badgeIcon = Icons.Default.NotificationsActive,
                imageRes = null, // Uses custom 3D glowing red police siren graphic
                alertBadgeCount = emergencyActiveCount,
                size = hubSize,
                onClick = onOpenEmergency,
                testTagName = "hub_emergency_checklist",
                modifier = Modifier.offset(x = dx, y = dy)
            )

            // Center Official Emblem: उत्तर प्रदेश पुलिस दूरसंचार — गति • सुरक्षा • सेवा
            UpTelecomCenterEmblem(
                size = centerSize,
                modifier = Modifier.testTag("center_up_telecom_emblem")
            )
        }
    }
}

@Composable
private fun UpTelecomCenterEmblem(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val devanagariTypeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }
    val topArcText = stringResource(R.string.portal_emblem_top)
    val bottomArcText = stringResource(R.string.portal_emblem_bottom)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size + 22.dp)
    ) {
        // Golden glowing aura behind the center crest
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD600).copy(alpha = 0.85f),
                        Color(0xFFFF8F00).copy(alpha = 0.45f),
                        Color.Transparent
                    )
                ),
                radius = this.size.minDimension / 2f
            )
        }

        // Main circular crest
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.5.dp, Color(0xFFFFB300), CircleShape)
        ) {
            // Inner artwork medallion
            Image(
                painter = painterResource(id = R.drawable.img_up_telecom_emblem),
                contentDescription = topArcText,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.63f)
                    .clip(CircleShape)
                    .border(1.5.dp, Color(0xFF0A3D62), CircleShape)
            )

            // Crisp outer border, red accent dots, and curved Hindi Devanagari text
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val outerR = minOf(w, h) / 2f

                // Crimson inner seal hairline
                drawCircle(
                    color = Color(0xFFC62828),
                    radius = outerR * 0.91f,
                    style = Stroke(width = outerR * 0.022f)
                )

                // Red dots at 9 o'clock and 3 o'clock
                val dotRadius = outerR * 0.042f
                val dotOffset = outerR * 0.77f
                drawCircle(color = Color(0xFFC62828), radius = dotRadius, center = Offset(cx - dotOffset, cy))
                drawCircle(color = Color(0xFFC62828), radius = dotRadius, center = Offset(cx + dotOffset, cy))

                // Curved Top Text: "उत्तर प्रदेश पुलिस दूरसंचार"
                val textRingR = outerR * 0.75f
                val topRect = RectF(cx - textRingR, cy - textRingR, cx + textRingR, cy + textRingR)
                val topPath = android.graphics.Path().apply {
                    addArc(topRect, 194f, 152f)
                }
                val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(17, 24, 39)
                    textSize = outerR * 0.145f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
                }
                drawContext.canvas.nativeCanvas.drawTextOnPath(
                    topArcText,
                    topPath,
                    0f,
                    topPaint.textSize * 0.25f,
                    topPaint
                )

                // Curved Bottom Text (drawn counter-clockwise so letters read upright!): "गति • सुरक्षा • सेवा"
                val bottomRingR = outerR * 0.80f
                val bottomRect = RectF(cx - bottomRingR, cy - bottomRingR, cx + bottomRingR, cy + bottomRingR)
                val bottomPath = android.graphics.Path().apply {
                    addArc(bottomRect, 155f, -130f)
                }
                val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(127, 29, 29)
                    textSize = outerR * 0.135f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
                }
                drawContext.canvas.nativeCanvas.drawTextOnPath(
                    bottomArcText,
                    bottomPath,
                    0f,
                    0f,
                    bottomPaint
                )
            }
        }
    }
}

@Composable
private fun PortalHubCircle(
    title: String,
    glowColor: Color,
    badgeIcon: ImageVector,
    @DrawableRes imageRes: Int?,
    size: Dp,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    alertBadgeCount: Int = 0
) {
    val compact = size < 168.dp
    val extraCompact = size < 126.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size + if (extraCompact) 12.dp else 18.dp)
    ) {
        // Vibrant neon glow halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.85f),
                        glowColor.copy(alpha = 0.35f),
                        Color.Transparent
                    )
                ),
                radius = this.size.minDimension / 2f
            )
        }

        // Main Interactive Circular Hub Button
        Box(
            modifier = Modifier
                .size(size)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .border(if (extraCompact) 2.5.dp else 3.5.dp, glowColor, CircleShape)
                .padding(if (extraCompact) 2.5.dp else 3.5.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color.White, CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(testTagName)
        ) {
            // Top scenic photo or glowing 3D emergency siren
            if (imageRes != null) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(size * 0.64f)
                        .align(Alignment.TopCenter)
                )
            } else {
                EmergencySirenArtwork(
                    hasActiveAlert = alertBadgeCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(size * 0.64f)
                        .align(Alignment.TopCenter)
                )
            }

            // Lower curved navy title banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(size * 0.47f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HubBannerNavyTop, HubBannerNavyBottom)
                        )
                    )
                    .padding(
                        top = when {
                            extraCompact -> 7.dp
                            compact -> 11.dp
                            else -> 14.dp
                        },
                        bottom = if (extraCompact) 3.dp else 5.dp,
                        start = if (extraCompact) 6.dp else 10.dp,
                        end = if (extraCompact) 6.dp else 10.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = when {
                            extraCompact -> 9.sp
                            compact -> 11.5.sp
                            else -> 13.5.sp
                        },
                        lineHeight = when {
                            extraCompact -> 10.5.sp
                            compact -> 13.5.sp
                            else -> 16.sp
                        },
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(if (extraCompact) 2.dp else if (compact) 3.dp else 5.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (extraCompact) 14.dp else if (compact) 18.dp else 22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = HubBannerNavyBottom,
                            modifier = Modifier.size(if (extraCompact) 9.dp else if (compact) 12.dp else 14.dp)
                        )
                    }
                }
            }

            // Overlapping center colored circular icon medallion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = size * 0.03f)
                    .size(if (extraCompact) 22.dp else if (compact) 28.dp else 34.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(glowColor)
                    .border(1.5.dp, Color.White, CircleShape)
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (extraCompact) 12.dp else if (compact) 15.dp else 18.dp)
                )
            }
        }

        // Live Red Emergency Alert Badge on Emergency Check List Hub when active > 0
        if (alertBadgeCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFDC2626),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .testTag("hub_emergency_alert_badge")
            ) {
                Text(
                    text = "सक्रिय: $alertBadgeCount",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Custom gleaming 3D red emergency police beacon graphic matching the bottom-right hub in the mockup.
 */
@Composable
private fun EmergencySirenArtwork(
    hasActiveAlert: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "siren_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = if (hasActiveAlert) 1.15f else 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "siren_glow"
    )

    Canvas(
        modifier = modifier.background(
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF8B1D63),
                    Color(0xFF3E1058),
                    Color(0xFF1D0936)
                )
            )
        )
    ) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        val baseRadius = size.minDimension * 0.46f

        // Radiant star glow behind siren dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF59D).copy(alpha = 0.95f),
                    Color(0xFFFF3D00).copy(alpha = 0.7f),
                    Color(0xFFD500F9).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 1.45f * pulse
            ),
            radius = baseRadius * 1.45f * pulse,
            center = Offset(cx, cy)
        )

        // Metallic silver/dark base of the siren
        val baseW = size.width * 0.44f
        val baseH = size.height * 0.17f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF1F2937), Color(0xFF9CA3AF), Color(0xFF111827))
            ),
            topLeft = Offset(cx - baseW / 2f, cy + baseRadius * 0.46f),
            size = Size(baseW, baseH),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Glossy crimson glass siren dome
        val domeW = size.width * 0.34f
        val domeH = size.height * 0.50f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFF6E6E),
                    Color(0xFFE50914),
                    Color(0xFF9B0000)
                )
            ),
            topLeft = Offset(cx - domeW / 2f, cy - domeH * 0.45f),
            size = Size(domeW, domeH),
            cornerRadius = CornerRadius(domeW * 0.48f, domeW * 0.48f)
        )

        // Bright white incandescent flare inside dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFFFEB3B).copy(alpha = 0.8f), Color.Transparent),
                center = Offset(cx, cy - domeH * 0.02f),
                radius = domeW * 0.45f * pulse
            ),
            radius = domeW * 0.45f * pulse,
            center = Offset(cx, cy - domeH * 0.02f)
        )

        // Horizontal beam flare streaks
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFFFFF9C4), Color.Transparent),
                startX = cx - baseRadius * 1.1f,
                endX = cx + baseRadius * 1.1f
            ),
            start = Offset(cx - baseRadius * 1.1f, cy),
            end = Offset(cx + baseRadius * 1.1f, cy),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )
    }
}
