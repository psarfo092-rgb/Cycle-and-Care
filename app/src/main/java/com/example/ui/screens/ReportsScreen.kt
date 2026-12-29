package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.IsoDate
import com.example.ui.MainUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.CycleColors

@Composable
fun ReportsScreen(
    state: MainUiState,
    onExportReport: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val report = state.insightsReport
    val summary = report.cycleSummary

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) onExportReport(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Cycle Insights",
            subtitle = "Real summaries from your saved device records",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Button(
                    onClick = {
                        exportLauncher.launch("cycle_and_care_report_${IsoDate.today().toIsoString()}.txt")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_report_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Personal Report (.txt)")
                }
            }

            if (summary.totalPeriodsRecorded == 0 && report.totalCheckIns == 0) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Assessment,
                        title = "No recorded data yet",
                        message = "Once you record periods or daily check-ins, Cycle & Care will display your real cycle history, symptom trends, mood patterns, and monthly summaries here."
                    )
                }
            } else {
                // Cycle Summary Card
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Recorded Cycle Metrics", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricBox("Periods", "${summary.totalPeriodsRecorded}", Modifier.weight(1f))
                            MetricBox(
                                "Avg Cycle",
                                summary.averageCycleLengthDays?.let { "${it}d" } ?: "—",
                                Modifier.weight(1f)
                            )
                            MetricBox(
                                "Avg Period",
                                summary.averagePeriodDurationDays?.let { "${it}d" } ?: "—",
                                Modifier.weight(1f)
                            )
                        }
                        if (summary.minCycleLengthDays != null && summary.maxCycleLengthDays != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Recorded cycle range: ${summary.minCycleLengthDays} to ${summary.maxCycleLengthDays} days (${summary.validCycleIntervals.size} valid intervals).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = summary.estimateExplanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (summary.hasSufficientDataForEstimate && summary.nextEstimatedStartDate != null) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CycleColors.EstimatedPeriodFill
                            ) {
                                Text(
                                    text = "ESTIMATED next start: ${summary.nextEstimatedStartDate.formatShort()} (not confirmed)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Check-In Energy & Discomfort Summary
                if (report.totalCheckIns > 0) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Wellbeing Averages (${report.totalCheckIns} check-ins)", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricBox(
                                    "Avg Energy",
                                    report.averageEnergyLevel?.let { "${"%.1f".format(it)} / 5" } ?: "—",
                                    Modifier.weight(1f)
                                )
                                MetricBox(
                                    "Avg Discomfort",
                                    report.averageDiscomfortLevel?.let { "${"%.1f".format(it)} / 5" } ?: "—",
                                    Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Horizontal Bar Chart: Valid Cycle Intervals
                if (summary.validCycleIntervals.isNotEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Cycle Length History (days)", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            val maxVal = (summary.validCycleIntervals.maxOrNull() ?: 35).coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.validCycleIntervals.forEachIndexed { idx, len ->
                                    HorizontalBarRow(
                                        label = "Cycle ${idx + 1}",
                                        valueLabel = "$len d",
                                        fraction = len.toFloat() / maxVal.toFloat(),
                                        barColor = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Recorded Symptoms Bar Chart
                if (report.symptomCounts.isNotEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Recorded Symptoms", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            val maxCount = report.symptomCounts.maxOf { it.second }.coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                report.symptomCounts.take(8).forEach { (name, count) ->
                                    HorizontalBarRow(
                                        label = name,
                                        valueLabel = "$count",
                                        fraction = count.toFloat() / maxCount.toFloat(),
                                        barColor = CycleColors.RecordedPeriodFill
                                    )
                                }
                            }
                        }
                    }
                }

                // Mood Patterns
                if (report.moodCounts.isNotEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Mood Patterns", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            val maxCount = report.moodCounts.maxOf { it.second }.coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                report.moodCounts.take(8).forEach { (mood, count) ->
                                    HorizontalBarRow(
                                        label = mood,
                                        valueLabel = "$count",
                                        fraction = count.toFloat() / maxCount.toFloat(),
                                        barColor = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }

                // Monthly Summaries
                if (report.monthlySummaries.isNotEmpty()) {
                    item {
                        Text(
                            text = "Monthly Summaries",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(report.monthlySummaries, key = { it.yearMonthKey }) { ms ->
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Text(ms.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Period days logged: ${ms.periodDaysLogged} • Check-ins: ${ms.checkInsLogged}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (ms.topMood != null || ms.topSymptom != null) {
                                Text(
                                    text = buildString {
                                        ms.topMood?.let { append("Most logged mood: $it") }
                                        if (ms.topMood != null && ms.topSymptom != null) append(" • ")
                                        ms.topSymptom?.let { append("Top symptom: $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            item {
                DisclaimerBanner(
                    text = "Missing records are never invented. Reports contain only your actual entries and clearly label any estimated dates. This summary is not a medical diagnosis."
                )
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HorizontalBarRow(
    label: String,
    valueLabel: String,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = barColor)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}
