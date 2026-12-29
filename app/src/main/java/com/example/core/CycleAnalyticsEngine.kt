package com.example.core

import com.example.data.db.CheckInWithSymptoms
import com.example.data.db.PeriodRecordEntity
import kotlin.math.roundToInt

/**
 * Evidence-based cycle analytics & cautious estimation engine.
 * Rules enforced:
 * - Never assumes a 28-day cycle.
 * - Never generates personalised estimates until at least 3 valid recorded period starts exist
 *   (yielding at least 2 valid cycle length intervals within 18..60 days).
 * - Always separates confirmed recorded days from estimated future windows.
 */
data class CycleSummary(
    val totalPeriodsRecorded: Int,
    val validCycleIntervals: List<Int>,
    val averageCycleLengthDays: Int?,
    val minCycleLengthDays: Int?,
    val maxCycleLengthDays: Int?,
    val completedPeriodDurations: List<Int>,
    val averagePeriodDurationDays: Int?,
    val latestPeriod: PeriodRecordEntity?,
    val isCurrentlyOngoing: Boolean,
    val currentCycleDay: Int?,
    val hasSufficientDataForEstimate: Boolean,
    val nextEstimatedStartDate: IsoDate?,
    val estimatedPeriodDates: Set<IsoDate>,
    val recordedPeriodDates: Set<IsoDate>,
    val checkInDates: Set<IsoDate>,
    val estimateExplanation: String
)

data class InsightsReport(
    val cycleSummary: CycleSummary,
    val symptomCounts: List<Pair<String, Int>>,
    val moodCounts: List<Pair<String, Int>>,
    val averageEnergyLevel: Double?,
    val averageDiscomfortLevel: Double?,
    val sleepCounts: List<Pair<String, Int>>,
    val monthlySummaries: List<MonthlySummary>,
    val totalCheckIns: Int
)

data class MonthlySummary(
    val yearMonthKey: String,
    val label: String,
    val periodDaysLogged: Int,
    val checkInsLogged: Int,
    val topMood: String?,
    val topSymptom: String?
)

object CycleAnalyticsEngine {

    const val MIN_STARTS_FOR_ESTIMATE = 3
    private const val MIN_VALID_CYCLE_DAYS = 18
    private const val MAX_VALID_CYCLE_DAYS = 60

    fun computeSummary(
        periods: List<PeriodRecordEntity>,
        checkIns: List<CheckInWithSymptoms>,
        today: IsoDate = IsoDate.today()
    ): CycleSummary {
        val sortedAsc = periods
            .mapNotNull { rec -> IsoDate.parse(rec.startDate)?.let { it to rec } }
            .sortedBy { it.first }

        val recordedDates = mutableSetOf<IsoDate>()
        val completedDurations = mutableListOf<Int>()

        for ((start, rec) in sortedAsc) {
            val end = rec.endDate?.let { IsoDate.parse(it) }
            if (end != null && end >= start) {
                val duration = (start.daysUntil(end) + 1).coerceAtMost(21)
                completedDurations.add(duration)
                var cursor = start
                while (cursor <= end) {
                    recordedDates.add(cursor)
                    cursor = cursor.plusDays(1)
                }
            } else {
                // Never auto-assign an end date! Only mark the recorded start date itself.
                recordedDates.add(start)
            }
        }

        val cycleIntervals = mutableListOf<Int>()
        for (i in 1 until sortedAsc.size) {
            val gap = sortedAsc[i - 1].first.daysUntil(sortedAsc[i].first)
            if (gap in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS) {
                cycleIntervals.add(gap)
            }
        }

        val latestPair = sortedAsc.lastOrNull()
        val latestRecord = latestPair?.second
        val latestStart = latestPair?.first
        val latestEnd = latestRecord?.endDate?.let { IsoDate.parse(it) }
        val isOngoing = latestStart != null && latestEnd == null && latestStart <= today

        val currentCycleDay = if (latestStart != null && latestStart <= today) {
            val days = latestStart.daysUntil(today) + 1
            if (days in 1..120) days else null
        } else null

        val avgCycle = if (cycleIntervals.size >= 2) {
            cycleIntervals.average().roundToInt()
        } else null

        val avgDuration = if (completedDurations.isNotEmpty()) {
            completedDurations.average().roundToInt().coerceIn(2, 10)
        } else null

        val canEstimate = sortedAsc.size >= MIN_STARTS_FOR_ESTIMATE && avgCycle != null && latestStart != null
        val estimatedDates = mutableSetOf<IsoDate>()
        var nextEstStart: IsoDate? = null

        val explanation = when {
            sortedAsc.isEmpty() ->
                "Record your periods over time to view your personal history. Cycle & Care never assumes a 28-day cycle."
            sortedAsc.size < MIN_STARTS_FOR_ESTIMATE ->
                "Personal estimates stay paused until at least $MIN_STARTS_FOR_ESTIMATE period start dates are recorded (${sortedAsc.size}/$MIN_STARTS_FOR_ESTIMATE logged)."
            cycleIntervals.size < 2 ->
                "At least 2 valid cycle gaps (18–60 days) are needed before showing estimated dates."
            else ->
                "Based on your ${cycleIntervals.size} recorded cycle intervals (average $avgCycle days). Estimates may change and are never a reliable method of preventing pregnancy."
        }

        if (canEstimate && avgCycle != null && latestStart != null) {
            var candidate = latestStart.plusDays(avgCycle)
            // Project gently forward once if today has moved past candidate without a new log yet
            var guard = 0
            while (candidate < today.minusDays(7) && guard < 3) {
                candidate = candidate.plusDays(avgCycle)
                guard++
            }
            nextEstStart = candidate
            val estLen = avgDuration ?: 0
            if (estLen > 0) {
                for (offset in 0 until estLen) {
                    val d = candidate.plusDays(offset)
                    if (d !in recordedDates) {
                        estimatedDates.add(d)
                    }
                }
            } else {
                // If user has not yet recorded end dates, mark only the estimated start day
                if (candidate !in recordedDates) {
                    estimatedDates.add(candidate)
                }
            }
        }

        val checkInDates = checkIns.mapNotNull { IsoDate.parse(it.checkIn.entryDate) }.toSet()

        return CycleSummary(
            totalPeriodsRecorded = sortedAsc.size,
            validCycleIntervals = cycleIntervals,
            averageCycleLengthDays = avgCycle,
            minCycleLengthDays = cycleIntervals.minOrNull(),
            maxCycleLengthDays = cycleIntervals.maxOrNull(),
            completedPeriodDurations = completedDurations,
            averagePeriodDurationDays = avgDuration,
            latestPeriod = latestRecord,
            isCurrentlyOngoing = isOngoing,
            currentCycleDay = currentCycleDay,
            hasSufficientDataForEstimate = canEstimate,
            nextEstimatedStartDate = nextEstStart,
            estimatedPeriodDates = estimatedDates,
            recordedPeriodDates = recordedDates,
            checkInDates = checkInDates,
            estimateExplanation = explanation
        )
    }

