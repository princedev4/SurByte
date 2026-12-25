import React from 'react';
import { StyleSheet, View, StyleProp, ViewStyle } from 'react-native';
import { Image } from 'expo-image';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { TrackPalette } from '../types/music';
import { DEFAULT_PALETTE } from '../theme/tokens';

interface ArtworkProps {
  uri?: string;
  size: number;
  borderRadius?: number;
  palette?: TrackPalette;
  style?: StyleProp<ViewStyle>;
  iconSize?: number;
}

export const Artwork: React.FC<ArtworkProps> = ({
  uri,
  size,
  borderRadius = 12,
  palette = DEFAULT_PALETTE,
  style,
  iconSize,
}) => {
  const computedIconSize = iconSize ?? Math.max(20, Math.round(size * 0.36));

  if (uri) {
    return (
      <View
        style={[
          styles.container,
          { width: size, height: size, borderRadius, backgroundColor: palette.surface },
          style,
        ]}
      >
        <Image
          source={{ uri }}
          style={{ width: size, height: size, borderRadius }}
          contentFit="cover"
          transition={220}
          cachePolicy="memory-disk"
        />
      </View>
    );
  }

  return (
    <LinearGradient
      colors={[palette.primary, palette.secondary, '#0B0B12']}
      start={{ x: 0, y: 0 }}
      end={{ x: 1, y: 1 }}
      style={[
        styles.container,
        styles.fallback,
        { width: size, height: size, borderRadius },
        style,
      ]}
    >
      <View
        style={[
          styles.vinylRing,
          {
            width: size * 0.72,
            height: size * 0.72,
            borderRadius: size * 0.36,
          },
        ]}
      >
        <Ionicons name="musical-notes" size={computedIconSize} color="rgba(255,255,255,0.9)" />
      </View>
    </LinearGradient>
  );
};

const styles = StyleSheet.create({
  container: {
    overflow: 'hidden',
  },
  fallback: {
    alignItems: 'center',
    justifyContent: 'center',
  },
  vinylRing: {
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255,255,255,0.12)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.18)',
  },
});
