import React, { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { usePlayer } from '../context/PlayerContext';
import { getTrendingTracks, searchAudiusTracks } from '../services/audius';
import { Track } from '../types/music';
import { COLORS, GENRES, MOOD_CARDS } from '../theme/tokens';
import { TrackRow } from '../components/TrackRow';

type ChartTime = 'week' | 'month' | 'allTime';

const TIME_OPTIONS: { id: ChartTime; label: string }[] = [
  { id: 'week', label: 'This Week' },
  { id: 'month', label: 'This Month' },
  { id: 'allTime', label: 'All-Time' },
];

export const ExploreScreen: React.FC = () => {
  const insets = useSafeAreaInsets();
  const {
    currentTrack,
    isPlaying,
    accentColor,
    settings,
    playTrack,
    isFavorite,
    toggleFavorite,
    openPlaylistSheet,
    openSettings,
  } = usePlayer();

  const [chartTime, setChartTime] = useState<ChartTime>('week');
  const [activeGenre, setActiveGenre] = useState<string>('All');
  const [activeMoodLabel, setActiveMoodLabel] = useState<string | null>(null);
  const [tracks, setTracks] = useState<Track[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadExplore = useCallback(
    async (genre: string, time: ChartTime, moodQuery?: string | null, isRefresh = false) => {
      if (isRefresh) setRefreshing(true);
      else setLoading(true);
      setError(null);
      try {
        const list = moodQuery
          ? await searchAudiusTracks(moodQuery, 40, 0)
          : await getTrendingTracks(genre, 40, time);
        setTracks(list);
      } catch (err) {
        setError(
          err instanceof Error
            ? err.message
            : 'Unable to load Explore charts right now.'
        );
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    []
  );

  useEffect(() => {
    if (!activeMoodLabel) {
      loadExplore(activeGenre, chartTime);
    }
  }, [activeGenre, chartTime, activeMoodLabel, loadExplore]);

  const handleSelectMood = (label: string, query: string) => {
    if (activeMoodLabel === label) {
      setActiveMoodLabel(null);
      return;
    }
    setActiveMoodLabel(label);
    loadExplore(activeGenre, chartTime, query);
  };

  const handlePlayAll = () => {
    if (tracks.length > 0) {
      playTrack(tracks[0], tracks);
    }
  };

  const handleShufflePlay = () => {
    if (tracks.length === 0) return;
    const shuffled = [...tracks].sort(() => Math.random() - 0.5);
    playTrack(shuffled[0], shuffled);
  };

  const activeHeading = activeMoodLabel
    ? activeMoodLabel
    : activeGenre === 'All'
    ? `Top Charts • ${TIME_OPTIONS.find((t) => t.id === chartTime)?.label}`
    : `${activeGenre} Charts`;

  return (
    <ScrollView
      style={styles.container}
      contentContainerStyle={{
        paddingTop: Math.max(insets.top, 14) + 6,
        paddingBottom: currentTrack ? 175 : 110,
      }}
      showsVerticalScrollIndicator={false}
      refreshControl={
        <RefreshControl
          refreshing={refreshing}
          onRefresh={() => {
            const mood = MOOD_CARDS.find((m) => m.label === activeMoodLabel);
            loadExplore(activeGenre, chartTime, mood?.query, true);
          }}
          tintColor={accentColor}
        />
      }
    >
      {/* Header */}
      <View style={styles.header}>
        <View>
          <Text style={styles.heading}>Explore</Text>
          <Text style={styles.subtitle}>Charts, moods, Phonk & new drops</Text>
        </View>
        <Pressable onPress={openSettings} style={styles.settingsBtn} hitSlop={8}>
          <Ionicons name="settings-outline" size={20} color={COLORS.textPrimary} />
        </Pressable>
      </View>

      {/* Timeframe Segmented Switcher */}
      <View style={styles.segmentWrap}>
        {TIME_OPTIONS.map((opt) => {
          const active = !activeMoodLabel && chartTime === opt.id;
          return (
            <Pressable
              key={opt.id}
              onPress={() => {
                setActiveMoodLabel(null);
                setChartTime(opt.id);
              }}
              style={[
                styles.segmentPill,
                active && { backgroundColor: accentColor },
              ]}
            >
              <Text
                style={[
                  styles.segmentText,
                  active && { color: COLORS.black },
                ]}
              >
                {opt.label}
              </Text>
            </Pressable>
          );
        })}
      </View>

      {/* Moods & Vibes Grid */}
      <View style={styles.sectionPad}>
        <View style={styles.sectionHeaderRow}>
          <Text style={styles.sectionTitle}>Moods & Vibes</Text>
          {activeMoodLabel && (
            <Pressable onPress={() => setActiveMoodLabel(null)} hitSlop={8}>
              <Text style={[styles.resetText, { color: accentColor }]}>Reset</Text>
            </Pressable>
          )}
        </View>
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.moodScroll}
        >
          {MOOD_CARDS.map((card) => {
            const active = activeMoodLabel === card.label;
            return (
              <Pressable
                key={card.id}
                onPress={() => handleSelectMood(card.label, card.query)}
              >
                <LinearGradient
                  colors={[card.colors[0], card.colors[1]]}
                  start={{ x: 0, y: 0 }}
                  end={{ x: 1, y: 1 }}
                  style={[
                    styles.moodTile,
                    active && { borderColor: COLORS.white, borderWidth: 2 },
                  ]}
                >
                  <Ionicons
                    name={card.icon}
                    size={22}
                    color="rgba(255,255,255,0.9)"
                  />
                  <Text style={styles.moodLabel} numberOfLines={2}>
                    {card.label}
                  </Text>
                </LinearGradient>
              </Pressable>
            );
          })}
        </ScrollView>
      </View>

      {/* Genre Chips */}
      <ScrollView
        horizontal
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={styles.genreScroll}
      >
        {GENRES.map((genre) => {
          const active = !activeMoodLabel && activeGenre === genre;
          return (
            <Pressable
              key={`exp-${genre}`}
              onPress={() => {
                setActiveMoodLabel(null);
                setActiveGenre(genre);
              }}
              style={[
                styles.genreChip,
                active && { backgroundColor: accentColor, borderColor: accentColor },
              ]}
            >
              <Text style={[styles.genreText, active && { color: COLORS.black }]}>
                {genre}
              </Text>
            </Pressable>
          );
        })}
      </ScrollView>

      {/* Charts Header + Play All / Shuffle */}
      <View style={styles.chartHeader}>
        <Text style={styles.chartTitle}>{activeHeading}</Text>
        {tracks.length > 0 && !loading && (
          <View style={styles.chartActions}>
            <Pressable
              onPress={handlePlayAll}
              style={[styles.playPill, { backgroundColor: accentColor }]}
            >
              <Ionicons name="play" size={14} color={COLORS.black} />
              <Text style={styles.playPillText}>Play</Text>
            </Pressable>
            <Pressable onPress={handleShufflePlay} style={styles.shufflePill}>
              <Ionicons name="shuffle" size={15} color={COLORS.textPrimary} />
            </Pressable>
          </View>
        )}
      </View>

      {loading && (
        <View style={styles.stateBox}>
          <ActivityIndicator size="large" color={accentColor} />
          <Text style={styles.stateHint}>Loading charts...</Text>
        </View>
      )}

      {!loading && error && (
        <View style={styles.errorBox}>
          <Ionicons name="cloud-offline-outline" size={26} color={COLORS.danger} />
          <Text style={styles.errorText}>{error}</Text>
          <Pressable
            onPress={() => loadExplore(activeGenre, chartTime)}
            style={[styles.playPill, { backgroundColor: accentColor }]}
          >
            <Text style={styles.playPillText}>Retry</Text>
          </Pressable>
        </View>
      )}

      {!loading && !error && (
        <View style={styles.listWrap}>
          {tracks.map((track, idx) => (
            <TrackRow
              key={`exp-t-${track.id}`}
              track={track}
              index={idx}
              isActive={currentTrack?.id === track.id}
              isPlaying={currentTrack?.id === track.id && isPlaying}
              isFavorite={isFavorite(track.id)}
              accentColor={accentColor}
              showSourceBadge={settings.showSourceBadge}
              compact={settings.compactRows}
              onPress={() => playTrack(track, tracks)}
              onToggleFavorite={() => toggleFavorite(track)}
              onMore={() => openPlaylistSheet(track)}
            />
          ))}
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
    paddingHorizontal: 18,
    marginBottom: 14,
  },
  heading: {
    color: COLORS.textPrimary,
    fontSize: 30,
    fontWeight: '900',
    letterSpacing: -0.8,
  },
  subtitle: {
    color: COLORS.textSecondary,
    fontSize: 13,
    marginTop: 2,
  },
  settingsBtn: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.08)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  segmentWrap: {
    flexDirection: 'row',
    marginHorizontal: 18,
    marginBottom: 18,
    padding: 4,
    borderRadius: 16,
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    gap: 4,
  },
  segmentPill: {
    flex: 1,
    paddingVertical: 9,
    borderRadius: 12,
    alignItems: 'center',
  },
  segmentText: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
    fontWeight: '700',
  },
  sectionPad: {
    marginBottom: 16,
  },
  sectionHeaderRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    marginBottom: 10,
  },
  sectionTitle: {
    color: COLORS.textPrimary,
    fontSize: 18,
    fontWeight: '800',
    letterSpacing: -0.3,
  },
  resetText: {
    fontSize: 13,
    fontWeight: '700',
  },
  moodScroll: {
    paddingHorizontal: 18,
    gap: 10,
  },
  moodTile: {
    width: 128,
    height: 86,
    borderRadius: 18,
    padding: 12,
    justifyContent: 'space-between',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.14)',
  },
  moodLabel: {
    color: COLORS.white,
    fontSize: 13.5,
    fontWeight: '800',
    lineHeight: 16,
  },
  genreScroll: {
    paddingHorizontal: 18,
    paddingBottom: 14,
    gap: 8,
  },
  genreChip: {
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.07)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
  },
  genreText: {
    color: COLORS.textPrimary,
    fontSize: 12.5,
    fontWeight: '700',
  },
  chartHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    marginBottom: 10,
    gap: 10,
  },
  chartTitle: {
    flex: 1,
    color: COLORS.textPrimary,
    fontSize: 19,
    fontWeight: '800',
    letterSpacing: -0.3,
  },
  chartActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  playPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 999,
  },
  playPillText: {
    color: COLORS.black,
    fontSize: 12.5,
    fontWeight: '800',
  },
  shufflePill: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: 'rgba(255,255,255,0.1)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  stateBox: {
    paddingVertical: 56,
    alignItems: 'center',
    gap: 10,
  },
  stateHint: {
    color: COLORS.textSecondary,
    fontSize: 13,
  },
  errorBox: {
    marginHorizontal: 18,
    padding: 18,
    borderRadius: 18,
    backgroundColor: 'rgba(255,92,108,0.12)',
    alignItems: 'center',
    gap: 10,
  },
  errorText: {
    color: '#FFD2D8',
    fontSize: 12.5,
    textAlign: 'center',
  },
  listWrap: {
    paddingHorizontal: 10,
    gap: 2,
  },
});
