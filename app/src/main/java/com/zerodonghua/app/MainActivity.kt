package com.zerodonghua.app

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Bg = Color(0xFF070912)
private val Glass = Color(0xCC171B2B)
private val Accent = Color(0xFFB69CFF)
private val Cyan = Color(0xFF8DEBFF)
private val Muted = Color(0xFF9EA8C0)
private val GlassBorder = Color.White.copy(alpha = .15f)
private val Backdrop = Brush.linearGradient(
    listOf(Color(0xFF20163D), Color(0xFF090D1B), Color(0xFF102331), Bg)
)

data class Donghua(
    val title: String,
    val genre: String,
    val episode: String,
    val description: String,
    val id: Int = 0,
    val coverImage: String? = null,
    val country: String = "CN",
    val score: Int? = null
)

private val demoCatalog = listOf(
    Donghua("Battle Through the Heavens", "Action · Fantasy", "Season 5 · E 112", "Perjalanan Xiao Yan menggapai kekuatan tertinggi."),
    Donghua("Perfect World", "Adventure · Martial Arts", "Episode 203", "Petualangan Shi Hao di dunia penuh legenda."),
    Donghua("Swallowed Star", "Sci-Fi · Action", "Episode 156", "Manusia bertahan hidup di dunia masa depan."),
    Donghua("A Will Eternal", "Comedy · Fantasy", "Episode 128", "Kisah kultivasi dengan petualangan tak terduga.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("zero_donghua", MODE_PRIVATE)
        setContent { ZeroDonghuaApp(preferences) }
    }
}

@Composable
fun ZeroDonghuaApp(preferences: SharedPreferences) {
    var tab by remember { mutableStateOf("Beranda") }
    var selected by remember { mutableStateOf<Donghua?>(null) }
    var query by remember { mutableStateOf("") }
    var catalog by remember { mutableStateOf(demoCatalog) }
    var loading by remember { mutableStateOf(true) }
    var apiMessage by remember { mutableStateOf("Menghubungkan katalog anime & donghua…") }
    var favorites by remember {
        mutableStateOf(preferences.getStringSet("favorites", emptySet())?.toSet() ?: emptySet())
    }
    var history by remember {
        mutableStateOf(preferences.getString("history", "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList())
    }
    var miniPlayer by remember { mutableStateOf<Donghua?>(null) }
    var isPlaying by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val result = runCatching { withContext(Dispatchers.IO) { AniListRepository.fetchCatalog() } }
        result.onSuccess { liveItems ->
            if (liveItems.isNotEmpty()) {
                catalog = liveItems
                apiMessage = "Katalog AniList berhasil dimuat · China & Jepang"
            } else {
                apiMessage = "Katalog demo ditampilkan · API belum mengembalikan judul"
            }
        }.onFailure {
            apiMessage = "Katalog demo ditampilkan · Periksa koneksi internet"
        }
        loading = false
    }

    fun saveFavorites(value: Set<String>) {
        favorites = value
        preferences.edit().putStringSet("favorites", value).apply()
    }
    fun saveHistory(value: List<String>) {
        history = value.take(30)
        preferences.edit().putString("history", history.joinToString("\n")).apply()
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Glass, primary = Accent)) {
        Box(Modifier.fillMaxSize().background(Backdrop)) {
            AmbientGlow(Modifier.align(Alignment.TopEnd).offset(x = 110.dp, y = (-90).dp), Color(0xFF7657D9))
            AmbientGlow(Modifier.align(Alignment.BottomStart).offset(x = (-100).dp, y = 180.dp), Color(0xFF236D91))
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 12 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 16 })
                }, label = "screenTransition"
            ) { detail ->
                if (detail != null) {
                    DetailScreen(
                        detail, favorites.contains(detail.title), { selected = null },
                        { saveFavorites(if (favorites.contains(detail.title)) favorites - detail.title else favorites + detail.title) },
                        {
                            saveHistory(listOf(detail.title) + history.filterNot { it == detail.title })
                            miniPlayer = detail
                            isPlaying = true
                            selected = null
                        }
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            when (tab) {
                                "Beranda" -> HomeScreen(catalog, loading, apiMessage, { selected = it })
                                "Jelajahi" -> ExploreScreen(query, { query = it }, catalog, { selected = it })
                                "Favorit" -> SimpleListScreen("Favorit", catalog.filter { favorites.contains(it.title) }, { selected = it })
                                else -> ProfileScreen(favorites.size, history)
                            }
                        }
                        AnimatedVisibility(
                            visible = miniPlayer != null,
                            enter = fadeIn(tween(240)) + androidx.compose.animation.slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 2 },
                            exit = fadeOut(tween(180)) + androidx.compose.animation.slideOutVertically(tween(180)) { it / 2 }
                        ) {
                            miniPlayer?.let { item ->
                                MiniPlayer(item, isPlaying, { isPlaying = !isPlaying }, { miniPlayer = null }, { selected = item })
                            }
                        }
                        GlassNavigationBar(tab) { tab = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientGlow(modifier: Modifier, color: Color) {
    Box(modifier.size(270.dp).background(Brush.radialGradient(listOf(color.copy(alpha = .25f), color.copy(alpha = .07f), Color.Transparent)), CircleShape))
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, radius: Int = 24, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.shadow(20.dp, RoundedCornerShape(radius.dp)).clip(RoundedCornerShape(radius.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .12f), Glass, Color(0xFF101625).copy(alpha = .78f))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = .27f), GlassBorder, Color.White.copy(alpha = .05f))), RoundedCornerShape(radius.dp))
            .padding(15.dp), content = content
    )
}

