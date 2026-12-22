# Source file 08: `app/src/main/java/org/qaz/gemstone/app/MainActivity.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/app/MainActivity.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import org.qaz.gemstone.R
import org.qaz.gemstone.backend.UnconfiguredLinuxGuestBackend
import org.qaz.gemstone.data.WorkspaceBrowser
import org.qaz.gemstone.data.WorkspaceEntry
import org.qaz.gemstone.data.WorkspaceStore
import org.qaz.gemstone.terminal.AnsiStreamFilter
import org.qaz.gemstone.terminal.QazPtySession
import org.qaz.gemstone.terminal.QazTerminalHome

private val QazBackground = Color(0xFF08091B)
private val QazPanel = Color(0xE8151935)
private val QazCyan = Color(0xFF43D9FF)
private val QazViolet = Color(0xFF9D75FF)
private val QazMagenta = Color(0xFFFF58D8)
private val QazText = Color(0xFFF3F3FF)
private val QazMuted = Color(0xFFADB5D5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QazGemstoneTheme {
                QazGemstoneApp()
            }
        }
    }
}

private enum class QazPage(val title: String) {
    HOME("Home"), FILES("Files"), TERMINAL("GEMSTONE"), SYSTEM("System"),
    SETTINGS("Settings"), AI_LAB("AI Lab"), LEARNING("Learning"),
    BROWSER("Browser"), GAMES("Games"), UPDATES("Updates"),
    DIAGNOSTICS("Diagnostics"), DEVICES("Devices"), HELP("Help"), RESCUE("Rescue"),
}

private data class AppTile(val title: String, val icon: Int, val page: QazPage, val subtitle: String)

private val appTiles = listOf(
    AppTile("Files", R.drawable.qaz_icon_files, QazPage.FILES, "Workspace browser"),
    AppTile("Terminal", R.drawable.qaz_icon_terminal, QazPage.TERMINAL, "GEMSTONE console"),
    AppTile("Rescue", R.drawable.qaz_icon_rescue, QazPage.RESCUE, "Recovery tools"),
    AppTile("AI Lab", R.drawable.qaz_icon_ai_lab, QazPage.AI_LAB, "Local AI workspace"),
    AppTile("Learning", R.drawable.qaz_icon_learning, QazPage.LEARNING, "Courses and notes"),
    AppTile("Browser", R.drawable.qaz_icon_browser, QazPage.BROWSER, "Web entry point"),
    AppTile("Games", R.drawable.qaz_icon_games, QazPage.GAMES, "RPG workspace"),
    AppTile("System", R.drawable.qaz_icon_system, QazPage.SYSTEM, "Device overview"),
    AppTile("Devices", R.drawable.qaz_icon_devices, QazPage.DEVICES, "Hardware adapters"),
    AppTile("Storage", R.drawable.qaz_icon_storage, QazPage.FILES, "Shared workspace"),
    AppTile("Updates", R.drawable.qaz_icon_updates, QazPage.UPDATES, "Release status"),
    AppTile("Settings", R.drawable.qaz_icon_settings, QazPage.SETTINGS, "App preferences"),
)

