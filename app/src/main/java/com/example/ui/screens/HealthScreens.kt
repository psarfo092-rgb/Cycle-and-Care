package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DocumentService
import com.example.data.db.ArticleSections
import com.example.data.db.HealthArticleEntity
import com.example.data.db.HealthDocumentEntity
import com.example.ui.MainUiState
import com.example.ui.components.BundledArtwork
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ReviewStatusBadge
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader

@Composable
fun HealthCentreScreen(
    state: MainUiState,
    onOpenFirstPeriod: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenEmergency: () -> Unit
) {
    val hcArticles = remember(state.articles) {
        state.articles.filter { it.section == ArticleSections.HEALTH_CENTRE }
    }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var readingArticle by remember { mutableStateOf<HealthArticleEntity?>(null) }

    val categories = remember(hcArticles) {
        listOf("All") + hcArticles.map { it.category }.distinct()
    }
    val filtered = remember(hcArticles, search, selectedCategory) {
        hcArticles.filter { a ->
            val matchCat = selectedCategory == "All" || a.category == selectedCategory
            val matchQ = search.isBlank() ||
                a.title.contains(search, ignoreCase = true) ||
                a.summary.contains(search, ignoreCase = true) ||
                a.category.contains(search, ignoreCase = true)
            matchCat && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Health Centre",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Clear, age-appropriate menstrual & reproductive health education stored offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Featured Shortcuts: My First Period & Health Library
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenFirstPeriod)
                        .testTag("health_open_first_period"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.ChildCare, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        }
                        Text(
                            "My First Period",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Supportive guide for beginners",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenLibrary)
                        .testTag("health_open_library"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                        Text(
                            "Health Library",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${state.documents.size} offline ${if (state.documents.size == 1) "file" else "files"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            DisclaimerBanner(
                text = "Educational information does not diagnose medical conditions or replace qualified care. If you experience urgent symptoms, visit a health facility or open Emergency Assistance (${state.emergencyNumber})."
            )
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search health topics...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.LocalHospital,
                    title = "No matching articles",
                    message = "Try clearing your search or selecting another category."
                )
            }
        } else {
            items(filtered, key = { it.id }) { article ->
                ArticleCard(
                    article = article,
                    onClick = { readingArticle = article }
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenEmergency,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Need urgent help? Open Emergency Assistance (${state.emergencyNumber})")
            }
        }
    }

    readingArticle?.let { article ->
        ArticleDetailDialog(
            article = article,
            onDismiss = { readingArticle = null }
        )
    }
}

@Composable
fun MyFirstPeriodScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onRecordFirstPeriod: () -> Unit
) {
    val articles = remember(state.articles) {
        state.articles.filter { it.section == ArticleSections.FIRST_PERIOD }
    }
    var readingArticle by remember { mutableStateOf<HealthArticleEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "My First Period",
            subtitle = "Kind, clear guidance for getting started",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        BundledArtwork(
                            drawableResId = R.drawable.img_first_period,
                            contentDescription = "Comforting illustration with lavender pouch, journal, and herbal tea",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "You are not alone on this journey",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Getting your first period is a normal, healthy part of growing up. Take your time reading these gentle guides whenever you have questions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onRecordFirstPeriod,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("first_period_record_btn")
                            ) {
                                Text("Record My First Period")
                            }
                        }
                    }
                }
            }

            items(articles, key = { it.id }) { article ->
                ArticleCard(
                    article = article,
                    onClick = { readingArticle = article }
                )
            }
        }
    }

    readingArticle?.let { article ->
        ArticleDetailDialog(
            article = article,
            onDismiss = { readingArticle = null }
        )
    }
}

@Composable
fun HealthLibraryScreen(
    state: MainUiState,
    onOpenDocumentIntent: (HealthDocumentEntity) -> Result<Intent>,
    onReadTextPreview: (HealthDocumentEntity) -> String?,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var previewDoc by remember { mutableStateOf<Pair<HealthDocumentEntity, String>?>(null) }

    val categories = remember(state.documents) {
        listOf("All") + state.documents.map { it.category }.distinct()
    }
    val filtered = remember(state.documents, search, selectedCategory) {
        state.documents.filter { d ->
            val matchCat = selectedCategory == "All" || d.category == selectedCategory
            val matchQ = search.isBlank() ||
                d.title.contains(search, ignoreCase = true) ||
                d.description.contains(search, ignoreCase = true) ||
                d.fileName.contains(search, ignoreCase = true)
            matchCat && matchQ
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Health Library",
            subtitle = "Offline educational guides and PDFs",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Search documents...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (categories.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.MenuBook,
                        title = if (state.documents.isEmpty()) "No documents imported yet" else "No matching files",
                        message = if (state.documents.isEmpty()) {
                            "An administrator can import PDFs and educational guides offline inside the Admin Dashboard under Document Management."
                        } else {
                            "Try another search word or category filter."
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { doc ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${doc.category} • ${DocumentService.formatBytes(doc.sizeBytes)} • Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                if (doc.description.isNotBlank()) {
                                    Text(
                                        text = doc.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val textPreview = onReadTextPreview(doc)
                                    if (textPreview != null) {
                                        previewDoc = doc to textPreview
                                    } else {
                                        onOpenDocumentIntent(doc)
                                            .onSuccess { intent ->
                                                runCatching { context.startActivity(intent) }
                                                    .onFailure {
                                                        onEmitMessage("No app installed on this device can open ${doc.mimeType} files.")
                                                    }
                                            }
                                            .onFailure {
                                                onEmitMessage(it.message ?: "Could not open file.")
                                            }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Offline")
                            }
                        }
                    }
                }
            }
        }
    }

    previewDoc?.let { (doc, text) ->
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = { Text(doc.title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { previewDoc = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun ArticleCard(
    article: HealthArticleEntity,
    onClick: () -> Unit
) {
    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("article_${article.id}"),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = article.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            ReviewStatusBadge(status = article.reviewStatus)
        }
    }
}

@Composable
fun ArticleDetailDialog(
    article: HealthArticleEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = article.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineMedium
                )
                ReviewStatusBadge(status = article.reviewStatus)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = article.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (article.reviewedBy.isNotBlank()) {
                    Text(
                        text = "Reviewed by: ${article.reviewedBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                DisclaimerBanner(
                    text = "Educational information only. It does not diagnose medical conditions or replace advice from a qualified healthcare professional."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
