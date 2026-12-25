import React from 'react';
import {
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Track } from '../types/music';
import { Artwork } from './Artwork';
import { EqBars } from './EqBars';
import { COLORS } from '../theme/tokens';
import { formatTime } from '../utils/format';

interface QueueViewProps {
  queue: Track[];
  currentIndex: number;
  isPlaying: boolean;
  accentColor: string;
  onJumpTo: (index: number) => void;
  onRemove: (index: number) => void;
  onMove: (from: number, to: number) => void;
  onClearUpcoming: () => void;
}

export const QueueView: React.FC<QueueViewProps> = ({
  queue,
  currentIndex,
  isPlaying,
  accentColor,
  onJumpTo,
  onRemove,
  onMove,
  onClearUpcoming,
}) => {
  if (queue.length === 0) {
    return (
      <View style={styles.empty}>
        <Ionicons name="list-outline" size={34} color={COLORS.textMuted} />
        <Text style={styles.emptyTitle}>Queue is empty</Text>
        <Text style={styles.emptyHint}>Tap any track to start playing.</Text>
      </View>
    );
  }

  return (
    <ScrollView
      style={styles.scroll}
      contentContainerStyle={styles.content}
      showsVerticalScrollIndicator={false}
    >
      <View style={styles.header}>
        <Text style={styles.headerText}>
          Playing Queue • {queue.length} {queue.length === 1 ? 'track' : 'tracks'}
        </Text>
        {queue.length > 1 && (
          <Pressable onPress={onClearUpcoming} hitSlop={8}>
            <Text style={[styles.clearText, { color: accentColor }]}>
              Clear Up Next
            </Text>
          </Pressable>
        )}
      </View>

      {queue.map((track, idx) => {
        const isCurrent = idx === currentIndex;
        return (
          <Pressable
            key={`${track.id}-${idx}`}
            onPress={() => onJumpTo(idx)}
            style={[
              styles.item,
              isCurrent && {
                backgroundColor: 'rgba(255,255,255,0.12)',
                borderColor: accentColor,
              },
            ]}
          >
            <View style={styles.artWrap}>
              <Artwork
                uri={track.artworkUrl}
                size={46}
                borderRadius={10}
                palette={track.palette}
              />
              {isCurrent && (
                <View style={styles.overlay}>
                  <EqBars playing={isPlaying} color={COLORS.white} size="sm" />
                </View>
              )}
            </View>

            <View style={styles.meta}>
              <Text
                numberOfLines={1}
                style={[styles.title, isCurrent && { color: accentColor }]}
              >
                {track.title}
              </Text>
              <Text numberOfLines={1} style={styles.artist}>
                {track.artist}
                {track.duration > 0 ? ` • ${formatTime(track.duration)}` : ''}
              </Text>
            </View>

            <View style={styles.controls}>
              {idx > 0 && (
                <Pressable
                  onPress={() => onMove(idx, idx - 1)}
                  hitSlop={6}
                  style={styles.ctrlBtn}
                >
                  <Ionicons
                    name="chevron-up"
                    size={17}
                    color={COLORS.textSecondary}
                  />
                </Pressable>
              )}
              {idx < queue.length - 1 && (
                <Pressable
                  onPress={() => onMove(idx, idx + 1)}
                  hitSlop={6}
                  style={styles.ctrlBtn}
                >
                  <Ionicons
                    name="chevron-down"
                    size={17}
                    color={COLORS.textSecondary}
                  />
                </Pressable>
              )}
              {!isCurrent && (
                <Pressable
                  onPress={() => onRemove(idx)}
                  hitSlop={6}
                  style={styles.ctrlBtn}
                >
                  <Ionicons
                    name="close-circle-outline"
                    size={18}
                    color={COLORS.textMuted}
                  />
                </Pressable>
              )}
            </View>
          </Pressable>
        );
      })}
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  scroll: {
    flex: 1,
  },
  content: {
    paddingHorizontal: 6,
    paddingBottom: 40,
    gap: 8,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 6,
    paddingVertical: 8,
  },
  headerText: {
    color: COLORS.textSecondary,
    fontSize: 12,
    fontWeight: '700',
    letterSpacing: 0.4,
    textTransform: 'uppercase',
  },
  clearText: {
    fontSize: 12,
    fontWeight: '700',
  },
  item: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 11,
    padding: 8,
    borderRadius: 14,
    backgroundColor: 'rgba(255,255,255,0.05)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.07)',
  },
  artWrap: {
    position: 'relative',
  },
  overlay: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    borderRadius: 10,
    backgroundColor: 'rgba(0,0,0,0.48)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  meta: {
    flex: 1,
    gap: 2,
  },
  title: {
    color: COLORS.textPrimary,
    fontSize: 14,
    fontWeight: '600',
  },
  artist: {
    color: COLORS.textSecondary,
    fontSize: 12,
  },
  controls: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 2,
  },
  ctrlBtn: {
    padding: 4,
  },
  empty: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
  },
  emptyTitle: {
    color: COLORS.textPrimary,
    fontSize: 17,
    fontWeight: '700',
  },
  emptyHint: {
    color: COLORS.textSecondary,
    fontSize: 13,
  },
});