@Composable
private fun QazGemstoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = QazCyan,
            secondary = QazMagenta,
            tertiary = QazViolet,
            background = QazBackground,
            surface = QazPanel,
            onPrimary = QazBackground,
            onBackground = QazText,
            onSurface = QazText,
        ),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QazGemstoneApp() {
    val context = LocalContext.current
    val workspaceStore = remember { WorkspaceStore(context) }
    val guestBackend = remember { UnconfiguredLinuxGuestBackend() }
    var selectedPage by rememberSaveable { mutableStateOf(QazPage.HOME) }
    var workspaceUri by remember { mutableStateOf(workspaceStore.getTreeUri()) }
    var wallpaperName by rememberSaveable { mutableStateOf("midnight") }
    var workspaceError by remember { mutableStateOf<String?>(null) }

    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
                workspaceStore.saveTreeUri(uri)
                workspaceUri = uri
                workspaceError = null
            } catch (securityException: SecurityException) {
                workspaceError = "Android did not grant persistent access: ${securityException.message ?: "permission denied"}"
            }
        }
    }

    val workspaceName = workspaceUri?.let { DocumentFile.fromTreeUri(context, it)?.name }
        ?: "No shared workspace selected"

    Scaffold(
        containerColor = QazBackground,
        bottomBar = {
            QazBottomBar(selectedPage = selectedPage, onSelect = { selectedPage = it })
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QazBackground)
                .padding(contentPadding),
        ) {
            QazTopBar(page = selectedPage, onHome = { selectedPage = QazPage.HOME })
            AnimatedContent(targetState = selectedPage, label = "qaz-page") { page ->
                when (page) {
                    QazPage.HOME -> HomeScreen(
                        wallpaperName = wallpaperName,
                        onOpen = { selectedPage = it },
                        workspaceName = workspaceName,
                        guestAvailable = guestBackend.status().available,
                    )
                    QazPage.TERMINAL -> TerminalScreen(workspaceName = workspaceName)
                    QazPage.FILES -> FilesScreen(
                        workspaceUri = workspaceUri,
                        workspaceName = workspaceName,
                        error = workspaceError,
                        onChooseWorkspace = { treePicker.launch(workspaceUri) },
                        onClearWorkspace = {
                            workspaceUri?.let { uri ->
                                try {
                                    context.contentResolver.releasePersistableUriPermission(
                                        uri,
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                                    )
                                } catch (_: SecurityException) {
                                    // The saved URI is still cleared; Android may already have revoked it.
                                }
                            }
                            workspaceStore.clear()
                            workspaceUri = null
                        },
                    )
                    QazPage.SYSTEM -> SystemScreen(guestBackend = guestBackend)
                    QazPage.SETTINGS -> SettingsScreen(
                        wallpaperName = wallpaperName,
                        onWallpaperChange = { wallpaperName = it },
                    )
                    else -> FeatureScreen(page = page, onBack = { selectedPage = QazPage.HOME })
                }
            }
        }
    }
}

@Composable
private fun QazTopBar(page: QazPage, onHome: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(QazBackground)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.clickable(onClick = onHome)) {
            Text("QAZ", color = QazCyan, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("RESCUE  +  GEMSTONE", color = QazMuted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(page.title.uppercase(), color = QazText, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text("ANDROID HOST  ·  ROOTLESS", color = QazCyan, fontSize = 9.sp)
        }
    }
}

@Composable
private fun QazBottomBar(selectedPage: QazPage, onSelect: (QazPage) -> Unit) {
    NavigationBar(
        containerColor = Color(0xFF0D1026),
        contentColor = QazText,
        windowInsets = WindowInsets.navigationBars,
    ) {
        val items = listOf(
            Triple(QazPage.HOME, R.drawable.qaz_icon_home, "Home"),
            Triple(QazPage.FILES, R.drawable.qaz_icon_files, "Files"),
            Triple(QazPage.TERMINAL, R.drawable.qaz_icon_terminal, "Terminal"),
            Triple(QazPage.SYSTEM, R.drawable.qaz_icon_system, "System"),
        )
        items.forEach { (page, icon, label) ->
            NavigationBarItem(
                selected = selectedPage == page,
                onClick = { onSelect(page) },
                icon = { Image(painterResource(icon), contentDescription = label, modifier = Modifier.size(26.dp)) },
                label = { Text(label, fontSize = 10.sp) },
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = QazCyan,
                    selectedTextColor = QazCyan,
                    indicatorColor = Color(0xFF202A4B),
                    unselectedIconColor = QazMuted,
                    unselectedTextColor = QazMuted,
                ),
            )
        }
    }
}

