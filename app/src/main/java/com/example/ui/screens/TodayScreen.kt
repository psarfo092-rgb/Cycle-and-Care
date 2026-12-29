package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.IsoDate
import com.example.ui.MainUiState
import com.example.ui.components.BundledArtwork
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.SoftCard
import com.example.ui.theme.CycleColors

@Composable
fun TodayDashboardScreen(
    state: MainUiState,
    onRecordPeriod: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHealthCentre: () -> Unit,
    onOpenFirstPeriod: () -> Unit,
    onOpenWellness: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val today = IsoDate.today()
    val summary = state.cycleSummary
    val todayCheckIn = state.checkIns.firstOrNull { it.checkIn.entryDate == today.toIsoString() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Hero Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 2.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    BundledArtwork(
                        drawableResId = R.drawable.img_dashboard_hero,
                        contentDescription = "Cycle & Care soft botanical banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.50f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BundledArtwork(
                                drawableResId = R.drawable.ic_cycle_care_emblem,
                                contentDescription = "Cycle & Care logo",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column {
                                Text(
                                    text = "Cycle & Care",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Understand Your Cycle. Care for You.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        val greeting = if (state.displayName.isNotBlank()) {
                            "Welcome back, ${state.displayName}"
                        } else {
                            "Welcome to your private space"
                        }
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = today.formatFull(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Cycle Status Card (Real Data Only — zero fabricated predictions)
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Cycle Overview",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (summary.isCurrentlyOngoing) CycleColors.RecordedPeriodSoft
                        else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = when {
                                summary.isCurrentlyOngoing -> "Ongoing"
                                summary.currentCycleDay != null -> "Day ${summary.currentCycleDay}"
                                else -> "No data yet"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (summary.isCurrentlyOngoing) CycleColors.RecordedPeriodFill
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                when {
                    summary.totalPeriodsRecorded == 0 -> {
                        Text(
                            text = "No periods recorded yet. Start logging your actual start date whenever you are ready—we never assume a 28-day cycle or invent dates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    summary.isCurrentlyOngoing && summary.latestPeriod != null -> {
                        val start = IsoDate.parse(summary.latestPeriod.startDate)
                        Text(
                            text = "Period started on ${start?.formatShort() ?: summary.latestPeriod.startDate}. End date is not yet recorded—update it separately when your period ends.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CycleMetricTile(
                                label = "Logged",
                                value = "${summary.totalPeriodsRecorded} ${if (summary.totalPeriodsRecorded == 1) "period" else "periods"}",
                                modifier = Modifier.weight(1f)
                            )
                            CycleMetricTile(
                                label = "Avg Cycle",
                                value = summary.averageCycleLengthDays?.let { "$it days" } ?: "Pending",
                                modifier = Modifier.weight(1f)
                            )
                            CycleMetricTile(
                                label = "Avg Period",
                                value = summary.averagePeriodDurationDays?.let { "$it days" } ?: "Pending",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (summary.hasSufficientDataForEstimate && summary.nextEstimatedStartDate != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CycleColors.EstimatedPeriodFill
                            ) {
                                Text(
                                    text = "Estimated next start: ${summary.nextEstimatedStartDate.formatShort()} (estimate only, not confirmed).",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            Text(
                                text = summary.estimateExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRecordPeriod,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_record_period_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Period", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenCheckIn,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_checkin_btn"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (todayCheckIn != null) "Update Check-In" else "Daily Check-In",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Quick Status for Today's Check-In
        if (todayCheckIn != null) {
            item {
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f),
                    onClick = onOpenCheckIn
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's check-in recorded",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Mood: ${todayCheckIn.checkIn.mood} • Energy: ${todayCheckIn.checkIn.energyLevel}/5 • Sleep: ${todayCheckIn.checkIn.sleepQuality}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.EditCalendar,
                            contentDescription = "Edit today's check-in",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // Quick Access Grid
        item {
            Text(
                text = "Explore Cycle & Care",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardTile(
                        title = "Cycle Calendar",
                        subtitle = "Recorded & estimated dates",
                        icon = Icons.Filled.CalendarMonth,
                        container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        accent = MaterialTheme.colorScheme.primary,
                        tag = "tile_calendar",
                        onClick = onOpenCalendar,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardTile(
                        title = "Health Centre",
                        subtitle = "Trusted education",
                        icon = Icons.Filled.LocalHospital,
                        container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        accent = MaterialTheme.colorScheme.secondary,
                        tag = "tile_health",
                        onClick = onOpenHealthCentre,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardTile(
                        title = "My First Period",
                        subtitle = "Friendly beginner guide",
                        icon = Icons.Filled.ChildCare,
                        container = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.70f),
                        accent = MaterialTheme.colorScheme.tertiary,
                        tag = "tile_first_period",
                        onClick = onOpenFirstPeriod,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardTile(
                        title = "Wellness",
                        subtitle = "Rest, movement & calm",
                        icon = Icons.Filled.SelfImprovement,
                        container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f),
                        accent = MaterialTheme.colorScheme.secondary,
                        tag = "tile_wellness",
                        onClick = onOpenWellness,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardTile(
                        title = "Health Library",
                        subtitle = "Offline guides & PDFs",
                        icon = Icons.Filled.MenuBook,
                        container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                        accent = MaterialTheme.colorScheme.primary,
                        tag = "tile_library",
                        onClick = onOpenLibrary,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardTile(
                        title = "Personal Reports",
                        subtitle = "Insights & export",
                        icon = Icons.Filled.Assessment,
                        container = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.52f),
                        accent = MaterialTheme.colorScheme.tertiary,
                        tag = "tile_reports",
                        onClick = onOpenReports,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Emergency Assistance Card (Ghana 112)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenEmergency)
                    .testTag("tile_emergency"),
                shape = RoundedCornerShape(22.dp),
                color = CycleColors.EmergencyTint,
                border = BorderStroke(1.dp, CycleColors.EmergencyCrimson.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(CycleColors.EmergencyCrimson),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Emergency,
                            contentDescription = "Emergency assistance",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Emergency Assistance (${state.emergencyNumber})",
                            style = MaterialTheme.typography.titleMedium,
                            color = CycleColors.EmergencyCrimson
                        )
                        Text(
                            text = "${state.emergencyCountry} emergency number & personal trusted contacts",
                            style = MaterialTheme.typography.bodySmall,
                            color = CycleColors.EmergencyCrimson.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = onOpenEmergency,
                        colors = ButtonDefaults.buttonColors(containerColor = CycleColors.EmergencyCrimson),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Open")
                    }
                }
            }
        }

        // Responsible offline privacy note
        item {
            DisclaimerBanner(
                text = "100% offline & private. Your records stay only on this device. Educational information does not replace qualified medical care, and cycle estimates cannot prevent pregnancy."
            )
        }
    }
}

@Composable
private fun CycleMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    container: Color,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(126.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(22.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
