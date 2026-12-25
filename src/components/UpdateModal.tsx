import React from 'react';
import {
  Alert,
  Image,
  Linking,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { UpdateInfo, formatBytes } from '../services/updater';
import { COLORS } from '../theme/tokens';

const SURBYTE_LOGO = require('../../assets/logo.png');

interface UpdateModalProps {
  visible: boolean;
  update: UpdateInfo | null;
  accentColor: string;
  onClose: () => void;
}

export const UpdateModal: React.FC<UpdateModalProps> = ({
  visible,
  update,
  accentColor,
  onClose,
}) => {
  if (!update) return null;

  const targetUrl = update.apkDownloadUrl ?? update.releaseUrl;
  const sizeLabel = formatBytes(update.apkSizeBytes);

  const handleDownload = async () => {
    try {
      await Linking.openURL(targetUrl);
      onClose();
    } catch {
      Alert.alert(
        'Download failed',
        'Could not open the GitHub download link right now.'
      );
    }
  };

  return (
    <Modal
      visible={visible}
      transparent
      animationType="fade"
      onRequestClose={onClose}
    >
      <View style={styles.backdrop}>
        <Pressable style={StyleSheet.absoluteFill} onPress={onClose} />
        <View style={styles.card}>
          <View style={styles.topRow}>
            <Image source={SURBYTE_LOGO} style={styles.logo} />
            <View style={{ flex: 1, gap: 3 }}>
              <View style={[styles.badge, { backgroundColor: `${accentColor}28`, borderColor: accentColor }]}>
                <Ionicons name="sparkles" size={11} color={accentColor} />
                <Text style={[styles.badgeText, { color: accentColor }]}>
                  NEW UPDATE
                </Text>
              </View>
              <Text style={styles.title}>SurByte v{update.latestVersion}</Text>
              <Text style={styles.versionFlow}>
                v{update.currentVersion} → v{update.latestVersion}
                {sizeLabel ? ` • ${sizeLabel}` : ''}
              </Text>
            </View>
          </View>

          {update.releaseNotes.length > 0 && (
            <ScrollView style={styles.notesWrap} showsVerticalScrollIndicator={false}>
              <Text style={styles.notesText}>{update.releaseNotes}</Text>
            </ScrollView>
          )}

          <Text style={styles.hint}>
            Direct APK downloads from github.com/princedev4/SurByte/releases. Tap the downloaded APK to install.
          </Text>

          <View style={styles.actions}>
            <Pressable onPress={onClose} style={styles.laterBtn}>
              <Text style={styles.laterText}>Later</Text>
            </Pressable>
            <Pressable
              onPress={handleDownload}
              style={[styles.downloadBtn, { backgroundColor: accentColor }]}
            >
              <Ionicons name="download-outline" size={18} color={COLORS.black} />
              <Text style={styles.downloadText}>
                {update.apkDownloadUrl ? 'Download APK' : 'Open Release'}
              </Text>
            </Pressable>
          </View>
        </View>
      </View>
    </Modal>
  );
};

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(0,0,0,0.7)',
    paddingHorizontal: 22,
  },
  card: {
    width: '100%',
    maxWidth: 400,
    borderRadius: 26,
    backgroundColor: '#14141F',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
    padding: 20,
    gap: 14,
  },
  topRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
  },
  logo: {
    width: 58,
    height: 58,
    borderRadius: 16,
  },
  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    gap: 4,
    paddingHorizontal: 8,
    paddingVertical: 2.5,
    borderRadius: 999,
    borderWidth: 1,
  },
  badgeText: {
    fontSize: 9.5,
    fontWeight: '800',
    letterSpacing: 0.7,
  },
  title: {
    color: COLORS.textPrimary,
    fontSize: 20,
    fontWeight: '800',
    letterSpacing: -0.3,
  },
  versionFlow: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
    fontWeight: '600',
  },
  notesWrap: {
    maxHeight: 160,
    borderRadius: 14,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.07)',
    padding: 12,
  },
  notesText: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
    lineHeight: 18,
  },
  hint: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    lineHeight: 16,
  },
  actions: {
    flexDirection: 'row',
    gap: 10,
  },
  laterBtn: {
    flex: 1,
    height: 46,
    borderRadius: 15,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.08)',
  },
  laterText: {
    color: COLORS.textPrimary,
    fontSize: 14,
    fontWeight: '700',
  },
  downloadBtn: {
    flex: 1.5,
    height: 46,
    borderRadius: 15,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 7,
  },
  downloadText: {
    color: COLORS.black,
    fontSize: 14,
    fontWeight: '800',
  },
});
