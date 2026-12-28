import React, { useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Animated,
  Easing,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { LyricLine, LyricsResult, LyricsSize } from '../types/music';
import { findActiveLyricIndex } from '../services/lyrics';
import { COLORS } from '../theme/tokens';

const FONT_SCALE: Record<LyricsSize, { normal: number; active: number; line: number; activeLine: number }> = {
  sm: { normal: 18, active: 22, line: 26, activeLine: 30 },
  md: { normal: 22, active: 26, line: 30, activeLine: 34 },
  lg: { normal: 26, active: 31, line: 35, activeLine: 40 },
};

interface LyricsViewProps {
  lyrics: LyricsResult;
  loading: boolean;
  position: number;
  accentColor: string;
  sizeMode?: LyricsSize;
  defaultTitle?: string;
  defaultArtist?: string;
  onSeek: (seconds: number) => void;
  onRetry: () => void;
  onManualSearch?: (title: string, artist: string) => void;
}

const AnimatedLyricLine: React.FC<{
  line: LyricLine;
  isActive: boolean;
  isPast: boolean;
  distance: number;
  accentColor: string;
  fontCfg: { normal: number; active: number; line: number; activeLine: number };
  onPress: () => void;
  onLayoutY: (y: number) => void;
}> = ({ line, isActive, isPast, distance, accentColor, fontCfg, onPress, onLayoutY }) => {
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
            { fontSize: fontCfg.normal, lineHeight: fontCfg.line },
            isActive && styles.lyricLineActive,
            isActive && {
              fontSize: fontCfg.active,
              lineHeight: fontCfg.activeLine,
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
  sizeMode = 'md',
  defaultTitle = '',
  defaultArtist = '',
  onSeek,
  onRetry,
  onManualSearch,
}) => {
  const fontCfg = FONT_SCALE[sizeMode];
  const scrollRef = useRef<React.ComponentRef<typeof ScrollView>>(null);
  const lineOffsets = useRef<Record<number, number>>({});
  const lastScrolledIdx = useRef<number>(-1);
  const [showManual, setShowManual] = useState(false);
  const [manualTitle, setManualTitle] = useState(defaultTitle);
  const [manualArtist, setManualArtist] = useState(defaultArtist);

  useEffect(() => {
    setManualTitle(defaultTitle);
    setManualArtist(defaultArtist);
    setShowManual(false);
  }, [defaultTitle, defaultArtist]);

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
            fontCfg={fontCfg}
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
      <View style={styles.emptyActions}>
        <Pressable
          onPress={onRetry}
          style={[styles.retryBtn, { borderColor: accentColor }]}
        >
          <Ionicons name="refresh" size={16} color={accentColor} />
          <Text style={[styles.retryText, { color: accentColor }]}>Retry Search</Text>
        </Pressable>
        {onManualSearch && (
          <Pressable
            onPress={() => setShowManual((p) => !p)}
            style={styles.retryBtn}
          >
            <Ionicons name="search" size={15} color={COLORS.textPrimary} />
            <Text style={[styles.retryText, { color: COLORS.textPrimary }]}>
              {showManual ? 'Hide Search' : 'Manual Search'}
            </Text>
          </Pressable>
        )}
      </View>

      {showManual && onManualSearch && (
        <View style={styles.manualCard}>
          <TextInput
            value={manualTitle}
            onChangeText={setManualTitle}
            placeholder="Song title"
            placeholderTextColor={COLORS.textMuted}
            style={styles.manualInput}
          />
          <TextInput
            value={manualArtist}
            onChangeText={setManualArtist}
            placeholder="Artist name (optional)"
            placeholderTextColor={COLORS.textMuted}
            style={styles.manualInput}
          />
          <Pressable
            onPress={() => onManualSearch(manualTitle, manualArtist)}
            style={[styles.manualSubmit, { backgroundColor: accentColor }]}
          >
            <Text style={styles.manualSubmitText}>Search LRCLIB</Text>
          </Pressable>
        </View>
      )}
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
  emptyActions: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'center',
    gap: 8,
  },
  manualCard: {
    width: '100%',
    marginTop: 12,
    gap: 8,
    padding: 12,
    borderRadius: 16,
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
  },
  manualInput: {
    color: COLORS.textPrimary,
    backgroundColor: 'rgba(0,0,0,0.28)',
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 9,
    fontSize: 13,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.1)',
  },
  manualSubmit: {
    borderRadius: 10,
    paddingVertical: 10,
    alignItems: 'center',
  },
  manualSubmitText: {
    color: COLORS.black,
    fontSize: 13,
    fontWeight: '800',
  },
});
