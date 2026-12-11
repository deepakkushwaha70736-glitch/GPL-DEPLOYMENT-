package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AniRecord
import com.example.data.model.AntennaInfo
import com.example.data.model.GplDeployment
import com.example.ui.theme.PoliceBlue700
import com.example.ui.theme.PoliceGold
import com.example.ui.theme.PoliceNavy800
import com.example.ui.theme.PoliceNavy900
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GplEditBottomSheet(
    deployment: GplDeployment?, // null = Creating new deployment
    onDismiss: () -> Unit,
    onSaveExisting: (GplDeployment) -> Unit,
    onCreateNew: (
        location: String,
        setCodes: List<String>,
        aniRecords: List<AniRecord>,
        nx3720: String?,
        nx3220: String?,
        remarks: String?
    ) -> Unit,
    onResetToOriginal: (recordId: String) -> Unit
) {
    val isCreateMode = deployment == null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var location by remember(deployment?.recordId) { mutableStateOf(deployment?.location.orEmpty()) }
    var nx3720 by remember(deployment?.recordId) { mutableStateOf(deployment?.stMobSetNX3720.orEmpty()) }
    var nx3220 by remember(deployment?.recordId) { mutableStateOf(deployment?.hhSetNX3220.orEmpty()) }
    var powerSupply by remember(deployment?.recordId) { mutableStateOf(deployment?.powerSupply.orEmpty()) }
    var battery12V by remember(deployment?.recordId) { mutableStateOf(deployment?.battery12V.orEmpty()) }
    var paSystem by remember(deployment?.recordId) { mutableStateOf(deployment?.paSystem.orEmpty()) }
    var distanceFromDcr by remember(deployment?.recordId) { mutableStateOf(deployment?.distanceFromDcr.orEmpty()) }
    var antennaHeight by remember(deployment?.recordId) { mutableStateOf(deployment?.antennaHeightFeet.orEmpty()) }
    var zeroDbGp by remember(deployment?.recordId) { mutableStateOf(deployment?.antenna?.zeroDbGp.orEmpty()) }
    var threeDbGp by remember(deployment?.recordId) { mutableStateOf(deployment?.antenna?.threeDbGp.orEmpty()) }
    var zeroDbMagnetic by remember(deployment?.recordId) { mutableStateOf(deployment?.antenna?.zeroDbMagnetic.orEmpty()) }
    var whipAntenna by remember(deployment?.recordId) { mutableStateOf(deployment?.antenna?.whipAntenna.orEmpty()) }
    var remarks by remember(deployment?.recordId) { mutableStateOf(deployment?.remarks.orEmpty()) }

    val setCodes = remember(deployment?.recordId) {
        mutableStateListOf<String>().apply {
            if (deployment != null) addAll(deployment.equipmentCodes)
        }
    }
    var newSetCodeInput by remember { mutableStateOf("") }

    val aniRecords = remember(deployment?.recordId) {
        mutableStateListOf<AniRecord>().apply {
            if (deployment != null) addAll(deployment.aniRecords)
        }
    }
    var newAniInput by remember { mutableStateOf("") }
    var newAniSetMapInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("gpl_edit_bottom_sheet")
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PoliceNavy900),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = PoliceGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isCreateMode) "नया GPL स्टेशन जोड़ें" else "GPL रिकॉर्ड में सुधार करें",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isCreateMode) "Admin Custom Deployment Entry"
                            else "S.L. No. ${deployment!!.slNo} • ${deployment.pdfPage}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Location / Thana Name
            OutlinedTextField(
                value = location,
                onValueChange = { location = it; validationError = null },
                label = { Text("थाना / स्थान का नाम (Location)*") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_location_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Set / Equipment Codes Manager
            Text(
                text = "SET / EQUIPMENT CODES (${setCodes.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = PoliceNavy800
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (setCodes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    setCodes.forEach { code ->
                        InputChip(
                            selected = true,
                            onClick = { setCodes.remove(code) },
                            label = { Text(code, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove $code",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSetCodeInput,
                    onValueChange = { newSetCodeInput = it },
                    label = { Text("नया Set Code (उदा. C4110644)", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_add_set_code_input")
                )
                Button(
                    onClick = {
                        val clean = newSetCodeInput.trim().uppercase(Locale.ROOT)
                        if (clean.isNotBlank() && setCodes.none { it.equals(clean, ignoreCase = true) }) {
                            setCodes.add(clean)
                            newSetCodeInput = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceBlue700),
                    modifier = Modifier.testTag("edit_add_set_code_btn")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Set Code", modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ANI Numbers Manager
            Text(
                text = "ANI NUMBERS (${aniRecords.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = PoliceNavy800
            )
            Spacer(modifier = Modifier.height(6.dp))

            aniRecords.forEachIndexed { idx, rec ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ANI: ${rec.ani ?: "—"}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (!rec.setNumber.isNullOrBlank()) {
                                Text(
                                    text = "Set: ${rec.setNumber}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { aniRecords.removeAt(idx) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove ANI",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = newAniInput,
                    onValueChange = { newAniInput = it },
                    label = { Text("ANI नंबर", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newAniSetMapInput,
                    onValueChange = { newAniSetMapInput = it },
                    label = { Text("Set (वैकल्पिक)", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val cleanAni = newAniInput.trim()
                        if (cleanAni.isNotBlank()) {
                            aniRecords.add(
                                AniRecord(
                                    slNo = aniRecords.size + 1,
                                    setNumber = newAniSetMapInput.trim().uppercase(Locale.ROOT).takeIf { it.isNotBlank() },
                                    ani = cleanAni,
                                    whereDeployed = location.trim().takeIf { it.isNotBlank() },
                                    source = "Admin Added"
                                )
                            )
                            newAniInput = ""
                            newAniSetMapInput = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceBlue700)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add ANI", modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

            // Hardware & Antenna Fields
            Text(
                text = "उपकरण एवं एंटीना विवरण (Hardware & Antennas)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = PoliceNavy800
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nx3720,
                    onValueChange = { nx3720 = it },
                    label = { Text("NX3720 Base/Mob", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = nx3220,
                    onValueChange = { nx3220 = it },
                    label = { Text("NX3220 Handheld", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!isCreateMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = zeroDbGp,
                        onValueChange = { zeroDbGp = it },
                        label = { Text("0 dB GP Ant.", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = threeDbGp,
                        onValueChange = { threeDbGp = it },
                        label = { Text("3 dB GP Ant.", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = zeroDbMagnetic,
                        onValueChange = { zeroDbMagnetic = it },
                        label = { Text("0 dB Magnetic", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = whipAntenna,
                        onValueChange = { whipAntenna = it },
                        label = { Text("Whip Antenna", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = powerSupply,
                        onValueChange = { powerSupply = it },
                        label = { Text("Power Supply", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = battery12V,
                        onValueChange = { battery12V = it },
                        label = { Text("12V Battery", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = distanceFromDcr,
                        onValueChange = { distanceFromDcr = it },
                        label = { Text("DCR Distance", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = antennaHeight,
                        onValueChange = { antennaHeight = it },
                        label = { Text("Antenna Height", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = paSystem,
                    onValueChange = { paSystem = it },
                    label = { Text("PA System", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("टिप्पणी / आदेश विवरण (Remarks)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_remarks_input")
            )

            validationError?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save & Cancel Buttons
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
                        if (location.trim().isBlank()) {
                            validationError = "कृपया थाना / स्थान का नाम दर्ज करें"
                            return@Button
                        }
                        if (isCreateMode) {
                            onCreateNew(
                                location.trim(),
                                setCodes.toList(),
                                aniRecords.toList(),
                                nx3720.trim().takeIf { it.isNotBlank() },
                                nx3220.trim().takeIf { it.isNotBlank() },
                                remarks.trim().takeIf { it.isNotBlank() }
                            )
                        } else {
                            onSaveExisting(
                                deployment!!.copy(
                                    location = location.trim(),
                                    stMobSetNX3720 = nx3720.trim().takeIf { it.isNotBlank() },
                                    hhSetNX3220 = nx3220.trim().takeIf { it.isNotBlank() },
                                    powerSupply = powerSupply.trim().takeIf { it.isNotBlank() },
                                    battery12V = battery12V.trim().takeIf { it.isNotBlank() },
                                    paSystem = paSystem.trim().takeIf { it.isNotBlank() },
                                    distanceFromDcr = distanceFromDcr.trim().takeIf { it.isNotBlank() },
                                    antennaHeightFeet = antennaHeight.trim().takeIf { it.isNotBlank() },
                                    antenna = AntennaInfo(
                                        zeroDbGp = zeroDbGp.trim().takeIf { it.isNotBlank() },
                                        threeDbGp = threeDbGp.trim().takeIf { it.isNotBlank() },
                                        zeroDbMagnetic = zeroDbMagnetic.trim().takeIf { it.isNotBlank() },
                                        whipAntenna = whipAntenna.trim().takeIf { it.isNotBlank() }
                                    ),
                                    remarks = remarks.trim().takeIf { it.isNotBlank() },
                                    equipmentCodes = setCodes.toList(),
                                    aniRecords = aniRecords.toList()
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy900),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("edit_save_button")
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("परिवर्तन सेव करें", fontWeight = FontWeight.Bold)
                }
            }

            // Reset to original PDF baseline option if already edited
            if (!isCreateMode && deployment!!.isModified) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { onResetToOriginal(deployment.recordId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (deployment.isCustomRecord) "यह कस्टम रिकॉर्ड हटाएँ" else "मूल PDF डेटा पर रीसेट करें",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
