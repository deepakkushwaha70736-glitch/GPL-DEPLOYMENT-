package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Calendar

data class ControlRoomModule(
    val id: String,
    val code: String,
    val title: String,
    val englishTitle: String,
    val desc: String,
    val file: String,
    val hasEmergencySummary: Boolean = false
)

/**
 * Extensible registry of standalone HTML modules hosted verbatim under assets/modules/.
 * To add a new module, place the HTML file in app/src/main/assets/modules/ and add an entry here.
 */
val MODULES: List<ControlRoomModule> = listOf(
    ControlRoomModule(
        id = "emergency",
        code = "मॉड्यूल 01",
        title = "आपातकालीन नियंत्रण एवं चेकलिस्ट प्रणाली",
        englishTitle = "Emergency Check List",
        desc = "आपात घटनाओं की प्रविष्टि, चेकलिस्ट ट्रैकिंग, त्वरित कॉल एवं रिपोर्ट प्रबंधन",
        file = "emergency-control-checklist.html",
        hasEmergencySummary = true
    ),
    ControlRoomModule(
        id = "breakdown",
        code = "मॉड्यूल 02",
        title = "उपकरण ब्रेकडाउन प्रबंधन प्रणाली",
        englishTitle = "Breakdown Registration",
        desc = "वायरलेस उपकरण ब्रेकडाउन विवरण, मरम्मत रजिस्टर, PTF/BLR एवं डिजिटल हस्ताक्षर",
        file = "breakdown-management.html"
    ),
    ControlRoomModule(
        id = "verification",
        code = "मॉड्यूल 03",
        title = "भौतिक सत्यापन एवं चालान रजिस्टर",
        englishTitle = "Physical Verification",
        desc = "जिला नियंत्रण कक्ष उपकरण सत्यापन, चालान इतिहास, मास्टर रजिस्टर एवं PDF रिपोर्ट",
        file = "physical-verification.html"
    )
)

data class EmergencySummary(
    val activeCount: Int = 0,
    val delayedCount: Int = 0,
    val todayCount: Int = 0,
    val isLoaded: Boolean = false,
    val lastUpdatedMs: Long = 0L
)