@Composable
fun HomeScreen(catalogItems: List<Donghua>, loading: Boolean, apiMessage: String, onSelect: (Donghua) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(21.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ZERO", color = Cyan, fontWeight = FontWeight.Black, letterSpacing = 5.sp, fontSize = 12.sp)
                    Text("DONGHUA", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, letterSpacing = 1.sp)
                    Text("Dunia cerita tanpa batas", color = Muted, fontSize = 11.sp)
                }
                GlassIconButton(Icons.Default.NotificationsNone) { }
                Spacer(Modifier.width(9.dp))
                GlassIconButton(Icons.Default.AccountCircle) { }
            }
        }
        item { catalogItems.firstOrNull()?.let { FeaturedCard(it, onSelect) } }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CINEMATIC PICKS", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Cyan.copy(alpha = .5f), Color.Transparent))))
            }
        }
        item { SectionTitle("Populer untukmu", "Anime & Donghua") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp), contentPadding = PaddingValues(end = 4.dp)) {
                items(catalogItems.take(12)) { PosterCard(it, onSelect) }
            }
        }
        item { SectionTitle("Pilihan lainnya", "Katalog") }
        items(catalogItems.drop(1).take(15)) { UpdateRow(it, onSelect) }
        item {
            Text(apiMessage, color = Muted.copy(alpha = .8f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun GlassIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(Glass)
            .border(1.dp, GlassBorder, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp)) }
}