    fun computeInsights(
        periods: List<PeriodRecordEntity>,
        checkIns: List<CheckInWithSymptoms>,
        today: IsoDate = IsoDate.today()
    ): InsightsReport {
        val summary = computeSummary(periods, checkIns, today)

        val symptomMap = mutableMapOf<String, Int>()
        val moodMap = mutableMapOf<String, Int>()
        val sleepMap = mutableMapOf<String, Int>()
        val monthlyCheckIns = mutableMapOf<String, MutableList<CheckInWithSymptoms>>()

        for (item in checkIns) {
            val mood = item.checkIn.mood.trim()
            if (mood.isNotEmpty()) moodMap[mood] = (moodMap[mood] ?: 0) + 1
            val sleep = item.checkIn.sleepQuality.trim()
            if (sleep.isNotEmpty()) sleepMap[sleep] = (sleepMap[sleep] ?: 0) + 1
            for (sym in item.symptoms) {
                val s = sym.symptomName.trim()
                if (s.isNotEmpty()) symptomMap[s] = (symptomMap[s] ?: 0) + 1
            }
            val ym = IsoDate.parse(item.checkIn.entryDate)?.toYearMonthKey()
            if (ym != null) {
                monthlyCheckIns.getOrPut(ym) { mutableListOf() }.add(item)
            }
        }

        val monthlyPeriodDays = mutableMapOf<String, Int>()
        for (d in summary.recordedPeriodDates) {
            val ym = d.toYearMonthKey()
            monthlyPeriodDays[ym] = (monthlyPeriodDays[ym] ?: 0) + 1
        }

        val allMonths = (monthlyCheckIns.keys + monthlyPeriodDays.keys).toSortedSet(compareByDescending { it })
        val monthlySummaries = allMonths.map { ym ->
            val items = monthlyCheckIns[ym].orEmpty()
            val topMood = items.groupingBy { it.checkIn.mood }
                .eachCount().maxByOrNull { it.value }?.key?.takeIf { it.isNotBlank() }
            val topSym = items.flatMap { it.symptomNames }
                .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            val parts = ym.split("-")
            val label = if (parts.size == 2) {
                "${IsoDate.monthShortName(parts[1].toIntOrNull() ?: 1)} ${parts[0]}"
            } else ym
            MonthlySummary(
                yearMonthKey = ym,
                label = label,
                periodDaysLogged = monthlyPeriodDays[ym] ?: 0,
                checkInsLogged = items.size,
                topMood = topMood,
                topSymptom = topSym
            )
        }

        val avgEnergy = if (checkIns.isNotEmpty()) checkIns.map { it.checkIn.energyLevel }.average() else null
        val avgDiscomfort = if (checkIns.isNotEmpty()) checkIns.map { it.checkIn.discomfortLevel }.average() else null

        return InsightsReport(
            cycleSummary = summary,
            symptomCounts = symptomMap.entries.sortedByDescending { it.value }.map { it.key to it.value },
            moodCounts = moodMap.entries.sortedByDescending { it.value }.map { it.key to it.value },
            averageEnergyLevel = avgEnergy,
            averageDiscomfortLevel = avgDiscomfort,
            sleepCounts = sleepMap.entries.sortedByDescending { it.value }.map { it.key to it.value },
            monthlySummaries = monthlySummaries,
            totalCheckIns = checkIns.size
        )
    }

    fun validatePeriodDates(
        startDate: IsoDate,
        endDate: IsoDate?,
        today: IsoDate = IsoDate.today()
    ): Result<Unit> {
        if (startDate > today) {
            return Result.failure(IllegalArgumentException("Future dates are not allowed for actual period start dates."))
        }
        if (endDate != null) {
            if (endDate > today) {
                return Result.failure(IllegalArgumentException("Future dates are not allowed for actual period end dates."))
            }
            if (endDate < startDate) {
                return Result.failure(IllegalArgumentException("End date cannot be before the start date."))
            }
        }
        return Result.success(Unit)
    }
}
