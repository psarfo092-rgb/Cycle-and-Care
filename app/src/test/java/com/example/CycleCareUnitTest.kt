package com.example

import com.example.core.CycleAnalyticsEngine
import com.example.core.DocumentService
import com.example.core.IsoDate
import com.example.data.db.CheckInWithSymptoms
import com.example.data.db.DailyCheckInEntity
import com.example.data.db.PeriodRecordEntity
import com.example.data.db.CheckInSymptomEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CycleCareUnitTest {

    @Test
    fun isoDateRoundTripAndArithmetic() {
        val d = IsoDate(2026, 2, 28)
        assertEquals("2026-02-28", d.toIsoString())
        assertEquals(IsoDate(2026, 3, 1), d.plusDays(1))
        assertEquals(1, d.daysUntil(IsoDate(2026, 3, 1)))
        assertEquals(IsoDate(2024, 2, 29), IsoDate(2024, 2, 28).plusDays(1))
        assertEquals(d, IsoDate.parse("2026-02-28"))
        assertNull(IsoDate.parse("2026-02-30"))
    }

    @Test
    fun futurePeriodDatesAndReversedRangeRejected() {
        val today = IsoDate(2026, 12, 29)
        assertTrue(CycleAnalyticsEngine.validatePeriodDates(today.plusDays(1), null, today).isFailure)
        assertTrue(CycleAnalyticsEngine.validatePeriodDates(today.minusDays(2), today.plusDays(1), today).isFailure)
        assertTrue(CycleAnalyticsEngine.validatePeriodDates(today.minusDays(2), today.minusDays(5), today).isFailure)
        assertTrue(CycleAnalyticsEngine.validatePeriodDates(today.minusDays(5), today.minusDays(2), today).isSuccess)
    }

    @Test
    fun noPredictionsWithoutThreeValidStartsAndNeverAssumes28() {
        val today = IsoDate(2026, 12, 29)
        val twoPeriods = listOf(
            PeriodRecordEntity(startDate = "2026-11-01", endDate = "2026-11-05"),
            PeriodRecordEntity(startDate = "2026-12-03", endDate = "2026-12-07")
        )
        val summary = CycleAnalyticsEngine.computeSummary(twoPeriods, emptyList(), today)
        assertFalse(summary.hasSufficientDataForEstimate)
        assertNull(summary.averageCycleLengthDays)
        assertNull(summary.nextEstimatedStartDate)
        assertTrue(summary.estimatedPeriodDates.isEmpty())
    }

    @Test
    fun predictsUsingRealPersonalAverageNot28Days() {
        val today = IsoDate(2026, 12, 29)
        val periods = listOf(
            PeriodRecordEntity(startDate = "2026-09-01", endDate = "2026-09-04"), // 4 days
            PeriodRecordEntity(startDate = "2026-10-05", endDate = "2026-10-08"), // 34 day gap
            PeriodRecordEntity(startDate = "2026-11-06", endDate = "2026-11-09"), // 32 day gap
            PeriodRecordEntity(startDate = "2026-12-09", endDate = "2026-12-12")  // 33 day gap -> avg 33
        )
        val summary = CycleAnalyticsEngine.computeSummary(periods, emptyList(), today)
        assertTrue(summary.hasSufficientDataForEstimate)
        assertEquals(33, summary.averageCycleLengthDays)
        assertEquals(4, summary.averagePeriodDurationDays)
        assertEquals(IsoDate(2027, 1, 11), summary.nextEstimatedStartDate)
        assertTrue(summary.recordedPeriodDates.contains(IsoDate(2026, 12, 9)))
        assertTrue(summary.estimatedPeriodDates.contains(IsoDate(2027, 1, 11)))
        assertFalse(summary.estimatedPeriodDates.any { it in summary.recordedPeriodDates })
    }

    @Test
    fun ongoingPeriodNeverAutoAssignsEndDate() {
        val today = IsoDate(2026, 12, 29)
        val ongoing = listOf(PeriodRecordEntity(startDate = "2026-12-27", endDate = null))
        val summary = CycleAnalyticsEngine.computeSummary(ongoing, emptyList(), today)
        assertTrue(summary.isCurrentlyOngoing)
        assertEquals(setOf(IsoDate(2026, 12, 27)), summary.recordedPeriodDates)
    }

    @Test
    fun insightsAggregateOnlyRealCheckIns() {
        val checkIns = listOf(
            CheckInWithSymptoms(
                checkIn = DailyCheckInEntity(
                    id = "c1", entryDate = "2026-12-20", mood = "Calm", energyLevel = 4,
                    wellbeing = "Good", discomfortLevel = 1, sleepQuality = "Restful"
                ),
                symptoms = listOf(CheckInSymptomEntity(checkInId = "c1", symptomName = "Cramps"))
            ),
            CheckInWithSymptoms(
                checkIn = DailyCheckInEntity(
                    id = "c2", entryDate = "2026-12-21", mood = "Calm", energyLevel = 2,
                    wellbeing = "Okay", discomfortLevel = 3, sleepQuality = "Poor"
                ),
                symptoms = listOf(CheckInSymptomEntity(checkInId = "c2", symptomName = "Cramps"))
            )
        )
        val report = CycleAnalyticsEngine.computeInsights(emptyList(), checkIns, IsoDate(2026, 12, 29))
        assertEquals(2, report.totalCheckIns)
        assertEquals(3.0, report.averageEnergyLevel!!, 0.01)
        assertEquals("Cramps" to 2, report.symptomCounts.first())
        assertEquals("Calm" to 2, report.moodCounts.first())
    }

    @Test
    fun documentSanitizerBlocksTraversal() {
        val clean = DocumentService.sanitizeFileName("../../evil/guide final?.pdf")
        assertFalse(clean.contains(".."))
        assertFalse(clean.contains("/"))
        val base = File("/tmp/cc_docs")
        val inside = File(base, clean)
        val outside = File(base, "../secret.txt")
        assertTrue(DocumentService.isWithinDir(inside, base))
        assertFalse(DocumentService.isWithinDir(outside, base))
        assertNotNull(DocumentService.guessMimeType("pdf"))
    }
}
