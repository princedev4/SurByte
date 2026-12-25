import React, { useEffect, useRef } from 'react';
import { Animated, Easing, Platform, StyleSheet, View } from 'react-native';
import { TrackPalette } from '../types/music';

interface MotionCanvasProps {
  palette: TrackPalette;
  playing: boolean;
}

/**
 * BitChord-inspired ambient motion canvas that gently breathes and drifts
 * behind the album artwork while music is playing.
 */
export const MotionCanvas: React.FC<MotionCanvasProps> = ({ palette, playing }) => {
  const pulse = useRef(new Animated.Value(0)).current;
  const drift = useRef(new Animated.Value(0)).current;

  useEffect(() => {
    if (!playing) {
      Animated.timing(pulse, {
        toValue: 0,
        duration: 500,
        useNativeDriver: true,
      }).start();
      return;
    }

    const pLoop = Animated.loop(
      Animated.sequence([
        Animated.timing(pulse, {
          toValue: 1,
          duration: 3600,
          easing: Easing.inOut(Easing.sin),
          useNativeDriver: true,
        }),
        Animated.timing(pulse, {
          toValue: 0,
          duration: 3600,
          easing: Easing.inOut(Easing.sin),
          useNativeDriver: true,
        }),
      ])
    );

    const dLoop = Animated.loop(
      Animated.sequence([
        Animated.timing(drift, {
          toValue: 1,
          duration: 5400,
          easing: Easing.inOut(Easing.sin),
          useNativeDriver: true,
        }),
        Animated.timing(drift, {
          toValue: 0,
          duration: 5400,
          easing: Easing.inOut(Easing.sin),
          useNativeDriver: true,
        }),
      ])
    );

    pLoop.start();
    dLoop.start();

    return () => {
      pLoop.stop();
      dLoop.stop();
    };
  }, [playing, pulse, drift]);

  const orb1Scale = pulse.interpolate({ inputRange: [0, 1], outputRange: [0.92, 1.24] });
  const orb1Opacity = pulse.interpolate({
    inputRange: [0, 1],
    outputRange: Platform.OS === 'web' ? [0.22, 0.42] : [0.10, 0.20],
  });
  const orb2X = drift.interpolate({ inputRange: [0, 1], outputRange: [-28, 32] });
  const orb2Y = drift.interpolate({ inputRange: [0, 1], outputRange: [18, -22] });

  return (
    <View style={styles.wrap} pointerEvents="none">
      <Animated.View
        style={[
          styles.orbPrimary,
          Platform.OS === 'web' ? styles.webOrbBlur : null,
          {
            backgroundColor: palette.primary,
            opacity: orb1Opacity,
            transform: [{ scale: orb1Scale }],
          },
        ]}
      />
      <Animated.View
        style={[
          styles.orbSecondary,
          Platform.OS === 'web' ? styles.webOrbBlur : null,
          {
            backgroundColor: palette.accent,
            opacity: orb1Opacity,
            transform: [{ translateX: orb2X }, { translateY: orb2Y }, { scale: orb1Scale }],
          },
        ]}
      />
    </View>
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
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
  },
  orbPrimary: {
    position: 'absolute',
    width: 280,
    height: 280,
    borderRadius: 140,
    top: '8%',
    left: '6%',
  },
  orbSecondary: {
    position: 'absolute',
    width: 240,
    height: 240,
    borderRadius: 120,
    bottom: '12%',
    right: '8%',
  },
  webOrbBlur: {
    filter: 'blur(76px)',
  },
});