@Composable
private fun HomeScreen(
    wallpaperName: String,
    onOpen: (QazPage) -> Unit,
    workspaceName: String,
    guestAvailable: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        HeroPanel(wallpaperName = wallpaperName)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("APPLICATION BUBBLES", color = QazCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text("12 MODULES", color = QazMuted, fontSize = 9.sp)
        }
        Spacer(Modifier.height(8.dp))
        appTiles.chunked(3).forEach { rowTiles ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                rowTiles.forEach { tile ->
                    AppBubble(tile = tile, modifier = Modifier.weight(1f), onClick = { onOpen(tile.page) })
                }
                repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(9.dp))
        }
        StatusPanel(
            workspaceName = workspaceName,
            guestStatus = if (guestAvailable) "GUEST READY" else "GUEST NOT CONFIGURED",
            onSystem = { onOpen(QazPage.SYSTEM) },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "QAZ Android is a standalone host app. Linux guest execution is a separate optional backend and is not active in this preview.",
            color = QazMuted,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(bottom = 10.dp),
        )
    }
}

@Composable
private fun HeroPanel(wallpaperName: String) {
    val wallpaper = if (wallpaperName == "classic") R.drawable.qaz_wallpaper_classic else R.drawable.qaz_wallpaper_midnight
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(205.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, QazViolet.copy(alpha = 0.58f), RoundedCornerShape(22.dp)),
    ) {
        Image(
            painter = painterResource(wallpaper),
            contentDescription = "QAZ Neon District cyberpunk night city wallpaper",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x9910132C), Color(0x2210132C), Color(0xF2070817)),
                    ),
                ),
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text("NEON DISTRICT", color = QazCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Your workspace.\nYour system.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp)
            Text("LIVE  ·  RESCUE  ·  EXPLORE", color = Color(0xFFDDE6FF), fontSize = 9.sp, letterSpacing = 1.3.sp)
        }
        Surface(
            color = Color(0xCC10142C),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
        ) {
            Text("ANDROID PREVIEW", color = QazCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
    }
}

