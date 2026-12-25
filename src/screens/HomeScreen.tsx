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
import { getHomeDiscoveryShelves, getTrendingTracks } from '../services/audius';
import { Track } from '../types/music';
import { COLORS, GENRES } from '../theme/tokens';
import { Artwork } from '../components/Artwork';
import { TrackRow } from '../components/TrackRow';
import { formatCount, getGreeting } from '../utils/format';

export const HomeScreen: React.FC = () => {
  const insets = useSafeAreaInsets();
  const {
    currentTrack,
    isPlaying,
    accentColor,
    history,
    localTracks,
    settings,
    playTrack,
    isFavorite,
    toggleFavorite,
    openPlaylistSheet,
    openSettings,
    importLocalAudio,
  } = usePlayer();

  const [selectedGenre, setSelectedGenre] = useState<string>('All');
  const [tracks, setTracks] = useState<Track[]>([]);
  const [phonkTracks, setPhonkTracks] = useState<Track[]>([]);
  const [hindiTracks, setHindiTracks] = useState<Track[]>([]);
  const [punjabiTracks, setPunjabiTracks] = useState<Track[]>([]);
  const [allTimeTracks, setAllTimeTracks] = useState<Track[]>([]);
  const [visibleQuickCount, setVisibleQuickCount] = useState(20);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadFeed = useCallback(async (genre: string, isRefresh = false) => {
    if (isRefresh) setRefreshing(true);
    else setLoading(true);
    setError(null);
    setVisibleQuickCount(20);

    try {
      if (genre === 'All') {
        const shelves = await getHomeDiscoveryShelves();
        setTracks(shelves.trending);
        setPhonkTracks(shelves.phonk);
        setHindiTracks(shelves.hindi);
        setPunjabiTracks(shelves.punjabi);
        setAllTimeTracks(shelves.allTime);
      } else {
        const data = await getTrendingTracks(genre, 50);
        setTracks(data);
        setPhonkTracks([]);
        setHindiTracks([]);
        setPunjabiTracks([]);
        setAllTimeTracks([]);
      }
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Could not reach the online music catalog.'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    loadFeed(selectedGenre);
  }, [selectedGenre, loadFeed]);

  const heroTrack = tracks[0] ?? null;
  const trendingCarousel = tracks.slice(1, 11);
  const quickPicksAll = tracks.slice(11);
  const quickPicks = quickPicksAll.slice(0, visibleQuickCount);
  const hasMoreQuickPicks = visibleQuickCount < quickPicksAll.length;

  const renderShelf = (title: string, list: Track[]) => {
    if (loading || list.length === 0) return null;
    return (
      <View style={styles.section}>
        <Text style={styles.sectionTitle}>{title}</Text>
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.horizontalList}
        >
          {list.map((item) => (
            <Pressable
              key={`${title}-${item.id}`}
              onPress={() => playTrack(item, list)}
              style={styles.trendCard}
            >
              <View style={styles.trendArtWrap}>
                <Artwork
                  uri={item.artworkUrl}
                  size={152}
                  borderRadius={20}
                  palette={item.palette}
                />
                <View
                  style={[
                    styles.trendPlayFab,
                    {
                      backgroundColor:
                        currentTrack?.id === item.id
                          ? accentColor
                          : 'rgba(12,12,18,0.82)',
                    },
                  ]}
                >
                  <Ionicons
                    name={
                      currentTrack?.id === item.id && isPlaying ? 'pause' : 'play'
                    }
                    size={16}
                    color={
                      currentTrack?.id === item.id ? COLORS.black : COLORS.white
                    }
                  />
                </View>
              </View>
              <Text numberOfLines={1} style={styles.cardTitle}>
                {item.title}
              </Text>
              <Text numberOfLines={1} style={styles.cardArtist}>
                {item.artist}
              </Text>
            </Pressable>
          ))}
        </ScrollView>
      </View>
    );
  };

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
          onRefresh={() => loadFeed(selectedGenre, true)}
          tintColor={accentColor}
        />
      }
    >
      {/* Top Bar */}
      <View style={styles.topBar}>
        <View>
          <View style={styles.brandRow}>
            <View style={[styles.brandDot, { backgroundColor: accentColor }]} />
            <Text style={styles.brand}>SurByte</Text>
          </View>
          <Text style={styles.greeting}>{getGreeting()}</Text>
        </View>
        <View style={styles.topActions}>
          <Pressable
            onPress={() => importLocalAudio()}
            style={styles.headerBtn}
            hitSlop={8}
          >
            <Ionicons name="folder-open-outline" size={20} color={COLORS.textPrimary} />
          </Pressable>
          <Pressable
            onPress={openSettings}
            style={styles.headerBtn}
            hitSlop={8}
          >
            <Ionicons name="settings-outline" size={20} color={COLORS.textPrimary} />
          </Pressable>
        </View>
      </View>

      {/* Genre Chips */}
      <ScrollView
        horizontal
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={styles.chipsScroll}
      >
        {GENRES.map((genre) => {
          const active = selectedGenre === genre;
          return (
            <Pressable
              key={genre}
              onPress={() => setSelectedGenre(genre)}
              style={[
                styles.chip,
                active && {
                  backgroundColor: accentColor,
                  borderColor: accentColor,
                },
              ]}
            >
              <Text style={[styles.chipText, active && { color: COLORS.black }]}>
                {genre}
              </Text>
            </Pressable>
          );
        })}
      </ScrollView>

      {/* Loading */}
      {loading && (
        <View style={styles.stateBox}>
          <ActivityIndicator size="large" color={accentColor} />
          <Text style={styles.stateHint}>Loading fresh tracks for you...</Text>
        </View>
      )}

      {/* Offline / Error State */}
      {!loading && error && (
        <View style={styles.errorCard}>
          <Ionicons name="cloud-offline-outline" size={28} color={COLORS.danger} />
          <Text style={styles.errorTitle}>Couldn't load online tracks</Text>
          <Text style={styles.errorHint}>{error}</Text>
          <View style={styles.errorBtns}>
            <Pressable
              onPress={() => loadFeed(selectedGenre)}
              style={[styles.primaryBtn, { backgroundColor: accentColor }]}
            >
              <Text style={styles.primaryBtnText}>Retry</Text>
            </Pressable>
            <Pressable onPress={() => importLocalAudio()} style={styles.ghostBtn}>
              <Text style={styles.ghostBtnText}>Play Local Files</Text>
            </Pressable>
          </View>
        </View>
      )}

      {/* Hero Featured Card */}
      {!loading && heroTrack && (
        <View style={styles.sectionPad}>
          <Pressable
            onPress={() => playTrack(heroTrack, tracks)}
            style={({ pressed }) => pressed && { transform: [{ scale: 0.99 }] }}
          >
            <LinearGradient
              colors={[
                heroTrack.palette.primary,
                heroTrack.palette.secondary,
                '#12121B',
              ]}
              start={{ x: 0, y: 0 }}
              end={{ x: 1, y: 1 }}
              style={styles.heroCard}
            >
              <Artwork
                uri={heroTrack.artworkUrl}
                size={112}
                borderRadius={18}
                palette={heroTrack.palette}
              />
              <View style={styles.heroInfo}>
                <View style={styles.heroBadge}>
                  <Ionicons name="flame" size={11} color={COLORS.white} />
                  <Text style={styles.heroBadgeText}>
                    FEATURED{heroTrack.genre ? ` • ${heroTrack.genre.toUpperCase()}` : ''}
                  </Text>
                </View>
                <Text numberOfLines={2} style={styles.heroTitle}>
                  {heroTrack.title}
                </Text>
                <Text numberOfLines={1} style={styles.heroArtist}>
                  {heroTrack.artist}
                  {heroTrack.playCount ? ` • ${formatCount(heroTrack.playCount)} plays` : ''}
                </Text>
                <View style={styles.heroActions}>
                  <View style={styles.heroPlayBtn}>
                    <Ionicons name="play" size={15} color={COLORS.black} />
                    <Text style={styles.heroPlayText}>Play Now</Text>
                  </View>
                  <Pressable
                    onPress={(e) => {
                      e.stopPropagation();
                      toggleFavorite(heroTrack);
                    }}
                    hitSlop={8}
                    style={styles.heroHeart}
                  >
                    <Ionicons
                      name={isFavorite(heroTrack.id) ? 'heart' : 'heart-outline'}
                      size={18}
                      color={COLORS.white}
                    />
                  </Pressable>
                </View>
              </View>
            </LinearGradient>
          </Pressable>
        </View>
      )}

      {/* Recently Played */}
      {history.length > 0 && (
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>Jump Back In</Text>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.horizontalList}
          >
            {history.slice(0, 10).map((item) => (
              <Pressable
                key={`hist-${item.id}`}
                onPress={() => playTrack(item, history)}
                style={styles.smallCard}
              >
                <Artwork
                  uri={item.artworkUrl}
                  size={112}
                  borderRadius={16}
                  palette={item.palette}
                />
                <Text numberOfLines={1} style={styles.cardTitle}>
                  {item.title}
                </Text>
                <Text numberOfLines={1} style={styles.cardArtist}>
                  {item.artist}
                </Text>
              </Pressable>
            ))}
          </ScrollView>
        </View>
      )}

      {/* Trending Carousel */}
      {renderShelf(
        selectedGenre === 'All' ? 'Trending Now' : `${selectedGenre} Picks`,
        trendingCarousel
      )}

      {/* Curated Discovery Shelves (All tab) */}
      {selectedGenre === 'All' && renderShelf('Phonk & Drift Beats', phonkTracks)}
      {selectedGenre === 'All' && renderShelf('Hindi & Bollywood Vibes', hindiTracks)}
      {selectedGenre === 'All' && renderShelf('Punjabi Hits', punjabiTracks)}
      {selectedGenre === 'All' && renderShelf('All-Time Legends', allTimeTracks)}

      {/* Local Import Banner if empty */}
      {localTracks.length === 0 && (
        <View style={styles.sectionPad}>
          <Pressable onPress={() => importLocalAudio()} style={styles.localBanner}>
            <View style={[styles.localIcon, { backgroundColor: `${accentColor}26` }]}>
              <Ionicons name="musical-note" size={22} color={accentColor} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.localTitle}>Play Your Own MP3 / FLAC Files</Text>
              <Text style={styles.localSub}>
                Import local songs to mix offline & online tracks in one queue
              </Text>
            </View>
            <Ionicons name="chevron-forward" size={18} color={COLORS.textMuted} />
          </Pressable>
        </View>
      )}

      {/* Quick Picks List */}
      {!loading && quickPicks.length > 0 && (
        <View style={styles.sectionPad}>
          <Text style={styles.sectionTitlePlain}>
            More Songs ({quickPicksAll.length})
          </Text>
          <View style={{ gap: 2 }}>
            {quickPicks.map((item, idx) => (
              <TrackRow
                key={item.id}
                track={item}
                index={idx}
                isActive={currentTrack?.id === item.id}
                isPlaying={currentTrack?.id === item.id && isPlaying}
                isFavorite={isFavorite(item.id)}
                accentColor={accentColor}
                showSourceBadge={settings.showSourceBadge}
                onPress={() => playTrack(item, tracks)}
                onToggleFavorite={() => toggleFavorite(item)}
                onMore={() => openPlaylistSheet(item)}
              />
            ))}
          </View>
          {hasMoreQuickPicks && (
            <Pressable
              onPress={() => setVisibleQuickCount((c) => c + 20)}
              style={[styles.loadMoreBtn, { borderColor: accentColor }]}
            >
              <Text style={[styles.loadMoreText, { color: accentColor }]}>
                Load More Songs
              </Text>
            </Pressable>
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
  topBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    marginBottom: 14,
  },
  brandRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  brandDot: {
    width: 10,
    height: 10,
    borderRadius: 5,
  },
  brand: {
    color: COLORS.textPrimary,
    fontSize: 28,
    fontWeight: '900',
    letterSpacing: -0.8,
  },
  greeting: {
    color: COLORS.textSecondary,
    fontSize: 13,
    marginTop: 2,
    fontWeight: '500',
  },
  topActions: {
    flexDirection: 'row',
    gap: 8,
  },
  headerBtn: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.08)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  chipsScroll: {
    paddingHorizontal: 18,
    gap: 8,
    paddingBottom: 16,
  },
  chip: {
    paddingHorizontal: 15,
    paddingVertical: 8,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.07)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
  },
  chipText: {
    color: COLORS.textPrimary,
    fontSize: 13,
    fontWeight: '700',
  },
  stateBox: {
    paddingVertical: 64,
    alignItems: 'center',
    gap: 12,
  },
  stateHint: {
    color: COLORS.textSecondary,
    fontSize: 13,
  },
  errorCard: {
    marginHorizontal: 18,
    marginBottom: 18,
    padding: 20,
    borderRadius: 22,
    backgroundColor: 'rgba(255,92,108,0.1)',
    borderWidth: 1,
    borderColor: 'rgba(255,92,108,0.28)',
    alignItems: 'center',
    gap: 8,
  },
  errorTitle: {
    color: COLORS.textPrimary,
    fontSize: 16,
    fontWeight: '800',
  },
  errorHint: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
    textAlign: 'center',
  },
  errorBtns: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 6,
  },
  primaryBtn: {
    paddingHorizontal: 18,
    paddingVertical: 9,
    borderRadius: 999,
  },
  primaryBtnText: {
    color: COLORS.black,
    fontWeight: '800',
    fontSize: 13,
  },
  ghostBtn: {
    paddingHorizontal: 16,
    paddingVertical: 9,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.2)',
  },
  ghostBtnText: {
    color: COLORS.textPrimary,
    fontWeight: '700',
    fontSize: 13,
  },
  sectionPad: {
    paddingHorizontal: 18,
    marginBottom: 22,
  },
  section: {
    marginBottom: 22,
  },
  sectionTitle: {
    color: COLORS.textPrimary,
    fontSize: 20,
    fontWeight: '800',
    letterSpacing: -0.4,
    paddingHorizontal: 18,
    marginBottom: 12,
  },
  sectionTitlePlain: {
    color: COLORS.textPrimary,
    fontSize: 20,
    fontWeight: '800',
    letterSpacing: -0.4,
    marginBottom: 10,
  },
  heroCard: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 15,
    borderRadius: 24,
    gap: 14,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.14)',
  },
  heroInfo: {
    flex: 1,
    gap: 6,
  },
  heroBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    gap: 4,
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 999,
    backgroundColor: 'rgba(0,0,0,0.32)',
  },
  heroBadgeText: {
    color: COLORS.white,
    fontSize: 9.5,
    fontWeight: '800',
    letterSpacing: 0.7,
  },
  heroTitle: {
    color: COLORS.white,
    fontSize: 19,
    fontWeight: '800',
    letterSpacing: -0.3,
    lineHeight: 23,
  },
  heroArtist: {
    color: 'rgba(255,255,255,0.78)',
    fontSize: 12.5,
    fontWeight: '500',
  },
  heroActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    marginTop: 4,
  },
  heroPlayBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: 999,
    backgroundColor: COLORS.white,
  },
  heroPlayText: {
    color: COLORS.black,
    fontSize: 12.5,
    fontWeight: '800',
  },
  heroHeart: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: 'rgba(0,0,0,0.28)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  horizontalList: {
    paddingHorizontal: 18,
    gap: 14,
  },
  smallCard: {
    width: 112,
    gap: 5,
  },
  trendCard: {
    width: 152,
    gap: 6,
  },
  trendArtWrap: {
    position: 'relative',
  },
  trendPlayFab: {
    position: 'absolute',
    right: 8,
    bottom: 8,
    width: 34,
    height: 34,
    borderRadius: 17,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.18)',
  },
  cardTitle: {
    color: COLORS.textPrimary,
    fontSize: 13.5,
    fontWeight: '700',
    marginTop: 2,
  },
  cardArtist: {
    color: COLORS.textSecondary,
    fontSize: 12,
  },
  localBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 14,
    borderRadius: 18,
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.09)',
  },
  localIcon: {
    width: 44,
    height: 44,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
  },
  localTitle: {
    color: COLORS.textPrimary,
    fontSize: 14,
    fontWeight: '700',
  },
  localSub: {
    color: COLORS.textSecondary,
    fontSize: 12,
    marginTop: 2,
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
});
