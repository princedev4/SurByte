import React, { useState } from 'react';
import {
  Alert,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { usePlayer } from '../context/PlayerContext';
import { Playlist } from '../types/music';
import { COLORS, pickTrackPalette } from '../theme/tokens';
import { TrackRow } from '../components/TrackRow';
import { Artwork } from '../components/Artwork';

type LibTab = 'favorites' | 'playlists' | 'mostPlayed' | 'local' | 'history';

export const LibraryScreen: React.FC = () => {
  const insets = useSafeAreaInsets();
  const {
    currentTrack,
    isPlaying,
    accentColor,
    favorites,
    playlists,
    history,
    mostPlayed,
    localTracks,
    queue,
    playCounts,
    settings,
    playTrack,
    isFavorite,
    toggleFavorite,
    openPlaylistSheet,
    renamePlaylist,
    deletePlaylist,
    removeTrackFromPlaylist,
    saveQueueAsPlaylist,
    addLocalTrack,
    removeLocalTrack,
    openSettings,
  } = usePlayer();

  const [tab, setTab] = useState<LibTab>('favorites');
  const [selectedPlaylist, setSelectedPlaylist] = useState<Playlist | null>(null);
  const [renaming, setRenaming] = useState(false);
  const [renameText, setRenameText] = useState('');
  const [savingQueue, setSavingQueue] = useState(false);
  const [queuePlName, setQueuePlName] = useState('');

  const handlePickLocalFilesWeb = () => {
    if (Platform.OS !== 'web' || typeof document === 'undefined') {
      Alert.alert(
        'Local Device Audio',
        'In Expo Go, device storage scanning requires a native build. Use the SurByte Android APK for full offline MediaStore scanning.'
      );
      return;
    }
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'audio/*';
    input.multiple = true;
    input.onchange = () => {
      const files = Array.from(input.files ?? []);
      files.forEach((file) => {
        const objectUrl = URL.createObjectURL(file);
        const cleanName = file.name.replace(/\.[^/.]+$/, '');
        const audio = new window.Audio(objectUrl);
        audio.onloadedmetadata = () => {
          const dur = Number.isFinite(audio.duration) ? Math.round(audio.duration) : 0;
          addLocalTrack({
            id: `local_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
            title: cleanName,
            artist: 'Local Audio File',
            duration: dur,
            streamUrl: objectUrl,
            source: 'local',
            palette: pickTrackPalette(cleanName),
          });
        };
        audio.onerror = () => {
          addLocalTrack({
            id: `local_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
            title: cleanName,
            artist: 'Local Audio File',
            duration: 0,
            streamUrl: objectUrl,
            source: 'local',
            palette: pickTrackPalette(cleanName),
          });
        };
      });
    };
    input.click();
  };

  // Sync opened playlist with latest store snapshot
  const activePlaylist = selectedPlaylist
    ? playlists.find((p) => p.id === selectedPlaylist.id) ?? null
    : null;

  const confirmDeletePlaylist = (pl: Playlist) => {
    Alert.alert('Delete playlist?', `"${pl.name}" will be permanently removed.`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: () => {
          deletePlaylist(pl.id);
          if (selectedPlaylist?.id === pl.id) setSelectedPlaylist(null);
        },
      },
    ]);
  };

  return (
    <ScrollView
      style={styles.container}
      contentContainerStyle={{
        paddingTop: Math.max(insets.top, 14) + 6,
        paddingBottom: currentTrack ? 175 : 110,
        paddingHorizontal: 18,
      }}
      showsVerticalScrollIndicator={false}
    >
      {/* Header */}
      <View style={styles.header}>
        <Text style={styles.heading}>Your Library</Text>
        <View style={styles.headerActions}>
          <Pressable
            onPress={() => openPlaylistSheet(null)}
            style={styles.iconBtn}
            hitSlop={8}
          >
            <Ionicons name="add" size={22} color={COLORS.textPrimary} />
          </Pressable>
          <Pressable onPress={openSettings} style={styles.iconBtn} hitSlop={8}>
            <Ionicons name="settings-outline" size={20} color={COLORS.textPrimary} />
          </Pressable>
        </View>
      </View>

      {/* Tabs */}
      <ScrollView
        horizontal
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={styles.tabsRow}
      >
        {(
          [
            { id: 'favorites', label: `Favorites (${favorites.length})` },
            { id: 'playlists', label: `Playlists (${playlists.length})` },
            { id: 'mostPlayed', label: `Most Played (${mostPlayed.length})` },
            { id: 'local', label: `Local (${localTracks.length})` },
            { id: 'history', label: `History (${history.length})` },
          ] as const
        ).map((item) => {
          const active = tab === item.id;
          return (
            <Pressable
              key={item.id}
              onPress={() => {
                setTab(item.id);
                setSelectedPlaylist(null);
              }}
              style={[
                styles.tabChip,
                active && { backgroundColor: accentColor, borderColor: accentColor },
              ]}
            >
              <Text style={[styles.tabText, active && { color: COLORS.black }]}>
                {item.label}
              </Text>
            </Pressable>
          );
        })}
      </ScrollView>

      {/* Favorites */}
      {tab === 'favorites' && (
        <View>
          {favorites.length === 0 ? (
            <View style={styles.emptyBox}>
              <Ionicons name="heart-outline" size={38} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No favorites yet</Text>
              <Text style={styles.emptySub}>
                Tap the heart icon on any song to save it here.
              </Text>
            </View>
          ) : (
            <>
              <Pressable
                onPress={() => playTrack(favorites[0], favorites)}
                style={[styles.playAllBtn, { backgroundColor: accentColor }]}
              >
                <Ionicons name="play" size={16} color={COLORS.black} />
                <Text style={styles.playAllText}>Play All Favorites</Text>
              </Pressable>
              {favorites.map((track) => (
                <TrackRow
                  key={track.id}
                  track={track}
                  isActive={currentTrack?.id === track.id}
                  isPlaying={currentTrack?.id === track.id && isPlaying}
                  isFavorite
                  accentColor={accentColor}
                  showSourceBadge={settings.showSourceBadge}
                  onPress={() => playTrack(track, favorites)}
                  onToggleFavorite={() => toggleFavorite(track)}
                  onMore={() => openPlaylistSheet(track)}
                />
              ))}
            </>
          )}
        </View>
      )}

      {/* Playlists */}
      {tab === 'playlists' && !activePlaylist && (
        <View style={{ gap: 10 }}>
          <Pressable
            onPress={() => openPlaylistSheet(null)}
            style={styles.createCard}
          >
            <View style={[styles.createIcon, { backgroundColor: `${accentColor}26` }]}>
              <Ionicons name="add" size={24} color={accentColor} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.createTitle}>Create New Playlist</Text>
              <Text style={styles.createSub}>Save and organize your favorite online tracks</Text>
            </View>
          </Pressable>

          {queue.length > 0 && (
            <View style={styles.inlineCard}>
              <Pressable
                onPress={() => {
                  setSavingQueue((p) => !p);
                  setQueuePlName(`Queue Mix (${queue.length})`);
                }}
                style={{ flexDirection: 'row', alignItems: 'center', gap: 10 }}
              >
                <Ionicons name="list" size={20} color={accentColor} />
                <Text style={styles.createTitle}>
                  Save Current Queue ({queue.length} tracks)
                </Text>
              </Pressable>
              {savingQueue && (
                <View style={styles.inlineRow}>
                  <TextInput
                    value={queuePlName}
                    onChangeText={setQueuePlName}
                    placeholder="Playlist name"
                    placeholderTextColor={COLORS.textMuted}
                    style={styles.inlineInput}
                  />
                  <Pressable
                    onPress={() => {
                      saveQueueAsPlaylist(queuePlName);
                      setSavingQueue(false);
                    }}
                    style={[styles.inlineSaveBtn, { backgroundColor: accentColor }]}
                  >
                    <Text style={styles.inlineSaveText}>Save</Text>
                  </Pressable>
                </View>
              )}
            </View>
          )}

          {playlists.length === 0 ? (
            <View style={styles.emptyBox}>
              <Ionicons name="albums-outline" size={38} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No playlists yet</Text>
              <Text style={styles.emptySub}>
                Create a playlist above or tap + on any song.
              </Text>
            </View>
          ) : (
            playlists.map((pl) => (
              <Pressable
                key={pl.id}
                onPress={() => setSelectedPlaylist(pl)}
                style={styles.playlistRow}
              >
                <Artwork
                  uri={pl.tracks[0]?.artworkUrl}
                  size={56}
                  borderRadius={14}
                  palette={pl.tracks[0]?.palette}
                />
                <View style={{ flex: 1, gap: 3 }}>
                  <Text style={styles.plName} numberOfLines={1}>
                    {pl.name}
                  </Text>
                  <Text style={styles.plMeta}>
                    {pl.tracks.length} {pl.tracks.length === 1 ? 'track' : 'tracks'}
                  </Text>
                </View>
                <Pressable
                  onPress={(e) => {
                    e.stopPropagation();
                    confirmDeletePlaylist(pl);
                  }}
                  hitSlop={10}
                  style={{ padding: 6 }}
                >
                  <Ionicons name="trash-outline" size={18} color={COLORS.textMuted} />
                </Pressable>
              </Pressable>
            ))
          )}
        </View>
      )}

      {/* Selected Playlist Detail */}
      {tab === 'playlists' && activePlaylist && (
        <View>
          <Pressable
            onPress={() => setSelectedPlaylist(null)}
            style={styles.backBtn}
          >
            <Ionicons name="chevron-back" size={18} color={accentColor} />
            <Text style={[styles.backText, { color: accentColor }]}>All Playlists</Text>
          </Pressable>
          <View style={styles.plHeader}>
            <Artwork
              uri={activePlaylist.tracks[0]?.artworkUrl}
              size={68}
              borderRadius={16}
              palette={activePlaylist.tracks[0]?.palette}
            />
            <View style={{ flex: 1, gap: 4 }}>
              {renaming ? (
                <View style={styles.inlineRow}>
                  <TextInput
                    value={renameText}
                    onChangeText={setRenameText}
                    placeholder="Playlist name"
                    placeholderTextColor={COLORS.textMuted}
                    style={styles.inlineInput}
                  />
                  <Pressable
                    onPress={() => {
                      renamePlaylist(activePlaylist.id, renameText);
                      setRenaming(false);
                    }}
                    style={[styles.inlineSaveBtn, { backgroundColor: accentColor }]}
                  >
                    <Text style={styles.inlineSaveText}>Save</Text>
                  </Pressable>
                </View>
              ) : (
                <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
                  <Text style={styles.plDetailTitle} numberOfLines={1}>
                    {activePlaylist.name}
                  </Text>
                  <Pressable
                    onPress={() => {
                      setRenameText(activePlaylist.name);
                      setRenaming(true);
                    }}
                    hitSlop={8}
                  >
                    <Ionicons name="pencil-outline" size={16} color={COLORS.textSecondary} />
                  </Pressable>
                </View>
              )}
              <Text style={styles.plMeta}>
                {activePlaylist.tracks.length}{' '}
                {activePlaylist.tracks.length === 1 ? 'song' : 'songs'}
              </Text>
            </View>
            {activePlaylist.tracks.length > 0 && (
              <Pressable
                onPress={() => playTrack(activePlaylist.tracks[0], activePlaylist.tracks)}
                style={[styles.playCircleSm, { backgroundColor: accentColor }]}
              >
                <Ionicons name="play" size={18} color={COLORS.black} style={{ marginLeft: 2 }} />
              </Pressable>
            )}
          </View>

          {activePlaylist.tracks.length === 0 ? (
            <View style={styles.emptyBox}>
              <Text style={styles.emptySub}>
                This playlist is empty. Tap the 3-dot icon on any song to add it here.
              </Text>
            </View>
          ) : (
            activePlaylist.tracks.map((track) => (
              <TrackRow
                key={track.id}
                track={track}
                isActive={currentTrack?.id === track.id}
                isPlaying={currentTrack?.id === track.id && isPlaying}
                isFavorite={isFavorite(track.id)}
                accentColor={accentColor}
                showSourceBadge={settings.showSourceBadge}
                onPress={() => playTrack(track, activePlaylist.tracks)}
                onToggleFavorite={() => toggleFavorite(track)}
                onMore={() => removeTrackFromPlaylist(activePlaylist.id, track.id)}
              />
            ))
          )}
        </View>
      )}

      {/* Most Played */}
      {tab === 'mostPlayed' && (
        <View>
          {mostPlayed.length === 0 ? (
            <View style={styles.emptyBox}>
              <Ionicons name="flame-outline" size={38} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No play stats yet</Text>
              <Text style={styles.emptySub}>
                Play songs to automatically build your Most Played ranking.
              </Text>
            </View>
          ) : (
            mostPlayed.map((track) => (
              <TrackRow
                key={`mp-${track.id}`}
                track={{
                  ...track,
                  album: `${playCounts[track.id] ?? 1} plays`,
                }}
                isActive={currentTrack?.id === track.id}
                isPlaying={currentTrack?.id === track.id && isPlaying}
                isFavorite={isFavorite(track.id)}
                accentColor={accentColor}
                showSourceBadge={settings.showSourceBadge}
                onPress={() => playTrack(track, mostPlayed)}
                onToggleFavorite={() => toggleFavorite(track)}
                onMore={() => openPlaylistSheet(track)}
              />
            ))
          )}
        </View>
      )}

      {/* Local Audio */}
      {tab === 'local' && (
        <View style={{ gap: 10 }}>
          <Pressable
            onPress={handlePickLocalFilesWeb}
            style={styles.createCard}
          >
            <View style={[styles.createIcon, { backgroundColor: `${accentColor}26` }]}>
              <Ionicons name="folder-open-outline" size={22} color={accentColor} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.createTitle}>Import Local Audio</Text>
              <Text style={styles.createSub}>
                {Platform.OS === 'web'
                  ? 'Select MP3, FLAC, WAV, or M4A files from your computer'
                  : 'Full MediaStore scanning is available in the SurByte Android APK'}
              </Text>
            </View>
          </Pressable>

          {localTracks.length === 0 ? (
            <View style={styles.emptyBox}>
              <Ionicons name="musical-note-outline" size={38} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No local files added</Text>
              <Text style={styles.emptySub}>
                Import local audio files above to play offline tracks.
              </Text>
            </View>
          ) : (
            localTracks.map((track) => (
              <TrackRow
                key={track.id}
                track={track}
                isActive={currentTrack?.id === track.id}
                isPlaying={currentTrack?.id === track.id && isPlaying}
                isFavorite={isFavorite(track.id)}
                accentColor={accentColor}
                showSourceBadge={settings.showSourceBadge}
                onPress={() => playTrack(track, localTracks)}
                onToggleFavorite={() => toggleFavorite(track)}
                onMore={() => removeLocalTrack(track.id)}
              />
            ))
          )}
        </View>
      )}

      {/* History */}
      {tab === 'history' && (
        <View>
          {history.length === 0 ? (
            <View style={styles.emptyBox}>
              <Ionicons name="time-outline" size={38} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No history yet</Text>
              <Text style={styles.emptySub}>
                Songs you play will appear here for quick replay.
              </Text>
            </View>
          ) : (
            history.map((track) => (
              <TrackRow
                key={`h-${track.id}`}
                track={track}
                isActive={currentTrack?.id === track.id}
                isPlaying={currentTrack?.id === track.id && isPlaying}
                isFavorite={isFavorite(track.id)}
                accentColor={accentColor}
                showSourceBadge={settings.showSourceBadge}
                onPress={() => playTrack(track, history)}
                onToggleFavorite={() => toggleFavorite(track)}
                onMore={() => openPlaylistSheet(track)}
              />
            ))
          )}
        </View>
      )}
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 14,
  },
  heading: {
    color: COLORS.textPrimary,
    fontSize: 30,
    fontWeight: '900',
    letterSpacing: -0.8,
  },
  headerActions: {
    flexDirection: 'row',
    gap: 8,
  },
  iconBtn: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.08)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  tabsRow: {
    gap: 8,
    paddingBottom: 16,
  },
  tabChip: {
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.07)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
  },
  tabText: {
    color: COLORS.textPrimary,
    fontSize: 13,
    fontWeight: '700',
  },
  playAllBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 12,
    borderRadius: 16,
    marginBottom: 12,
  },
  playAllText: {
    color: COLORS.black,
    fontSize: 14,
    fontWeight: '800',
  },
  createCard: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 12,
    borderRadius: 18,
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.09)',
  },
  createIcon: {
    width: 48,
    height: 48,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
  },
  createTitle: {
    color: COLORS.textPrimary,
    fontSize: 15,
    fontWeight: '700',
  },
  createSub: {
    color: COLORS.textSecondary,
    fontSize: 12,
    marginTop: 2,
  },
  playlistRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 10,
    borderRadius: 18,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.07)',
  },
  plName: {
    color: COLORS.textPrimary,
    fontSize: 15.5,
    fontWeight: '700',
  },
  plMeta: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
  },
  backBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    marginBottom: 12,
  },
  backText: {
    fontSize: 14,
    fontWeight: '700',
  },
  plHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
    marginBottom: 14,
  },
  plDetailTitle: {
    color: COLORS.textPrimary,
    fontSize: 22,
    fontWeight: '800',
    letterSpacing: -0.4,
  },
  playCircleSm: {
    width: 42,
    height: 42,
    borderRadius: 21,
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyBox: {
    paddingVertical: 54,
    paddingHorizontal: 24,
    alignItems: 'center',
    gap: 8,
  },
  emptyTitle: {
    color: COLORS.textPrimary,
    fontSize: 17,
    fontWeight: '800',
  },
  emptySub: {
    color: COLORS.textSecondary,
    fontSize: 13,
    textAlign: 'center',
    lineHeight: 19,
  },
  inlineCard: {
    padding: 12,
    borderRadius: 16,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    gap: 10,
  },
  inlineRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  inlineInput: {
    flex: 1,
    color: COLORS.textPrimary,
    backgroundColor: 'rgba(0,0,0,0.28)',
    borderRadius: 10,
    paddingHorizontal: 10,
    paddingVertical: 7,
    fontSize: 13,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
  },
  inlineSaveBtn: {
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 10,
  },
  inlineSaveText: {
    color: COLORS.black,
    fontSize: 12.5,
    fontWeight: '800',
  },
});
