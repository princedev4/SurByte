import React, { useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Animated,
  Dimensions,
  Linking,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import Slider from '@react-native-community/slider';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { usePlayer } from '../context/PlayerContext';
import { Artwork } from './Artwork';
import { LyricsView } from './LyricsView';
import { QueueView } from './QueueView';
import { MotionCanvas } from './MotionCanvas';
import {
  COLORS,
  EQ_BAND_LABELS,
  EQ_PRESETS,
  SLEEP_TIMER_OPTIONS,
  SPEED_OPTIONS,
} from '../theme/tokens';
import { formatTime } from '../utils/format';

type PlayerPanel = 'art' | 'lyrics' | 'queue' | 'audio';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const ART_SIZE = Math.min(SCREEN_WIDTH - 64, 330);

export const NowPlayingModal: React.FC = () => {
  const insets = useSafeAreaInsets();
  const {
    currentTrack,
    queue,
    currentIndex,
    isPlaying,
    isLoading,
    isLoaded,
    isBuffering,
    position,
    duration,
    shuffle,
    repeatMode,
    playbackRate,
    volume,
    muted,
    sleepMinutesRemaining,
    stopAfterTrack,
    accentColor,
    playbackError,
    nowPlayingVisible,
    closeNowPlaying,
    togglePlayPause,
    seekTo,
    skipNext,
    skipPrevious,
    toggleShuffle,
    cycleRepeat,
    setPlaybackRate,
    setVolume,
    toggleMute,
    setSleepTimer,
    setStopAfterTrack,
    jumpToQueueIndex,
    removeFromQueue,
    moveInQueue,
    clearUpcomingQueue,
    isFavorite,
    toggleFavorite,
    openPlaylistSheet,
    lyrics,
    lyricsLoading,
    reloadLyrics,
    searchLyricsManually,
    settings,
    updateSettings,
  } = usePlayer();

  const [panel, setPanel] = useState<PlayerPanel>('art');
  const [scrubValue, setScrubValue] = useState<number | null>(null);
  const artScale = useRef(new Animated.Value(isPlaying ? 1 : 0.93)).current;

  useEffect(() => {
    Animated.spring(artScale, {
      toValue: isPlaying ? 1 : 0.92,
      useNativeDriver: true,
      friction: 7,
      tension: 60,
    }).start();
  }, [isPlaying, artScale]);

  useEffect(() => {
    if (!nowPlayingVisible) {
      setScrubValue(null);
    }
  }, [nowPlayingVisible]);

  if (!currentTrack) return null;

  const liked = isFavorite(currentTrack.id);
  const effectivePos = scrubValue ?? position;
  const maxDur = Math.max(duration, 1);
  const remaining = Math.max(0, maxDur - effectivePos);
  const activePreset = EQ_PRESETS.find((p) => p.id === settings.eqPreset) ?? EQ_PRESETS[0];

  return (
    <Modal
      visible={nowPlayingVisible}
      animationType="slide"
      presentationStyle="fullScreen"
      statusBarTranslucent
      onRequestClose={closeNowPlaying}
    >
      <LinearGradient
        colors={
          settings.amoledBlack
            ? [currentTrack.palette.secondary, '#000000', '#000000']
            : [
                currentTrack.palette.primary,
                currentTrack.palette.secondary,
                '#0A0A10',
                '#07070B',
              ]
        }
        locations={settings.amoledBlack ? [0, 0.35, 1] : [0, 0.28, 0.65, 1]}
        style={[
          styles.container,
          { paddingTop: Math.max(insets.top, 16), paddingBottom: Math.max(insets.bottom, 16) },
        ]}
      >
        {/* Dark soft overlay so typography stays ultra-legible */}
        {settings.motionCanvas && (
          <MotionCanvas palette={currentTrack.palette} playing={isPlaying} />
        )}
        <View style={styles.legibilityOverlay} pointerEvents="none" />

        {/* Header */}
        <View style={styles.header}>
          <Pressable onPress={closeNowPlaying} hitSlop={12} style={styles.headerIcon}>
            <Ionicons name="chevron-down" size={26} color={COLORS.white} />
          </Pressable>

          <View style={styles.headerCenter}>
            <Text style={styles.headerEyebrow}>NOW PLAYING</Text>
            <View style={styles.sourceRow}>
              <Text style={styles.headerSource}>
                {currentTrack.source === 'local'
                  ? 'Local Device Library'
                  : 'SurByte • Audius HD'}
              </Text>
            </View>
          </View>

          <Pressable
            onPress={() => openPlaylistSheet(currentTrack)}
            hitSlop={12}
            style={styles.headerIcon}
          >
            <Ionicons name="add-circle-outline" size={24} color={COLORS.white} />
          </Pressable>
        </View>

        {/* Main stage */}
        <View style={styles.stage}>
          {panel === 'art' && (
            <View style={styles.artStage}>
              <Animated.View
                style={[
                  styles.artShadowWrap,
                  {
                    transform: [{ scale: artScale }],
                    shadowColor: currentTrack.palette.primary,
                  },
                ]}
              >
                <Artwork
                  uri={currentTrack.artworkUrl}
                  size={ART_SIZE}
                  borderRadius={26}
                  palette={currentTrack.palette}
                  iconSize={84}
                />
              </Animated.View>
              {playbackError && (
                <View style={styles.errorBanner}>
                  <Ionicons name="warning-outline" size={14} color="#FFD2D8" />
                  <Text numberOfLines={2} style={styles.errorText}>
                    {playbackError}
                  </Text>
                </View>
              )}
            </View>
          )}

          {panel === 'lyrics' && (
            <LyricsView
              lyrics={lyrics}
              loading={lyricsLoading}
              position={effectivePos}
              accentColor={accentColor}
              sizeMode={settings.lyricsSize}
              defaultTitle={currentTrack.title}
              defaultArtist={currentTrack.artist}
              onSeek={(t) => {
                seekTo(t);
                setPanel('lyrics');
              }}
              onRetry={reloadLyrics}
              onManualSearch={searchLyricsManually}
            />
          )}

          {panel === 'queue' && (
            <QueueView
              queue={queue}
              currentIndex={currentIndex}
              isPlaying={isPlaying}
              accentColor={accentColor}
              onJumpTo={jumpToQueueIndex}
              onRemove={removeFromQueue}
              onMove={moveInQueue}
              onClearUpcoming={clearUpcomingQueue}
            />
          )}

          {panel === 'audio' && (
            <ScrollView
              style={styles.audioScroll}
              contentContainerStyle={styles.audioContent}
              showsVerticalScrollIndicator={false}
            >
              <View style={styles.audioCard}>
                <View style={styles.audioHeaderRow}>
                  <Text style={styles.audioTitle}>Sound Profile (EQ)</Text>
                  <Text style={[styles.audioTag, { color: accentColor }]}>
                    {activePreset.label}
                  </Text>
                </View>
                <Text style={styles.audioHint}>{activePreset.description}</Text>

                {/* 5-band visualizer */}
                <View style={styles.eqGraph}>
                  {activePreset.bands.map((db, i) => {
                    const heightPct = ((db + 12) / 24) * 100;
                    return (
                      <View key={EQ_BAND_LABELS[i]} style={styles.eqBandCol}>
                        <Text style={styles.eqDb}>
                          {db > 0 ? `+${db}` : db}
                        </Text>
                        <View style={styles.eqBarTrack}>
                          <View
                            style={[
                              styles.eqBarFill,
                              {
                                height: `${heightPct}%`,
                                backgroundColor: accentColor,
                              },
                            ]}
                          />
                        </View>
                        <Text style={styles.eqFreq}>{EQ_BAND_LABELS[i]}</Text>
                      </View>
                    );
                  })}
                </View>

                <View style={styles.chipWrap}>
                  {EQ_PRESETS.map((preset) => {
                    const active = preset.id === settings.eqPreset;
                    return (
                      <Pressable
                        key={preset.id}
                        onPress={() => updateSettings({ eqPreset: preset.id })}
                        style={[
                          styles.pillChoice,
                          active && { backgroundColor: accentColor, borderColor: accentColor },
                        ]}
                      >
                        <Text
                          style={[
                            styles.pillChoiceText,
                            active && { color: COLORS.black },
                          ]}
                        >
                          {preset.label}
                        </Text>
                      </Pressable>
                    );
                  })}
                </View>

                <Text style={styles.dspNote}>
                  Preview profile saved for your library. Hardware 5-band DSP filtering activates in the native Android Media3 build.
                </Text>
              </View>

              <View style={styles.audioCard}>
                <View style={styles.audioHeaderRow}>
                  <Text style={styles.audioTitle}>Volume</Text>
                  <Text style={[styles.audioTag, { color: accentColor }]}>
                    {muted ? 'Muted' : `${Math.round(volume * 100)}%`}
                  </Text>
                </View>
                <View style={styles.volumeRow}>
                  <Pressable onPress={toggleMute} hitSlop={10}>
                    <Ionicons
                      name={muted || volume <= 0.01 ? 'volume-mute' : volume < 0.5 ? 'volume-low' : 'volume-high'}
                      size={20}
                      color={muted ? COLORS.danger : COLORS.white}
                    />
                  </Pressable>
                  <Slider
                    style={{ flex: 1, height: 32 }}
                    minimumValue={0}
                    maximumValue={1}
                    value={muted ? 0 : volume}
                    minimumTrackTintColor={accentColor}
                    maximumTrackTintColor="rgba(255,255,255,0.2)"
                    thumbTintColor={COLORS.white}
                    onValueChange={setVolume}
                  />
                </View>
              </View>

              <View style={styles.audioCard}>
                <View style={styles.audioHeaderRow}>
                  <Text style={styles.audioTitle}>Playback Speed</Text>
                  <Text style={[styles.audioTag, { color: accentColor }]}>
                    {playbackRate}×
                  </Text>
                </View>
                <View style={styles.chipWrap}>
                  {SPEED_OPTIONS.map((spd) => {
                    const active = Math.abs(playbackRate - spd) < 0.01;
                    return (
                      <Pressable
                        key={spd}
                        onPress={() => setPlaybackRate(spd)}
                        style={[
                          styles.pillChoice,
                          active && { backgroundColor: accentColor, borderColor: accentColor },
                        ]}
                      >
                        <Text
                          style={[
                            styles.pillChoiceText,
                            active && { color: COLORS.black },
                          ]}
                        >
                          {spd}×
                        </Text>
                      </Pressable>
                    );
                  })}
                </View>
              </View>

              <View style={styles.audioCard}>
                <View style={styles.audioHeaderRow}>
                  <Text style={styles.audioTitle}>Crossfade</Text>
                  <Text style={[styles.audioTag, { color: accentColor }]}>
                    {settings.crossfadeSeconds > 0 ? `${settings.crossfadeSeconds}s` : 'Off'}
                  </Text>
                </View>
                <Text style={styles.audioHint}>
                  Smooth volume fade between tracks (0–12 seconds)
                </Text>
                <Slider
                  style={{ width: '100%', height: 32 }}
                  minimumValue={0}
                  maximumValue={12}
                  step={1}
                  value={settings.crossfadeSeconds}
                  minimumTrackTintColor={accentColor}
                  maximumTrackTintColor="rgba(255,255,255,0.2)"
                  thumbTintColor={COLORS.white}
                  onValueChange={(v) => updateSettings({ crossfadeSeconds: Math.round(v) })}
                />
              </View>

              <View style={styles.audioCard}>
                <View style={styles.audioHeaderRow}>
                  <Text style={styles.audioTitle}>Sleep Timer</Text>
                  <Text style={[styles.audioTag, { color: accentColor }]}>
                    {stopAfterTrack
                      ? 'End of track'
                      : sleepMinutesRemaining
                      ? `${sleepMinutesRemaining}m left`
                      : 'Off'}
                  </Text>
                </View>
                <View style={styles.chipWrap}>
                  {SLEEP_TIMER_OPTIONS.map((opt) => {
                    const active =
                      (opt.minutes === 0 && !sleepMinutesRemaining && !stopAfterTrack) ||
                      (opt.minutes > 0 && sleepMinutesRemaining === opt.minutes);
                    return (
                      <Pressable
                        key={opt.label}
                        onPress={() => setSleepTimer(opt.minutes)}
                        style={[
                          styles.pillChoice,
                          active && { backgroundColor: accentColor, borderColor: accentColor },
                        ]}
                      >
                        <Text
                          style={[
                            styles.pillChoiceText,
                            active && { color: COLORS.black },
                          ]}
                        >
                          {opt.label}
                        </Text>
                      </Pressable>
                    );
                  })}
                  <Pressable
                    onPress={() => setStopAfterTrack(!stopAfterTrack)}
                    style={[
                      styles.pillChoice,
                      stopAfterTrack && { backgroundColor: accentColor, borderColor: accentColor },
                    ]}
                  >
                    <Text
                      style={[
                        styles.pillChoiceText,
                        stopAfterTrack && { color: COLORS.black },
                      ]}
                    >
                      End of track
                    </Text>
                  </Pressable>
                </View>
              </View>

              {/* Stats for Nerds (BitChord-style live stream info) */}
              {settings.showStatsOnPlayer && (
              <View style={styles.audioCard}>
                <View style={styles.audioHeaderRow}>
                  <Text style={styles.audioTitle}>Stats for Nerds</Text>
                  <Text style={[styles.audioTag, { color: accentColor }]}>
                    {isBuffering ? 'Buffering' : isPlaying ? 'Playing' : isLoaded ? 'Ready' : 'Loading'}
                  </Text>
                </View>
                <View style={styles.statsGrid}>
                  <View style={styles.statRow}>
                    <Text style={styles.statKey}>Source</Text>
                    <Text style={styles.statVal}>
                      {currentTrack.source === 'local' ? 'Device Audio' : 'Audius Public API'}
                    </Text>
                  </View>
                  <View style={styles.statRow}>
                    <Text style={styles.statKey}>Format</Text>
                    <Text style={styles.statVal}>MP3 (audio/mpeg)</Text>
                  </View>
                  <View style={styles.statRow}>
                    <Text style={styles.statKey}>Playback Rate</Text>
                    <Text style={styles.statVal}>
                      {playbackRate.toFixed(2)}× • Pitch {settings.preservePitch ? 'Locked' : 'Free'}
                    </Text>
                  </View>
                  <View style={styles.statRow}>
                    <Text style={styles.statKey}>Crossfade / Volume</Text>
                    <Text style={styles.statVal}>
                      {settings.crossfadeSeconds}s • {muted ? 'Muted' : `${Math.round(volume * 100)}%`}
                    </Text>
                  </View>
                  <View style={styles.statRow}>
                    <Text style={styles.statKey}>Duration</Text>
                    <Text style={styles.statVal}>{formatTime(maxDur)}</Text>
                  </View>
                  <View style={styles.statRow}>
                    <Text style={styles.statKey}>Track ID</Text>
                    <Text numberOfLines={1} style={styles.statVal}>
                      {currentTrack.id}
                    </Text>
                  </View>
                </View>

                <Pressable
                  onPress={() => {
                    const q = `${currentTrack.title} ${currentTrack.artist}`;
                    Linking.openURL(
                      `https://music.youtube.com/search?q=${encodeURIComponent(q)}`
                    ).catch(() => undefined);
                  }}
                  style={styles.ytShortcut}
                >
                  <Ionicons name="play-circle" size={18} color="#FF334B" />
                  <Text style={styles.ytShortcutText}>Open in YouTube Music</Text>
                  <Ionicons name="open-outline" size={14} color={COLORS.textMuted} />
                </Pressable>
              </View>
              )}
            </ScrollView>
          )}
        </View>

        {/* Track info + Favorite */}
        <View style={styles.metaRow}>
          <View style={styles.metaText}>
            <Text numberOfLines={1} style={styles.trackTitle}>
              {currentTrack.title}
            </Text>
            <Text numberOfLines={1} style={styles.trackArtist}>
              {currentTrack.artist}
              {currentTrack.genre ? ` • ${currentTrack.genre}` : ''}
            </Text>
          </View>
          <Pressable
            onPress={() => toggleFavorite(currentTrack)}
            hitSlop={10}
            style={styles.heartBtn}
          >
            <Ionicons
              name={liked ? 'heart' : 'heart-outline'}
              size={25}
              color={liked ? accentColor : COLORS.white}
            />
          </Pressable>
        </View>

        {/* Interactive seek slider */}
        <View style={styles.seekWrap}>
          <Slider
            style={styles.slider}
            minimumValue={0}
            maximumValue={maxDur}
            value={Math.min(effectivePos, maxDur)}
            minimumTrackTintColor={COLORS.white}
            maximumTrackTintColor="rgba(255,255,255,0.22)"
            thumbTintColor={COLORS.white}
            onValueChange={(val) => setScrubValue(val)}
            onSlidingComplete={(val) => {
              seekTo(val);
              setScrubValue(null);
            }}
          />
          <View style={styles.timeRow}>
            <Text style={styles.timeText}>{formatTime(effectivePos)}</Text>
            <Text style={styles.timeText}>-{formatTime(remaining)}</Text>
          </View>
        </View>

        {/* Transport controls */}
        <View style={styles.transport}>
          <Pressable onPress={toggleShuffle} hitSlop={10} style={styles.secondaryCtrl}>
            <Ionicons
              name="shuffle"
              size={22}
              color={shuffle ? accentColor : 'rgba(255,255,255,0.68)'}
            />
            {shuffle && <View style={[styles.activeDot, { backgroundColor: accentColor }]} />}
          </Pressable>

          <Pressable onPress={skipPrevious} hitSlop={10} style={styles.skipCtrl}>
            <Ionicons name="play-skip-back" size={30} color={COLORS.white} />
          </Pressable>

          <Pressable
            onPress={togglePlayPause}
            style={({ pressed }) => [
              styles.playCircle,
              { shadowColor: accentColor },
              pressed && { transform: [{ scale: 0.94 }] },
            ]}
          >
            {isLoading ? (
              <ActivityIndicator size="large" color={COLORS.black} />
            ) : (
              <Ionicons
                name={isPlaying ? 'pause' : 'play'}
                size={34}
                color={COLORS.black}
                style={!isPlaying ? { marginLeft: 4 } : undefined}
              />
            )}
          </Pressable>

          <Pressable onPress={skipNext} hitSlop={10} style={styles.skipCtrl}>
            <Ionicons name="play-skip-forward" size={30} color={COLORS.white} />
          </Pressable>

          <Pressable onPress={cycleRepeat} hitSlop={10} style={styles.secondaryCtrl}>
            <Ionicons
              name={repeatMode === 'one' ? 'repeat' : 'repeat'}
              size={22}
              color={repeatMode !== 'off' ? accentColor : 'rgba(255,255,255,0.68)'}
            />
            {repeatMode === 'one' && (
              <Text style={[styles.repeatOne, { color: accentColor }]}>1</Text>
            )}
            {repeatMode !== 'off' && (
              <View style={[styles.activeDot, { backgroundColor: accentColor }]} />
            )}
          </Pressable>
        </View>

        {/* Compact Volume row (BitChord / Apple Music style) */}
        <View style={styles.compactVolumeRow}>
          <Pressable onPress={toggleMute} hitSlop={10}>
            <Ionicons
              name={muted || volume <= 0.01 ? 'volume-mute' : 'volume-low'}
              size={18}
              color={muted ? COLORS.danger : 'rgba(255,255,255,0.62)'}
            />
          </Pressable>
          <Slider
            style={styles.compactVolumeSlider}
            minimumValue={0}
            maximumValue={1}
            value={muted ? 0 : volume}
            minimumTrackTintColor="rgba(255,255,255,0.82)"
            maximumTrackTintColor="rgba(255,255,255,0.2)"
            thumbTintColor={COLORS.white}
            onValueChange={setVolume}
          />
          <Ionicons name="volume-high" size={18} color="rgba(255,255,255,0.62)" />
        </View>

        {/* Bottom BitChord-style mode switcher */}
        <View style={styles.modeBar}>
          {(
            [
              { id: 'art', icon: 'disc-outline', label: 'Player' },
              { id: 'lyrics', icon: 'chatbox-ellipses-outline', label: 'Lyrics' },
              { id: 'queue', icon: 'list-outline', label: 'Queue' },
              { id: 'audio', icon: 'options-outline', label: 'Audio' },
            ] as const
          ).map((item) => {
            const active = panel === item.id;
            return (
              <Pressable
                key={item.id}
                onPress={() => setPanel(item.id)}
                style={[
                  styles.modePill,
                  active && {
                    backgroundColor: 'rgba(255,255,255,0.18)',
                    borderColor: 'rgba(255,255,255,0.22)',
                  },
                ]}
              >
                <Ionicons
                  name={item.icon}
                  size={16}
                  color={active ? COLORS.white : 'rgba(255,255,255,0.62)'}
                />
                <Text
                  style={[
                    styles.modeLabel,
                    active && { color: COLORS.white },
                  ]}
                >
                  {item.label}
                </Text>
              </Pressable>
            );
          })}
        </View>
      </LinearGradient>
    </Modal>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    paddingHorizontal: 20,
    justifyContent: 'space-between',
  },
  legibilityOverlay: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    backgroundColor: 'rgba(5,5,10,0.34)',
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 8,
    zIndex: 1,
  },
  headerIcon: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.08)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  headerCenter: {
    alignItems: 'center',
    flex: 1,
  },
  headerEyebrow: {
    color: 'rgba(255,255,255,0.6)',
    fontSize: 10,
    fontWeight: '800',
    letterSpacing: 1.5,
  },
  sourceRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 2,
  },
  headerSource: {
    color: COLORS.white,
    fontSize: 12.5,
    fontWeight: '700',
  },
  stage: {
    flex: 1,
    justifyContent: 'center',
    marginVertical: 10,
    zIndex: 1,
  },
  artStage: {
    alignItems: 'center',
    justifyContent: 'center',
    gap: 14,
  },
  artShadowWrap: {
    shadowOpacity: 0.55,
    shadowRadius: 34,
    shadowOffset: { width: 0, height: 18 },
    elevation: 22,
  },
  errorBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 12,
    backgroundColor: 'rgba(255,92,108,0.22)',
    borderWidth: 1,
    borderColor: 'rgba(255,92,108,0.4)',
    maxWidth: ART_SIZE,
  },
  errorText: {
    color: '#FFE4E8',
    fontSize: 12,
    flex: 1,
  },
  audioScroll: {
    flex: 1,
  },
  audioContent: {
    gap: 12,
    paddingVertical: 4,
    paddingBottom: 20,
  },
  audioCard: {
    backgroundColor: 'rgba(255,255,255,0.08)',
    borderRadius: 20,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
    padding: 15,
    gap: 10,
  },
  audioHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  audioTitle: {
    color: COLORS.white,
    fontSize: 15,
    fontWeight: '800',
  },
  audioTag: {
    fontSize: 13,
    fontWeight: '700',
  },
  audioHint: {
    color: COLORS.textSecondary,
    fontSize: 12,
    marginTop: -4,
  },
  eqGraph: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    height: 112,
    paddingTop: 6,
    paddingHorizontal: 6,
  },
  eqBandCol: {
    alignItems: 'center',
    gap: 6,
    flex: 1,
  },
  eqDb: {
    color: COLORS.textSecondary,
    fontSize: 10,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  eqBarTrack: {
    width: 10,
    height: 68,
    borderRadius: 5,
    backgroundColor: 'rgba(255,255,255,0.14)',
    justifyContent: 'flex-end',
    overflow: 'hidden',
  },
  eqBarFill: {
    width: '100%',
    borderRadius: 5,
  },
  eqFreq: {
    color: COLORS.textMuted,
    fontSize: 10,
    fontWeight: '600',
  },
  chipWrap: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  pillChoice: {
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.16)',
    backgroundColor: 'rgba(255,255,255,0.06)',
  },
  pillChoiceText: {
    color: COLORS.white,
    fontSize: 12.5,
    fontWeight: '700',
  },
  dspNote: {
    color: COLORS.textMuted,
    fontSize: 11,
    lineHeight: 16,
  },
  volumeRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  compactVolumeRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 6,
    marginBottom: 4,
    zIndex: 1,
  },
  compactVolumeSlider: {
    flex: 1,
    height: 24,
  },
  statsGrid: {
    gap: 7,
    marginTop: 2,
  },
  statRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 12,
  },
  statKey: {
    color: COLORS.textMuted,
    fontSize: 12,
    fontWeight: '600',
  },
  statVal: {
    color: COLORS.textPrimary,
    fontSize: 12,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
    flexShrink: 1,
    textAlign: 'right',
  },
  ytShortcut: {
    marginTop: 6,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 7,
    paddingVertical: 10,
    borderRadius: 12,
    backgroundColor: 'rgba(255,51,75,0.14)',
    borderWidth: 1,
    borderColor: 'rgba(255,51,75,0.3)',
  },
  ytShortcutText: {
    color: COLORS.white,
    fontSize: 13,
    fontWeight: '700',
  },
  metaRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    marginBottom: 6,
    zIndex: 1,
  },
  metaText: {
    flex: 1,
    gap: 3,
  },
  trackTitle: {
    color: COLORS.white,
    fontSize: 23,
    fontWeight: '800',
    letterSpacing: -0.4,
  },
  trackArtist: {
    color: 'rgba(255,255,255,0.72)',
    fontSize: 15,
    fontWeight: '500',
  },
  heartBtn: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.08)',
  },
  seekWrap: {
    marginBottom: 4,
    zIndex: 1,
  },
  slider: {
    width: '100%',
    height: 32,
  },
  timeRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginTop: -6,
    paddingHorizontal: 4,
  },
  timeText: {
    color: 'rgba(255,255,255,0.62)',
    fontSize: 12,
    fontVariant: ['tabular-nums'],
    fontWeight: '600',
  },
  transport: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 10,
    marginVertical: 10,
    zIndex: 1,
  },
  secondaryCtrl: {
    width: 42,
    height: 42,
    alignItems: 'center',
    justifyContent: 'center',
  },
  activeDot: {
    width: 5,
    height: 5,
    borderRadius: 3,
    marginTop: 3,
  },
  repeatOne: {
    position: 'absolute',
    top: 4,
    right: 6,
    fontSize: 9,
    fontWeight: '900',
  },
  skipCtrl: {
    width: 52,
    height: 52,
    alignItems: 'center',
    justifyContent: 'center',
  },
  playCircle: {
    width: 74,
    height: 74,
    borderRadius: 37,
    backgroundColor: COLORS.white,
    alignItems: 'center',
    justifyContent: 'center',
    shadowOpacity: 0.45,
    shadowRadius: 22,
    shadowOffset: { width: 0, height: 8 },
    elevation: 14,
  },
  modeBar: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    gap: 8,
    marginTop: 4,
    padding: 5,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    zIndex: 1,
  },
  modePill: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 5,
    paddingVertical: 9,
    borderRadius: 15,
    borderWidth: 1,
    borderColor: 'transparent',
  },
  modeLabel: {
    color: 'rgba(255,255,255,0.62)',
    fontSize: 12,
    fontWeight: '700',
  },
});
