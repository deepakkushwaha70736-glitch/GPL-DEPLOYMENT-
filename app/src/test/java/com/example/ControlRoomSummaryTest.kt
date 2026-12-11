package com.example

import com.example.data.model.MODULES
import com.example.data.model.decodeWebViewJsString
import com.example.data.model.parseEmergencySummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ControlRoomSummaryTest {

    @Test
    fun `modules list defines all three control room HTML files`() {
        assertEquals(3, MODULES.size)
        assertEquals("emergency-control-checklist.html", MODULES[0].file)
        assertEquals("breakdown-management.html", MODULES[1].file)
        assertEquals("physical-verification.html", MODULES[2].file)
        assertTrue(MODULES[0].hasEmergencySummary)
    }

    @Test
    fun `parseEmergencySummary calculates active delayed and today counts accurately`() {
        val nowMs = 1_700_000_000_000L
        val startOfTodayMs = nowMs - 4 * 60 * 60 * 1000L // 4 hours ago
        val min = 60_000L

        val json = """
            {
              "list": [
                {
                  "id": 1,
                  "pri": "high",
                  "created": ${nowMs - 20 * min},
                  "closed": null,
                  "items": [{"t": "Step 1", "at": 0}]
                },
                {
                  "id": 2,
                  "pri": "med",
                  "created": ${nowMs - 25 * min},
                  "closed": null,
                  "items": [{"t": "Step 1", "at": 0}]
                },
                {
                  "id": 3,
                  "pri": "low",
                  "created": ${nowMs - 70 * min},
                  "closed": null,
                  "items": [{"t": "Step 1", "at": ${nowMs - 10 * min}}]
                },
                {
                  "id": 4,
                  "pri": "low",
                  "created": ${startOfTodayMs - 10 * min},
                  "closed": null,
                  "items": [{"t": "Step 1", "at": 0}]
                },
                {
                  "id": 5,
                  "pri": "high",
                  "created": ${nowMs - 40 * min},
                  "closed": ${nowMs - 10 * min},
                  "items": [{"t": "Step 1", "at": ${nowMs - 20 * min}}]
                }
              ]
            }
        """.trimIndent()

        val summary = parseEmergencySummary(json, nowMs = nowMs, startOfTodayMs = startOfTodayMs)

        // Active: id 1, 2, 3, 4 (id 5 is closed)
        assertEquals(4, summary.activeCount)
        // Delayed: id 1 (high 20>15, pending) + id 4 (low >60, pending).
        // id 2 is med 25<=30 (not delayed); id 3 has all checklist items done (not delayed); id 5 is closed.
        assertEquals(2, summary.delayedCount)
        // Today: id 1, 2, 3, 5 (id 4 created before startOfTodayMs)
        assertEquals(4, summary.todayCount)
        assertTrue(summary.isLoaded)
    }

    @Test
    fun `decodeWebViewJsString unquotes JSON string returned by evaluateJavascript`() {
        assertNull(decodeWebViewJsString("null"))
        assertNull(decodeWebViewJsString(null))
        val encoded = "\"{\\\"list\\\":[{\\\"id\\\":1}]}\""
        assertEquals("{\"list\":[{\"id\":1}]}", decodeWebViewJsString(encoded))
    }
}
