import React, { useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  Image,
  Linking,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Switch,
  Text,
  TextInput,
  View,
} from 'react-native';
import Slider from '@react-native-community/slider';
import { Ionicons } from '@expo/vector-icons';
import {
  AccentMode,
  AppSettings,
  AudioQuality,
  LyricsSize,
  TrackSource,
} from '../types/music';
import { MUSIC_SOURCES } from '../services/sources';
import {
  COLORS,
  EQ_PRESETS,
  FIXED_ACCENTS,
  SPEED_OPTIONS,
} from '../theme/tokens';
import {
  CURRENT_APP_VERSION,
  UpdateInfo,
  checkForAppUpdate,
  formatBytes,
} from '../services/updater';

const DEVELOPER_GITHUB = 'https://github.com/princedev4';
const DEVELOPER_LINKEDIN = 'https://www.linkedin.com/in/prince-kumar-7916383a1/';
const SURBYTE_LOGO = require('../../assets/logo.png');

interface SettingsModalProps {
  visible: boolean;
  settings: AppSettings;
  accentColor: string;
  stats: { favorites: number; playlists: number; history: number; searches: number };
  onClose: () => void;
  onUpdateSettings: (patch: Partial<AppSettings>) => void;
  onClearHistory: () => void;
  onClearSearches: () => void;
  onResetSettings: () => void;
}

const ACCENT_CHOICES: { id: AccentMode; label: string; swatch: string }[] = [
  { id: 'dynamic', label: 'Dynamic Art', swatch: '#FF334B' },
  { id: 'red', label: 'SurByte Red', swatch: FIXED_ACCENTS.red },
  { id: 'coral', label: 'Coral', swatch: FIXED_ACCENTS.coral },
  { id: 'violet', label: 'Violet', swatch: FIXED_ACCENTS.violet },
  { id: 'cyan', label: 'Cyan', swatch: FIXED_ACCENTS.cyan },
  { id: 'emerald', label: 'Emerald', swatch: FIXED_ACCENTS.emerald },
];

const QUALITY_CHOICES: { id: AudioQuality; label: string }[] = [
  { id: 'low', label: 'Saver' },
  { id: 'balanced', label: 'Balanced' },
  { id: 'high', label: 'High' },
];

const LYRICS_SIZE_CHOICES: { id: LyricsSize; label: string }[] = [
  { id: 'sm', label: 'Small' },
  { id: 'md', label: 'Medium' },
  { id: 'lg', label: 'Large' },
];

const DEFAULT_HOME_GENRES = [
  'All',
  'Phonk',
  'Hindi',
  'Punjabi',
  'Electronic',
  'Hip-Hop/Rap',
  'Pop',
  'Lo-Fi',
];

