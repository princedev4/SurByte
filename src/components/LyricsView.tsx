import React, { useEffect, useRef } from 'react';
import {
  ActivityIndicator,
  Animated,
  Easing,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { LyricLine, LyricsResult } from '../types/music';
import { findActiveLyricIndex } from '../services/lyrics';
import { COLORS } from '../theme/tokens';

interface LyricsViewProps {
  lyrics: LyricsResult;
  loading: boolean;
  position: number;
  accentColor: string;
  onSeek: (seconds: number) => void;
  onRetry: () => void;
}

const AnimatedLyricLine: React.FC<{
  line: LyricLine;
  isActive: boolean;
  isPast: boolean;
  distance: number;
  accentColor: string;
  onPress: () => void;
  onLayoutY: (y: number) => void;
}> = ({ line, isActive, isPast, distance, accentColor, onPress, onLayoutY }) => {
  const scale = useRef(new Animated.Value(isActive ? 1.03 : 0.96)).current;
  const opacity = useRef(new Animated.Value(isActive ? 1 : 0.36)).current;

  useEffect(() => {
    const targetOpacity = isActive
      ? 1
      : isPast
      ? 0.42
      : distance === 1
      ? 0.56
      : distance === 2
      ? 0.38
      : 0.25;

    Animated.parallel([
      Animated.timing(scale, {
        toValue: isActive ? 1.03 : 0.96,
        duration: 280,
        easing: Easing.out(Easing.cubic),
        useNativeDriver: true,
      }),
      Animated.timing(opacity, {
        toValue: targetOpacity,
        duration: 280,
        easing: Easing.out(Easing.ease),
        useNativeDriver: true,
      }),
    ]).start();
  }, [isActive, isPast, distance, scale, opacity]);

  return (
    <Pressable
      onLayout={(e) => onLayoutY(e.nativeEvent.layout.y)}
      onPress={onPress}
      style={({ pressed }) => [
        styles.lyricLineWrap,
        pressed && { opacity: 0.72 },
      ]}
    >
      <Animated.View
        style={{
          opacity,
          transform: [{ scale }, { translateX: isActive ? 4 : 0 }],
        }}
      >
        <Text
          style={[
            styles.lyricLine,
            isActive && styles.lyricLineActive,
            isActive && {
              color: COLORS.white,
              textShadowColor: accentColor,
            },
          ]}
        >
          {line.text}
        </Text>
      </Animated.View>
    </Pressable>
  );
};

export const LyricsView: React.FC<LyricsViewProps> = ({
  lyrics,
  loading,
  position,
  accentColor,
  onSeek,
  onRetry,
}) => {
  const scrollRef = useRef<React.ComponentRef<typeof ScrollView>>(null);
  const lineOffsets = useRef<Record<number, number>>({});
  const lastScrolledIdx = useRef<number>(-1);

  const activeIdx = findActiveLyricIndex(lyrics.synced, position);

  useEffect(() => {
    if (activeIdx >= 0 && activeIdx !== lastScrolledIdx.current) {
      lastScrolledIdx.current = activeIdx;
      const y = lineOffsets.current[activeIdx];
      if (typeof y === 'number') {
        scrollRef.current?.scrollTo({
          y: Math.max(0, y - 135),
          animated: true,
        });
      }
    }
  }, [activeIdx]);

  if (loading) {
    return (
      <View style={styles.centered}>
        <ActivityIndicator color={accentColor} size="large" />
        <Text style={styles.hint}>Searching synced lyrics via LRCLIB...</Text>
      </View>
    );
  }

  if (lyrics.synced.length > 0) {
    return (
      <ScrollView
        ref={scrollRef}
        style={styles.scroll}
        contentContainerStyle={styles.content}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.badgeRow}>
          <View style={[styles.syncedPill, { borderColor: accentColor }]}>
            <Ionicons name="sparkles" size={11} color={accentColor} />
            <Text style={[styles.syncedPillText, { color: accentColor }]}>
              Synced Lyrics • Tap any line to jump
            </Text>
          </View>
        </View>
        {lyrics.synced.map((line, idx) => (
          <AnimatedLyricLine
            key={`${line.time}-${idx}`}
            line={line}
            isActive={idx === activeIdx}
            isPast={activeIdx >= 0 && idx < activeIdx}
            distance={activeIdx >= 0 ? Math.abs(idx - activeIdx) : 2}
            accentColor={accentColor}
            onLayoutY={(y) => {
              lineOffsets.current[idx] = y;
            }}
            onPress={() => onSeek(line.time)}
          />
        ))}
        <Text style={styles.sourceCredit}>Lyrics powered by LRCLIB</Text>
      </ScrollView>
    );
  }

  if (lyrics.plain) {
    return (
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.content}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.badgeRow}>
          <View style={styles.plainPill}>
            <Text style={styles.plainPillText}>Plain Lyrics (Unsynced)</Text>
          </View>
        </View>
        <Text style={styles.plainLyrics}>{lyrics.plain}</Text>
        <Text style={styles.sourceCredit}>Lyrics powered by LRCLIB</Text>
      </ScrollView>
    );
  }

  return (
    <View style={styles.centered}>
      <View style={styles.emptyIconWrap}>
        <Ionicons name="chatbubble-ellipses-outline" size={30} color={COLORS.textMuted} />
      </View>
      <Text style={styles.emptyTitle}>No lyrics found</Text>
      <Text style={styles.hint}>
        Independent or instrumental tracks may not have lyrics on LRCLIB yet.
      </Text>
      <Pressable
        onPress={onRetry}
        style={[styles.retryBtn, { borderColor: accentColor }]}
      >
        <Ionicons name="refresh" size={16} color={accentColor} />
        <Text style={[styles.retryText, { color: accentColor }]}>Retry Search</Text>
      </Pressable>
    </View>
  );
};

