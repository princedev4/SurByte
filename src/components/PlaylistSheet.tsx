import React, { useState } from 'react';
import {
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Playlist, Track } from '../types/music';
import { Artwork } from './Artwork';
import { COLORS } from '../theme/tokens';

interface PlaylistSheetProps {
  visible: boolean;
  track: Track | null;
  playlists: Playlist[];
  accentColor: string;
  onClose: () => void;
  onCreatePlaylist: (name: string, initialTrack?: Track) => void;
  onAddToPlaylist: (playlistId: string, track: Track) => void;
  onRemoveFromPlaylist: (playlistId: string, trackId: string) => void;
}

export const PlaylistSheet: React.FC<PlaylistSheetProps> = ({
  visible,
  track,
  playlists,
  accentColor,
  onClose,
  onCreatePlaylist,
  onAddToPlaylist,
  onRemoveFromPlaylist,
}) => {
  const [name, setName] = useState('');

  const handleCreate = () => {
    const trimmed = name.trim();
    if (!trimmed) return;
    onCreatePlaylist(trimmed, track ?? undefined);
    setName('');
    if (!track) onClose();
  };

  return (
    <Modal
      visible={visible}
      transparent
      animationType="slide"
      onRequestClose={onClose}
    >
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.backdrop}
      >
        <Pressable style={StyleSheet.absoluteFill} onPress={onClose} />
        <View style={styles.sheet}>
          <View style={styles.handle} />
          <View style={styles.header}>
            <Text style={styles.title}>
              {track ? 'Add to Playlist' : 'New Playlist'}
            </Text>
            <Pressable onPress={onClose} hitSlop={10}>
              <Ionicons name="close" size={24} color={COLORS.textSecondary} />
            </Pressable>
          </View>

          {track && (
            <View style={styles.trackPreview}>
              <Artwork
                uri={track.artworkUrl}
                size={44}
                borderRadius={10}
                palette={track.palette}
              />
              <View style={{ flex: 1 }}>
                <Text numberOfLines={1} style={styles.trackTitle}>
                  {track.title}
                </Text>
                <Text numberOfLines={1} style={styles.trackArtist}>
                  {track.artist}
                </Text>
              </View>
            </View>
          )}

          <View style={styles.createRow}>
            <TextInput
              value={name}
              onChangeText={setName}
              placeholder="Create a new playlist..."
              placeholderTextColor={COLORS.textMuted}
              style={styles.input}
              returnKeyType="done"
              onSubmitEditing={handleCreate}
            />
            <Pressable
              onPress={handleCreate}
              style={[
                styles.createBtn,
                { backgroundColor: accentColor, opacity: name.trim() ? 1 : 0.45 },
              ]}
              disabled={!name.trim()}
            >
              <Ionicons name="add" size={20} color={COLORS.black} />
              <Text style={styles.createBtnText}>Create</Text>
            </Pressable>
          </View>

          {track && (
            <ScrollView style={styles.list} showsVerticalScrollIndicator={false}>
              {playlists.length === 0 ? (
                <Text style={styles.empty}>
                  No playlists yet. Create one above!
                </Text>
              ) : (
                playlists.map((pl) => {
                  const included = pl.tracks.some((t) => t.id === track.id);
                  return (
                    <Pressable
                      key={pl.id}
                      onPress={() =>
                        included
                          ? onRemoveFromPlaylist(pl.id, track.id)
                          : onAddToPlaylist(pl.id, track)
                      }
                      style={styles.plRow}
                    >
                      <View
                        style={[
                          styles.plIcon,
                          included && { backgroundColor: accentColor },
                        ]}
                      >
                        <Ionicons
                          name={included ? 'checkmark' : 'musical-notes'}
                          size={18}
                          color={included ? COLORS.black : COLORS.textPrimary}
                        />
                      </View>
                      <View style={{ flex: 1 }}>
                        <Text style={styles.plName} numberOfLines={1}>
                          {pl.name}
                        </Text>
                        <Text style={styles.plCount}>
                          {pl.tracks.length}{' '}
                          {pl.tracks.length === 1 ? 'song' : 'songs'}
                        </Text>
                      </View>
                      <Ionicons
                        name={included ? 'checkmark-circle' : 'add-circle-outline'}
                        size={22}
                        color={included ? accentColor : COLORS.textMuted}
                      />
                    </Pressable>
                  );
                })
              )}
            </ScrollView>
          )}
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
};

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    justifyContent: 'flex-end',
    backgroundColor: 'rgba(0,0,0,0.62)',
  },
  sheet: {
    backgroundColor: '#14141E',
    borderTopLeftRadius: 28,
    borderTopRightRadius: 28,
    paddingHorizontal: 20,
    paddingTop: 10,
    paddingBottom: 34,
    maxHeight: '76%',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
    gap: 14,
  },
  handle: {
    width: 40,
    height: 4,
    borderRadius: 2,
    backgroundColor: 'rgba(255,255,255,0.22)',
    alignSelf: 'center',
    marginBottom: 4,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  title: {
    color: COLORS.textPrimary,
    fontSize: 20,
    fontWeight: '800',
    letterSpacing: -0.3,
  },
  trackPreview: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 10,
    borderRadius: 14,
    backgroundColor: 'rgba(255,255,255,0.06)',
  },
  trackTitle: {
    color: COLORS.textPrimary,
    fontSize: 14,
    fontWeight: '700',
  },
  trackArtist: {
    color: COLORS.textSecondary,
    fontSize: 12,
  },
  createRow: {
    flexDirection: 'row',
    gap: 10,
  },
  input: {
    flex: 1,
    height: 46,
    borderRadius: 14,
    paddingHorizontal: 14,
    color: COLORS.textPrimary,
    backgroundColor: 'rgba(255,255,255,0.08)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
    fontSize: 14,
  },
  createBtn: {
    height: 46,
    paddingHorizontal: 14,
    borderRadius: 14,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  createBtnText: {
    color: COLORS.black,
    fontSize: 14,
    fontWeight: '800',
  },
  list: {
    maxHeight: 260,
  },
  plRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    paddingVertical: 10,
    paddingHorizontal: 8,
    borderRadius: 14,
  },
  plIcon: {
    width: 40,
    height: 40,
    borderRadius: 12,
    backgroundColor: 'rgba(255,255,255,0.09)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  plName: {
    color: COLORS.textPrimary,
    fontSize: 15,
    fontWeight: '600',
  },
  plCount: {
    color: COLORS.textMuted,
    fontSize: 12,
  },
  empty: {
    color: COLORS.textMuted,
    fontSize: 13,
    textAlign: 'center',
    paddingVertical: 20,
  },
});