@Composable
private fun AppBubble(tile: AppTile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(17.dp))
            .background(QazPanel)
            .border(1.dp, Color(0xFF30375D), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(tile.icon), contentDescription = tile.title, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(5.dp))
        Text(tile.title, color = QazText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(tile.subtitle, color = QazMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusPanel(workspaceName: String, guestStatus: String, onSystem: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSystem),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11162F)),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("HOST STATUS", color = QazCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.3.sp)
                Text("VIEW DETAILS  ›", color = QazViolet, fontSize = 9.sp)
            }
            Spacer(Modifier.height(9.dp))
            StatusLine("PLATFORM", "Android · ${Build.VERSION.SDK_INT}")
            StatusLine("GUEST BACKEND", guestStatus)
            StatusLine("WORKSPACE", workspaceName)
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Text(label, color = QazMuted, fontSize = 9.sp)
        Spacer(Modifier.width(12.dp))
        Text(value, color = QazText, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
private fun TerminalScreen(workspaceName: String) {
    val context = LocalContext.current
    val privateHome = remember(context) { QazTerminalHome.prepare(context) }
    var command by rememberSaveable { mutableStateOf("") }
    var transcript by remember { mutableStateOf("QAZ GEMSTONE · Android local shell\n" +
        "App-owned PTY · /system/bin/sh · no Termux · no root\n\n") }
    var shellStatus by remember { mutableStateOf("STARTING") }
    var sessionGeneration by rememberSaveable { mutableStateOf(0) }
    val ansiFilter = remember(sessionGeneration) { AnsiStreamFilter() }
    val scrollState = rememberScrollState()

    val session = remember(sessionGeneration, privateHome) {
        QazPtySession(
            onOutput = { rawChunk ->
                val visible = ansiFilter.append(rawChunk)
                if (visible.isNotEmpty()) {
                    transcript = (transcript + visible).takeLast(80_000)
                }
            },
            onState = { shellStatus = it },
        )
    }

    LaunchedEffect(session) {
        session.start(home = privateHome, columns = 100, rows = 30)
    }
    DisposableEffect(session) {
        onDispose { session.close() }
    }
    LaunchedEffect(transcript) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Image(painterResource(R.drawable.qaz_icon_terminal), contentDescription = null, modifier = Modifier.size(42.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("GEMSTONE TERMINAL", color = QazCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("NATIVE ANDROID PTY · ROOTLESS", color = QazMuted, fontSize = 9.sp)
                }
            }
            TextButton(onClick = {
                transcript = "QAZ GEMSTONE · Android local shell\nRestarting session…\n\n"
                shellStatus = "RESTARTING"
                sessionGeneration += 1
            }) { Text("RESTART", color = QazMagenta, fontSize = 10.sp) }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            shellStatus,
            color = if (shellStatus.startsWith("RUNNING")) QazCyan else QazMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text("HOME  ${privateHome.absolutePath}", color = QazMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("SHARED FOLDER  $workspaceName  ·  SAF access is managed separately", color = QazMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))

        Card(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF050711)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF30375D)),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(12.dp),
            ) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text = transcript,
                        color = Color(0xFFD9E2FF),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { session.sendControl(3) }) { Text("CTRL+C", color = QazMagenta, fontSize = 9.sp) }
            TextButton(onClick = { session.sendTab() }) { Text("TAB", color = QazCyan, fontSize = 9.sp) }
            TextButton(onClick = { session.sendControl(4) }) { Text("CTRL+D", color = QazMagenta, fontSize = 9.sp) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { transcript = "" }) { Text("CLEAR VIEW", color = QazMuted, fontSize = 9.sp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Command / line input") },
                placeholder = { Text("qaz-help") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (command.isNotBlank()) session.sendLine(command)
                    command = ""
                }),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (command.isNotBlank()) session.sendLine(command)
                    command = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazBackground),
                shape = RoundedCornerShape(14.dp),
            ) { Text("SEND", fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "QAZ owns the terminal UI, PTY bridge, session lifecycle and startup commands. The command interpreter is Android's built-in /system/bin/sh, running with this app's UID and Android sandbox restrictions. This is not Bash or a full Linux distribution.",
            color = QazMuted,
            fontSize = 8.sp,
            lineHeight = 12.sp,
        )
    }
}