const styles = StyleSheet.create({
  scroll: {
    flex: 1,
  },
  content: {
    paddingHorizontal: 14,
    paddingTop: 14,
    paddingBottom: 72,
  },
  centered: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 28,
    gap: 10,
  },
  badgeRow: {
    alignItems: 'flex-start',
    marginBottom: 16,
  },
  syncedPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: 999,
    borderWidth: 1,
    backgroundColor: 'rgba(255,255,255,0.06)',
  },
  syncedPillText: {
    fontSize: 11,
    fontWeight: '600',
  },
  plainPill: {
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.08)',
  },
  plainPillText: {
    color: COLORS.textSecondary,
    fontSize: 11,
    fontWeight: '600',
  },
  lyricLineWrap: {
    paddingVertical: 10,
  },
  lyricLine: {
    fontSize: 22,
    lineHeight: 30,
    fontWeight: '800',
    color: 'rgba(255,255,255,0.88)',
    letterSpacing: -0.4,
  },
  lyricLineActive: {
    fontSize: 26,
    lineHeight: 34,
    textShadowRadius: 22,
    textShadowOffset: { width: 0, height: 0 },
  },
  plainLyrics: {
    color: COLORS.textSecondary,
    fontSize: 17,
    lineHeight: 28,
    fontWeight: '500',
  },
  sourceCredit: {
    marginTop: 28,
    color: COLORS.textMuted,
    fontSize: 11,
    textAlign: 'center',
  },
  emptyIconWrap: {
    width: 60,
    height: 60,
    borderRadius: 30,
    backgroundColor: 'rgba(255,255,255,0.06)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 4,
  },
  emptyTitle: {
    color: COLORS.textPrimary,
    fontSize: 18,
    fontWeight: '700',
  },
  hint: {
    color: COLORS.textSecondary,
    fontSize: 13,
    textAlign: 'center',
    lineHeight: 19,
  },
  retryBtn: {
    marginTop: 8,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 16,
    paddingVertical: 9,
    borderRadius: 999,
    borderWidth: 1,
    backgroundColor: 'rgba(255,255,255,0.06)',
  },
  retryText: {
    fontSize: 13,
    fontWeight: '700',
  },
});
