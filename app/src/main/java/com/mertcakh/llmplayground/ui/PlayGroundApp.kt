package com.mertcakh.llmplayground.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.svg.SvgDecoder
import com.mertcakh.llmplayground.data.ModelInfo
import com.mertcakh.llmplayground.data.ModelRepository
import com.mertcakh.llmplayground.data.PreferencesStore
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val Ink = Color(0xFF17213D)
private val Muted = Color(0xFF77829A)
private val Page = Color(0xFFF5F7FC)
private val Blue = Color(0xFF526DFA)
private val Teal = Color(0xFF16B8A6)

private enum class Destination(val label: String) {
    DISCOVER("Discover"), SAVED("Saved"), ABOUT("About")
}

@Composable
fun PlayGroundApp() {
    val context = LocalContext.current
    val repository = remember { ModelRepository() }
    val prefs = remember { PreferencesStore(context) }
    val imageLoader = remember(context) {
        ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
    }
    val scope = rememberCoroutineScope()

    var intro by remember { mutableStateOf(!prefs.hasSeenIntro) }
    var destination by remember { mutableStateOf(Destination.DISCOVER) }
    var models by remember { mutableStateOf<List<ModelInfo>>(emptyList()) }
    var favorites by remember { mutableStateOf(prefs.favorites()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<ModelInfo?>(null) }
    var sortPopular by remember { mutableStateOf(true) }

    fun refresh(search: String = "") {
        scope.launch {
            loading = true
            error = null
            try {
                models = repository.fetchModels(limit = 100, search = search)
            } catch (e: Exception) {
                error = e.message ?: "Unable to load model catalog."
            } finally { loading = false }
        }
    }

    LaunchedEffect(query) {
        kotlinx.coroutines.delay(450)
        refresh(query)
    }

    val shown = when (destination) {
        Destination.DISCOVER -> models
        Destination.SAVED -> models.filter { it.id in favorites }
        Destination.ABOUT -> emptyList()
    }.let { list ->
        if (sortPopular) list.sortedByDescending { it.downloads } else list.sortedByDescending { it.likes }
    }

    if (intro) {
        WelcomeScreen(
            onContinue = {
                prefs.hasSeenIntro = true
                intro = false
            }
        )
        return
    }

    Scaffold(
        containerColor = Page,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 10.dp) {
                NavigationBarItem(
                    selected = destination == Destination.DISCOVER,
                    onClick = { destination = Destination.DISCOVER },
                    icon = { Icon(Icons.Default.Explore, null) },
                    label = { Text("Discover") }
                )
                NavigationBarItem(
                    selected = destination == Destination.SAVED,
                    onClick = { destination = Destination.SAVED },
                    icon = { Icon(Icons.Default.Bookmarks, null) },
                    label = { Text("Saved") }
                )
                NavigationBarItem(
                    selected = destination == Destination.ABOUT,
                    onClick = { destination = Destination.ABOUT },
                    icon = { Icon(Icons.Default.Info, null) },
                    label = { Text("About") }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("LLM PlayGround", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text("Explore the open model universe", fontSize = 11.sp, color = Muted)
                }
                IconButton(onClick = { refresh(query) }, enabled = !loading) {
                    Icon(Icons.Default.Refresh, "Refresh", tint = Blue)
                }
            }

            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 14 }) togetherWith
                        fadeOut(tween(150))
                },
                label = "destination"
            ) { page ->
                when (page) {
                    Destination.DISCOVER, Destination.SAVED -> {
                        CatalogScreen(
                            title = if (page == Destination.SAVED) "Your collection" else "Discover models",
                            subtitle = if (page == Destination.SAVED) "Models you bookmarked." else "Live public listings from Hugging Face.",
                            query = query,
                            onQuery = { query = it },
                            models = shown,
                            loading = loading,
                            error = error,
                            sortPopular = sortPopular,
                            onSort = { sortPopular = it },
                            imageLoader = imageLoader,
                            onSelect = { selected = it },
                            onRetry = { refresh(query) },
                            isFavorite = { it in favorites },
                            onFavorite = {
                                prefs.toggleFavorite(it)
                                favorites = prefs.favorites()
                            }
                        )
                    }
                    Destination.ABOUT -> AboutScreen()
                }
            }
        }
    }

    selected?.let { model ->
        ModelDetailsDialog(
            model = model,
            imageLoader = imageLoader,
            favorite = model.id in favorites,
            onFavorite = {
                prefs.toggleFavorite(model.id)
                favorites = prefs.favorites()
            },
            onDismiss = { selected = null }
        )
    }
}

