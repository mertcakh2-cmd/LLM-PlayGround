package com.mertcakh.llmplayground.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private data class HubModel(
    val id: String,
    val downloads: Long,
    val likes: Int,
    val pipeline: String,
    val updated: String,
    val tags: List<String>
) {
    val publisher: String
        get() = id.substringBefore('/').ifBlank { "Community" }

    val title: String
        get() = id.substringAfter('/', id)
}

private enum class AppPage(val label: String, val symbol: String) {
    DISCOVER("Discover", "⌕"),
    SAVED("Saved", "♡"),
    ABOUT("About", "ⓘ")
}

@Composable
fun PlayGroundApp() {
    var page by remember { mutableStateOf(AppPage.DISCOVER) }
    var query by remember { mutableStateOf("") }
    var models by remember { mutableStateOf<List<HubModel>>(emptyList()) }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selected by remember { mutableStateOf<HubModel?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sortByDownloads by remember { mutableStateOf(true) }

    val scope = rememberCoroutineScope()

    suspend fun loadModels(search: String) {
        loading = true
        error = null

        try {
            models = withContext(Dispatchers.IO) {
                fetchModels(search)
            }
        } catch (exception: Exception) {
            error = exception.message ?: "Could not load models."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadModels("")
    }

    val visibleModels = remember(
        models, favorites, page, sortByDownloads
    ) {
        val source = if (page == AppPage.SAVED) {
            models.filter { favorites.contains(it.id) }
        } else {
            models
        }

        if (sortByDownloads) {
            source.sortedByDescending { it.downloads }
        } else {
            source.sortedByDescending { it.likes }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppPage.values().forEach { destination ->
                    NavigationBarItem(
                        selected = page == destination,
                        onClick = { page = destination },
                        icon = { Text(destination.symbol) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "page-transition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { targetPage ->

            when (targetPage) {
                AppPage.DISCOVER -> DiscoverPage(
                    query = query,
                    onQueryChange = { query = it },
                    models = visibleModels,
                    loading = loading,
                    error = error,
                    sortByDownloads = sortByDownloads,
                    onSortChange = { sortByDownloads = it },
                    onSearch = {
                        scope.launch { loadModels(query.trim()) }
                    },
                    onRefresh = {
                        scope.launch { loadModels(query.trim()) }
                    },
                    onSelect = { selected = it },
                    favorites = favorites,
                    onFavorite = { model ->
                        favorites = if (favorites.contains(model.id)) {
                            favorites - model.id
                        } else {
                            favorites + model.id
                        }
                    }
                )

                AppPage.SAVED -> SavedPage(
                    models = visibleModels,
                    onSelect = { selected = it },
                    onDiscover = { page = AppPage.DISCOVER },
                    onRemove = { model ->
                        favorites = favorites - model.id
                    }
                )

                AppPage.ABOUT -> AboutPage()
            }
        }
    }

    selected?.let { model ->
        ModelDetailsDialog(
            model = model,
            isSaved = favorites.contains(model.id),
            onDismiss = { selected = null },
            onSave = {
                favorites = if (favorites.contains(model.id)) {
                    favorites - model.id
                } else {
                    favorites + model.id
                }
            }
        )
    }
}

@Composable
private fun DiscoverPage(
    query: String,
    onQueryChange: (String) -> Unit,
    models: List<HubModel>,
    loading: Boolean,
    error: String?,
    sortByDownloads: Boolean,
    onSortChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (HubModel) -> Unit,
    favorites: Set<String>,
    onFavorite: (HubModel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 20.dp,
                vertical = 16.dp
            )
        ) {
            Text(
                "LLM PLAYGROUND",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Explore AI models.",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Discover public language models from Hugging Face.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search models") },
                placeholder = { Text("e.g. llama, qwen, gemma") },
                trailingIcon = {
                    TextButton(onClick = onSearch) {
                        Text("Search")
                    }
                }
            )

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sortByDownloads,
                    onClick = { onSortChange(true) },
                    label = { Text("Downloads") }
                )

                FilterChip(
                    selected = !sortByDownloads,
                    onClick = { onSortChange(false) },
                    label = { Text("Likes") }
                )

                Spacer(Modifier.weight(1f))

                TextButton(onClick = onRefresh) {
                    Text("Refresh")
                }
            }
        }

        when {
            loading && models.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Loading public models…")
                    }
                }
            }

            error != null && models.isEmpty() -> {
                EmptyState(
                    title = "Couldn't load models",
                    message = error,
                    action = "Try again",
                    onAction = onRefresh
                )
            }

            models.isEmpty() -> {
                EmptyState(
                    title = "No models found",
                    message = "Try a different search term.",
                    action = "Clear search",
                    onAction = {
                        onQueryChange("")
                        onRefresh()
                    }
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            "${models.size} public models",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(models, key = { it.id }) { model ->
                        ModelCard(
                            model = model,
                            isSaved = favorites.contains(model.id),
                            onClick = { onSelect(model) },
                            onFavorite = { onFavorite(model) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPage(
    models: List<HubModel>,
    onSelect: (HubModel) -> Unit,
    onDiscover: () -> Unit,
    onRemove: (HubModel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        Text(
            "YOUR COLLECTION",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Saved models",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(16.dp))

        if (models.isEmpty()) {
            EmptyState(
                title = "Nothing saved yet",
                message = "Save models from Discover and they will appear here.",
                action = "Explore models",
                onAction = onDiscover
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(models, key = { it.id }) { model ->
                    ModelCard(
                        model = model,
                        isSaved = true,
                        onClick = { onSelect(model) },
                        onFavorite = { onRemove(model) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(22.dp)
    ) {
        Text(
            "ABOUT",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "LLM PlayGround",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "A lightweight model discovery app. Browse public text-generation " +
                "models, search the catalog, inspect metadata and keep a saved list.",
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(Modifier.height(20.dp))

        InfoCard(
            "Model catalog",
            "Public model metadata is retrieved from the Hugging Face API."
        )

        InfoCard(
            "No API key",
            "Browsing public model metadata does not require an API key."
        )

        InfoCard(
            "Model pages",
            "Inspect model metadata and find its Hugging Face page."
        )
    }
}

@Composable
private fun InfoCard(
    title: String,
    description: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModelCard(
    model: HubModel,
    isSaved: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    model.publisher.take(1).uppercase(Locale.getDefault()),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    model.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    model.publisher,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    "${compactNumber(model.downloads)} downloads · " +
                        "${compactNumber(model.likes.toLong())} likes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(onClick = onFavorite) {
                Text(
                    if (isSaved) "♥" else "♡",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
private fun ModelDetailsDialog(
    model: HubModel,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(model.title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Publisher: ${model.publisher}")
                Text("Downloads: ${compactNumber(model.downloads)}")
                Text("Likes: ${compactNumber(model.likes.toLong())}")
                Text("Task: ${model.pipeline.ifBlank { "Not specified" }}")

                if (model.updated.isNotBlank()) {
                    Text("Updated: ${model.updated.take(10)}")
                }

                if (model.tags.isNotEmpty()) {
                    Text("Tags: ${model.tags.take(8).joinToString(", ")}")
                }

                Text(
                    "huggingface.co/${model.id}",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(if (isSaved) "Remove saved" else "Save model")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    action: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            message,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        Button(onClick = onAction) {
            Text(action)
        }
    }
}

private fun fetchModels(search: String): List<HubModel> {
    val base = "https://huggingface.co/api/models"

    val params = buildString {
        append("?pipeline_tag=text-generation")
        append("&sort=downloads&direction=-1&limit=100&full=true")

        if (search.isNotBlank()) {
            append("&search=")
            append(URLEncoder.encode(search, "UTF-8"))
        }
    }

    val connection = (URL(base + params).openConnection()
        as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 20000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "LLM-PlayGround-Android")
    }

    try {
        val responseCode = connection.responseCode

        if (responseCode !in 200..299) {
            throw IllegalStateException(
                "Hugging Face returned HTTP $responseCode"
            )
        }

        val body = connection.inputStream.bufferedReader().use {
            it.readText()
        }

        val array = JSONArray(body)

        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue

                val id = item.optString("modelId").ifBlank {
                    item.optString("id")
                }

                if (id.isBlank()) continue

                val tagArray = item.optJSONArray("tags")

                val tags = buildList {
                    if (tagArray != null) {
                        for (tagIndex in 0 until minOf(tagArray.length(), 20)) {
                            val tag = tagArray.optString(tagIndex)
                            if (tag.isNotBlank()) add(tag)
                        }
                    }
                }

                add(
                    HubModel(
                        id = id,
                        downloads = item.optLong("downloads", 0L),
                        likes = item.optInt("likes", 0),
                        pipeline = item.optString(
                            "pipeline_tag",
                            "text-generation"
                        ),
                        updated = item.optString("lastModified", ""),
                        tags = tags
                    )
                )
            }
        }
    } finally {
        connection.disconnect()
    }
}

private fun compactNumber(value: Long): String {
    return when {
        value >= 1_000_000_000L ->
            String.format(Locale.US, "%.1fB", value / 1_000_000_000.0)

        value >= 1_000_000L ->
            String.format(Locale.US, "%.1fM", value / 1_000_000.0)

        value >= 1_000L ->
            String.format(Locale.US, "%.1fK", value / 1_000.0)

        else -> value.toString()
    }
}
