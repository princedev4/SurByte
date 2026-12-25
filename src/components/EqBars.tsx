import React, { useEffect, useRef } from 'react';
import { Animated, Easing, StyleSheet, View } from 'react-native';

interface EqBarsProps {
  playing: boolean;
  color: string;
  size?: 'sm' | 'md';
}

export const EqBars: React.FC<EqBarsProps> = ({ playing, color, size = 'sm' }) => {
  const b1 = useRef(new Animated.Value(0.35)).current;
  const b2 = useRef(new Animated.Value(0.8)).current;
  const b3 = useRef(new Animated.Value(0.5)).current;

  useEffect(() => {
    const animateBar = (val: Animated.Value, duration: number, delay: number) =>
      Animated.loop(
        Animated.sequence([
          Animated.delay(delay),
          Animated.timing(val, {
            toValue: 1,
            duration,
            easing: Easing.inOut(Easing.ease),
            useNativeDriver: false,
          }),
          Animated.timing(val, {
            toValue: 0.22,
            duration,
            easing: Easing.inOut(Easing.ease),
            useNativeDriver: false,
          }),
        ])
      );

    if (playing) {
      const a1 = animateBar(b1, 420, 0);
      const a2 = animateBar(b2, 340, 120);
      const a3 = animateBar(b3, 460, 60);
      a1.start();
      a2.start();
      a3.start();
      return () => {
        a1.stop();
        a2.stop();
        a3.stop();
      };
    } else {
      b1.setValue(0.3);
      b2.setValue(0.55);
      b3.setValue(0.38);
    }
  }, [playing, b1, b2, b3]);

  const maxH = size === 'sm' ? 14 : 20;
  const barW = size === 'sm' ? 2.8 : 3.5;
  const gap = size === 'sm' ? 2 : 3;

  const makeHeight = (anim: Animated.Value) =>
    anim.interpolate({
      inputRange: [0, 1],
      outputRange: [3, maxH],
    });

  return (
    <View style={[styles.row, { height: maxH, gap }]}>
      <Animated.View style={{ width: barW, height: makeHeight(b1), borderRadius: 2, backgroundColor: color }} />
      <Animated.View style={{ width: barW, height: makeHeight(b2), borderRadius: 2, backgroundColor: color }} />
      <Animated.View style={{ width: barW, height: makeHeight(b3), borderRadius: 2, backgroundColor: color }} />
    </View>
  );
};

const styles = StyleSheet.create({
  row: {
    flexDirection: 'row',
    alignItems: 'flex-end',
  },
});
