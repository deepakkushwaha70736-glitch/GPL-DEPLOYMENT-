package com.example.data.repository

import android.content.Context
import com.example.data.local.BookmarkEntity
import com.example.data.local.GplOverrideEntity
import com.example.data.local.PoliceDao
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SetTransferEntity
import com.example.data.model.AniRecord
import com.example.data.model.AntennaInfo
import com.example.data.model.DirectoryContact
import com.example.data.model.FilterCategory
import com.example.data.model.GplDeployment
import com.example.data.model.RadioCodeItem
import com.example.data.model.SearchMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PoliceRepository(
    private val context: Context,
    private val dao: PoliceDao
) {
    private var isInitialized = false
    private val baseGplDeployments = mutableListOf<GplDeployment>()
    private val baseAniList = mutableListOf<AniRecord>()

    @Volatile
    private var activeGplDeployments: List<GplDeployment> = emptyList()

    @Volatile
    private var gplByCode: Map<String, List<GplDeployment>> = emptyMap()

    @Volatile
    private var allUniqueCodes: Set<String> = emptySet()

    private val stationDistancesHeights = mutableListOf<com.example.data.model.StationDistanceHeightItem>()

    val bookmarks: Flow<List<BookmarkEntity>> = dao.getAllBookmarks()
    val recentSearches: Flow<List<RecentSearchEntity>> = dao.getRecentSearches()
    val gplOverrides: Flow<List<GplOverrideEntity>> = dao.getAllGplOverrides()
    val setTransfers: Flow<List<SetTransferEntity>> = dao.getAllTransfers()

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext

        try {
            // Load embedded GPL Deployments (baseline)
            val gplJsonStr = context.assets.open("gpl_deployments.json").bufferedReader().use { it.readText() }
            val gplArray = JSONArray(gplJsonStr)

            for (i in 0 until gplArray.length()) {
                val obj = gplArray.getJSONObject(i)
                val slNo = obj.optInt("slNo")
                val pdfPage = obj.optString("pdfPage", "")
                val location = obj.optString("location", "").takeIf { it != "null" && it.isNotBlank() }
                val stMobSet = obj.optString("stMobSetNX3720", "").takeIf { it != "null" && it.isNotBlank() }

                val antennaObj = obj.optJSONObject("antenna")
                val antenna = AntennaInfo(
                    zeroDbGp = antennaObj?.optString("0 db GP", "")?.takeIf { it != "null" && it.isNotBlank() },
                    threeDbGp = antennaObj?.optString("3 db GP", "")?.takeIf { it != "null" && it.isNotBlank() },
                    zeroDbMagnetic = antennaObj?.optString("0 db Magnetic", "")?.takeIf { it != "null" && it.isNotBlank() },
                    whipAntenna = antennaObj?.optString("Whip Antenna", "")?.takeIf { it != "null" && it.isNotBlank() }
                )

                val powerSupply = obj.optString("powerSupply", "").takeIf { it != "null" && it.isNotBlank() }
                val battery12V = obj.optString("battery12V", "").takeIf { it != "null" && it.isNotBlank() }
                val tMast = obj.optString("tMast", "").takeIf { it != "null" && it.isNotBlank() }
                val giPole = obj.optString("giPole", "").takeIf { it != "null" && it.isNotBlank() }
                val pneumaticMast = obj.optString("pneumaticMast", "").takeIf { it != "null" && it.isNotBlank() }
                val hhSet = obj.optString("hhSetNX3220", "").takeIf { it != "null" && it.isNotBlank() }
                val suBattsCharger = obj.optString("suBattsCharger", "").takeIf { it != "null" && it.isNotBlank() }
                val paSystem = obj.optString("paSystem", "").takeIf { it != "null" && it.isNotBlank() }
                val remarks = obj.optString("remarks", "").takeIf { it != "null" && it.isNotBlank() }

                val eqCodesList = mutableListOf<String>()
                val eqCodesArray = obj.optJSONArray("equipmentCodes")
                if (eqCodesArray != null) {
                    for (c in 0 until eqCodesArray.length()) {
                        val code = eqCodesArray.getString(c)
                        if (code.isNotBlank() && code != "null") {
                            eqCodesList.add(code.trim())
                        }
                    }
                }

                val aniList = mutableListOf<AniRecord>()
                val aniArray = obj.optJSONArray("aniRecords")
                if (aniArray != null) {
                    for (a in 0 until aniArray.length()) {
                        val aniObj = aniArray.getJSONObject(a)
                        aniList.add(
                            AniRecord(
                                slNo = aniObj.optInt("slNo"),
                                setNumber = aniObj.optString("setNumber", "").takeIf { it != "null" && it.isNotBlank() },
                                ani = aniObj.optString("ani", "").takeIf { it != "null" && it.isNotBlank() },
                                whereDeployed = aniObj.optString("whereDeployed", "").takeIf { it != "null" && it.isNotBlank() },
                                pdfPage = aniObj.optInt("pdfPage", 0).takeIf { it > 0 },
                                source = aniObj.optString("source", "").takeIf { it != "null" && it.isNotBlank() }
                            )
                        )
                    }
                }

                val distFromDcr = obj.optString("distanceFromDcr", "").takeIf { it != "null" && it.isNotBlank() }
                val antHeight = obj.optString("antennaHeightFeet", "").takeIf { it != "null" && it.isNotBlank() }

                baseGplDeployments.add(
                    GplDeployment(
                        slNo = slNo,
                        pdfPage = pdfPage,
                        location = location,
                        stMobSetNX3720 = stMobSet,
                        antenna = antenna,
                        powerSupply = powerSupply,
                        battery12V = battery12V,
                        tMast = tMast,
                        giPole = giPole,
                        pneumaticMast = pneumaticMast,
                        hhSetNX3220 = hhSet,
                        suBattsCharger = suBattsCharger,
                        paSystem = paSystem,
                        remarks = remarks,
                        equipmentCodes = eqCodesList,
                        aniRecords = aniList,
                        aniOnly = false,
                        distanceFromDcr = distFromDcr,
                        antennaHeightFeet = antHeight,
                        recordId = "gpl_$i",
                        isModified = false,
                        isCustomRecord = false
                    )
                )
            }

            // Load 47 Station Distances and Heights
            try {
                val stnJsonStr = context.assets.open("station_distances_heights.json").bufferedReader().use { it.readText() }
                val stnArray = JSONArray(stnJsonStr)
                for (i in 0 until stnArray.length()) {
                    val sObj = stnArray.getJSONObject(i)
                    stationDistancesHeights.add(
                        com.example.data.model.StationDistanceHeightItem(
                            slNo = sObj.optInt("slNo"),
                            name = sObj.optString("name", ""),
                            dist = sObj.optString("dist", ""),
                            height = sObj.optString("height", "")
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Load All ANI records
            val aniJsonStr = context.assets.open("all_ani.json").bufferedReader().use { it.readText() }
            val allAniArray = JSONArray(aniJsonStr)
            for (i in 0 until allAniArray.length()) {
                val aniObj = allAniArray.getJSONObject(i)
                val setNum = aniObj.optString("setNumber", "").takeIf { it != "null" && it.isNotBlank() }
                baseAniList.add(
                    AniRecord(
                        slNo = aniObj.optInt("slNo"),
                        setNumber = setNum,
                        ani = aniObj.optString("ani", "").takeIf { it != "null" && it.isNotBlank() },
                        whereDeployed = aniObj.optString("whereDeployed", "").takeIf { it != "null" && it.isNotBlank() },
                        pdfPage = aniObj.optInt("pdfPage", 0).takeIf { it > 0 },
                        source = aniObj.optString("source", "").takeIf { it != "null" && it.isNotBlank() }
                    )
                )
            }

            val existingOverrides = dao.getAllGplOverridesOnce()
            rebuildMergedIndex(existingOverrides)

            isInitialized = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun applyOverrides(overrides: List<GplOverrideEntity>) {
        if (!isInitialized) return
        rebuildMergedIndex(overrides)
    }

    private fun rebuildMergedIndex(overrides: List<GplOverrideEntity>) {
        val overrideById = overrides.associateBy { it.recordId }
        val mergedList = mutableListOf<GplDeployment>()

        // 1. Merge overrides onto baseline records in original order
        for (base in baseGplDeployments) {
            val ov = overrideById[base.recordId]
            if (ov != null) {
                mergedList.add(ov.toDeployment())
            } else {
                mergedList.add(base)
            }
        }

        // 2. Append any Admin-created custom deployment entries
        val baseIds = baseGplDeployments.map { it.recordId }.toSet()
        overrides
            .filter { it.recordId !in baseIds }
            .sortedBy { it.slNo }
            .forEach { ov ->
                mergedList.add(ov.toDeployment())
            }

        // 3. Rebuild fast lookup maps
        val codeMap = mutableMapOf<String, MutableList<GplDeployment>>()
        val uniqueCodes = mutableSetOf<String>()

        for (dep in mergedList) {
            for (code in dep.equipmentCodes) {
                val nCode = norm(code)
                if (nCode.isNotBlank()) {
                    uniqueCodes.add(nCode)
                    codeMap.getOrPut(nCode) { mutableListOf() }.add(dep)
                }
            }
        }
        for (a in baseAniList) {
            if (!a.setNumber.isNullOrBlank()) {
                uniqueCodes.add(norm(a.setNumber))
            }
        }

        activeGplDeployments = mergedList
        gplByCode = codeMap
        allUniqueCodes = uniqueCodes
    }

    fun getAllDeployments(): List<GplDeployment> = activeGplDeployments

    fun getDeploymentById(recordId: String): GplDeployment? =
        activeGplDeployments.firstOrNull { it.recordId == recordId }

    fun getTotalEntriesCount(): Int = activeGplDeployments.size
    fun getTotalUniqueCodesCount(): Int = allUniqueCodes.size
    fun getStationDistancesHeights(): List<com.example.data.model.StationDistanceHeightItem> = stationDistancesHeights

    // --- Admin GPL Record Editing & Creation ---
    suspend fun saveGplDeploymentEdit(
        updated: GplDeployment,
        updatedBy: String
    ): Result<GplDeployment> = withContext(Dispatchers.IO) {
        try {
            val resolvedRecordId = updated.recordId.ifBlank {
                "custom_${System.currentTimeMillis()}"
            }
            val now = System.currentTimeMillis()
            val cleanedCodes = updated.equipmentCodes
                .map { it.trim().uppercase(Locale.ROOT) }
                .filter { it.isNotBlank() }
                .distinct()

            val cleanedAni = updated.aniRecords
                .filter { !it.ani.isNullOrBlank() || !it.setNumber.isNullOrBlank() }
                .mapIndexed { idx, rec ->
                    rec.copy(
                        slNo = if (rec.slNo > 0) rec.slNo else idx + 1,
                        ani = rec.ani?.trim()?.takeIf { it.isNotBlank() },
                        setNumber = rec.setNumber?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotBlank() },
                        whereDeployed = updated.location?.trim()?.takeIf { it.isNotBlank() } ?: rec.whereDeployed,
                        source = rec.source ?: "Admin Updated"
                    )
                }

            val finalDeployment = updated.copy(
                recordId = resolvedRecordId,
                location = updated.location?.trim()?.takeIf { it.isNotBlank() },
                stMobSetNX3720 = updated.stMobSetNX3720?.trim()?.takeIf { it.isNotBlank() },
                hhSetNX3220 = updated.hhSetNX3220?.trim()?.takeIf { it.isNotBlank() },
                powerSupply = updated.powerSupply?.trim()?.takeIf { it.isNotBlank() },
                battery12V = updated.battery12V?.trim()?.takeIf { it.isNotBlank() },
                paSystem = updated.paSystem?.trim()?.takeIf { it.isNotBlank() },
                distanceFromDcr = updated.distanceFromDcr?.trim()?.takeIf { it.isNotBlank() },
                antennaHeightFeet = updated.antennaHeightFeet?.trim()?.takeIf { it.isNotBlank() },
                remarks = updated.remarks?.trim()?.takeIf { it.isNotBlank() },
                antenna = AntennaInfo(
                    zeroDbGp = updated.antenna.zeroDbGp?.trim()?.takeIf { it.isNotBlank() },
                    threeDbGp = updated.antenna.threeDbGp?.trim()?.takeIf { it.isNotBlank() },
                    zeroDbMagnetic = updated.antenna.zeroDbMagnetic?.trim()?.takeIf { it.isNotBlank() },
                    whipAntenna = updated.antenna.whipAntenna?.trim()?.takeIf { it.isNotBlank() }
                ),
                equipmentCodes = cleanedCodes,
                aniRecords = cleanedAni,
                isModified = true,
                lastUpdatedBy = updatedBy,
                lastUpdatedAt = now
            )

            val isCustom = baseGplDeployments.none { it.recordId == resolvedRecordId }
            dao.upsertGplOverride(finalDeployment.toOverrideEntity(isCustom = isCustom))
            val latest = dao.getAllGplOverridesOnce()
            rebuildMergedIndex(latest)
            Result.success(getDeploymentById(resolvedRecordId) ?: finalDeployment)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createNewDeployment(
        location: String,
        setCodes: List<String>,
        aniRecords: List<AniRecord>,
        nx3720: String?,
        nx3220: String?,
        remarks: String?,
        createdBy: String
    ): Result<GplDeployment> = withContext(Dispatchers.IO) {
        val cleanLoc = location.trim()
        if (cleanLoc.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("स्थान / थाना का नाम आवश्यक है"))
        }
        val nextSlNo = (activeGplDeployments.maxOfOrNull { it.slNo } ?: 0) + 1
        val newRecord = GplDeployment(
            slNo = nextSlNo,
            pdfPage = "Admin Added",
            location = cleanLoc,
            stMobSetNX3720 = nx3720?.trim()?.takeIf { it.isNotBlank() },
            antenna = AntennaInfo(),
            powerSupply = null,
            battery12V = null,
            tMast = null,
            giPole = null,
            pneumaticMast = null,
            hhSetNX3220 = nx3220?.trim()?.takeIf { it.isNotBlank() },
            suBattsCharger = null,
            paSystem = null,
            remarks = remarks?.trim()?.takeIf { it.isNotBlank() },
            equipmentCodes = setCodes,
            aniRecords = aniRecords,
            recordId = "custom_${System.currentTimeMillis()}",
            isModified = true,
            isCustomRecord = true
        )
        saveGplDeploymentEdit(newRecord, createdBy)
    }

    suspend fun resetGplRecordToDefault(recordId: String): Result<GplDeployment?> = withContext(Dispatchers.IO) {
        try {
            dao.deleteGplOverride(recordId)
            val latest = dao.getAllGplOverridesOnce()
            rebuildMergedIndex(latest)
            Result.success(getDeploymentById(recordId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Admin Atomic Set Transfer ---
    suspend fun transferWirelessSet(
        sourceRecordId: String,
        setCodeToMove: String,
        transferMappedAni: Boolean,
        destinationRecordId: String?, // null means create new destination station
        newDestinationName: String?,
        reason: String,
        transferredBy: String
    ): Result<SetTransferEntity> = withContext(Dispatchers.IO) {
        try {
            val cleanCode = setCodeToMove.trim().uppercase(Locale.ROOT)
            if (cleanCode.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("कृपया ट्रांसफर करने के लिए Set Number चुनें"))
            }

            val source = getDeploymentById(sourceRecordId)
                ?: return@withContext Result.failure(IllegalArgumentException("स्रोत स्टेशन रिकॉर्ड नहीं मिला"))

            val destination: GplDeployment = if (!destinationRecordId.isNullOrBlank()) {
                if (destinationRecordId == sourceRecordId) {
                    return@withContext Result.failure(IllegalArgumentException("स्रोत और गंतव्य स्थान एक ही नहीं हो सकते"))
                }
                getDeploymentById(destinationRecordId)
                    ?: return@withContext Result.failure(IllegalArgumentException("गंतव्य स्टेशन रिकॉर्ड नहीं मिला"))
            } else {
                val locName = newDestinationName?.trim().orEmpty()
                if (locName.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("कृपया गंतव्य स्थान चुनें या नया नाम दर्ज करें"))
                }
                val nextSlNo = (activeGplDeployments.maxOfOrNull { it.slNo } ?: 0) + 1
                GplDeployment(
                    slNo = nextSlNo,
                    pdfPage = "Admin Transfer",
                    location = locName,
                    stMobSetNX3720 = null,
                    antenna = AntennaInfo(),
                    powerSupply = null,
                    battery12V = null,
                    tMast = null,
                    giPole = null,
                    pneumaticMast = null,
                    hhSetNX3220 = null,
                    suBattsCharger = null,
                    paSystem = null,
                    remarks = null,
                    equipmentCodes = emptyList(),
                    aniRecords = emptyList(),
                    recordId = "custom_${System.currentTimeMillis()}",
                    isModified = true,
                    isCustomRecord = true
                )
            }

            val now = System.currentTimeMillis()
            val dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(now))
            val sourceName = source.displayTitle
            val destName = destination.displayTitle

            // Remove set code from source
            val updatedSourceCodes = source.equipmentCodes.filterNot { norm(it) == norm(cleanCode) }

            // Find mapped ANI records (if user chose to move ANI along with the set)
            val movingAniRecords = if (transferMappedAni) {
                source.aniRecords.filter { rec ->
                    !rec.setNumber.isNullOrBlank() && norm(rec.setNumber) == norm(cleanCode)
                }
            } else {
                emptyList()
            }
            val remainingSourceAni = if (movingAniRecords.isNotEmpty()) {
                source.aniRecords.filterNot { rec ->
                    !rec.setNumber.isNullOrBlank() && norm(rec.setNumber) == norm(cleanCode)
                }
            } else {
                source.aniRecords
            }

            // Add set code to destination (avoid duplicates)
            val updatedDestCodes = (destination.equipmentCodes + cleanCode)
                .map { it.trim().uppercase(Locale.ROOT) }
                .distinctBy { norm(it) }

            val relocatedAniRecords = movingAniRecords.map { rec ->
                rec.copy(
                    whereDeployed = destName,
                    source = "Transferred $dateLabel"
                )
            }
            val updatedDestAni = destination.aniRecords + relocatedAniRecords.filter { moving ->
                destination.aniRecords.none { existing ->
                    norm(existing.ani) == norm(moving.ani) && norm(existing.setNumber) == norm(moving.setNumber)
                }
            }

            // Append concise audit remarks
            val cleanReason = reason.trim()
            val sourceNote = "Set $cleanCode → $destName ($dateLabel)" +
                if (cleanReason.isNotBlank()) " [$cleanReason]" else ""
            val destNote = "Set $cleanCode ← $sourceName ($dateLabel)" +
                if (cleanReason.isNotBlank()) " [$cleanReason]" else ""

            val updatedSource = source.copy(
                equipmentCodes = updatedSourceCodes,
                aniRecords = remainingSourceAni,
                remarks = appendRemark(source.remarks, sourceNote),
                isModified = true,
                lastUpdatedBy = transferredBy,
                lastUpdatedAt = now
            )

            val updatedDestination = destination.copy(
                equipmentCodes = updatedDestCodes,
                aniRecords = updatedDestAni,
                remarks = appendRemark(destination.remarks, destNote),
                isModified = true,
                lastUpdatedBy = transferredBy,
                lastUpdatedAt = now
            )

            val aniSummary = movingAniRecords.mapNotNull { it.ani }.joinToString(", ").takeIf { it.isNotBlank() }

            val transferEntity = SetTransferEntity(
                setCode = cleanCode,
                aniNumber = aniSummary,
                fromRecordId = source.recordId,
                fromLocation = sourceName,
                toRecordId = destination.recordId,
                toLocation = destName,
                reason = cleanReason.ifBlank { "Admin Set Transfer" },
                transferredBy = transferredBy,
                timestamp = now
            )

            val sourceIsCustom = baseGplDeployments.none { it.recordId == source.recordId }
            val destIsCustom = baseGplDeployments.none { it.recordId == destination.recordId }

            dao.performAtomicSetTransfer(
                updatedSource = updatedSource.toOverrideEntity(isCustom = sourceIsCustom),
                updatedDestination = updatedDestination.toOverrideEntity(isCustom = destIsCustom),
                transferRecord = transferEntity
            )

            val latest = dao.getAllGplOverridesOnce()
            rebuildMergedIndex(latest)
            Result.success(transferEntity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildTransferReportText(transfers: List<SetTransferEntity>): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        return buildString {
            append("जनपद हाथरस पुलिस दूरसंचार — GPL सेट ट्रांसफर रिपोर्ट\n")
            append("कुल ट्रांसफर: ${transfers.size}\n")
            append("----------------------------------------\n")
            transfers.forEachIndexed { idx, t ->
                append("${idx + 1}. Set: ${t.setCode}")
                if (!t.aniNumber.isNullOrBlank()) append(" (ANI: ${t.aniNumber})")
                append("\n")
                append("   कहाँ से: ${t.fromLocation}\n")
                append("   कहाँ को: ${t.toLocation}\n")
                append("   कारण/आदेश: ${t.reason}\n")
                append("   द्वारा: ${t.transferredBy} • ${sdf.format(Date(t.timestamp))}\n\n")
            }
        }
    }

    fun searchDeployments(query: String, mode: SearchMode, category: FilterCategory): List<GplDeployment> {
        val q = norm(query)
        val deployments = activeGplDeployments

        val rawMatches = if (q.isBlank()) {
            if (category == FilterCategory.ALL) {
                deployments.take(30)
            } else {
                deployments
            }
        } else {
            val primary = deployments.filter { row ->
                when (mode) {
                    SearchMode.SET -> row.equipmentCodes.any { norm(it).contains(q) }
                    SearchMode.ANI -> row.aniRecords.any { norm(it.ani ?: "").contains(q) }
                    SearchMode.PLACE -> norm(row.location ?: "").contains(q) ||
                            norm(row.distanceFromDcr ?: "").contains(q) ||
                            norm(row.antennaHeightFeet ?: "").contains(q) ||
                            ((q.contains("0 db") || q.contains("0db")) && !row.antenna.zeroDbGp.isNullOrBlank()) ||
                            ((q.contains("3 db") || q.contains("3db")) && !row.antenna.threeDbGp.isNullOrBlank()) ||
                            (q.contains("antenna") && (row.antenna.hasAny || !row.antennaHeightFeet.isNullOrBlank()))
                    SearchMode.ALL -> {
                        val isAntennaSearch = q.contains("0 db") || q.contains("0db") ||
                                q.contains("3 db") || q.contains("3db") ||
                                q.contains("whip") || q.contains("magnetic") ||
                                q.contains("antenna") || q.contains("एंटीना")

                        val matchesAntenna = when {
                            q.contains("0 db") || q.contains("0db") -> !row.antenna.zeroDbGp.isNullOrBlank()
                            q.contains("3 db") || q.contains("3db") -> !row.antenna.threeDbGp.isNullOrBlank()
                            q.contains("magnetic") -> !row.antenna.zeroDbMagnetic.isNullOrBlank()
                            q.contains("whip") -> !row.antenna.whipAntenna.isNullOrBlank()
                            isAntennaSearch -> row.antenna.hasAny || !row.antennaHeightFeet.isNullOrBlank()
                            else -> false
                        }

                        matchesAntenna ||
                                row.equipmentCodes.any { norm(it).contains(q) } ||
                                row.aniRecords.any { norm(it.ani ?: "").contains(q) } ||
                                norm(row.location ?: "").contains(q) ||
                                norm(row.stMobSetNX3720 ?: "").contains(q) ||
                                norm(row.hhSetNX3220 ?: "").contains(q) ||
                                norm(row.distanceFromDcr ?: "").contains(q) ||
                                norm(row.antennaHeightFeet ?: "").contains(q) ||
                                norm(row.antenna.zeroDbGp ?: "").contains(q) ||
                                norm(row.antenna.threeDbGp ?: "").contains(q) ||
                                norm(row.antenna.zeroDbMagnetic ?: "").contains(q) ||
                                norm(row.antenna.whipAntenna ?: "").contains(q) ||
                                norm(row.remarks ?: "").contains(q)
                    }
                }
            }

            val aniOnly = if (mode == SearchMode.ANI || mode == SearchMode.ALL) {
                val linkedKeys = primary.map { "${it.slNo}|${it.pdfPage}" }.toSet()
                val list = mutableListOf<GplDeployment>()
                for (a in baseAniList) {
                    val aniMatch = norm(a.ani ?: "").contains(q)
                    val setMatch = norm(a.setNumber ?: "").contains(q)
                    if (!aniMatch && !setMatch) continue

                    val hasLinkedGpl = a.setNumber?.let { gplByCode.containsKey(norm(it)) } ?: false
                    if (hasLinkedGpl) continue

                    list.add(
                        GplDeployment(
                            slNo = a.slNo,
                            pdfPage = "ANI PDF p.${a.pdfPage ?: 1}",
                            location = null,
                            stMobSetNX3720 = null,
                            antenna = AntennaInfo(),
                            powerSupply = null,
                            battery12V = null,
                            tMast = null,
                            giPole = null,
                            pneumaticMast = null,
                            hhSetNX3220 = null,
                            suBattsCharger = null,
                            paSystem = null,
                            remarks = null,
                            equipmentCodes = listOfNotNull(a.setNumber),
                            aniRecords = listOf(a),
                            aniOnly = true,
                            recordId = "ani_only_${a.slNo}_${a.ani ?: ""}"
                        )
                    )
                }
                list.filterNot { linkedKeys.contains("${it.slNo}|${it.pdfPage}") }
            } else {
                emptyList()
            }

            primary + aniOnly
        }

        // Apply Category Filters
        return rawMatches.filter { item ->
            when (category) {
                FilterCategory.ALL -> true
                FilterCategory.THANA -> {
                    val loc = (item.location ?: "").uppercase()
                    loc.contains("THANA") || loc.contains("KOTWALI") || loc.contains("SO ") ||
                            loc.contains("CHOWKI") || loc.contains("SASNI") || loc.contains("SADABAD") ||
                            loc.contains("SIKANDRA") || loc.contains("CHANDPA") || loc.contains("HASAYAN") ||
                            loc.contains("SAHPAU") || loc.contains("MURSAN") || loc.contains("HATHRAS GATE")
                }
                FilterCategory.ANTENNA -> {
                    item.antenna.hasAny || !item.antennaHeightFeet.isNullOrBlank()
                }
                FilterCategory.OFFICERS -> {
                    val loc = (item.location ?: "").uppercase()
                    loc.contains("DM") || loc.contains("SP") || loc.contains("ASP") ||
                            loc.contains("CO ") || loc.contains("RESI") || loc.contains("OFFICE") ||
                            loc.contains("CHAMBER")
                }
                FilterCategory.MOBILES -> {
                    val loc = (item.location ?: "").uppercase()
                    loc.contains("MOB") || loc.contains("BOLERO") || loc.contains("INNOVA") ||
                            loc.contains("ESCORT") || loc.contains("VEHICLE") || loc.contains("PRV")
                }
                FilterCategory.BASE_MAST -> {
                    !item.tMast.isNullOrBlank() || !item.giPole.isNullOrBlank() || !item.pneumaticMast.isNullOrBlank()
                }
                FilterCategory.HANDHELD -> {
                    !item.hhSetNX3220.isNullOrBlank() || item.equipmentCodes.any { it.startsWith("C32") }
                }
                FilterCategory.BASE_SET -> {
                    !item.stMobSetNX3720.isNullOrBlank() || item.equipmentCodes.any { it.startsWith("C41") || it.startsWith("C42") }
                }
                FilterCategory.PA_SYSTEM -> {
                    !item.paSystem.isNullOrBlank()
                }
            }
        }
    }

    suspend fun saveRecentSearch(query: String, mode: SearchMode) = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext
        dao.deleteRecentSearch(query.trim(), mode.name)
        dao.insertSearch(RecentSearchEntity(query = query.trim(), mode = mode.name))
    }

    suspend fun clearRecentSearches() = withContext(Dispatchers.IO) {
        dao.clearRecentSearches()
    }

    suspend fun toggleBookmark(deployment: GplDeployment) = withContext(Dispatchers.IO) {
        val key = deployment.uniqueKey
        if (dao.isBookmarked(key)) {
            dao.deleteBookmark(key)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    recordKey = key,
                    location = deployment.location ?: "ANI Record",
                    slNo = deployment.slNo,
                    pdfPage = deployment.pdfPage,
                    setNumbers = deployment.equipmentCodes.joinToString(", "),
                    aniNumbers = deployment.aniRecords.mapNotNull { it.ani }.joinToString(", "),
                    note = ""
                )
            )
        }
    }

    suspend fun updateBookmarkNote(key: String, note: String) = withContext(Dispatchers.IO) {
        dao.updateNote(key, note)
    }

    suspend fun removeBookmark(key: String) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(key)
    }

    fun getDirectoryContacts(): List<DirectoryContact> {
        return listOf(
            DirectoryContact("Emergency Police", "Uttar Pradesh Emergency Control Room", "112", "Emergency Helplines", true, "🚨"),
            DirectoryContact("Women Helpline", "UP Police Women Powerline", "1090", "Emergency Helplines", true, "🛡️"),
            DirectoryContact("Cyber Crime", "National Cyber Crime Reporting Portal", "1930", "Emergency Helplines", true, "💻"),
            DirectoryContact("Child Helpline", "Child Protection Services", "1098", "Emergency Helplines", true, "🧒"),
            DirectoryContact("Fire Service", "Uttar Pradesh Fire Service", "101", "Emergency Helplines", true, "🚒"),
            DirectoryContact("Ambulance", "UP Medical Emergency Service", "108", "Emergency Helplines", true, "🚑"),

            DirectoryContact("Hathras Police Control Room", "District Telecommunication & Wireless Dispatch", "05662-232100", "Control Room", false, "📻"),
            DirectoryContact("Control Room In-charge", "Wireless Communication In-charge Hathras", "9454403756", "Control Room", false, "📡"),
            DirectoryContact("SP Hathras (CUG)", "Superintendent of Police Hathras", "9454400275", "Senior Officers", false, "⭐"),
            DirectoryContact("ASP Hathras (CUG)", "Additional Superintendent of Police", "9454401062", "Senior Officers", false, "⭐"),
            DirectoryContact("CO City Hathras", "Circle Officer City (Kotwali / Hathras Gate)", "9454401344", "Senior Officers", false, "👮"),
            DirectoryContact("CO Sadabad", "Circle Officer Sadabad / Sahpau / Chandpa", "9454401345", "Senior Officers", false, "👮"),
            DirectoryContact("CO Sikandra Rao", "Circle Officer Sikandra Rao / Hasayan", "9454401346", "Senior Officers", false, "👮"),

            DirectoryContact("Kotwali Hathras", "Police Station Kotwali City", "9454403741", "Thana", false, "🏢"),
            DirectoryContact("Thana Hathras Gate", "Police Station Hathras Gate", "9454403742", "Thana", false, "🏢"),
            DirectoryContact("Thana Sasni", "Police Station Sasni", "9454403743", "Thana", false, "🏢"),
            DirectoryContact("Thana Sadabad", "Police Station Sadabad", "9454403744", "Thana", false, "🏢"),
            DirectoryContact("Thana Sikandra Rao", "Police Station Sikandra Rao", "9454403745", "Thana", false, "🏢"),
            DirectoryContact("Thana Chandpa", "Police Station Chandpa", "9454403746", "Thana", false, "🏢"),
            DirectoryContact("Thana Hasayan", "Police Station Hasayan", "9454403747", "Thana", false, "🏢"),
            DirectoryContact("Thana Sahpau", "Police Station Sahpau", "9454403748", "Thana", false, "🏢"),
            DirectoryContact("Thana Mursan", "Police Station Mursan", "9454403749", "Thana", false, "🏢"),
            DirectoryContact("Police Lines Hathras", "Reserve Inspector (RI) Police Lines", "9454403750", "Control Room", false, "🏛️")
        )
    }

    fun getRadioGuideItems(): List<RadioCodeItem> {
        return listOf(
            RadioCodeItem("KENWOOD NX3720", "VHF/UHF Mobile & Base Station Digital Transceiver (512 CH, NXDN/FM)", "थाना/कार्यालय और पुलिस वाहनों में स्थापित मुख्य वायरलेस बेस सेट", "Hardware"),
            RadioCodeItem("KENWOOD NX3220", "VHF/UHF Handheld Walkie-Talkie Set with Li-ion Battery (NXDN/FM)", "अधिकारियों और गश्त कर्मियों के हाथ में रहने वाला पोर्टेबल वॉकी-टॉकी सेट", "Hardware"),
            RadioCodeItem("ANI (86XXXX)", "Automatic Number Identification — Radio Caller Identity code", "वायरलेस पर PTT दबाते ही कंट्रोल रूम स्क्रीन पर आने वाला वायरलेस कॉलर नंबर", "Protocol"),
            RadioCodeItem("0 dB GP Antenna", "0 dB Ground Plane Omni-directional Base Station Antenna", "थाने के बेस स्टेशन पर 360-डिग्री स्थानीय वायरलेस कवरेज हेतु प्रयुक्त एंटीना", "Antenna"),
            RadioCodeItem("3 dB GP Antenna", "3 dB High Gain Ground Plane Antenna for Extended Range", "लंबी दूरी की वायरलेस कनेक्टिविटी के लिए उच्च क्षमता वाला बेस एंटीना", "Antenna"),
            RadioCodeItem("0 dB Magnetic Antenna", "Magnetic Vehicle Roof Mount Antenna for NX3720", "पुलिस गश्ती वाहनों (PRV, Bolero, Innova) की छत पर लगा चुंबकीय एंटीना", "Antenna"),
            RadioCodeItem("Whip Antenna", "Flexible Rubber Duck Antenna on NX3220 Handheld", "वॉकी-टॉकी सेट पर लगा लचीला पोर्टेबल एंटीना", "Antenna"),
            RadioCodeItem("ROGER", "Message received and understood", "संदेश प्राप्त हुआ और समझ आ गया", "Procedure"),
            RadioCodeItem("WILCO", "Will comply with received orders", "आदेशानुसार तत्काल कार्रवाई की जाएगी", "Procedure"),
            RadioCodeItem("STAND BY", "Pause transmission, waiting for channel clearance", "प्रतीक्षा करें, चैनल खाली होने दें", "Procedure"),
            RadioCodeItem("SAY AGAIN", "Repeat last transmission", "अंतिम संदेश पुनः दोहराएं", "Procedure"),
            RadioCodeItem("CODE RED", "Immediate tactical emergency / high alert", "आपातकालीन स्थिति / तत्काल पुलिस बल की आवश्यकता", "Procedure"),
            RadioCodeItem("10-4", "Acknowledgement / OK / Affirmative", "संदेश स्वीकार किया / ठीक है", "Ten-Code"),
            RadioCodeItem("10-7", "Out of service / Wireless off the air", "सेट सेवा से बाहर / ड्यूटी समाप्त", "Ten-Code"),
            RadioCodeItem("10-8", "In service / Available for calls on air", "ड्यूटी पर सक्रिय / वायरलेस पर उपलब्ध", "Ten-Code"),
            RadioCodeItem("10-20", "Present Location of unit/vehicle", "वर्तमान स्थान / लोकेशन पूछी या बताई जा रही है", "Ten-Code"),
            RadioCodeItem("10-33", "Emergency traffic only — clear frequency", "आपातकालीन वायरलेस संदेश — केवल आवश्यक बात करें", "Ten-Code")
        )
    }

    private fun appendRemark(existing: String?, note: String): String {
        val base = existing?.trim().orEmpty()
        return if (base.isBlank()) note else "$base | $note"
    }

    private fun GplDeployment.toOverrideEntity(isCustom: Boolean): GplOverrideEntity {
        val eqJson = JSONArray().apply {
            equipmentCodes.forEach { put(it) }
        }.toString()

        val aniJson = JSONArray().apply {
            aniRecords.forEach { rec ->
                put(
                    JSONObject().apply {
                        put("slNo", rec.slNo)
                        if (rec.setNumber != null) put("setNumber", rec.setNumber)
                        if (rec.ani != null) put("ani", rec.ani)
                        if (rec.whereDeployed != null) put("whereDeployed", rec.whereDeployed)
                        if (rec.pdfPage != null) put("pdfPage", rec.pdfPage)
                        if (rec.source != null) put("source", rec.source)
                    }
                )
            }
        }.toString()

        return GplOverrideEntity(
            recordId = recordId,
            slNo = slNo,
            pdfPage = pdfPage,
            location = location,
            stMobSetNX3720 = stMobSetNX3720,
            zeroDbGp = antenna.zeroDbGp,
            threeDbGp = antenna.threeDbGp,
            zeroDbMagnetic = antenna.zeroDbMagnetic,
            whipAntenna = antenna.whipAntenna,
            powerSupply = powerSupply,
            battery12V = battery12V,
            tMast = tMast,
            giPole = giPole,
            pneumaticMast = pneumaticMast,
            hhSetNX3220 = hhSetNX3220,
            suBattsCharger = suBattsCharger,
            paSystem = paSystem,
            remarks = remarks,
            equipmentCodesJson = eqJson,
            aniRecordsJson = aniJson,
            distanceFromDcr = distanceFromDcr,
            antennaHeightFeet = antennaHeightFeet,
            isCustomRecord = isCustom,
            updatedBy = lastUpdatedBy ?: "",
            updatedAt = lastUpdatedAt ?: System.currentTimeMillis()
        )
    }

    private fun GplOverrideEntity.toDeployment(): GplDeployment {
        val codes = mutableListOf<String>()
        try {
            val arr = JSONArray(equipmentCodesJson)
            for (i in 0 until arr.length()) {
                val c = arr.optString(i, "").trim()
                if (c.isNotBlank()) codes.add(c)
            }
        } catch (_: Exception) {
        }

        val anis = mutableListOf<AniRecord>()
        try {
            val arr = JSONArray(aniRecordsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                anis.add(
                    AniRecord(
                        slNo = obj.optInt("slNo", i + 1),
                        setNumber = obj.optString("setNumber", "").takeIf { it.isNotBlank() && it != "null" },
                        ani = obj.optString("ani", "").takeIf { it.isNotBlank() && it != "null" },
                        whereDeployed = obj.optString("whereDeployed", "").takeIf { it.isNotBlank() && it != "null" },
                        pdfPage = obj.optInt("pdfPage", 0).takeIf { it > 0 },
                        source = obj.optString("source", "").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        } catch (_: Exception) {
        }

        return GplDeployment(
            slNo = slNo,
            pdfPage = pdfPage,
            location = location,
            stMobSetNX3720 = stMobSetNX3720,
            antenna = AntennaInfo(
                zeroDbGp = zeroDbGp,
                threeDbGp = threeDbGp,
                zeroDbMagnetic = zeroDbMagnetic,
                whipAntenna = whipAntenna
            ),
            powerSupply = powerSupply,
            battery12V = battery12V,
            tMast = tMast,
            giPole = giPole,
            pneumaticMast = pneumaticMast,
            hhSetNX3220 = hhSetNX3220,
            suBattsCharger = suBattsCharger,
            paSystem = paSystem,
            remarks = remarks,
            equipmentCodes = codes,
            aniRecords = anis,
            aniOnly = false,
            distanceFromDcr = distanceFromDcr,
            antennaHeightFeet = antennaHeightFeet,
            recordId = recordId,
            isModified = true,
            isCustomRecord = isCustomRecord,
            lastUpdatedBy = updatedBy.takeIf { it.isNotBlank() },
            lastUpdatedAt = updatedAt
        )
    }

    private fun norm(v: String?): String {
        return (v ?: "").uppercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()
    }
}