data class PortalLiveStats(
    val emergency: EmergencySummary = EmergencySummary(),
    val verifiedCount: Int = 0,
    val breakdownCount: Int = 0,
    val isLoaded: Boolean = false
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

private const val SLA_HIGH_MINUTES = 15.0
private const val SLA_MED_MINUTES = 30.0
private const val SLA_LOW_MINUTES = 60.0

fun computeStartOfTodayMs(nowMs: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

/**
 * Decodes the JSON-encoded string returned by WebView.evaluateJavascript(...).
 */
fun decodeWebViewJsString(jsResult: String?): String? {
    if (jsResult.isNullOrBlank() || jsResult == "null" || jsResult == "undefined") {
        return null
    }
    return try {
        val parsed = JSONTokener(jsResult).nextValue()
        when (parsed) {
            is String -> parsed
            else -> jsResult
        }
    } catch (_: Exception) {
        jsResult
    }
}

private fun countJsonArrayItems(rawJson: String?): Int {
    if (rawJson.isNullOrBlank() || rawJson == "null") return 0
    return try {
        JSONArray(rawJson).length()
    } catch (_: Exception) {
        0
    }
}

/**
 * Parses combined localStorage snapshot returned from _bridge.html across all 3 HTML modules.
 */
fun parsePortalLiveStats(
    rawCombinedJson: String?,
    nowMs: Long = System.currentTimeMillis(),
    startOfTodayMs: Long = computeStartOfTodayMs(nowMs)
): PortalLiveStats {
    if (rawCombinedJson.isNullOrBlank()) {
        return PortalLiveStats(
            emergency = parseEmergencySummary(null, nowMs, startOfTodayMs),
            isLoaded = true
        )
    }
    return try {
        val obj = JSONObject(rawCombinedJson)
        val eccRaw = if (obj.isNull("ecc")) null else obj.optString("ecc", null)
        val breakdownRaw = if (obj.isNull("breakdown")) null else obj.optString("breakdown", null)
        val challansRaw = if (obj.isNull("challans")) null else obj.optString("challans", null)
        val masterRaw = if (obj.isNull("master")) null else obj.optString("master", null)

        val emergency = parseEmergencySummary(eccRaw, nowMs, startOfTodayMs)
        val breakdownCount = countJsonArrayItems(breakdownRaw)
        val challanCount = countJsonArrayItems(challansRaw)
        val masterCount = countJsonArrayItems(masterRaw)

        PortalLiveStats(
            emergency = emergency,
            verifiedCount = if (challanCount > 0) challanCount else masterCount,
            breakdownCount = breakdownCount,
            isLoaded = true
        )
    } catch (_: Exception) {
        PortalLiveStats(
            emergency = parseEmergencySummary(null, nowMs, startOfTodayMs),
            isLoaded = true
        )
    }
}

/**
 * Parses the localStorage "ecc_v2" JSON payload (S.list) to compute live Emergency Control metrics:
 * - activeCount: entries where closed is null/false/0
 * - delayedCount: active entries whose elapsed time since created exceeds SLA
 *   (high: 15 min, med: 30 min, low: 60 min) and whose checklist is not yet 100% completed
 * - todayCount: entries created on or after today's midnight
 */
fun parseEmergencySummary(
    rawJson: String?,
    nowMs: Long = System.currentTimeMillis(),
    startOfTodayMs: Long = computeStartOfTodayMs(nowMs)
): EmergencySummary {
    if (rawJson.isNullOrBlank()) {
        return EmergencySummary(
            activeCount = 0,
            delayedCount = 0,
            todayCount = 0,
            isLoaded = true,
            lastUpdatedMs = nowMs
        )
    }

    return try {
        val root = JSONObject(rawJson)
        val list = root.optJSONArray("list") ?: return EmergencySummary(
            isLoaded = true,
            lastUpdatedMs = nowMs
        )

        var active = 0
        var delayed = 0
        var today = 0

        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val created = item.optLong("created", 0L)
            val closedVal = item.opt("closed")
            val isClosed = when (closedVal) {
                null, JSONObject.NULL -> false
                is Boolean -> closedVal
                is Number -> closedVal.toLong() > 0L
                is String -> closedVal.isNotBlank() && closedVal != "0" && closedVal != "false"
                else -> false
            }

            if (created >= startOfTodayMs) {
                today++
            }

            if (!isClosed) {
                active++

                val slaMinutes = when (item.optString("pri", "med").lowercase()) {
                    "high" -> SLA_HIGH_MINUTES
                    "low" -> SLA_LOW_MINUTES
                    else -> SLA_MED_MINUTES
                }

                val hasPendingItems = if (item.has("items")) {
                    val itemsArr = item.optJSONArray("items")
                    if (itemsArr == null || itemsArr.length() == 0) {
                        true
                    } else {
                        var doneCount = 0
                        for (j in 0 until itemsArr.length()) {
                            val checkItem = itemsArr.optJSONObject(j) ?: continue
                            val atVal = checkItem.opt("at")
                            val isDone = when (atVal) {
                                null, JSONObject.NULL -> false
                                is Boolean -> atVal
                                is Number -> atVal.toLong() > 0L
                                is String -> atVal.isNotBlank() && atVal != "0" && atVal != "false"
                                else -> false
                            }
                            if (isDone) doneCount++
                        }
                        doneCount < itemsArr.length()
                    }
                } else {
                    true
                }

                if (created > 0L && hasPendingItems) {
                    val elapsedMinutes = (nowMs - created) / 60_000.0
                    if (elapsedMinutes > slaMinutes) {
                        delayed++
                    }
                }
            }
        }

        EmergencySummary(
            activeCount = active,
            delayedCount = delayed,
            todayCount = today,
            isLoaded = true,
            lastUpdatedMs = nowMs
        )
    } catch (_: Exception) {
        EmergencySummary(
            activeCount = 0,
            delayedCount = 0,
            todayCount = 0,
            isLoaded = true,
            lastUpdatedMs = nowMs
        )
    }
}
