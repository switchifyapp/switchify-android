package com.enaboapps.switchify.service.stats

import com.enaboapps.switchify.service.stats.models.ActivitySummary
import com.enaboapps.switchify.service.stats.models.DailyActivity
import com.enaboapps.switchify.service.stats.models.summarize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivitySummaryTest {
    @Test
    fun emptyActivityHasNoSummary() {
        assertNull(emptyList<DailyActivity>().summarize())
    }

    @Test
    fun summaryCountsDaysTotalsAndBusiestDay() {
        val busiest = DailyActivity(date = "2026-12-02", switchPresses = 7, menuOpens = 5)
        val activity = listOf(
            DailyActivity(date = "2026-12-01", switchPresses = 3, menuOpens = 1),
            busiest,
            DailyActivity(date = "2026-12-03", switchPresses = 0, menuOpens = 0)
        )

        assertEquals(
            ActivitySummary(dayCount = 3, totalActions = 16, busiestDay = busiest),
            activity.summarize()
        )
    }

    @Test
    fun firstDayWinsWhenBusiestDaysTie() {
        val first = DailyActivity(date = "2026-12-01", switchPresses = 2, menuOpens = 0)
        val activity = listOf(first, DailyActivity(date = "2026-12-02", switchPresses = 1, menuOpens = 1))

        assertEquals(first, activity.summarize()?.busiestDay)
    }
}
