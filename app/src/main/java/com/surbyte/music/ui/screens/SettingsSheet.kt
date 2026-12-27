package com.surbyte.music.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.surbyte.music.BuildConfig
import com.surbyte.music.R
import com.surbyte.music.model.AccentMode
import com.surbyte.music.model.AppCatalog
import com.surbyte.music.model.AppSettings
import com.surbyte.music.model.EqPreset
import com.surbyte.music.source.SourceHealthState
import com.surbyte.music.state.UiState
import com.surbyte.music.ui.theme.SurByteColors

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
) {
    val context = LocalContext.current
    val accent = state.accentColor
    val s = state.settings
    val bg = if (s.amoledBlack) Color.Black else Color(0xFF0E0E17)
    var importDialogOpen by remember { mutableStateOf(false) }
    var importStatus by remember { mutableStateOf<String?>(null) }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Settings", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text("SurByte Native Android • Media3 Engine", color = SurByteColors.TextMuted, fontSize = 12.sp)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0x18FFFFFF)),
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("APPEARANCE & THEME")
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

            SettingsCard {
                SettingToggle("Pure Black (AMOLED)", "True #000000 OLED canvas", s.amoledBlack, accent) { v ->
                    onUpdateSettings { it.copy(amoledBlack = v) }
                }
                SettingToggle("Compact Track Rows", "Fit more songs on screen", s.compactRows, accent) { v ->
                    onUpdateSettings { it.copy(compactRows = v) }
                }
            }

            SectionLabel("HARDWARE EQUALIZER & AUDIO (MEDIA3 DSP)")
            SettingsCard {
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
                Spacer(Modifier.height(4.dp))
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
                SettingToggle("Stats for Nerds", "Show live engine & format card in Audio panel", s.showStats, accent) { v ->
                    onUpdateSettings { it.copy(showStats = v) }
                }
                SettingToggle("Resume on App Launch", "Restore last song, queue & position", s.resumeOnLaunch, accent) { v ->
                    onUpdateSettings { it.copy(resumeOnLaunch = v) }
                }
            }

            SectionLabel("LYRICS & CONTENT")
            SettingsCard {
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
                Spacer(Modifier.height(6.dp))
                Text("Default Home Genre", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("All", "Phonk", "Hindi", "Punjabi", "Electronic", "Hip-Hop/Rap", "Lo-Fi").forEach { g ->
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

            SectionLabel("MUSIC SOURCES & PLUGGABLE ARCHITECTURE")
            SettingsCard {
                SettingToggle("Global Catalog (iTunes Previews)", "All old/new Bollywood, Punjabi, Phonk • 30s official previews", s.itunesSourceEnabled, accent) { v ->
                    onUpdateSettings { it.copy(itunesSourceEnabled = v) }
                }
                SettingToggle("Local Device Music (MediaStore)", "Scan MP3, FLAC, M4A, WAV & OGG on phone", s.localSourceEnabled, accent) { v ->
                    onUpdateSettings { it.copy(localSourceEnabled = v) }
                }
                SettingToggle("Audius (Open Streaming)", "Free public catalog • No API key needed", s.audiusSourceEnabled, accent) { v ->
                    onUpdateSettings { it.copy(audiusSourceEnabled = v) }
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

                Spacer(Modifier.height(4.dp))
                SettingToggle("YouTube (Official Embed Player)", "Paste any YouTube URL, or add free Data API v3 key for search", s.youtubeSourceEnabled, accent) { v ->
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
                    "Get free YouTube API Key (Google Cloud)",
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { openUrl("https://console.cloud.google.com/apis/library/youtube.googleapis.com") },
                )

                Spacer(Modifier.height(4.dp))
                SettingToggle("Subsonic / Navidrome Server", "Stream your personal full-length FLAC/MP3 cloud server", s.subsonicSourceEnabled, accent) { v ->
                    onUpdateSettings { it.copy(subsonicSourceEnabled = v) }
                }
                if (s.subsonicSourceEnabled || s.subsonicServerUrl.isNotBlank()) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.dp, accent, CircleShape)
                            .clickable(enabled = !state.checkingSources, onClick = onCheckSources)
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        if (state.checkingSources) CircularProgressIndicator(color = accent, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        else Text("Health Check All Sources", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                state.sourceHealth.forEach { h ->
                    val statusColor = when (h.state) {
                        SourceHealthState.READY -> Color(0xFF34D399)
                        SourceHealthState.NEEDS_SETUP -> Color(0xFFF4B942)
                        SourceHealthState.ERROR -> SurByteColors.Danger
                        SourceHealthState.DISABLED -> SurByteColors.TextMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x10FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.displayName, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Text(h.message + (h.latencyMs?.let { " • ${it}ms" } ?: ""), color = SurByteColors.TextMuted, fontSize = 10.5.sp)
                        }
                        Text(
                            h.state.name.replace("_", " "),
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            SectionLabel("LISTENBRAINZ SCROBBLING (OPTIONAL)")
            SettingsCard {
                Text("Paste your ListenBrainz User Token to scrobble tracks automatically.", color = SurByteColors.TextSecondary, fontSize = 12.sp)
                OutlinedTextField(
                    value = s.listenBrainzToken,
                    onValueChange = { tok -> onUpdateSettings { it.copy(listenBrainzToken = tok) } },
                    placeholder = { Text("ListenBrainz token", color = SurByteColors.TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionLabel("APP UPDATES (GITHUB RELEASES)")
            SettingsCard {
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

            SectionLabel("BACKUP, PRIVACY & LIBRARY")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatPill("${state.favorites.size}", "Favorites", accent, Modifier.weight(1f))
                StatPill("${state.playlists.size}", "Playlists", accent, Modifier.weight(1f))
                StatPill("${state.history.size}", "History", accent, Modifier.weight(1f))
            }
            SettingsCard {
                SettingToggle("Usage Analytics (Opt-In)", "Off by default — zero data sent", s.analyticsOptIn, accent) { v ->
                    onUpdateSettings { it.copy(analyticsOptIn = v) }
                }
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
                ActionRow("Clear Recent Searches (${state.recentSearches.size})", Color.White, onClearSearches)
                ActionRow("Clear Listening History & Replay", SurByteColors.Danger, onClearHistory)
                ActionRow("Reset All Settings to Default", SurByteColors.TextSecondary, onResetSettings)
            }

            SectionLabel("ABOUT & DEVELOPER")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(R.drawable.surbyte_logo),
                        contentDescription = "SurByte logo",
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Column {
                        Text("SurByte v${BuildConfig.VERSION_NAME}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Developed by Prince Dev", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("@princedev4 • Open Source (MIT)", color = SurByteColors.TextMuted, fontSize = 11.5.sp)
                    }
                }
                Text(
                    "Native Android app built with Kotlin, Jetpack Compose & Media3 (ExoPlayer). Streaming via Audius, synced lyrics via LRCLIB, scrobbling via ListenBrainz.",
                    color = SurByteColors.TextSecondary,
                    fontSize = 12.sp,
                )
                SocialRow("GitHub", "github.com/princedev4", Color(0xFF1F242C), Icons.Filled.Code) {
                    openUrl(AppCatalog.DEVELOPER_GITHUB)
                }
                SocialRow("LinkedIn", "linkedin.com/in/prince-kumar-7916383a1", SurByteColors.LinkedIn, Icons.Filled.Work) {
                    openUrl(AppCatalog.DEVELOPER_LINKEDIN)
                }
            }

            Spacer(Modifier.height(28.dp))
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
        color = SurByteColors.TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 8.dp, start = 2.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x12FFFFFF))
            .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(hint, color = SurByteColors.TextMuted, fontSize = 11.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
        )
    }
}

@Composable
private fun StatPill(num: String, label: String, accent: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x12FFFFFF))
            .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(num, color = accent, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(label, color = SurByteColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x10FFFFFF))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x10FFFFFF))
            .border(1.dp, Color(0x16FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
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
            Text(subtitle, color = SurByteColors.TextMuted, fontSize = 11.5.sp)
        }
        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = SurByteColors.TextMuted, modifier = Modifier.size(17.dp))
    }
}
