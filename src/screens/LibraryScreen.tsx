import React, { useState } from 'react';
import {
  Alert,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { usePlayer } from '../context/PlayerContext';
import { Playlist } from '../types/music';
import { COLORS } from '../theme/tokens';
import { TrackRow } from '../components/TrackRow';
import { Artwork } from '../components/Artwork';

type LibTab = 'favorites' | 'playlists' | 'local' | 'history';

export const LibraryScreen: React.FC = () => {
  const insets = useSafeAreaInsets();
  const {
    currentTrack,
    isPlaying,
    accentColor,
    favorites,
    playlists,
    localTracks,
    history,
    settings,
    playTrack,
    isFavorite,
    toggleFavorite,
    openPlaylistSheet,
    deletePlaylist,
    removeTrackFromPlaylist,
    importLocalAudio,
    removeLocalTrack,
    openSettings,
  } = usePlayer();

  const [tab, setTab] = useState<LibTab>('favorites');
  const [selectedPlaylist, setSelectedPlaylist] = useState<Playlist | null>(null);

  // Sync opened playlist with latest store snapshot
  const activePlaylist = selectedPlaylist
    ? playlists.find((p) => p.id === selectedPlaylist.id) ?? null
    : null;

  const handleImport = async () => {
    const added = await importLocalAudio();
    if (added > 0) {
      setTab('local');
    }
  };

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

  const confirmRemoveLocal = (id: string, title: string) => {
    Alert.alert('Remove local track?', `Remove "${title}" from SurByte library?`, [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Remove', style: 'destructive', onPress: () => removeLocalTrack(id) },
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
              <Text style={styles.createSub}>Mix Audius streams and local files</Text>
            </View>
          </Pressable>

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
              <Text style={styles.plDetailTitle}>{activePlaylist.name}</Text>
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

      {/* Local Files */}
      {tab === 'local' && (
        <View style={{ gap: 10 }}>
          <Pressable
            onPress={handleImport}
            style={[styles.playAllBtn, { backgroundColor: accentColor }]}
          >
            <Ionicons name="folder-open" size={17} color={COLORS.black} />
            <Text style={styles.playAllText}>Import Audio Files (MP3, FLAC, M4A)</Text>
          </Pressable>

          {localTracks.length === 0 ? (
            <View style={styles.emptyBox}>
              <Ionicons name="musical-notes-outline" size={38} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No local files imported</Text>
              <Text style={styles.emptySub}>
                Select audio files from your phone storage to play them offline in SurByte.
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
                onMore={() => confirmRemoveLocal(track.id, track.title)}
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
});