@Composable
fun FeaturedCard(item: Donghua, onSelect: (Donghua) -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(300.dp).shadow(22.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF6550A2), Color(0xFF263956), Color(0xFF131B2D))))
            .border(1.dp, Color.White.copy(alpha = .25f), RoundedCornerShape(30.dp))
            .clickable { onSelect(item) }
    ) {
        if (item.coverImage != null) {
            AsyncImage(model = item.coverImage, contentDescription = "Poster ${item.title}", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22060912), Color(0x55060912), Color(0xF2080B16)))))
        Box(Modifier.align(Alignment.TopEnd).padding(17.dp).clip(CircleShape).background(Color.White.copy(alpha = .16f)).border(1.dp, GlassBorder, CircleShape).padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text("✦  FEATURED", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(21.dp)) {
            Text(if (item.country == "JP") "ANIME PILIHAN" else "DONGHUA PILIHAN", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Spacer(Modifier.height(7.dp))
            Text(item.title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${item.episode}  ·  ${item.genre}", color = Color.White.copy(alpha = .82f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .20f))
                    .border(1.dp, GlassBorder, CircleShape).padding(horizontal = 15.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp)); Text("Lihat detail", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun PosterCard(item: Donghua, onSelect: (Donghua) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f, tween(190, easing = FastOutSlowInEasing), label = "posterScale")
    val shimmer = rememberInfiniteTransition(label = "posterShimmer")
    val progress by shimmer.animateFloat(0f, 1f, infiniteRepeatable(tween(2300, easing = LinearEasing), RepeatMode.Restart), label = "shimmerProgress")
    val shimmerBrush = Brush.linearGradient(
        listOf(Color.Transparent, Color.White.copy(alpha = .13f), Color.Transparent),
        start = Offset(progress * 500f - 250f, 0f), end = Offset(progress * 500f, 250f)
    )
    Column(
        Modifier.width(139.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .animateContentSize(tween(260, easing = FastOutSlowInEasing))
            .clickable(interactionSource = interaction, indication = null) { onSelect(item) }
    ) {
        Box(
            Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF7057A8), Color(0xFF263A55), Color(0xFF141A2B))))
                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
        ) {
            if (item.coverImage != null) AsyncImage(item.coverImage, "Poster ${item.title}", Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(shimmerBrush))
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC080B16)))).padding(8.dp)) {
                Text(if (item.country == "JP") "ANIME" else "DONGHUA", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(item.genre, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiniPlayer(item: Donghua, isPlaying: Boolean, onToggle: () -> Unit, onClose: () -> Unit, onOpen: () -> Unit) {
    GlassPanel(Modifier.fillMaxWidth().padding(horizontal = 23.dp, vertical = 7.dp), radius = 22) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Accent, Color(0xFF263A55))))) {
                if (item.coverImage != null) AsyncImage(item.coverImage, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Icon(Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.align(Alignment.Center))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f).clickable { onOpen() }) {
                Text("SEDANG DIPUTAR", color = Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(item.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.episode, color = Muted, fontSize = 9.sp)
            }
            IconButton(onClick = onToggle) { Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) "Jeda" else "Putar", tint = Color.White) }
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Tutup mini player", tint = Muted) }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(Color.White.copy(alpha = .10f))) {
            Box(Modifier.fillMaxWidth(.34f).fillMaxHeight().background(Brush.horizontalGradient(listOf(Accent, Cyan))))
        }
    }
}

@Composable
fun SectionTitle(title: String, action: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(action, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun UpdateRow(item: Donghua, onSelect: (Donghua) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Glass)
            .border(1.dp, GlassBorder, RoundedCornerShape(19.dp)).clickable { onSelect(item) }.padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(65.dp, 78.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Accent, Color(0xFF202C46))))) {
            if (item.coverImage != null) AsyncImage(item.coverImage, "Poster ${item.title}", Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Icon(Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${if (item.country == "JP") "Anime Jepang" else "Donghua China"} · ${item.episode}", color = Cyan, fontSize = 9.sp)
            Text(item.genre, color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

@Composable
fun ExploreScreen(query: String, onQuery: (String) -> Unit, catalog: List<Donghua>, onSelect: (Donghua) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 24.dp)) {
        Text("Jelajahi", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Temukan donghua dan anime favoritmu", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari judul anime atau donghua…") },
            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Accent, unfocusedBorderColor = GlassBorder,
                focusedContainerColor = Glass, unfocusedContainerColor = Glass,
                focusedLeadingIconColor = Cyan, unfocusedLeadingIconColor = Muted
            )
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(catalog.filter { it.title.contains(query, true) || it.genre.contains(query, true) }) { UpdateRow(it, onSelect) }
        }
    }
}

