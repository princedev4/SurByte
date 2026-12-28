package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.BuildConfig
import com.surbyte.music.R
import com.surbyte.music.model.AccentMode
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.EqPreset
import com.surbyte.music.model.ThemeMode
import com.surbyte.music.source.SourceHealthState
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.theme.SurByteColors

private enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    INTEGRATIONS("Account & Integrations"),
    SOURCES("Sources"),
    AUDIO("Audio & Equalizer"),
    PLAYBACK("Playback"),
    CONTENT("Content Preferences"),
    APPEARANCE("Appearance"),
    LOCAL("Local Music"),
    STORAGE("Storage & Updates"),
    BACKUP("Backup and Restore"),
    PRIVACY("Privacy & Data"),
}

private data class SettingsNavRow(
    val page: SettingsPage,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val keywords: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: UiState,
    onDismiss: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onClearHistory: () -> Unit,
    onClearSearches: () -> Unit,
    onResetSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportBackup: () -> String,
    onImportBackup: (String) -> Boolean,
    onCheckSources: () -> Unit,
    onMoveSourcePriority: (String, Int) -> Unit = { _, _ -> },
    onResetSourcePriority: () -> Unit = {},
    onOpenLocalLibrary: () -> Unit = {},
) {
    val context = LocalContext.current
    val accent = state.accentColor
    val s = state.settings
    val bg = Color.Black
    val cardBg = Color(0xFF151519)
    val dividerColor = Color(0x16FFFFFF)

    var activePage by remember { mutableStateOf(SettingsPage.ROOT) }
    var searchQuery by remember { mutableStateOf("") }
    var importDialogOpen by remember { mutableStateOf(false) }
    var importStatus by remember { mutableStateOf<String?>(null) }

    // Intercept Android swipe-back / back button cleanly!
    BackHandler {
        if (importDialogOpen) {
            importDialogOpen = false
        } else if (activePage != SettingsPage.ROOT) {
            activePage = SettingsPage.ROOT
        } else {
            onDismiss()
        }
    }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    val topRows = listOf(
        SettingsNavRow(
            SettingsPage.INTEGRATIONS,
            "Account & integrations",
            if (s.listenBrainzToken.isNotBlank()) "ListenBrainz connected" else "ListenBrainz & developer links",
            Icons.Filled.AccountCircle,
            "account integrations listenbrainz scrobble github linkedin",
        )
    )

    val audioRows = listOf(
        SettingsNavRow(
            SettingsPage.SOURCES,
            "Sources",
            "Audius, Local, Jamendo, Subsonic, YouTube & Previews",
            Icons.Filled.Extension,
            "sources music audius jamendo itunes preview youtube subsonic navidrome server",
        ),
        SettingsNavRow(
            SettingsPage.AUDIO,
            "Audio & Equalizer",
            "5-band hardware EQ, Bass Boost, Virtualizer",
            Icons.Filled.GraphicEq,
            "audio equalizer eq bass boost virtualizer skip silence stats dsp",
        ),
    )

    val prefRows = listOf(
        SettingsNavRow(
            SettingsPage.PLAYBACK,
            "Playback",
            "Resume, speed & listening behavior",
            Icons.Filled.PlayCircleOutline,
            "playback resume speed crossfade skip silence",
        ),
        SettingsNavRow(
            SettingsPage.CONTENT,
            "Content Preferences",
            if (s.itunesSourceEnabled) "All genres • 30s previews ON" else "Full-length songs only",
            Icons.Filled.Tune,
            "content preferences genre lyrics font previews bhojpuri hindi punjabi phonk",
        ),
        SettingsNavRow(
            SettingsPage.APPEARANCE,
            "Appearance",
            "Theme, accent color & compact mode",
            Icons.Filled.Palette,
            "appearance theme color accent amoled black compact",
        ),
        SettingsNavRow(
            SettingsPage.LOCAL,
            "Local music",
            "${state.localTracks.size} tracks • ${state.localFolders.size} folders",
            Icons.Filled.FolderOpen,
            "local music folders mp3 flac wav device storage",
        ),
        SettingsNavRow(
            SettingsPage.STORAGE,
            "Updates & version",
            "SurByte v${BuildConfig.VERSION_NAME}",
            Icons.Filled.Storage,
            "updates version github release download apk storage",
        ),
        SettingsNavRow(
            SettingsPage.BACKUP,
            "Backup and Restore",
            "Export / import playlists & favorites",
            Icons.Filled.Backup,
            "backup restore export import json playlists favorites",
        ),
        SettingsNavRow(
            SettingsPage.PRIVACY,
            "Privacy & data",
            "Analytics, history & reset settings",
            Icons.Filled.Shield,
            "privacy analytics history search clear reset",
        ),
    )

    val q = searchQuery.trim().lowercase()
    val allRows = topRows + audioRows + prefRows
    val filteredRows = if (q.isEmpty()) emptyList() else allRows.filter {
        it.title.lowercase().contains(q) ||
            (it.subtitle?.lowercase()?.contains(q) == true) ||
            it.keywords.contains(q)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal floating circular back button (matches user's reference style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C22))
                    .border(1.dp, Color(0x18FFFFFF), CircleShape)
                    .clickable {
                        if (activePage != SettingsPage.ROOT) activePage = SettingsPage.ROOT else onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (activePage != SettingsPage.ROOT) {
                Text(
                    activePage.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnimatedContent(
                targetState = activePage,
                transitionSpec = {
                    val forward = targetState != SettingsPage.ROOT
                    if (forward) {
                        (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(180))) togetherWith
                            fadeOut(tween(140))
                    } else {
                        fadeIn(tween(180)) togetherWith
                            (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(140)))
                    }
                },
                label = "settingsPage",
            ) { page ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (page) {
                SettingsPage.ROOT -> {
                    Text(
                        "Settings",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.8).sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )

                    // Search settings bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1B1B20))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF8B8B95), modifier = Modifier.size(20.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Search settings", color = Color(0xFF8B8B95), fontSize = 15.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color(0xFF8B8B95), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (q.isNotEmpty()) {
                        SettingsGroupCard(cardBg) {
                            if (filteredRows.isEmpty()) {
                                Text(
                                    "No settings match \"$searchQuery\"",
                                    color = SurByteColors.TextSecondary,
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.padding(16.dp),
                                )
                            } else {
                                filteredRows.forEachIndexed { idx, row ->
                                    NavRowItem(row) {
                                        searchQuery = ""
                                        activePage = row.page
                                    }
                                    if (idx < filteredRows.lastIndex) {
                                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 52.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        // Top Group (Account & Integrations)
                        SettingsGroupCard(cardBg) {
                            topRows.forEach { row ->
                                NavRowItem(row) { activePage = row.page }
                            }
                        }

                        // AUDIO QUALITY section
                        SectionLabel("AUDIO QUALITY")
                        SettingsGroupCard(cardBg) {
                            audioRows.forEachIndexed { idx, row ->
                                NavRowItem(row) { activePage = row.page }
                                if (idx < audioRows.lastIndex) {
                                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 52.dp))
                                }
                            }
                            HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 16.dp, end = 16.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Include 30s Previews (iTunes)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (s.itunesSourceEnabled) "Shows all commercial songs (0:30 preview)" else "Hidden — full-length songs only",
                                        color = Color(0xFF8B8B95),
                                        fontSize = 12.sp,
                                    )
                                }
                                Switch(
                                    checked = s.itunesSourceEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(itunesSourceEnabled = v) } },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White),
                                )
                            }
                        }

                        // Preferences grouped card
                        SettingsGroupCard(cardBg) {
                            prefRows.forEachIndexed { idx, row ->
                                NavRowItem(row) { activePage = row.page }
                                if (idx < prefRows.lastIndex) {
                                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 52.dp))
                                }
                            }
                        }

                        // Clean minimal SurByte footer (matching screenshot 3)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("SurByte ${BuildConfig.VERSION_NAME}", color = Color(0xFF8B8B95), fontSize = 13.sp)
                                Text(
                                    "GitHub",
                                    color = Color(0xFFD2D2DA),
                                    fontSize = 13.sp,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable { openUrl(AppCatalog.DEVELOPER_GITHUB) },
                                )
                                Text(
                                    "LinkedIn",
                                    color = Color(0xFFD2D2DA),
                                    fontSize = 13.sp,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable { openUrl(AppCatalog.DEVELOPER_LINKEDIN) },
                                )
                            }
                            Text(
                                "Developed by Prince Dev (@princedev4) • Open Source (MIT)",
                                color = Color(0xFF666670),
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }

                SettingsPage.INTEGRATIONS -> {
                    SettingsCard(cardBg) {
                        Text("ListenBrainz Scrobbling", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Paste your ListenBrainz User Token to scrobble tracks automatically.", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = s.listenBrainzToken,
                            onValueChange = { tok -> onUpdateSettings { it.copy(listenBrainzToken = tok) } },
                            placeholder = { Text("ListenBrainz token", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SettingsCard(cardBg) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(
                                painter = painterResource(R.drawable.surbyte_logo),
                                contentDescription = "SurByte logo",
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)),
                            )
                            Column {
                                Text("Prince Dev", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                Text("@princedev4 • SurByte Creator", color = SurByteColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                        SocialRow("GitHub", "github.com/princedev4", Color(0xFF1F242C), Icons.Filled.Code) {
                            openUrl(AppCatalog.DEVELOPER_GITHUB)
                        }
                        SocialRow("LinkedIn", "linkedin.com/in/prince-kumar-7916383a1", SurByteColors.LinkedIn, Icons.Filled.Work) {
                            openUrl(AppCatalog.DEVELOPER_LINKEDIN)
                        }
                    }
                }

                SettingsPage.SOURCES -> {
                    val orderedIds = (s.sourcePriority + AppSettings.DEFAULT_SOURCE_PRIORITY).distinct()
                    fun sourceTitle(id: String): String = when (id) {
                        "local" -> "Local Device Music"
                        "jellyfin" -> "Jellyfin Server"
                        "subsonic" -> "Subsonic / Navidrome"
                        "custom" -> s.customSourceName.ifBlank { "Custom JSON Plugin" }
                        "audius" -> "Audius (Full-Length HD)"
                        "jamendo" -> "Jamendo (Creative Commons)"
                        "youtube" -> "YouTube (Official Embed)"
                        "itunes" -> "iTunes (30s Previews)"
                        else -> id
                    }

                    SettingsCard(cardBg) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Extension Priority Order", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Top sources appear first in Home & Search", color = Color(0xFF8B8B95), fontSize = 11.5.sp)
                            }
                            Text(
                                "Reset",
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable(onClick = onResetSourcePriority),
                            )
                        }
                        orderedIds.forEachIndexed { idx, sid ->
                            val health = state.sourceHealth.firstOrNull { it.sourceId == sid }
                            val dotColor = when (health?.state) {
                                SourceHealthState.READY -> Color(0xFF34D399)
                                SourceHealthState.NEEDS_SETUP -> Color(0xFFF4B942)
                                SourceHealthState.ERROR -> SurByteColors.Danger
                                else -> Color(0xFF6B6B76)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0x14FFFFFF))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("#${idx + 1}", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sourceTitle(sid), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    health?.let { h ->
                                        Text(
                                            h.message + (h.latencyMs?.let { " • ${it}ms" } ?: ""),
                                            color = Color(0xFF8B8B95),
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onMoveSourcePriority(sid, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) Color.White else Color(0x44FFFFFF), modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onMoveSourcePriority(sid, 1) },
                                    enabled = idx < orderedIds.lastIndex,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = if (idx < orderedIds.lastIndex) Color.White else Color(0x44FFFFFF), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .border(1.dp, accent, RoundedCornerShape(13.dp))
                                .clickable(enabled = !state.checkingSources, onClick = onCheckSources)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.checkingSources) CircularProgressIndicator(color = accent, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text("Health Check All Extensions", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    SettingsCard(cardBg) {
                        SettingToggle("Local Device Music (MediaStore)", "MP3, FLAC, M4A, WAV & OGG on phone", s.localSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(localSourceEnabled = v) }
                        }
                        SettingToggle("Audius (Full-Length HD)", "Free public catalog • No API key needed", s.audiusSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(audiusSourceEnabled = v) }
                        }
                        SettingToggle("Global Catalog (iTunes 30s Previews)", "Off = Full-length songs only", s.itunesSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(itunesSourceEnabled = v) }
                        }
                        SettingToggle("Jamendo (Creative Commons)", "600K+ legal full tracks via API v3.0", s.jamendoSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(jamendoSourceEnabled = v) }
                        }
                        OutlinedTextField(
                            value = s.jamendoClientId,
                            onValueChange = { cid -> onUpdateSettings { it.copy(jamendoClientId = cid) } },
                            placeholder = { Text("Jamendo Client ID (developer.jamendo.com)", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Get free Jamendo Client ID",
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { openUrl("https://developer.jamendo.com") },
                        )
                    }

                    SettingsCard(cardBg) {
                        SettingToggle("Jellyfin Server (Native Audio)", "Stream your self-hosted FLAC/MP3 library", s.jellyfinSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(jellyfinSourceEnabled = v) }
                        }
                        OutlinedTextField(
                            value = s.jellyfinServerUrl,
                            onValueChange = { u -> onUpdateSettings { it.copy(jellyfinServerUrl = u) } },
                            placeholder = { Text("https://jellyfin.example.com", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = s.jellyfinApiKey,
                            onValueChange = { k -> onUpdateSettings { it.copy(jellyfinApiKey = k) } },
                            placeholder = { Text("Jellyfin API Key", color = SurByteColors.TextMuted) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = s.jellyfinUserId,
                            onValueChange = { u -> onUpdateSettings { it.copy(jellyfinUserId = u) } },
                            placeholder = { Text("Optional User ID", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SettingsCard(cardBg) {
                        SettingToggle("Subsonic / Navidrome Server", "Stream personal full-length FLAC/MP3 server", s.subsonicSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(subsonicSourceEnabled = v) }
                        }
                        OutlinedTextField(
                            value = s.subsonicServerUrl,
                            onValueChange = { u -> onUpdateSettings { it.copy(subsonicServerUrl = u) } },
                            placeholder = { Text("https://music.example.com", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = s.subsonicUsername,
                            onValueChange = { u -> onUpdateSettings { it.copy(subsonicUsername = u) } },
                            placeholder = { Text("Server Username", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = s.subsonicPassword,
                            onValueChange = { p -> onUpdateSettings { it.copy(subsonicPassword = p) } },
                            placeholder = { Text("Server Password / Token", color = SurByteColors.TextMuted) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SettingsCard(cardBg) {
                        SettingToggle("Custom JSON Plugin (HTTPS Feed)", "Plug in any open/authorized JSON catalog", s.customSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(customSourceEnabled = v) }
                        }
                        OutlinedTextField(
                            value = s.customSourceName,
                            onValueChange = { n -> onUpdateSettings { it.copy(customSourceName = n) } },
                            placeholder = { Text("Plugin Name (e.g. My Catalog)", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = s.customSourceUrl,
                            onValueChange = { u -> onUpdateSettings { it.copy(customSourceUrl = u) } },
                            placeholder = { Text("https://host/tracks.json?q={q}", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Schema: { tracks: [{ id, title, artist, durationSec, artworkUrl, streamUrl }] }",
                            color = Color(0xFF8B8B95),
                            fontSize = 10.5.sp,
                        )
                    }

                    SettingsCard(cardBg) {
                        SettingToggle("YouTube (Official Embed Player)", "Paste any YouTube URL, or add free API v3 key", s.youtubeSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(youtubeSourceEnabled = v) }
                        }
                        OutlinedTextField(
                            value = s.youtubeApiKey,
                            onValueChange = { k -> onUpdateSettings { it.copy(youtubeApiKey = k) } },
                            placeholder = { Text("Optional YouTube Data API v3 Key", color = SurByteColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Get free YouTube API Key",
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { openUrl("https://console.cloud.google.com/apis/library/youtube.googleapis.com") },
                        )
                    }
                }

                SettingsPage.AUDIO -> {
                    SettingsCard(cardBg) {
                        SettingToggle("Enable Hardware Equalizer", "Real Android AudioEffect 5-band EQ", s.eqEnabled, accent) { v ->
                            onUpdateSettings { it.copy(eqEnabled = v) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            EqPreset.entries.forEach { preset ->
                                val active = s.eqPreset == preset.id
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) accent else Color(0x16FFFFFF))
                                        .clickable { onUpdateSettings { it.copy(eqPreset = preset.id, eqEnabled = preset != EqPreset.FLAT) } }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(preset.label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("Bass Boost (${s.bassBoostStrength / 10}%)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = s.bassBoostStrength.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(bassBoostStrength = v.toInt()) } },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent),
                        )
                        Text("Spatial Virtualizer (${s.virtualizerStrength / 10}%)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = s.virtualizerStrength.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(virtualizerStrength = v.toInt()) } },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent),
                        )
                        SettingToggle("Skip Silence", "Automatically skip silent pauses", s.skipSilence, accent) { v ->
                            onUpdateSettings { it.copy(skipSilence = v) }
                        }
                        SettingToggle("Stats for Nerds", "Show live engine card in Audio panel", s.showStats, accent) { v ->
                            onUpdateSettings { it.copy(showStats = v) }
                        }
                    }
                }

                SettingsPage.PLAYBACK -> {
                    SettingsCard(cardBg) {
                        SettingToggle("Resume on App Launch", "Restore last song, queue & position", s.resumeOnLaunch, accent) { v ->
                            onUpdateSettings { it.copy(resumeOnLaunch = v) }
                        }
                        SettingToggle("Skip Silence", "Skip quiet intros and silences", s.skipSilence, accent) { v ->
                            onUpdateSettings { it.copy(skipSilence = v) }
                        }
                        Text("Default Playback Speed: ${s.playbackSpeed}×", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Change speed & sleep timer live from Now Playing → Audio.", color = SurByteColors.TextMuted, fontSize = 12.sp)
                    }
                }

                SettingsPage.CONTENT -> {
                    SettingsCard(cardBg) {
                        SettingToggle("Show 30s Previews (iTunes)", "Off = hide 0:30 previews and show full songs only", s.itunesSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(itunesSourceEnabled = v) }
                        }
                        SettingToggle("Auto-Fetch Synced Lyrics", "Load LRCLIB lyrics automatically", s.autoFetchLyrics, accent) { v ->
                            onUpdateSettings { it.copy(autoFetchLyrics = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("sm" to "Small", "md" to "Medium", "lg" to "Large").forEach { (id, lbl) ->
                                val active = s.lyricsFontSize == id
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) accent else Color(0x16FFFFFF))
                                        .clickable { onUpdateSettings { it.copy(lyricsFontSize = id) } }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("Default Home Genre", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("All", "Bhojpuri", "Bollywood", "Punjabi", "Old Hindi", "Haryanvi", "Phonk", "Lo-Fi").forEach { g ->
                                val active = s.defaultHomeGenre == g
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) accent else Color(0x16FFFFFF))
                                        .clickable { onUpdateSettings { it.copy(defaultHomeGenre = g) } }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Text(g, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                SettingsPage.APPEARANCE -> {
                    SettingsCard(cardBg) {
                        Text("Theme Mode", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { tm ->
                                val active = s.themeMode == tm.id
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) accent else Color(0x16FFFFFF))
                                        .clickable { onUpdateSettings { it.copy(themeMode = tm.id) } }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(tm.label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("Accent Color", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccentMode.entries.forEach { mode ->
                                val active = s.accentMode == mode.id
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) Color(0x22FFFFFF) else Color(0x12FFFFFF))
                                        .border(1.dp, if (active) Color(mode.hex) else Color(0x18FFFFFF), CircleShape)
                                        .clickable { onUpdateSettings { it.copy(accentMode = mode.id) } }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(mode.hex)))
                                    Text(mode.label, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        SettingToggle("SurByte Pulse Visualizer", "Music-reactive waveform on Now Playing", s.showVisualizer, accent) { v ->
                            onUpdateSettings { it.copy(showVisualizer = v) }
                        }
                        SettingToggle("Pure Black (AMOLED)", "True #000000 OLED canvas", s.amoledBlack, accent) { v ->
                            onUpdateSettings { it.copy(amoledBlack = v) }
                        }
                        SettingToggle("Compact Track Rows", "Fit more songs on screen", s.compactRows, accent) { v ->
                            onUpdateSettings { it.copy(compactRows = v) }
                        }
                    }
                }

                SettingsPage.LOCAL -> {
                    SettingsCard(cardBg) {
                        SettingToggle("Scan Local Device Music", "MP3, FLAC, M4A, WAV, OGG, AAC & Opus", s.localSourceEnabled, accent) { v ->
                            onUpdateSettings { it.copy(localSourceEnabled = v) }
                        }
                        Text(
                            "${state.localTracks.size} tracks indexed across ${state.localFolders.size} folders.",
                            color = SurByteColors.TextSecondary,
                            fontSize = 12.5.sp,
                        )
                        ActionRow("Open Local Music in Library", accent) {
                            onDismiss()
                            onOpenLocalLibrary()
                        }
                    }
                }

                SettingsPage.STORAGE -> {
                    SettingsCard(cardBg) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Installed: v${BuildConfig.VERSION_NAME}", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    state.updateStatusMsg ?: "Check github.com/princedev4/SurByte for updates",
                                    color = SurByteColors.TextMuted,
                                    fontSize = 11.5.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, accent, CircleShape)
                                    .clickable(enabled = !state.checkingUpdate, onClick = onCheckUpdates)
                                    .padding(horizontal = 15.dp, vertical = 8.dp),
                            ) {
                                if (state.checkingUpdate) CircularProgressIndicator(color = accent, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text("Check", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        SettingToggle("Auto-Check on Startup", "Notify when a new APK release drops", s.autoCheckUpdates, accent) { v ->
                            onUpdateSettings { it.copy(autoCheckUpdates = v) }
                        }
                        state.availableUpdate?.takeIf { it.hasUpdate }?.let { upd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(accent)
                                    .clickable { openUrl(upd.apkDownloadUrl ?: upd.releaseUrl) }
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download v${upd.latestVersion} APK", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                SettingsPage.BACKUP -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatPill("${state.favorites.size}", "Favorites", accent, cardBg, Modifier.weight(1f))
                        StatPill("${state.playlists.size}", "Playlists", accent, cardBg, Modifier.weight(1f))
                        StatPill("${state.history.size}", "History", accent, cardBg, Modifier.weight(1f))
                    }
                    SettingsCard(cardBg) {
                        ActionRow("Export Backup (Share JSON)", accent) {
                            val json = onExportBackup()
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_TEXT, json)
                                putExtra(Intent.EXTRA_SUBJECT, "SurByte Backup")
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "Export SurByte Backup")) }
                        }
                        ActionRow("Import Backup JSON", Color.White) {
                            importStatus = null
                            importDialogOpen = true
                        }
                    }
                }

                SettingsPage.PRIVACY -> {
                    SettingsCard(cardBg) {
                        SettingToggle("Usage Analytics (Opt-In)", "Off by default — zero data sent", s.analyticsOptIn, accent) { v ->
                            onUpdateSettings { it.copy(analyticsOptIn = v) }
                        }
                        ActionRow("Clear Recent Searches (${state.recentSearches.size})", Color.White, onClearSearches)
                        ActionRow("Clear Listening History & Replay", SurByteColors.Danger, onClearHistory)
                        ActionRow("Reset All Settings to Default", SurByteColors.TextSecondary, onResetSettings)
                    }
                }
            }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (importDialogOpen) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { importDialogOpen = false },
            containerColor = Color(0xFF151521),
            title = { Text("Import SurByte Backup", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste your exported SurByte backup JSON below.", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    importStatus?.let { msg ->
                        Text(msg, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ok = onImportBackup(jsonInput)
                        importStatus = if (ok) "Backup restored!" else "Invalid backup JSON."
                        if (ok) importDialogOpen = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                ) {
                    Text("Restore", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { importDialogOpen = false }) { Text("Cancel", color = SurByteColors.TextSecondary) }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = Color(0xFF8B8B95),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 6.dp, start = 6.dp),
    )
}

@Composable
private fun SettingsGroupCard(bg: Color, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(22.dp)),
    ) {
        content()
    }
}

@Composable
private fun NavRowItem(row: SettingsNavRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(row.icon, contentDescription = row.title, tint = Color(0xFFEAEAF0), modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(row.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            row.subtitle?.let { sub ->
                Text(sub, color = Color(0xFF8B8B95), fontSize = 12.5.sp)
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF6B6B76),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun SettingsCard(bg: Color, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun SettingToggle(
    title: String,
    hint: String,
    checked: Boolean,
    accent: Color,
    onChange: (Boolean) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(hint, color = Color(0xFF8B8B95), fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
        )
    }
}

@Composable
private fun StatPill(num: String, label: String, accent: Color, bg: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(num, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF8B8B95), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0x14FFFFFF))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SocialRow(
    title: String,
    subtitle: String,
    bgColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x12FFFFFF))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFF8B8B95), fontSize = 11.5.sp)
        }
        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color(0xFF8B8B95), modifier = Modifier.size(17.dp))
    }
}
