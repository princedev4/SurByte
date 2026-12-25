import React from 'react';
import {
  Alert,
  Image,
  Linking,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Switch,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { AccentMode, AppSettings } from '../types/music';
import { COLORS, FIXED_ACCENTS, SPEED_OPTIONS } from '../theme/tokens';

const DEVELOPER_GITHUB = 'https://github.com/princedev4';
const DEVELOPER_LINKEDIN = 'https://www.linkedin.com/in/prince-kumar-7916383a1/';
const SURBYTE_LOGO = require('../../assets/logo.png');

interface SettingsModalProps {
  visible: boolean;
  settings: AppSettings;
  accentColor: string;
  onClose: () => void;
  onUpdateSettings: (patch: Partial<AppSettings>) => void;
  onClearHistory: () => void;
}

const ACCENT_CHOICES: { id: AccentMode; label: string; swatch: string }[] = [
  { id: 'dynamic', label: 'Dynamic Art', swatch: '#FF4F79' },
  { id: 'coral', label: 'Coral', swatch: FIXED_ACCENTS.coral },
  { id: 'violet', label: 'Violet', swatch: FIXED_ACCENTS.violet },
  { id: 'cyan', label: 'Cyan', swatch: FIXED_ACCENTS.cyan },
  { id: 'emerald', label: 'Emerald', swatch: FIXED_ACCENTS.emerald },
];

export const SettingsModal: React.FC<SettingsModalProps> = ({
  visible,
  settings,
  accentColor,
  onClose,
  onUpdateSettings,
  onClearHistory,
}) => {
  const confirmClearHistory = () => {
    Alert.alert(
      'Clear listening history?',
      'Your favorites, playlists, and imported local files will stay safe.',
      [
        { text: 'Cancel', style: 'cancel' },
        { text: 'Clear', style: 'destructive', onPress: onClearHistory },
      ]
    );
  };

  const openExternal = async (url: string, label: string) => {
    try {
      const supported = await Linking.canOpenURL(url);
      if (supported) {
        await Linking.openURL(url);
      } else {
        Alert.alert('Unable to open link', `Could not open ${label} on this device.`);
      }
    } catch {
      Alert.alert('Unable to open link', `Could not open ${label} right now.`);
    }
  };

  return (
    <Modal
      visible={visible}
      transparent
      animationType="slide"
      onRequestClose={onClose}
    >
      <View style={styles.backdrop}>
        <Pressable style={StyleSheet.absoluteFill} onPress={onClose} />
        <View style={styles.sheet}>
          <View style={styles.handle} />
          <View style={styles.header}>
            <View>
              <Text style={styles.title}>SurByte Settings</Text>
              <Text style={styles.subtitle}>Personalize playback & theme</Text>
            </View>
            <Pressable onPress={onClose} hitSlop={10}>
              <Ionicons name="close" size={24} color={COLORS.textSecondary} />
            </Pressable>
          </View>

          <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={styles.body}>
            <Text style={styles.sectionLabel}>Theme Accent</Text>
            <View style={styles.chipRow}>
              {ACCENT_CHOICES.map((c) => {
                const active = settings.accentMode === c.id;
                return (
                  <Pressable
                    key={c.id}
                    onPress={() => onUpdateSettings({ accentMode: c.id })}
                    style={[
                      styles.accentChip,
                      active && { borderColor: c.swatch, backgroundColor: 'rgba(255,255,255,0.1)' },
                    ]}
                  >
                    <View style={[styles.swatchDot, { backgroundColor: c.swatch }]} />
                    <Text style={styles.chipText}>{c.label}</Text>
                  </Pressable>
                );
              })}
            </View>

            <Text style={styles.sectionLabel}>Default Playback Speed</Text>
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
                    <Text
                      style={[
                        styles.speedText,
                        active && { color: COLORS.black },
                      ]}
                    >
                      {spd}×
                    </Text>
                  </Pressable>
                );
              })}
            </View>

            <Text style={styles.sectionLabel}>Playback & Interface</Text>
            <View style={styles.card}>
              <View style={styles.toggleRow}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.rowTitle}>Autoplay Next Track</Text>
                  <Text style={styles.rowHint}>Automatically continue queue</Text>
                </View>
                <Switch
                  value={settings.autoplay}
                  onValueChange={(v) => onUpdateSettings({ autoplay: v })}
                  trackColor={{ true: accentColor, false: 'rgba(255,255,255,0.16)' }}
                />
              </View>
              <View style={styles.divider} />
              <View style={styles.toggleRow}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.rowTitle}>Preserve Vocal Pitch</Text>
                  <Text style={styles.rowHint}>Keep pitch natural on speed change</Text>
                </View>
                <Switch
                  value={settings.preservePitch}
                  onValueChange={(v) => onUpdateSettings({ preservePitch: v })}
                  trackColor={{ true: accentColor, false: 'rgba(255,255,255,0.16)' }}
                />
              </View>
              <View style={styles.divider} />
              <View style={styles.toggleRow}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.rowTitle}>Haptic Feedback</Text>
                  <Text style={styles.rowHint}>Subtle vibration on player controls</Text>
                </View>
                <Switch
                  value={settings.hapticsEnabled}
                  onValueChange={(v) => onUpdateSettings({ hapticsEnabled: v })}
                  trackColor={{ true: accentColor, false: 'rgba(255,255,255,0.16)' }}
                />
              </View>
              <View style={styles.divider} />
              <View style={styles.toggleRow}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.rowTitle}>Source Badges</Text>
                  <Text style={styles.rowHint}>Show HD / LOCAL pill on track rows</Text>
                </View>
                <Switch
                  value={settings.showSourceBadge}
                  onValueChange={(v) => onUpdateSettings({ showSourceBadge: v })}
                  trackColor={{ true: accentColor, false: 'rgba(255,255,255,0.16)' }}
                />
              </View>
            </View>

            <Text style={styles.sectionLabel}>Data</Text>
            <Pressable onPress={confirmClearHistory} style={styles.dangerBtn}>
              <Ionicons name="trash-outline" size={18} color={COLORS.danger} />
              <Text style={styles.dangerText}>Clear Recently Played History</Text>
            </Pressable>

            <Text style={styles.sectionLabel}>About & Developer</Text>
            <View style={styles.devCard}>
              <View style={styles.devHeader}>
                <Image source={SURBYTE_LOGO} style={styles.devLogo} />
                <View style={{ flex: 1, gap: 2 }}>
                  <Text style={styles.aboutTitle}>SurByte v1.0.3</Text>
                  <Text style={styles.devName}>Developed by Prince Dev</Text>
                  <Text style={styles.devHandle}>@princedev4 • Open Source (MIT)</Text>
                </View>
              </View>

              <Text style={styles.aboutText}>
                Built with React Native + Expo + TypeScript. Streaming powered by Audius,
                synced lyrics by LRCLIB, plus full local audio file playback.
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
    backgroundColor: 'rgba(0,0,0,0.65)',
  },
  sheet: {
    backgroundColor: '#12121B',
    borderTopLeftRadius: 28,
    borderTopRightRadius: 28,
    paddingHorizontal: 20,
    paddingTop: 10,
    paddingBottom: 30,
    maxHeight: '86%',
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
    marginBottom: 14,
  },
  title: {
    color: COLORS.textPrimary,
    fontSize: 21,
    fontWeight: '800',
    letterSpacing: -0.3,
  },
  subtitle: {
    color: COLORS.textMuted,
    fontSize: 12,
    marginTop: 2,
  },
  body: {
    gap: 12,
    paddingBottom: 24,
  },
  sectionLabel: {
    color: COLORS.textSecondary,
    fontSize: 12,
    fontWeight: '700',
    letterSpacing: 0.6,
    textTransform: 'uppercase',
    marginTop: 8,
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
    paddingHorizontal: 13,
    paddingVertical: 7,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
    backgroundColor: 'rgba(255,255,255,0.05)',
  },
  speedText: {
    color: COLORS.textPrimary,
    fontSize: 13,
    fontWeight: '700',
  },
  card: {
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderRadius: 18,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    paddingHorizontal: 14,
  },
  toggleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 12,
    gap: 12,
  },
  divider: {
    height: 1,
    backgroundColor: 'rgba(255,255,255,0.06)',
  },
  rowTitle: {
    color: COLORS.textPrimary,
    fontSize: 14.5,
    fontWeight: '600',
  },
  rowHint: {
    color: COLORS.textMuted,
    fontSize: 12,
    marginTop: 2,
  },
  dangerBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 13,
    borderRadius: 14,
    backgroundColor: 'rgba(255,92,108,0.12)',
    borderWidth: 1,
    borderColor: 'rgba(255,92,108,0.28)',
  },
  dangerText: {
    color: COLORS.danger,
    fontSize: 14,
    fontWeight: '700',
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
});