@Composable
fun SimpleListScreen(title: String, entries: List<Donghua>, onSelect: (Donghua) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Koleksi pilihanmu", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        if (entries.isEmpty()) GlassPanel(Modifier.fillMaxWidth()) {
            Icon(Icons.Default.FavoriteBorder, null, tint = Accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp)); Text("Belum ada koleksi", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("Tambahkan judul ke favorit untuk menyimpannya di sini.", color = Muted, fontSize = 12.sp)
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(entries) { UpdateRow(it, onSelect) } }
    }
}

@Composable
fun ProfileScreen(favoriteCount: Int, history: List<String>) {
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Profil", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Ruang personal Zero Donghua", color = Muted, fontSize = 12.sp)
        }
        item {
            GlassPanel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Accent, Color(0xFF4D79A5)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(29.dp))
                    }
                    Spacer(Modifier.width(13.dp)); Column {
                        Text("Penonton Zero", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Mode lokal · tanpa akun", color = Muted, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Stat("Favorit", favoriteCount.toString()); Stat("Riwayat", history.size.toString())
                }
            }
        }
        item { Text("Riwayat tontonan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        if (history.isEmpty()) item { Text("Belum ada tontonan.", color = Muted, fontSize = 12.sp) }
        else items(history) { title ->
            GlassPanel(Modifier.fillMaxWidth(), radius = 15) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, null, tint = Cyan); Spacer(Modifier.width(10.dp))
                    Text(title, color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun GlassNavigationBar(selected: String, onSelect: (String) -> Unit) {
    val tabs = listOf(
        "Beranda" to Icons.Default.Home,
        "Jelajahi" to Icons.Default.Explore,
        "Favorit" to Icons.Default.Favorite,
        "Profil" to Icons.Default.Person
    )
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 23.dp, vertical = 10.dp)
            .shadow(24.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xE62B3046), Color(0xE6141A2B))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = .30f), Color.White.copy(alpha = .07f))), RoundedCornerShape(28.dp))
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { (label, icon) ->
            val active = selected == label
            val tint by animateColorAsState(if (active) Color.White else Muted, tween(230), label = "navTint")
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(21.dp))
                    .background(if (active) Brush.linearGradient(listOf(Accent.copy(alpha = .48f), Cyan.copy(alpha = .17f))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable { onSelect(label) }.animateContentSize(tween(270, easing = FastOutSlowInEasing))
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                AnimatedVisibility(active, enter = fadeIn(tween(180))) {
                    Text("  $label", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun DetailScreen(item: Donghua, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit, onWatch: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Default.ArrowBack, onBack)
                Spacer(Modifier.width(12.dp)); Text("Detail", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(27.dp)).background(Brush.linearGradient(listOf(Color(0xFF6550A2), Color(0xFF263956), Color(0xFF131B2D))))) {
                if (item.coverImage != null) AsyncImage(item.coverImage, "Poster ${item.title}", Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC080B16)))))
                Icon(Icons.Default.PlayCircle, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(68.dp))
            }
        }
        item {
            Text(item.title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("${if (item.country == "JP") "Anime Jepang" else "Donghua China"} · ${item.genre} · ${item.episode}", color = Cyan, fontSize = 11.sp)
            if (item.score != null) Text("Skor AniList: ${item.score}/100", color = Muted, fontSize = 11.sp)
            Text(item.description, color = Muted, fontSize = 13.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onWatch, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF171128)), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Default.PlayArrow, null); Text("  Tambah ke lanjutkan", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onFavorite, shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder)) {
                    Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null)
                    Text(if (isFavorite) " Tersimpan" else " Favorit")
                }
            }
        }
        item {
            GlassPanel(Modifier.fillMaxWidth()) {
                Text("Streaming & episode", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Metadata judul dimuat dari AniList. API katalog tidak menyediakan video atau daftar episode streaming.", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Text("Pemutar HD dan subtitle Indonesia akan diaktifkan setelah sumber video berlisensi tersedia.", color = Cyan, fontSize = 11.sp)
            }
        }
    }
}