export const SettingsModal: React.FC<SettingsModalProps> = ({
  visible,
  settings,
  accentColor,
  stats,
  onClose,
  onUpdateSettings,
  onClearHistory,
  onClearSearches,
  onResetSettings,
}) => {
  const [checkingUpdate, setCheckingUpdate] = useState(false);
  const [updateInfo, setUpdateInfo] = useState<UpdateInfo | null>(null);
  const [updateError, setUpdateError] = useState<string | null>(null);

  const handleCheckUpdate = async () => {
    setCheckingUpdate(true);
    setUpdateError(null);
    try {
      const info = await checkForAppUpdate();
      setUpdateInfo(info);
    } catch {
      setUpdateError('Could not reach GitHub Releases. Check your connection.');
    } finally {
      setCheckingUpdate(false);
    }
  };

  const openExternal = async (url: string, label: string) => {
    try {
      await Linking.openURL(url);
    } catch {
      Alert.alert('Unable to open link', `Could not open ${label} right now.`);
    }
  };

  const confirmClearHistory = () => {
    Alert.alert(
      'Clear listening history?',
      'Your favorites and playlists will stay safe.',
      [
        { text: 'Cancel', style: 'cancel' },
        { text: 'Clear', style: 'destructive', onPress: onClearHistory },
      ]
    );
  };

  const confirmClearSearches = () => {
    Alert.alert('Clear recent searches?', 'All saved search terms will be removed.', [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Clear', style: 'destructive', onPress: onClearSearches },
    ]);
  };

  const confirmReset = () => {
    Alert.alert(
      'Reset all settings?',
      'Restores default theme, audio, lyrics, and update preferences. Your playlists & favorites stay safe.',
      [
        { text: 'Cancel', style: 'cancel' },
        { text: 'Reset', style: 'destructive', onPress: onResetSettings },
      ]
    );
  };

  const ToggleRow: React.FC<{
    icon: keyof typeof Ionicons.glyphMap;
    title: string;
    hint: string;
    value: boolean;
    onChange: (val: boolean) => void;
    last?: boolean;
  }> = ({ icon, title, hint, value, onChange, last }) => (
    <>
      <View style={styles.toggleRow}>
        <View style={styles.rowIcon}>
          <Ionicons name={icon} size={17} color={accentColor} />
        </View>
        <View style={{ flex: 1 }}>
          <Text style={styles.rowTitle}>{title}</Text>
          <Text style={styles.rowHint}>{hint}</Text>
        </View>
        <Switch
          value={value}
          onValueChange={onChange}
          trackColor={{ true: accentColor, false: 'rgba(255,255,255,0.16)' }}
        />
      </View>
      {!last && <View style={styles.divider} />}
    </>
  );

  return (
    <Modal
      visible={visible}
      transparent
      animationType="slide"
      onRequestClose={onClose}
    >
      <View style={styles.backdrop}>
        <Pressable style={StyleSheet.absoluteFill} onPress={onClose} />
        <View style={[styles.sheet, settings.amoledBlack && { backgroundColor: '#000000' }]}>
          <View style={styles.handle} />
          <View style={styles.header}>
            <View>
              <Text style={styles.title}>Settings</Text>
              <Text style={styles.subtitle}>Customize SurByte just the way you like</Text>
            </View>
            <Pressable onPress={onClose} hitSlop={10} style={styles.closeBtn}>
              <Ionicons name="close" size={22} color={COLORS.textSecondary} />
            </Pressable>
          </View>

          <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={styles.body}>
            {/* APPEARANCE */}
            <Text style={styles.sectionLabel}>Appearance & Theme</Text>
            <View style={styles.chipRow}>
              {ACCENT_CHOICES.map((c) => {
                const active = settings.accentMode === c.id;
                return (
                  <Pressable
                    key={c.id}
                    onPress={() => onUpdateSettings({ accentMode: c.id })}
                    style={[
                      styles.accentChip,
                      active && { borderColor: c.swatch, backgroundColor: 'rgba(255,255,255,0.11)' },
                    ]}
                  >
                    <View style={[styles.swatchDot, { backgroundColor: c.swatch }]} />
                    <Text style={styles.chipText}>{c.label}</Text>
                  </Pressable>
                );
              })}
            </View>

            <View style={styles.card}>
              <ToggleRow
                icon="contrast-outline"
                title="Pure Black (AMOLED)"
                hint="True #000000 canvas for OLED screens"
                value={settings.amoledBlack}
                onChange={(v) => onUpdateSettings({ amoledBlack: v })}
              />
              <ToggleRow
                icon="color-wand-outline"
                title="Animated Motion Canvas"
                hint="Breathing color glow behind album art"
                value={settings.motionCanvas}
                onChange={(v) => onUpdateSettings({ motionCanvas: v })}
              />
              <ToggleRow
                icon="reorder-three-outline"
                title="Compact Track Rows"
                hint="Show more songs per screen"
                value={settings.compactRows}
                onChange={(v) => onUpdateSettings({ compactRows: v })}
              />
              <ToggleRow
                icon="pricetag-outline"
                title="HD Source Badges"
                hint="Display quality badge on track rows"
                value={settings.showSourceBadge}
                onChange={(v) => onUpdateSettings({ showSourceBadge: v })}
                last
              />
            </View>

            {/* MUSIC SOURCES */}
            <Text style={styles.sectionLabel}>Music Sources</Text>
            <View style={styles.cardPad}>
              {MUSIC_SOURCES.map((src) => {
                const enabledList = settings.enabledSources ?? ['audius', 'jamendo', 'local'];
                const isEnabled = enabledList.includes(src.id);
                const needsKey = src.requiresKey && !settings.jamendoClientId?.trim();
                const statusLabel = !isEnabled
                  ? 'Disabled'
                  : needsKey
                  ? 'Needs Client ID'
                  : 'Active';
                return (
                  <View key={src.id} style={styles.sourceItem}>
                    <View style={{ flex: 1, gap: 2 }}>
                      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6 }}>
                        <Text style={styles.rowTitle}>{src.name}</Text>
                        <Text
                          style={{
                            fontSize: 10.5,
                            fontWeight: '700',
                            color: !isEnabled
                              ? COLORS.textMuted
                              : needsKey
                              ? '#F59E0B'
                              : '#22C55E',
                          }}
                        >
                          {statusLabel}
                        </Text>
                      </View>
                      <Text style={styles.rowHint}>{src.description}</Text>
                    </View>
                    <Switch
                      value={isEnabled}
                      onValueChange={(next) => {
                        const prev = settings.enabledSources ?? ['audius', 'jamendo', 'local'];
                        const updated: TrackSource[] = next
                          ? Array.from(new Set([...prev, src.id]))
                          : prev.filter((id) => id !== src.id);
                        onUpdateSettings({ enabledSources: updated });
                      }}
                      trackColor={{
                        false: 'rgba(255,255,255,0.14)',
                        true: `${accentColor}99`,
                      }}
                      thumbColor={isEnabled ? accentColor : '#B8BECB'}
                    />
                  </View>
                );
              })}

              <View style={{ marginTop: 6, gap: 6 }}>
                <Text style={styles.rowTitle}>Jamendo Client ID (Optional)</Text>
                <TextInput
                  value={settings.jamendoClientId ?? ''}
                  onChangeText={(txt) => onUpdateSettings({ jamendoClientId: txt })}
                  placeholder="Paste free Jamendo API v3.0 client_id"
                  placeholderTextColor={COLORS.textMuted}
                  autoCapitalize="none"
                  autoCorrect={false}
                  style={styles.sourceInput}
                />
                <Text style={styles.rowHint}>
                  Note: Hardware Android DSP EQ & Background Media3 service run natively in the SurByte-Android APK; Expo Web/Go uses UI EQ presets.
                </Text>
              </View>
            </View>

            {/* AUDIO & PLAYBACK */}
            <Text style={styles.sectionLabel}>Audio & Playback</Text>
            <View style={styles.cardPad}>
              <View style={styles.inlineHeader}>
                <Text style={styles.rowTitle}>Wi-Fi Streaming Quality</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {settings.audioQualityWifi.toUpperCase()}
                </Text>
              </View>
              <View style={styles.chipRow}>
                {QUALITY_CHOICES.map((q) => {
                  const active = settings.audioQualityWifi === q.id;
                  return (
                    <Pressable
                      key={`wifi-${q.id}`}
                      onPress={() => onUpdateSettings({ audioQualityWifi: q.id })}
                      style={[
                        styles.speedChip,
                        active && { backgroundColor: accentColor, borderColor: accentColor },
                      ]}
                    >
                      <Text style={[styles.speedText, active && { color: COLORS.black }]}>
                        {q.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>

              <View style={[styles.inlineHeader, { marginTop: 8 }]}>
                <Text style={styles.rowTitle}>Mobile Data Quality</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {settings.audioQualityMobile.toUpperCase()}
                </Text>
              </View>
              <View style={styles.chipRow}>
                {QUALITY_CHOICES.map((q) => {
                  const active = settings.audioQualityMobile === q.id;
                  return (
                    <Pressable
                      key={`mob-${q.id}`}
                      onPress={() => onUpdateSettings({ audioQualityMobile: q.id })}
                      style={[
                        styles.speedChip,
                        active && { backgroundColor: accentColor, borderColor: accentColor },
                      ]}
                    >
                      <Text style={[styles.speedText, active && { color: COLORS.black }]}>
                        {q.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>

              <View style={[styles.inlineHeader, { marginTop: 10 }]}>
                <Text style={styles.rowTitle}>Crossfade Duration</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {settings.crossfadeSeconds > 0 ? `${settings.crossfadeSeconds}s` : 'Off'}
                </Text>
              </View>
              <Slider
                style={{ width: '100%', height: 28 }}
                minimumValue={0}
                maximumValue={12}
                step={1}
                value={settings.crossfadeSeconds}
                minimumTrackTintColor={accentColor}
                maximumTrackTintColor="rgba(255,255,255,0.2)"
                thumbTintColor={COLORS.white}
                onValueChange={(v) => onUpdateSettings({ crossfadeSeconds: Math.round(v) })}
              />

              <View style={[styles.inlineHeader, { marginTop: 6 }]}>
                <Text style={styles.rowTitle}>Default Speed</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {settings.defaultSpeed}×
                </Text>
              </View>
              <View style={styles.chipRow}>
                {SPEED_OPTIONS.map((spd) => {
                  const active = settings.defaultSpeed === spd;
                  return (
                    <Pressable
                      key={spd}
                      onPress={() => onUpdateSettings({ defaultSpeed: spd })}
                      style={[
                        styles.speedChip,
                        active && { backgroundColor: accentColor, borderColor: accentColor },
                      ]}
                    >
                      <Text style={[styles.speedText, active && { color: COLORS.black }]}>
                        {spd}×
                      </Text>
                    </Pressable>
                  );
                })}
              </View>

              <View style={[styles.inlineHeader, { marginTop: 10 }]}>
                <Text style={styles.rowTitle}>Equalizer Profile</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {EQ_PRESETS.find((p) => p.id === settings.eqPreset)?.label ?? 'Flat'}
                </Text>
              </View>
              <View style={styles.chipRow}>
                {EQ_PRESETS.map((preset) => {
                  const active = settings.eqPreset === preset.id;
                  return (
                    <Pressable
                      key={preset.id}
                      onPress={() => onUpdateSettings({ eqPreset: preset.id })}
                      style={[
                        styles.speedChip,
                        active && { backgroundColor: accentColor, borderColor: accentColor },
                      ]}
                    >
                      <Text style={[styles.speedText, active && { color: COLORS.black }]}>
                        {preset.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>
            </View>

            <View style={styles.card}>
              <ToggleRow
                icon="play-skip-forward-outline"
                title="Autoplay Next Track"
                hint="Continue queue automatically"
                value={settings.autoplay}
                onChange={(v) => onUpdateSettings({ autoplay: v })}
              />
              <ToggleRow
                icon="mic-outline"
                title="Preserve Vocal Pitch"
                hint="Natural pitch when changing speed"
                value={settings.preservePitch}
                onChange={(v) => onUpdateSettings({ preservePitch: v })}
              />
              <ToggleRow
                icon="cut-outline"
                title="Skip Silence (Preference)"
                hint="Saved for upcoming native Media3 DSP build"
                value={settings.skipSilence}
                onChange={(v) => onUpdateSettings({ skipSilence: v })}
              />
              <ToggleRow
                icon="stats-chart-outline"
                title="Stats for Nerds"
                hint="Show live codec & stream details in Audio panel"
                value={settings.showStatsOnPlayer}
                onChange={(v) => onUpdateSettings({ showStatsOnPlayer: v })}
                last
              />
            </View>

            {/* LYRICS & EXPERIENCE */}
            <Text style={styles.sectionLabel}>Lyrics & Experience</Text>
            <View style={styles.cardPad}>
              <View style={styles.inlineHeader}>
                <Text style={styles.rowTitle}>Lyrics Font Size</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {settings.lyricsSize.toUpperCase()}
                </Text>
              </View>
              <View style={styles.chipRow}>
                {LYRICS_SIZE_CHOICES.map((sz) => {
                  const active = settings.lyricsSize === sz.id;
                  return (
                    <Pressable
                      key={sz.id}
                      onPress={() => onUpdateSettings({ lyricsSize: sz.id })}
                      style={[
                        styles.speedChip,
                        active && { backgroundColor: accentColor, borderColor: accentColor },
                      ]}
                    >
                      <Text style={[styles.speedText, active && { color: COLORS.black }]}>
                        {sz.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>
            </View>

            <View style={styles.card}>
              <ToggleRow
                icon="chatbox-ellipses-outline"
                title="Auto-Fetch Synced Lyrics"
                hint="Automatically load lyrics from LRCLIB"
                value={settings.autoFetchLyrics}
                onChange={(v) => onUpdateSettings({ autoFetchLyrics: v })}
              />
              <ToggleRow
                icon="phone-portrait-outline"
                title="Haptic Feedback"
                hint="Tactile vibration on buttons"
                value={settings.hapticsEnabled}
                onChange={(v) => onUpdateSettings({ hapticsEnabled: v })}
                last
              />
            </View>

            {/* CONTENT */}
            <Text style={styles.sectionLabel}>Content & Discovery</Text>
            <View style={styles.cardPad}>
              <View style={styles.inlineHeader}>
                <Text style={styles.rowTitle}>Default Home Category</Text>
                <Text style={[styles.inlineVal, { color: accentColor }]}>
                  {settings.defaultHomeGenre}
                </Text>
              </View>
              <View style={styles.chipRow}>
                {DEFAULT_HOME_GENRES.map((g) => {
                  const active = settings.defaultHomeGenre === g;
                  return (
                    <Pressable
                      key={g}
                      onPress={() => onUpdateSettings({ defaultHomeGenre: g })}
                      style={[
                        styles.speedChip,
                        active && { backgroundColor: accentColor, borderColor: accentColor },
                      ]}
                    >
                      <Text style={[styles.speedText, active && { color: COLORS.black }]}>
                        {g}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>
            </View>

            {/* STORAGE & DATA */}
            <Text style={styles.sectionLabel}>Storage & Library</Text>
            <View style={styles.statsStrip}>
              <View style={styles.statBox}>
                <Text style={[styles.statNum, { color: accentColor }]}>{stats.favorites}</Text>
                <Text style={styles.statLbl}>Favorites</Text>
              </View>
              <View style={styles.statBox}>
                <Text style={[styles.statNum, { color: accentColor }]}>{stats.playlists}</Text>
                <Text style={styles.statLbl}>Playlists</Text>
              </View>
              <View style={styles.statBox}>
                <Text style={[styles.statNum, { color: accentColor }]}>{stats.history}</Text>
                <Text style={styles.statLbl}>History</Text>
              </View>
            </View>

            <View style={styles.actionStack}>
              <Pressable onPress={confirmClearSearches} style={styles.actionBtn}>
                <Ionicons name="search-outline" size={17} color={COLORS.textPrimary} />
                <Text style={styles.actionBtnText}>
                  Clear Recent Searches ({stats.searches})
                </Text>
              </Pressable>
              <Pressable onPress={confirmClearHistory} style={styles.dangerBtn}>
                <Ionicons name="trash-outline" size={17} color={COLORS.danger} />
                <Text style={styles.dangerText}>Clear Recently Played History</Text>
              </Pressable>
              <Pressable onPress={confirmReset} style={styles.actionBtn}>
                <Ionicons name="refresh-outline" size={17} color={COLORS.textSecondary} />
                <Text style={styles.actionBtnText}>Reset All Settings to Default</Text>
              </Pressable>
            </View>

            {/* APP UPDATES */}
            <Text style={styles.sectionLabel}>App Updates</Text>
            <View style={styles.updateCard}>
              <View style={styles.updateTopRow}>
                <View style={{ flex: 1, gap: 2 }}>
                  <Text style={styles.rowTitle}>Installed: v{CURRENT_APP_VERSION}</Text>
                  <Text style={styles.rowHint}>
                    {updateError
                      ? updateError
                      : updateInfo
                      ? updateInfo.hasUpdate
                        ? `New v${updateInfo.latestVersion} available${
                            formatBytes(updateInfo.apkSizeBytes)
                              ? ` (${formatBytes(updateInfo.apkSizeBytes)})`
                              : ''
                          }`
                        : `Up to date (v${updateInfo.latestVersion})`
                      : 'Check GitHub Releases for the latest APK'}
                  </Text>
                </View>
                <Pressable
                  onPress={handleCheckUpdate}
                  disabled={checkingUpdate}
                  style={[styles.checkBtn, { borderColor: accentColor }]}
                >
                  {checkingUpdate ? (
                    <ActivityIndicator size="small" color={accentColor} />
                  ) : (
                    <Text style={[styles.checkBtnText, { color: accentColor }]}>
                      Check
                    </Text>
                  )}
                </Pressable>
              </View>

              <View style={styles.divider} />
              <ToggleRow
                icon="cloud-download-outline"
                title="Auto-Check on Startup"
                hint="Notify when a new GitHub release is ready"
                value={settings.autoCheckUpdates}
                onChange={(v) => onUpdateSettings({ autoCheckUpdates: v })}
                last
              />

              {updateInfo?.hasUpdate && (
                <Pressable
                  onPress={() =>
                    openExternal(
                      updateInfo.apkDownloadUrl ?? updateInfo.releaseUrl,
                      'SurByte Update'
                    )
                  }
                  style={[styles.updateDownloadBtn, { backgroundColor: accentColor }]}
                >
                  <Ionicons name="download-outline" size={17} color={COLORS.black} />
                  <Text style={styles.updateDownloadText}>
                    Download v{updateInfo.latestVersion} APK
                  </Text>
                </Pressable>
              )}
            </View>

            {/* ABOUT & DEVELOPER (Echo Music style — GitHub & LinkedIn only) */}
            <Text style={styles.sectionLabel}>About & Developer</Text>
            <View style={styles.devCard}>
              <View style={styles.devHeader}>
                <Image source={SURBYTE_LOGO} style={styles.devLogo} />
                <View style={{ flex: 1, gap: 2 }}>
                  <Text style={styles.aboutTitle}>SurByte v{CURRENT_APP_VERSION}</Text>
                  <Text style={styles.devName}>Developed by Prince Dev</Text>
                  <Text style={styles.devHandle}>@princedev4 • Open Source (MIT)</Text>
                </View>
              </View>

              <Text style={styles.aboutText}>
                Built with React Native + Expo + TypeScript. Streaming powered by Audius,
                synced lyrics by LRCLIB, plus official YouTube Music app shortcuts.
              </Text>

              <View style={styles.socialDivider} />

              <Pressable
                onPress={() => openExternal(DEVELOPER_GITHUB, 'GitHub')}
                style={({ pressed }) => [styles.socialRow, pressed && styles.socialPressed]}
              >
                <View style={styles.socialIconGitHub}>
                  <Ionicons name="logo-github" size={20} color={COLORS.white} />
                </View>
                <View style={{ flex: 1 }}>
                  <Text style={styles.socialLabel}>GitHub</Text>
                  <Text style={styles.socialSub} numberOfLines={1}>
                    github.com/princedev4
                  </Text>
                </View>
                <Ionicons name="open-outline" size={17} color={COLORS.textMuted} />
              </Pressable>

              <Pressable
                onPress={() => openExternal(DEVELOPER_LINKEDIN, 'LinkedIn')}
                style={({ pressed }) => [styles.socialRow, pressed && styles.socialPressed]}
              >
                <View style={styles.socialIconLinkedIn}>
                  <Ionicons name="logo-linkedin" size={19} color={COLORS.white} />
                </View>
                <View style={{ flex: 1 }}>
                  <Text style={styles.socialLabel}>LinkedIn</Text>
                  <Text style={styles.socialSub} numberOfLines={1}>
                    linkedin.com/in/prince-kumar-7916383a1
                  </Text>
                </View>
                <Ionicons name="open-outline" size={17} color={COLORS.textMuted} />
              </Pressable>
            </View>
          </ScrollView>
        </View>
      </View>
    </Modal>
  );
};

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    justifyContent: 'flex-end',
    backgroundColor: 'rgba(0,0,0,0.68)',
  },
  sheet: {
    backgroundColor: '#11111A',
    borderTopLeftRadius: 28,
    borderTopRightRadius: 28,
    paddingHorizontal: 18,
    paddingTop: 10,
    paddingBottom: 28,
    maxHeight: '90%',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
  },
  handle: {
    width: 40,
    height: 4,
    borderRadius: 2,
    backgroundColor: 'rgba(255,255,255,0.22)',
    alignSelf: 'center',
    marginBottom: 10,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 12,
  },
  title: {
    color: COLORS.textPrimary,
    fontSize: 23,
    fontWeight: '900',
    letterSpacing: -0.4,
  },
  subtitle: {
    color: COLORS.textMuted,
    fontSize: 12,
    marginTop: 2,
  },
  closeBtn: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: 'rgba(255,255,255,0.08)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  body: {
    gap: 10,
    paddingBottom: 28,
  },
  sectionLabel: {
    color: COLORS.textSecondary,
    fontSize: 11.5,
    fontWeight: '800',
    letterSpacing: 0.7,
    textTransform: 'uppercase',
    marginTop: 10,
    marginLeft: 2,
  },
  chipRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  accentChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
    backgroundColor: 'rgba(255,255,255,0.05)',
  },
  swatchDot: {
    width: 11,
    height: 11,
    borderRadius: 6,
  },
  chipText: {
    color: COLORS.textPrimary,
    fontSize: 12.5,
    fontWeight: '600',
  },
  speedChip: {
    paddingHorizontal: 12,
    paddingVertical: 6.5,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
    backgroundColor: 'rgba(255,255,255,0.05)',
  },
  speedText: {
    color: COLORS.textPrimary,
    fontSize: 12.5,
    fontWeight: '700',
  },
  card: {
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderRadius: 18,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    paddingHorizontal: 13,
  },
  cardPad: {
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderRadius: 18,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    padding: 14,
    gap: 8,
  },
  inlineHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  inlineVal: {
    fontSize: 12,
    fontWeight: '800',
  },
  toggleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 11,
    gap: 11,
  },
  rowIcon: {
    width: 32,
    height: 32,
    borderRadius: 10,
    backgroundColor: 'rgba(255,255,255,0.06)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  divider: {
    height: 1,
    backgroundColor: 'rgba(255,255,255,0.06)',
  },
  rowTitle: {
    color: COLORS.textPrimary,
    fontSize: 14,
    fontWeight: '700',
  },
  rowHint: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    marginTop: 1.5,
  },
  statsStrip: {
    flexDirection: 'row',
    gap: 10,
  },
  statBox: {
    flex: 1,
    paddingVertical: 12,
    borderRadius: 16,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    alignItems: 'center',
    gap: 2,
  },
  statNum: {
    fontSize: 19,
    fontWeight: '900',
  },
  statLbl: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    fontWeight: '600',
  },
  actionStack: {
    gap: 8,
  },
  actionBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 12,
    borderRadius: 14,
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.09)',
  },
  actionBtnText: {
    color: COLORS.textPrimary,
    fontSize: 13.5,
    fontWeight: '700',
  },
  dangerBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 12,
    borderRadius: 14,
    backgroundColor: 'rgba(255,92,108,0.12)',
    borderWidth: 1,
    borderColor: 'rgba(255,92,108,0.28)',
  },
  dangerText: {
    color: COLORS.danger,
    fontSize: 13.5,
    fontWeight: '700',
  },
  updateCard: {
    padding: 14,
    borderRadius: 18,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.09)',
    gap: 8,
  },
  updateTopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  checkBtn: {
    minWidth: 74,
    height: 36,
    paddingHorizontal: 14,
    borderRadius: 999,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.05)',
  },
  checkBtnText: {
    fontSize: 13,
    fontWeight: '700',
  },
  updateDownloadBtn: {
    height: 42,
    borderRadius: 13,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 7,
  },
  updateDownloadText: {
    color: COLORS.black,
    fontSize: 13.5,
    fontWeight: '800',
  },
  devCard: {
    padding: 15,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.09)',
    gap: 10,
  },
  devHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  devLogo: {
    width: 52,
    height: 52,
    borderRadius: 14,
  },
  aboutTitle: {
    color: COLORS.textPrimary,
    fontSize: 16,
    fontWeight: '800',
    letterSpacing: -0.2,
  },
  devName: {
    color: COLORS.textPrimary,
    fontSize: 13.5,
    fontWeight: '700',
  },
  devHandle: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    fontWeight: '500',
  },
  aboutText: {
    color: COLORS.textSecondary,
    fontSize: 12,
    lineHeight: 17,
  },
  socialDivider: {
    height: 1,
    backgroundColor: 'rgba(255,255,255,0.07)',
    marginVertical: 2,
  },
  socialRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    paddingVertical: 9,
    paddingHorizontal: 10,
    borderRadius: 14,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.07)',
  },
  socialPressed: {
    backgroundColor: 'rgba(255,255,255,0.1)',
    transform: [{ scale: 0.99 }],
  },
  socialIconGitHub: {
    width: 36,
    height: 36,
    borderRadius: 10,
    backgroundColor: '#1F242C',
    alignItems: 'center',
    justifyContent: 'center',
  },
  socialIconLinkedIn: {
    width: 36,
    height: 36,
    borderRadius: 10,
    backgroundColor: '#0A66C2',
    alignItems: 'center',
    justifyContent: 'center',
  },
  socialLabel: {
    color: COLORS.textPrimary,
    fontSize: 14,
    fontWeight: '700',
  },
  socialSub: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    marginTop: 1,
  },
  sourceItem: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
    paddingVertical: 6,
  },
  sourceInput: {
    color: COLORS.textPrimary,
    backgroundColor: 'rgba(0,0,0,0.28)',
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 9,
    fontSize: 13,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
  },
});
