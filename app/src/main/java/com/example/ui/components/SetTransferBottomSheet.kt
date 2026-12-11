package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SetTransferEntity
import com.example.data.model.GplDeployment
import com.example.ui.theme.PoliceBlue100
import com.example.ui.theme.PoliceBlue700
import com.example.ui.theme.PoliceGold
import com.example.ui.theme.PoliceNavy800
import com.example.ui.theme.PoliceNavy900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetTransferBottomSheet(
    sourceDeployment: GplDeployment,
    allDeployments: List<GplDeployment>,
    onDismiss: () -> Unit,
    onConfirmTransfer: (
        sourceRecordId: String,
        setCode: String,
        transferMappedAni: Boolean,
        destinationRecordId: String?,
        newDestinationName: String?,
        reason: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedSetCode by remember(sourceDeployment.recordId) {
        mutableStateOf(sourceDeployment.equipmentCodes.firstOrNull().orEmpty())
    }
    var customSetCode by remember { mutableStateOf("") }
    var transferMappedAni by remember { mutableStateOf(true) }

    var useNewStation by remember { mutableStateOf(false) }
    var stationSearch by remember { mutableStateOf("") }
    var selectedDestId by remember { mutableStateOf<String?>(null) }
    var newStationName by remember { mutableStateOf("") }
    var transferReason by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val effectiveSetCode = selectedSetCode.ifBlank { customSetCode.trim().uppercase(Locale.ROOT) }

    val matchingAnis = remember(effectiveSetCode, sourceDeployment.aniRecords) {
        if (effectiveSetCode.isBlank()) emptyList()
        else sourceDeployment.aniRecords.filter {
            !it.setNumber.isNullOrBlank() && it.setNumber.trim().equals(effectiveSetCode.trim(), ignoreCase = true)
        }
    }

    val filteredDestinations = remember(stationSearch, allDeployments, sourceDeployment.recordId) {
        val q = stationSearch.trim().lowercase(Locale.ROOT)
        allDeployments
            .filter { it.recordId != sourceDeployment.recordId && !it.aniOnly }
            .filter {
                q.isBlank() ||
                    (it.location ?: "").lowercase(Locale.ROOT).contains(q) ||
                    it.equipmentCodes.any { code -> code.lowercase(Locale.ROOT).contains(q) }
            }
            .take(15)
    }

    val selectedDestDeployment = remember(selectedDestId, allDeployments) {
        selectedDestId?.let { id -> allDeployments.firstOrNull { it.recordId == id } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("set_transfer_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0F766E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "वायरलेस सेट ट्रांसफर करें",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "एक स्थान से दूसरे थाने/स्थान पर सेट शिफ्ट करें",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Source Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PoliceNavy900,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "कहाँ से (SOURCE STATION)",
                        color = PoliceGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = sourceDeployment.displayTitle,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Step 1: Select Set Code
            Text(
                text = "1. कौन सा सेट ट्रांसफर करना है? (Select Set Code)",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PoliceNavy800
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (sourceDeployment.equipmentCodes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sourceDeployment.equipmentCodes.forEach { code ->
                        FilterChip(
                            selected = selectedSetCode.equals(code, ignoreCase = true),
                            onClick = {
                                selectedSetCode = code
                                customSetCode = ""
                                errorMsg = null
                            },
                            label = { Text(code, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("transfer_set_chip_$code")
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = customSetCode,
                    onValueChange = {
                        customSetCode = it
                        selectedSetCode = ""
                        errorMsg = null
                    },
                    label = { Text("Set Code दर्ज करें (उदा. C4110644)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Linked ANI toggle
            if (matchingAnis.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PoliceBlue100.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mapped ANI भी साथ ट्रांसफर करें",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PoliceNavy900
                            )
                            Text(
                                text = "ANI: ${matchingAnis.mapNotNull { it.ani }.joinToString(", ")}",
                                fontSize = 11.sp,
                                color = PoliceNavy800
                            )
                        }
                        Switch(
                            checked = transferMappedAni,
                            onCheckedChange = { transferMappedAni = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Step 2: Select Destination Station
            Text(
                text = "2. कहाँ ट्रांसफर करना है? (Destination Station)",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PoliceNavy800
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !useNewStation,
                    onClick = { useNewStation = false; errorMsg = null },
                    label = { Text("मौजूदा थाना / स्थान") }
                )
                FilterChip(
                    selected = useNewStation,
                    onClick = { useNewStation = true; errorMsg = null },
                    label = { Text("नया स्थान जोड़ें") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!useNewStation) {
                OutlinedTextField(
                    value = stationSearch,
                    onValueChange = { stationSearch = it },
                    label = { Text("थाना / स्थान खोजें (उदा. SASNI, KOTWALI)") },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_dest_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (filteredDestinations.isEmpty()) {
                            Text(
                                text = "कोई मिलता-जुलता स्थान नहीं मिला — 'नया स्थान जोड़ें' चुनें",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        } else {
                            filteredDestinations.forEach { dep ->
                                val isSelected = dep.recordId == selectedDestId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color(0xFF0F766E).copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            selectedDestId = dep.recordId
                                            errorMsg = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dep.displayTitle,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "S.L. ${dep.slNo} • वर्तमान सेट: ${dep.equipmentCodes.size}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF0F766E),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp)
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = newStationName,
                    onValueChange = { newStationName = it; errorMsg = null },
                    label = { Text("नए थाने / चौकी / ड्यूटी स्थान का नाम*") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_new_dest_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Step 3: Reason / Order Number
            OutlinedTextField(
                value = transferReason,
                onValueChange = { transferReason = it },
                label = { Text("3. ट्रांसफर कारण / आदेश संख्या (वैकल्पिक)") },
                placeholder = { Text("उदा. SP आदेश / VVIP ड्यूटी / मरम्मत बदलाव") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_reason_input")
            )

            // Live Transfer Preview
            val destLabel = if (useNewStation) newStationName.trim() else selectedDestDeployment?.displayTitle.orEmpty()
            if (effectiveSetCode.isNotBlank() && destLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0F766E).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF0F766E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "ट्रांसफर सारांश (Preview): Set $effectiveSetCode",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F766E)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = sourceDeployment.displayTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF0F766E),
                                modifier = Modifier.padding(horizontal = 6.dp).size(16.dp)
                            )
                            Text(
                                text = destLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F766E),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            errorMsg?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Confirm & Cancel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("रद्द करें", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (effectiveSetCode.isBlank()) {
                            errorMsg = "कृपया सेट कोड चुनें या दर्ज करें"
                            return@Button
                        }
                        if (!useNewStation && selectedDestId.isNullOrBlank()) {
                            errorMsg = "कृपया सूची से गंतव्य स्थान चुनें"
                            return@Button
                        }
                        if (useNewStation && newStationName.trim().isBlank()) {
                            errorMsg = "कृपया नए स्थान का नाम दर्ज करें"
                            return@Button
                        }
                        onConfirmTransfer(
                            sourceDeployment.recordId,
                            effectiveSetCode,
                            transferMappedAni,
                            if (useNewStation) null else selectedDestId,
                            if (useNewStation) newStationName.trim() else null,
                            transferReason.trim()
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("confirm_set_transfer_button")
                ) {
                    Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ट्रांसफर कन्फर्म करें", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferHistoryBottomSheet(
    transfers: List<SetTransferEntity>,
    onDismiss: () -> Unit,
    onShareReport: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("transfer_history_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PoliceNavy900),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = PoliceGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "सेट ट्रांसफर इतिहास (${transfers.size})",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "GPL Wireless Set Transfer Audit Log",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    if (transfers.isNotEmpty()) {
                        IconButton(onClick = onShareReport) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Share Report", tint = PoliceBlue700)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (transfers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "अभी तक कोई सेट ट्रांसफर दर्ज नहीं हुआ है",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Admin लॉग-इन से किसी भी GPL कार्ड पर 'Transfer' दबाकर सेट स्थानांतरित करें।",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                transfers.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(PoliceNavy900)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "SET: ${item.setCode}",
                                            color = PoliceGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    if (!item.aniNumber.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(PoliceBlue100)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "ANI: ${item.aniNumber}",
                                                color = PoliceNavy900,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = sdf.format(Date(item.timestamp)),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.fromLocation,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFF0F766E),
                                    modifier = Modifier.padding(horizontal = 6.dp).size(18.dp)
                                )
                                Text(
                                    text = item.toLocation,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F766E),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "कारण/आदेश: ${item.reason}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "द्वारा: ${item.transferredBy}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PoliceBlue700
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
