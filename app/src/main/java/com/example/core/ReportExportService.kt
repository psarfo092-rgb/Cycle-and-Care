package com.example.core

import android.content.Context
import android.net.Uri
import com.example.data.db.CheckInWithSymptoms
import com.example.data.db.PeriodRecordEntity
import java.io.OutputStreamWriter

/**
 * Exports genuine user-recorded cycle insights & history into a clean offline text report.
 */
class ReportExportService(private val context: Context) {

    fun exportReportToUri(
        destinationUri: Uri,
        report: InsightsReport,
        periods: List<PeriodRecordEntity>,
        checkIns: List<CheckInWithSymptoms>
    ): Result<Unit> = runCatching {
        val text = buildReportText(report, periods, checkIns)
        context.contentResolver.openOutputStream(destinationUri)?.use { os ->
            OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                writer.write(text)
            }
        } ?: throw IllegalStateException("Could not open export file location.")
    }

    fun buildReportText(
        report: InsightsReport,
        periods: List<PeriodRecordEntity>,
        checkIns: List<CheckInWithSymptoms>
    ): String {
        val sb = StringBuilder()
        val s = report.cycleSummary
        sb.appendLine("CYCLE & CARE — PERSONAL HEALTH REPORT")
        sb.appendLine("Understand Your Cycle. Care for You.")
        sb.appendLine("Generated: ${IsoDate.today().formatFull()}")
        sb.appendLine("=".repeat(48))
        sb.appendLine()
        sb.appendLine("IMPORTANT NOTICE")
        sb.appendLine("This report contains only information recorded on this device.")
        sb.appendLine("It does not diagnose medical conditions. Cycle estimates are")
        sb.appendLine("never a reliable method of preventing pregnancy.")
        sb.appendLine()
        sb.appendLine("CYCLE SUMMARY (RECORDED DATA)")
        sb.appendLine("Periods recorded: ${s.totalPeriodsRecorded}")
        sb.appendLine("Average cycle length: ${s.averageCycleLengthDays?.let { "$it days" } ?: "Not enough valid history yet"}")
        sb.appendLine("Cycle range: ${if (s.minCycleLengthDays != null && s.maxCycleLengthDays != null) "${s.minCycleLengthDays}–${s.maxCycleLengthDays} days" else "—"}")
        sb.appendLine("Average period duration: ${s.averagePeriodDurationDays?.let { "$it days" } ?: "No completed end dates yet"}")
        sb.appendLine("Estimate status: ${s.estimateExplanation}")
        if (s.hasSufficientDataForEstimate && s.nextEstimatedStartDate != null) {
            sb.appendLine("ESTIMATED next start (not confirmed): ${s.nextEstimatedStartDate.formatShort()}")
        }
        sb.appendLine()
        sb.appendLine("PERIOD HISTORY")
        if (periods.isEmpty()) {
            sb.appendLine("No period records saved.")
        } else {
            periods.sortedByDescending { it.startDate }.forEach { p ->
                val endLabel = p.endDate ?: "End date not recorded"
                val flow = if (p.flowIntensity.isNotBlank()) " | Flow: ${p.flowIntensity}" else ""
                sb.appendLine("- Start: ${p.startDate} | End: $endLabel$flow")
                if (p.notes.isNotBlank()) sb.appendLine("  Notes: ${p.notes}")
            }
        }
        sb.appendLine()
        sb.appendLine("DAILY CHECK-IN SUMMARY (${report.totalCheckIns} entries)")
        report.averageEnergyLevel?.let { sb.appendLine("Average energy (1-5): ${"%.1f".format(it)}") }
        report.averageDiscomfortLevel?.let { sb.appendLine("Average discomfort (0-5): ${"%.1f".format(it)}") }
        if (report.symptomCounts.isNotEmpty()) {
            sb.appendLine("Top symptoms: " + report.symptomCounts.take(6).joinToString { "${it.first} (${it.second})" })
        }
        if (report.moodCounts.isNotEmpty()) {
            sb.appendLine("Mood patterns: " + report.moodCounts.take(6).joinToString { "${it.first} (${it.second})" })
        }
        sb.appendLine()
        sb.appendLine("RECENT CHECK-IN ENTRIES")
        checkIns.take(20).forEach { item ->
            val c = item.checkIn
            val syms = if (item.symptomNames.isNotEmpty()) item.symptomNames.joinToString() else "None"
            sb.appendLine("- ${c.entryDate} | Mood: ${c.mood} | Energy: ${c.energyLevel}/5 | Wellbeing: ${c.wellbeing} | Sleep: ${c.sleepQuality}")
            sb.appendLine("  Symptoms: $syms | Discomfort: ${c.discomfortLevel}/5")
            if (c.observations.isNotBlank()) sb.appendLine("  Observations: ${c.observations}")
            if (c.notes.isNotBlank()) sb.appendLine("  Notes: ${c.notes}")
        }
        return sb.toString()
    }
}
