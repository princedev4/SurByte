import React from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Track } from '../types/music';
import { Artwork } from './Artwork';
import { EqBars } from './EqBars';
import { COLORS } from '../theme/tokens';
import { formatTime } from '../utils/format';

interface TrackRowProps {
  track: Track;
  isActive: boolean;
  isPlaying: boolean;
  isFavorite: boolean;
  accentColor: string;
  showSourceBadge?: boolean;
  compact?: boolean;
  index?: number;
  onPress: () => void;
  onToggleFavorite: () => void;
  onMore?: () => void;
}

export const TrackRow: React.FC<TrackRowProps> = ({
  track,
  isActive,
  isPlaying,
  isFavorite,
  accentColor,
  showSourceBadge = true,
  compact = false,
  index,
  onPress,
  onToggleFavorite,
  onMore,
}) => {
  return (
    <Pressable
      onPress={onPress}
      style={({ pressed }) => [
        styles.row,
        compact && styles.rowCompact,
        isActive && {
          backgroundColor: 'rgba(255,255,255,0.08)',
          borderColor: 'rgba(255,255,255,0.12)',
        },
        pressed && styles.pressed,
      ]}
    >
      {typeof index === 'number' && !isActive && (
        <Text style={styles.indexText}>{index + 1}</Text>
      )}
      <View style={styles.artWrap}>
        <Artwork
          uri={track.artworkUrl}
          size={compact ? 42 : 52}
          borderRadius={compact ? 10 : 12}
          palette={track.palette}
        />
        {isActive && (
          <View style={styles.artOverlay}>
            <EqBars playing={isPlaying} color={COLORS.white} size="sm" />
          </View>
        )}
      </View>

      <View style={styles.meta}>
        <Text
          numberOfLines={1}
          style={[styles.title, isActive && { color: accentColor }]}
        >
          {track.title}
        </Text>
        <View style={styles.subRow}>
          {showSourceBadge && (
            <View
              style={[
                styles.badge,
                track.source === 'local'
                  ? styles.badgeLocal
                  : styles.badgeOnline,
              ]}
            >
              <Text style={styles.badgeText}>
                {track.source === 'local'
                  ? 'LOCAL'
                  : track.source === 'jamendo'
                  ? 'JAMENDO'
                  : track.source === 'podcast'
                  ? 'PODCAST'
                  : 'HD'}
              </Text>
            </View>
          )}
          <Text numberOfLines={1} style={styles.artist}>
            {track.artist}
          </Text>
        </View>
      </View>

      <View style={styles.actions}>
        {track.duration > 0 && (
          <Text style={styles.duration}>{formatTime(track.duration)}</Text>
        )}
        <Pressable
          onPress={onToggleFavorite}
          hitSlop={10}
          style={styles.iconBtn}
        >
          <Ionicons
            name={isFavorite ? 'heart' : 'heart-outline'}
            size={19}
            color={isFavorite ? accentColor : COLORS.textMuted}
          />
        </Pressable>
        {onMore && (
          <Pressable onPress={onMore} hitSlop={10} style={styles.iconBtn}>
            <Ionicons
              name="ellipsis-vertical"
              size={17}
              color={COLORS.textMuted}
            />
          </Pressable>
        )}
      </View>
    </Pressable>
  );
};

const styles = StyleSheet.create({
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 9,
    paddingHorizontal: 10,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: 'transparent',
    gap: 12,
  },
  rowCompact: {
    paddingVertical: 5,
    paddingHorizontal: 8,
    gap: 10,
  },
  pressed: {
    backgroundColor: 'rgba(255,255,255,0.06)',
    transform: [{ scale: 0.99 }],
  },
  indexText: {
    width: 20,
    color: COLORS.textMuted,
    fontSize: 13,
    fontWeight: '700',
    textAlign: 'center',
  },
  artWrap: {
    position: 'relative',
  },
  artOverlay: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    borderRadius: 12,
    backgroundColor: 'rgba(0,0,0,0.48)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  meta: {
    flex: 1,
    gap: 4,
  },
  title: {
    color: COLORS.textPrimary,
    fontSize: 15,
    fontWeight: '600',
    letterSpacing: -0.2,
  },
  subRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  badge: {
    paddingHorizontal: 5,
    paddingVertical: 1.5,
    borderRadius: 4,
  },
  badgeOnline: {
    backgroundColor: 'rgba(255,255,255,0.12)',
  },
  badgeLocal: {
    backgroundColor: 'rgba(52,211,153,0.18)',
  },
  badgeText: {
    color: COLORS.textPrimary,
    fontSize: 9,
    fontWeight: '800',
    letterSpacing: 0.5,
  },
  artist: {
    flex: 1,
    color: COLORS.textSecondary,
    fontSize: 13,
  },
  actions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  duration: {
    color: COLORS.textMuted,
    fontSize: 12,
    fontVariant: ['tabular-nums'],
    marginRight: 2,
  },
  iconBtn: {
    padding: 4,
  },
});
