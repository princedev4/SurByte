import React, { useEffect, useRef } from 'react';
import { Animated, Easing, StyleSheet } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { TrackPalette } from '../types/music';

interface MotionCanvasProps {
  palette: TrackPalette;
  playing: boolean;
}

/**
 * Full-bleed silky ambient color aura that gently breathes behind the
 * Now Playing screen on Android, iOS, and Web — zero hard circle edges.
 */
export const MotionCanvas: React.FC<MotionCanvasProps> = ({ palette, playing }) => {
  const breathe = useRef(new Animated.Value(0.28)).current;

  useEffect(() => {
    if (!playing) {
      Animated.timing(breathe, {
        toValue: 0.16,
        duration: 480,
        useNativeDriver: true,
      }).start();
      return;
    }

    const loop = Animated.loop(
      Animated.sequence([
        Animated.timing(breathe, {
          toValue: 0.52,
          duration: 3800,
          easing: Easing.inOut(Easing.sin),
          useNativeDriver: true,
        }),
        Animated.timing(breathe, {
          toValue: 0.24,
          duration: 3800,
          easing: Easing.inOut(Easing.sin),
          useNativeDriver: true,
        }),
      ])
    );

    loop.start();
    return () => {
      loop.stop();
    };
  }, [playing, breathe]);

  return (
    <Animated.View
      pointerEvents="none"
      style={[styles.wrap, { opacity: breathe }]}
    >
      <LinearGradient
        colors={[palette.primary, palette.secondary, 'rgba(0,0,0,0)']}
        locations={[0, 0.45, 0.92]}
        start={{ x: 0.15, y: 0 }}
        end={{ x: 0.85, y: 1 }}
        style={StyleSheet.absoluteFill}
      />
    </Animated.View>
  );
};

const styles = StyleSheet.create({
  wrap: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    zIndex: 0,
  },
});
