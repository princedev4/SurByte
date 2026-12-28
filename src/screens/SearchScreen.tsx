import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { usePlayer } from '../context/PlayerContext';
import { unifiedSearch } from '../services/sources';
import { Track, TrackSource } from '../types/music';
import { COLORS, MOOD_CARDS } from '../theme/tokens';
import { TrackRow } from '../components/TrackRow';

type SourceFilter = 'all' | 'audius' | 'jamendo' | 'local';
const SOURCE_FILTERS: { id: SourceFilter; label: string }[] = [
  { id: 'all', label: 'All Sources' },
  { id: 'audius', label: 'Audius' },
  { id: 'jamendo', label: 'Jamendo' },
  { id: 'local', label: 'Local' },
];

export const SearchScreen: React.FC = () => {
  const insets = useSafeAreaInsets();
  const {
    currentTrack,
    isPlaying,
    accentColor,
    recentSearches,
    localTracks,
    settings,
    playTrack,
    isFavorite,
    toggleFavorite,
    openPlaylistSheet,
    addRecentSearch,
    clearRecentSearches,
  } = usePlayer();

  const [query, setQuery] = useState('');
  const [results, setResults] = useState<Track[]>([]);
  const [searching, setSearching] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [hasMore, setHasMore] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [sourceFilter, setSourceFilter] = useState<SourceFilter>('all');

  const openInYouTubeMusic = (term: string) => {
    const q = term.trim();
    if (!q) return;
    Linking.openURL(`https://music.youtube.com/search?q=${encodeURIComponent(q)}`).catch(
      () => undefined
    );
  };

  useEffect(() => {
    const trimmed = query.trim();
    if (!trimmed) {
      setResults([]);
      setSearching(false);
      setError(null);
      return;
    }

    const timer = setTimeout(async () => {
      setSearching(true);
      setError(null);
      try {
        const { tracks, errors } = await unifiedSearch(
          trimmed,
          settings,
          localTracks,
          30,
          0
        );
        setResults(tracks);
        setError(errors.length > 0 ? errors.join(' • ') : null);
        setHasMore(tracks.length >= 25);
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Search failed.');
        setHasMore(false);
      } finally {
        setSearching(false);
      }
    }, 420);

    return () => clearTimeout(timer);
  }, [query, settings, localTracks]);

  const handleLoadMore = async () => {
    const trimmed = query.trim();
    if (!trimmed || loadingMore) return;
    setLoadingMore(true);
    try {
      const { tracks: more } = await unifiedSearch(
        trimmed,
        settings,
        localTracks,
        30,
        results.length
      );
      if (more.length === 0) {
        setHasMore(false);
      } else {
        setResults((prev) => {
          const seen = new Set(prev.map((t) => t.id));
          const unique = more.filter((t) => !seen.has(t.id));
          return [...prev, ...unique];
        });
        setHasMore(more.length >= 25);
      }
    } catch {
      setHasMore(false);
    } finally {
      setLoadingMore(false);
    }
  };

  const combinedResults =
    sourceFilter === 'all'
      ? results
      : results.filter((t) => t.source === (sourceFilter as TrackSource));

  const handleSubmit = (term?: string) => {
    const target = (term ?? query).trim();
    if (!target) return;
    if (term) setQuery(term);
    addRecentSearch(target);
  };

  return (
    <ScrollView
      style={styles.container}
      contentContainerStyle={{
        paddingTop: Math.max(insets.top, 14) + 6,
        paddingBottom: currentTrack ? 175 : 110,
        paddingHorizontal: 18,
      }}
      keyboardShouldPersistTaps="handled"
      showsVerticalScrollIndicator={false}
    >
      <Text style={styles.heading}>Search</Text>

      <View style={styles.searchBar}>
        <Ionicons name="search" size={19} color={COLORS.textMuted} />
        <TextInput
          value={query}
          onChangeText={setQuery}
          onSubmitEditing={() => handleSubmit()}
          placeholder="Songs, artists, moods or genres..."
          placeholderTextColor={COLORS.textMuted}
          style={styles.input}
          returnKeyType="search"
          autoCorrect={false}
        />
        {query.length > 0 && (
          <Pressable onPress={() => setQuery('')} hitSlop={10}>
            <Ionicons name="close-circle" size={19} color={COLORS.textMuted} />
          </Pressable>
        )}
      </View>

      {/* Default Browse State */}
      {query.trim().length === 0 && (
        <>
          {recentSearches.length > 0 && (
            <View style={styles.section}>
              <View style={styles.rowHeader}>
                <Text style={styles.subHeading}>Recent Searches</Text>
                <Pressable onPress={clearRecentSearches} hitSlop={8}>
                  <Text style={[styles.clearText, { color: accentColor }]}>Clear</Text>
                </Pressable>
              </View>
              <View style={styles.recentWrap}>
                {recentSearches.map((term) => (
                  <Pressable
                    key={term}
                    onPress={() => handleSubmit(term)}
                    style={styles.recentChip}
                  >
                    <Ionicons name="time-outline" size={13} color={COLORS.textMuted} />
                    <Text style={styles.recentText}>{term}</Text>
                  </Pressable>
                ))}
              </View>
            </View>
          )}

          <Text style={styles.subHeading}>Browse Moods & Genres</Text>
          <View style={styles.moodGrid}>
            {MOOD_CARDS.map((card) => (
              <Pressable
                key={card.id}
                onPress={() => handleSubmit(card.query)}
                style={styles.moodWrap}
              >
                <LinearGradient
                  colors={[card.colors[0], card.colors[1]]}
                  start={{ x: 0, y: 0 }}
                  end={{ x: 1, y: 1 }}
                  style={styles.moodCard}
                >
                  <Text style={styles.moodLabel}>{card.label}</Text>
                  <Ionicons
                    name={card.icon}
                    size={26}
                    color="rgba(255,255,255,0.85)"
                    style={styles.moodIcon}
                  />
                </LinearGradient>
              </Pressable>
            ))}
          </View>
        </>
      )}

      {/* Active Search State */}
      {query.trim().length > 0 && (
        <View style={{ marginTop: 6 }}>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.filterRow}
          >
            {SOURCE_FILTERS.map((f) => {
              const active = sourceFilter === f.id;
              return (
                <Pressable
                  key={f.id}
                  onPress={() => setSourceFilter(f.id)}
                  style={[
                    styles.filterChip,
                    active && {
                      backgroundColor: accentColor,
                      borderColor: accentColor,
                    },
                  ]}
                >
                  <Text
                    style={[
                      styles.filterChipText,
                      active && { color: COLORS.black },
                    ]}
                  >
                    {f.label}
                  </Text>
                </Pressable>
              );
            })}
          </ScrollView>

          {searching && (
            <View style={styles.loadingRow}>
              <ActivityIndicator size="small" color={accentColor} />
              <Text style={styles.loadingText}>Searching songs & playlists...</Text>
            </View>
          )}

          {error && (
            <View style={styles.errorBox}>
              <Text style={styles.errorText}>{error}</Text>
            </View>
          )}

          {!searching && combinedResults.length === 0 && !error && (
            <View style={styles.emptyBox}>
              <Ionicons name="search-outline" size={34} color={COLORS.textMuted} />
              <Text style={styles.emptyTitle}>No matches found</Text>
              <Text style={styles.emptySub}>Try a different song title, artist, or genre.</Text>
            </View>
          )}

          <Pressable
            onPress={() => openInYouTubeMusic(query)}
            style={styles.ytBtn}
          >
            <View style={styles.ytIcon}>
              <Ionicons name="play" size={14} color={COLORS.white} style={{ marginLeft: 1 }} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.ytTitle}>Search "{query.trim()}" on YouTube Music</Text>
              <Text style={styles.ytSub}>Opens in the official YouTube Music app or browser</Text>
            </View>
            <Ionicons name="open-outline" size={16} color={COLORS.textMuted} />
          </Pressable>

          {combinedResults.length > 0 && (
            <View style={styles.resultGroup}>
              <Text style={styles.groupLabel}>
                Results ({combinedResults.length})
              </Text>
              {combinedResults.map((track) => (
                <TrackRow
                  key={track.id}
                  track={track}
                  isActive={currentTrack?.id === track.id}
                  isPlaying={currentTrack?.id === track.id && isPlaying}
                  isFavorite={isFavorite(track.id)}
                  accentColor={accentColor}
                  showSourceBadge={settings.showSourceBadge}
                  onPress={() => {
                    addRecentSearch(query.trim());
                    playTrack(track, combinedResults);
                  }}
                  onToggleFavorite={() => toggleFavorite(track)}
                  onMore={() => openPlaylistSheet(track)}
                />
              ))}
              {hasMore && (
                <Pressable
                  onPress={handleLoadMore}
                  disabled={loadingMore}
                  style={[styles.loadMoreBtn, { borderColor: accentColor }]}
                >
                  {loadingMore ? (
                    <ActivityIndicator size="small" color={accentColor} />
                  ) : (
                    <Text style={[styles.loadMoreText, { color: accentColor }]}>
                      Load More Results
                    </Text>
                  )}
                </Pressable>
              )}
            </View>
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
  heading: {
    color: COLORS.textPrimary,
    fontSize: 30,
    fontWeight: '900',
    letterSpacing: -0.8,
    marginBottom: 14,
  },
  searchBar: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    height: 48,
    borderRadius: 16,
    paddingHorizontal: 14,
    backgroundColor: 'rgba(255,255,255,0.09)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
    marginBottom: 18,
  },
  input: {
    flex: 1,
    color: COLORS.textPrimary,
    fontSize: 15,
  },
  section: {
    marginBottom: 22,
  },
  rowHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
  subHeading: {
    color: COLORS.textPrimary,
    fontSize: 17,
    fontWeight: '800',
    letterSpacing: -0.2,
    marginBottom: 10,
  },
  clearText: {
    fontSize: 13,
    fontWeight: '700',
    marginBottom: 10,
  },
  recentWrap: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  recentChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.07)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
  },
  recentText: {
    color: COLORS.textPrimary,
    fontSize: 13,
    fontWeight: '600',
  },
  moodGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    gap: 12,
  },
  moodWrap: {
    width: '48%',
  },
  moodCard: {
    height: 98,
    borderRadius: 20,
    padding: 14,
    justifyContent: 'space-between',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
  },
  moodLabel: {
    color: COLORS.white,
    fontSize: 16,
    fontWeight: '800',
    letterSpacing: -0.2,
  },
  moodIcon: {
    alignSelf: 'flex-end',
  },
  loadingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingVertical: 14,
  },
  loadingText: {
    color: COLORS.textSecondary,
    fontSize: 13,
  },
  errorBox: {
    padding: 12,
    borderRadius: 12,
    backgroundColor: 'rgba(255,92,108,0.14)',
    marginBottom: 12,
  },
  errorText: {
    color: '#FFD0D6',
    fontSize: 12.5,
  },
  emptyBox: {
    paddingVertical: 54,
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
  },
  resultGroup: {
    marginBottom: 16,
  },
  groupLabel: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    fontWeight: '800',
    textTransform: 'uppercase',
    letterSpacing: 0.7,
    marginBottom: 6,
    marginLeft: 4,
  },
  loadMoreBtn: {
    marginTop: 14,
    height: 44,
    borderRadius: 999,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.05)',
  },
  loadMoreText: {
    fontSize: 13.5,
    fontWeight: '800',
  },
  ytBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 12,
    borderRadius: 16,
    backgroundColor: 'rgba(255,51,75,0.10)',
    borderWidth: 1,
    borderColor: 'rgba(255,51,75,0.28)',
    marginBottom: 14,
  },
  ytIcon: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#FF334B',
    alignItems: 'center',
    justifyContent: 'center',
  },
  ytTitle: {
    color: COLORS.textPrimary,
    fontSize: 13.5,
    fontWeight: '700',
  },
  ytSub: {
    color: COLORS.textMuted,
    fontSize: 11.5,
    marginTop: 1,
  },
  filterRow: {
    gap: 8,
    paddingBottom: 12,
  },
  filterChip: {
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.08)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
  },
  filterChipText: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
    fontWeight: '700',
  },
});
