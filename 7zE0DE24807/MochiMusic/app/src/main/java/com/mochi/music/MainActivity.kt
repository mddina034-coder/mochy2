package com.mochi.music

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(applicationContext)
        enableEdgeToEdge()
        setContent { MochiTheme { MochiApp() } }
    }
}

private fun audioPerm() =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasPerm(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, audioPerm()) == PackageManager.PERMISSION_GRANTED

@Composable
fun MochiApp(vm: PlayerViewModel = viewModel()) {
    val ctx = LocalContext.current
    val tracks by vm.tracks.collectAsState()
    val ui by vm.ui.collectAsState()
    var granted by remember { mutableStateOf(hasPerm(ctx)) }
    var tab by remember { mutableIntStateOf(0) }
    var showPlayer by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Pair<String, List<Track>>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showStore by remember { mutableStateOf(false) }
    var openModule by remember { mutableStateOf<MochiModule?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted = hasPerm(ctx) }

    LaunchedEffect(granted) { if (granted) vm.loadTracks() }

    BackHandler(enabled = showPlayer || showSettings || showStore || openModule != null || detail != null || tab != 0) {
        when {
            showPlayer -> showPlayer = false
            showStore -> showStore = false
            showSettings -> showSettings = false
            openModule != null -> openModule = null
            detail != null -> detail = null
            else -> tab = 0
        }
    }

    val openDetail: (String, List<Track>) -> Unit = { title, list -> detail = title to list }

    Box(Modifier.fillMaxSize().background(Cream)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            when {
                !granted -> Welcome {
                    val perms = buildList {
                        add(audioPerm())
                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    launcher.launch(perms.toTypedArray())
                }
                showStore -> MochiStoreScreen { showStore = false }
                showSettings -> SettingsScreen(onBack = { showSettings = false }, onOpenStore = { showStore = true })
                openModule != null -> ModuleScreen(openModule!!, vm) { openModule = null }
                detail != null -> DetailView(detail!!.first, detail!!.second, ui, vm) { detail = null }
                else -> when (tab) {
                    0 -> HomeScreen(tracks, ui, vm, onSettings = { showSettings = true }, openDetail = openDetail)
                    1 -> SearchScreen(tracks, ui, vm)
                    2 -> LibraryScreen(tracks, ui, vm, openDetail)
                    else -> Column(Modifier.fillMaxSize()) {
                        ScreenTitle("Módulos", Modifier.padding(start = 20.dp, top = 14.dp, bottom = 12.dp))
                        ModulesHome { openModule = it }
                    }
                }
            }
        }

        if (granted && !showPlayer) {
            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            ) {
                if (ui.current != null) {
                    MiniPlayer(ui, vm, Modifier) { showPlayer = true }
                    Spacer(Modifier.height(8.dp))
                }
                NavBar(selected = if (showSettings || showStore) -1 else tab) {
                    tab = it
                    detail = null
                    showSettings = false
                    showStore = false
                    openModule = null
                }
            }
        }

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            FullPlayer(
                ui, vm, tracks,
                onClose = { showPlayer = false },
                onNavigate = { title, list ->
                    detail = title to list
                    showSettings = false
                    showStore = false
                    openModule = null
                    showPlayer = false
                }
            )
        }
    }
}

@Composable
fun NavBar(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        Icons.Rounded.Home to "Inicio",
        Icons.Rounded.Search to "Buscar",
        Icons.Rounded.LibraryMusic to "Biblioteca",
        Icons.Rounded.Extension to "Módulos"
    )
    val shape = RoundedCornerShape(33.dp)
    Row(
        Modifier.fillMaxWidth().height(66.dp)
            .clip(shape)
            .background(CardColor.copy(alpha = 0.97f))
            .border(0.5.dp, Cocoa.copy(alpha = 0.10f), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .clip(RoundedCornerShape(27.dp))
                    .background(if (sel) Surface2 else Color.Transparent)
                    .tap { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, label, tint = if (sel) Cocoa else CocoaSoft, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
fun Welcome(onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(120.dp).clip(RoundedCornerShape(28.dp)).background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(24.dp))
        Text("Mochi Music", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Cocoa, letterSpacing = (-0.8).sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tu música FLAC, en calidad real.\nNecesito permiso para ver tus canciones.",
            textAlign = TextAlign.Center, color = CocoaSoft, fontSize = 16.sp
        )
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier.clip(RoundedCornerShape(14.dp)).background(PinkDeep).tap(onClick = onGrant)
                .padding(horizontal = 36.dp, vertical = 14.dp)
        ) { Text("Dar permiso", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
    }
}
