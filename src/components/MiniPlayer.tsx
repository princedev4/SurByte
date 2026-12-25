import React from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { usePlayer } from '../context/PlayerContext';
import { Artwork } from './Artwork';
import { GlassCard } from './GlassCard';
import { EqBars } from './EqBars';
import { COLORS } from '../theme/tokens';

export const MiniPlayer: React.FC = () => {
  const {
    currentTrack,
    isPlaying,
    isLoading,
    position,
    duration,
    accentColor,
    playbackError,
    openNowPlaying,
    togglePlayPause,
    skipNext,
  } = usePlayer();

  if (!currentTrack) return null;

  const progress = duration > 0 ? Math.min(1, Math.max(0, position / duration)) : 0;

  return (
    <View style={styles.outer}>
      <Pressable onPress={openNowPlaying} style={({ pressed }) => pressed && { transform: [{ scale: 0.985 }] }}>
        <GlassCard borderRadius={20} intensity={42} style={styles.card}>
          {/* Subtle top progress bar */}
          <View style={styles.progressTrack}>
            <View
              style={[
                styles.progressFill,
                { width: `${progress * 100}%`, backgroundColor: accentColor },
              ]}
            />
          </View>

          <View style={styles.inner}>
            <Artwork
              uri={currentTrack.artworkUrl}
              size={46}
              borderRadius={12}
              palette={currentTrack.palette}
            />

            <View style={styles.meta}>
              <View style={styles.titleRow}>
                <EqBars playing={isPlaying} color={accentColor} size="sm" />
                <Text numberOfLines={1} style={styles.title}>
                  {currentTrack.title}
                </Text>
              </View>
              <Text numberOfLines={1} style={[styles.artist, playbackError ? styles.errorText : null]}>
                {playbackError ? `Audio: ${playbackError}` : currentTrack.artist}
              </Text>
            </View>

            <View style={styles.controls}>
              <Pressable
                onPress={(e) => {
                  e.stopPropagation();
                  togglePlayPause();
                }}
                hitSlop={10}
                style={[styles.playBtn, { backgroundColor: accentColor }]}
              >
                {isLoading ? (
                  <ActivityIndicator size="small" color={COLORS.black} />
                ) : (
                  <Ionicons
                    name={isPlaying ? 'pause' : 'play'}
                    size={19}
                    color={COLORS.black}
                    style={!isPlaying ? { marginLeft: 2 } : undefined}
                  />
                )}
              </Pressable>

              <Pressable
                onPress={(e) => {
                  e.stopPropagation();
                  skipNext();
                }}
                hitSlop={10}
                style={styles.skipBtn}
              >
                <Ionicons name="play-skip-forward" size={20} color={COLORS.textPrimary} />
              </Pressable>
            </View>
          </View>
        </GlassCard>
      </Pressable>
    </View>
  );
};

const styles = StyleSheet.create({
  outer: {
    paddingHorizontal: 12,
    marginBottom: 8,
  },
  card: {
    shadowColor: '#000',
    shadowOpacity: 0.45,
    shadowRadius: 18,
    shadowOffset: { width: 0, height: 8 },
    elevation: 14,
  },
  progressTrack: {
    height: 2.5,
    width: '100%',
    backgroundColor: 'rgba(255,255,255,0.1)',
  },
  progressFill: {
    height: '100%',
    borderRadius: 2,
  },
  inner: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 10,
    paddingVertical: 9,
    gap: 11,
  },
  meta: {
    flex: 1,
    gap: 2,
  },
  titleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
  },
  title: {
    flex: 1,
    color: COLORS.textPrimary,
    fontSize: 14.5,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  artist: {
    color: COLORS.textSecondary,
    fontSize: 12.5,
  },
  errorText: {
    color: '#FF98A6',
  },
  controls: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  playBtn: {
    width: 36,
    height: 36,
    borderRadius: 18,
    alignItems: 'center',
    justifyContent: 'center',
  },
  skipBtn: {
    width: 34,
    height: 34,
    borderRadius: 17,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.08)',
  },
});
