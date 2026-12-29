package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.ArticleSections
import com.example.data.db.HealthArticleEntity
import com.example.ui.MainUiState
import com.example.ui.components.BundledArtwork
import com.example.ui.components.SoftCard
import kotlinx.coroutines.delay

@Composable
fun WellnessScreen(state: MainUiState) {
    val wellnessArticles = remember(state.articles) {
        state.articles.filter { it.section == ArticleSections.WELLNESS }
    }
    var readingArticle by remember { mutableStateOf<HealthArticleEntity?>(null) }
    var breathingActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableStateOf("Ready") }
    var breathSecondsLeft by remember { mutableIntStateOf(0) }
    var comfortChoice by remember { mutableStateOf("Rest") }

    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathPhase = "Ready"
            breathSecondsLeft = 0
            return@LaunchedEffect
        }
        while (breathingActive) {
            breathPhase = "Breathe in gently"
            for (s in 4 downTo 1) {
                breathSecondsLeft = s
                delay(1000)
                if (!breathingActive) return@LaunchedEffect
            }
            breathPhase = "Hold softly"
            for (s in 2 downTo 1) {
                breathSecondsLeft = s
                delay(1000)
                if (!breathingActive) return@LaunchedEffect
            }
            breathPhase = "Exhale slowly"
            for (s in 6 downTo 1) {
                breathSecondsLeft = s
                delay(1000)
                if (!breathingActive) return@LaunchedEffect
            }
        }
    }

    val targetScale = when (breathPhase) {
        "Breathe in gently", "Hold softly" -> 1.18f
        else -> 0.88f
    }
    val circleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1200),
        label = "breath_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Wellness & Care",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Optional comfort, rest, gentle movement, and nourishment at your own pace.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Visual calm banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 1.dp
            ) {
                BundledArtwork(
                    drawableResId = R.drawable.img_wellness_calm,
                    contentDescription = "Calm lavender stones and sage botanical illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
            }
        }

        // Offline Guided Breathing Card
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Air,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "2-Minute Calm Breathing (4-2-6)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .scale(circleScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (breathingActive) "$breathSecondsLeft" else "Calm",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = breathPhase,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    Button(
                        onClick = { breathingActive = !breathingActive },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("toggle_breathing_btn")
                    ) {
                        Icon(
                            imageVector = if (breathingActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(if (breathingActive) "Pause" else "Start Breathing")
                    }
                }
            }
        }

        // Low-pressure activity chooser
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Choose what feels comfortable today",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Rest", "Stretch", "Walk", "Tea").forEach { option ->
                        FilterChip(
                            selected = comfortChoice == option,
                            onClick = { comfortChoice = option },
                            label = { Text(option) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val tip = when (comfortChoice) {
                    "Rest" -> "Give yourself quiet time lying comfortably with a pillow or wrapped warm cloth. Rest is productive care."
                    "Stretch" -> "Try gentle shoulder rolls, seated side bends, or knee-to-chest rest. Stop immediately if anything hurts."
                    "Walk" -> "A slow 5 to 15 minute stroll for fresh air can soothe tension—no speed or step targets needed."
                    else -> "Sip clean water or warm ginger, chamomile, or peppermint tea to stay gently hydrated."
                }
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Text(
                text = "Wellness & Self-Care Guides",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(wellnessArticles, key = { it.id }) { article ->
            ArticleCard(
                article = article,
                onClick = { readingArticle = article }
            )
        }
    }

    readingArticle?.let { article ->
        ArticleDetailDialog(
            article = article,
            onDismiss = { readingArticle = null }
        )
    }
}