@Composable
private fun CatalogScreen(
    title: String, subtitle: String, query: String, onQuery: (String) -> Unit,
    models: List<ModelInfo>, loading: Boolean, error: String?, sortPopular: Boolean,
    onSort: (Boolean) -> Unit, imageLoader: ImageLoader, onSelect: (ModelInfo) -> Unit,
    onRetry: () -> Unit, isFavorite: (String) -> Boolean, onFavorite: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        HeroBanner(models.size, loading)
        Spacer(Modifier.height(17.dp))
        Text(title, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        Text(subtitle, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(13.dp))
        OutlinedTextField(
            value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(),
            singleLine = true, shape = RoundedCornerShape(17.dp),
            placeholder = { Text("Search models and publishers…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Default.Close, "Clear search")
                }
            }
        )
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${models.size} RESULTS", color = Muted, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = sortPopular,
                onClick = { onSort(true) },
                label = { Text("Downloads") },
                leadingIcon = { Icon(Icons.Default.TrendingUp, null, Modifier.size(15.dp)) }
            )
            Spacer(Modifier.width(6.dp))
            FilterChip(
                selected = !sortPopular,
                onClick = { onSort(false) },
                label = { Text("Likes") },
                leadingIcon = { Icon(Icons.Default.Favorite, null, Modifier.size(15.dp)) }
            )
        }

        when {
            loading && models.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Blue)
                    Spacer(Modifier.height(12.dp))
                    Text("Connecting to Hugging Face…", color = Muted)
                }
            }
            error != null && models.isEmpty() -> EmptyState(
                icon = Icons.Default.CloudOff, title = "Catalog couldn't load",
                detail = error, action = "Try again", onAction = onRetry
            )
            models.isEmpty() -> EmptyState(
                icon = Icons.Default.SearchOff, title = "Nothing found",
                detail = "Try another model name or publisher.", action = "Clear search", onAction = { onQuery("") }
            )
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                items(models, key = { it.id }) { model ->
                    ModelCard(
                        model = model, imageLoader = imageLoader,
                        favorite = isFavorite(model.id),
                        onClick = { onSelect(model) },
                        onFavorite = { onFavorite(model.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBanner(count: Int, loading: Boolean) {
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Ink)) {
        Box(Modifier.fillMaxWidth().background(
            Brush.linearGradient(listOf(Color(0xFF18244B), Color(0xFF455FE0), Color(0xFF14A99C)))
        ).padding(19.dp)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color.White.copy(alpha = .15f), shape = CircleShape) {
                        Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.padding(9.dp).size(19.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Text("THE OPEN MODEL DIRECTORY", color = Color.White.copy(alpha = .86f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text("Find your next\nfavorite model.", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp)
                Spacer(Modifier.height(7.dp))
                Text(
                    if (loading) "Syncing public model metadata…" else "$count models loaded · no API key needed",
                    color = Color.White.copy(alpha = .78f), fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ModelCard(
    model: ModelInfo, imageLoader: ImageLoader, favorite: Boolean,
    onClick: () -> Unit, onFavorite: () -> Unit
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val alpha by animateFloatAsState(if (appeared) 1f else 0f, tween(360, easing = FastOutSlowInEasing), label = "cardAlpha")
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(model, imageLoader)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(model.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(model.publisher, color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Download, null, tint = Blue, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(formatCount(model.downloads), fontSize = 10.sp, color = Muted)
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.Default.Favorite, null, tint = Color(0xFFE27B93), modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(formatCount(model.likes), fontSize = 10.sp, color = Muted)
                }
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (favorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (favorite) "Remove saved model" else "Save model",
                    tint = if (favorite) Blue else Muted
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFAAB3C4))
        }
    }
}

@Composable
private fun ProviderLogo(model: ModelInfo, imageLoader: ImageLoader) {
    var failed by remember(model.iconUrl) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(15.dp),
        color = Color(0xFFF0F3FA)
    ) {
        if (!failed) {
            AsyncImage(
                model = model.iconUrl, imageLoader = imageLoader,
                contentDescription = "${model.publisher} logo",
                modifier = Modifier.padding(10.dp),
                onError = { failed = true }
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(model.publisher.take(1).uppercase(), color = Blue, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            }
        }
    }
}

@Composable
private fun ModelDetailsDialog(
    model: ModelInfo, imageLoader: ImageLoader, favorite: Boolean,
    onFavorite: () -> Unit, onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(27.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderLogo(model, imageLoader)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(model.name, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Text(model.publisher, color = Muted, fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("MODEL REPOSITORY", color = Muted, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text(model.id, color = Blue, fontSize = 12.sp)
                HorizontalDivider(color = Color(0xFFE9EDF4))
                DetailLine("Downloads", formatCount(model.downloads))
                DetailLine("Likes", formatCount(model.likes))
                DetailLine("Task", model.pipeline)
                if (model.lastModified.isNotBlank()) DetailLine("Updated", model.lastModified.take(10))
                Text("Publisher terms and access restrictions apply. Opening the repository shows the model card and files.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onFavorite) {
                Icon(if (favorite) Icons.Default.BookmarkRemove else Icons.Default.BookmarkAdd, null)
                Spacer(Modifier.width(5.dp))
                Text(if (favorite) "Unsave" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, detail: String, action: String, onAction: () -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(icon, null, tint = Blue, modifier = Modifier.size(42.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(detail, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun AboutScreen() {
    Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(35.dp))
        BrandMark(94.dp)
        Spacer(Modifier.height(18.dp))
        Text("LLM PlayGround", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        Text("Version 2.0.0", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Text(
            "A clean space to discover public language models, compare their community stats and save the ones you want to explore.",
            color = Muted, fontSize = 14.sp, lineHeight = 22.sp
        )
        Spacer(Modifier.height(22.dp))
        InfoTile("Live catalog", "Public model metadata fetched from Hugging Face.")
        InfoTile("Publisher logos", "Brand marks loaded from Simple Icons when available.")
        InfoTile("No API key", "Browsing public listings does not require provider credentials.")
        Spacer(Modifier.height(12.dp))
        Text("Made for exploring open models.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun InfoTile(title: String, description: String) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 9.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(description, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF101A3B), Color(0xFF3449A5), Color(0xFF087F83)))
        ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(650)) + scaleIn(initialScale = .88f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandMark(104.dp)
                Spacer(Modifier.height(27.dp))
                Text("Welcome to", color = Color.White.copy(alpha = .78f), fontSize = 15.sp)
                Text("LLM PlayGround", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                Text(
                    "A better place to discover the models shaping AI.",
                    color = Color.White.copy(alpha = .78f), fontSize = 14.sp
                )
                Spacer(Modifier.height(32.dp))
                WelcomeFeature(Icons.Default.Explore, "Explore live models", "Browse public models and real community stats.")
                WelcomeFeature(Icons.Default.Bookmark, "Build your collection", "Save models to revisit them later.")
                WelcomeFeature(Icons.Default.Bolt, "No API key required", "Discover models without connecting a provider.")
                Spacer(Modifier.height(30.dp))
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(17.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF243B87))
                ) {
                    Text("Let's explore", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.ArrowForward, null)
                }
                Spacer(Modifier.height(15.dp))
                Text("You can revisit the app guide from About.", color = Color.White.copy(alpha = .65f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun WelcomeFeature(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, detail: String
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = Color.White.copy(alpha = .13f), shape = RoundedCornerShape(13.dp)) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.padding(11.dp).size(20.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(detail, color = Color.White.copy(alpha = .72f), fontSize = 11.sp)
        }
    }
}

private fun formatCount(value: Long): String =
    NumberFormat.getCompactNumberInstance(Locale.US, NumberFormat.Style.SHORT).format(value)