@Composable
private fun FilesScreen(
    workspaceUri: android.net.Uri?,
    workspaceName: String,
    error: String?,
    onChooseWorkspace: () -> Unit,
    onClearWorkspace: () -> Unit,
) {
    val context = LocalContext.current
    var entries by remember(workspaceUri) { mutableStateOf<List<WorkspaceEntry>>(emptyList()) }
    var listingError by remember(workspaceUri) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(workspaceUri) {
        if (workspaceUri != null) {
            try {
                entries = WorkspaceBrowser.listTopLevel(context, workspaceUri)
                listingError = null
            } catch (exception: Exception) {
                listingError = exception.message ?: "Unable to read selected folder"
                entries = emptyList()
            }
        } else {
            entries = emptyList()
            listingError = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("FILE MANAGEMENT", color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(7.dp))
        Text("Android grants access only to the folder you select. QAZ does not request unrestricted storage access.", color = QazMuted, fontSize = 10.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(13.dp))
        Card(colors = CardDefaults.cardColors(containerColor = QazPanel), shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("SHARED WORKSPACE", color = QazMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(workspaceName, color = QazText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onChooseWorkspace, colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazBackground)) { Text("Choose folder") }
                    if (workspaceUri != null) TextButton(onClick = onClearWorkspace) { Text("Disconnect", color = QazMagenta) }
                }
            }
        }
        if (error != null) Text(error, color = QazMagenta, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
        if (listingError != null) Text(listingError!!, color = QazMagenta, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(13.dp))
        Text("FOLDER CONTENTS", color = QazCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        if (workspaceUri == null) {
            Text("Select a folder to connect it to QAZ.", color = QazMuted, fontSize = 11.sp)
        } else if (entries.isEmpty()) {
            Text("No visible items, or this folder is empty.", color = QazMuted, fontSize = 11.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(entries) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(QazPanel).padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (entry.isDirectory) "▰" else "▤", color = QazCyan, fontSize = 17.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, color = QazText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (entry.isDirectory) "Folder" else "File · ${entry.sizeBytes ?: 0L} bytes", color = QazMuted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemScreen(guestBackend: UnconfiguredLinuxGuestBackend) {
    val status = guestBackend.status()
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("DEVICE & RUNTIME", color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(12.dp))
        InfoCard("ANDROID HOST", listOf(
            "Device" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Android API" to Build.VERSION.SDK_INT.toString(),
            "Release" to (Build.VERSION.RELEASE ?: "Unknown"),
            "CPU ABI" to (Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"),
        ))
        Spacer(Modifier.height(10.dp))
        InfoCard("LINUX GUEST BACKEND", listOf(
            "Adapter" to guestBackend.displayName,
            "Available" to status.available.toString(),
            "Running" to status.running.toString(),
            "Status" to status.detail,
        ))
        Spacer(Modifier.height(10.dp))
        Text("QAZ's Android host runs under normal Android app permissions. A Linux guest, if added, must have its own tested runtime and security boundary.", color = QazMuted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun InfoCard(title: String, rows: List<Pair<String, String>>) {
    Card(colors = CardDefaults.cardColors(containerColor = QazPanel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = QazCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            rows.forEach { (label, value) ->
                Text(label, color = QazMuted, fontSize = 9.sp)
                Text(value, color = QazText, fontSize = 11.sp, lineHeight = 15.sp)
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun SettingsScreen(wallpaperName: String, onWallpaperChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("PERSONALIZATION", color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(13.dp))
        Text("Wallpaper family", color = QazText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = wallpaperName == "midnight", onClick = { onWallpaperChange("midnight") }, label = { Text("Midnight Signal") })
            FilterChip(selected = wallpaperName == "classic", onClick = { onWallpaperChange("classic") }, label = { Text("Classic Neon") })
        }
        Spacer(Modifier.height(12.dp))
        Text("The setting changes the app's home hero artwork. Full Android system wallpaper integration is a later adapter.", color = QazMuted, fontSize = 10.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(18.dp))
        InfoCard("APP BOUNDARIES", listOf(
            "Root access" to "Not requested",
            "Termux dependency" to "None",
            "Shared storage" to "User-selected SAF folder",
            "Linux guest" to "Optional future backend",
        ))
    }
}

@Composable
private fun FeatureScreen(page: QazPage, onBack: () -> Unit) {
    val description = when (page) {
        QazPage.AI_LAB -> "A landing area for local or remote AI adapters. Model loading and inference are not included in this Android preview."
        QazPage.LEARNING -> "A future home for QAZ learning modules, course progress and offline reference materials."
        QazPage.BROWSER -> "Browser actions will use Android's installed browser through explicit intents. A built-in browser is not included yet."
        QazPage.GAMES -> "The RPG-style workspace layer is reserved for QAZ projects, character panels and game integrations."
        QazPage.UPDATES -> "Signed update manifests, verification and rollback are planned. No self-updater is enabled in this preview."
        QazPage.DIAGNOSTICS -> "Device inventory and non-invasive diagnostics will be exposed through Android framework APIs with user-visible permission boundaries."
        QazPage.DEVICES -> "Device adapters will use supported Android APIs. Hardware access is capability-based and never assumed."
        QazPage.HELP -> "QAZ GEMSTONE Android host preview. Linux guest support remains a separately tested backend."
        QazPage.RESCUE -> "This Android page is informational. The Arch-based QAZ Rescue environment remains a separate x86-64 Linux product."
        else -> "This QAZ module is scaffolded for future platform-specific integration."
    }
    Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        Text(page.title.uppercase(), color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = QazPanel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(description, color = QazText, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                Text("MODULE STATUS: SCAFFOLDED", color = QazViolet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazBackground)) {
            Text("Back to QAZ Home")
        }
    }
}
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
