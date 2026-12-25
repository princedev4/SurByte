import React from 'react';
import { Platform, StyleProp, StyleSheet, View, ViewStyle } from 'react-native';
import { BlurView } from 'expo-blur';
import { COLORS } from '../theme/tokens';

interface GlassCardProps {
  children: React.ReactNode;
  style?: StyleProp<ViewStyle>;
  intensity?: number;
  borderRadius?: number;
}

export const GlassCard: React.FC<GlassCardProps> = ({
  children,
  style,
  intensity = 32,
  borderRadius = 20,
}) => {
  if (Platform.OS === 'ios') {
    return (
      <BlurView
        intensity={intensity}
        tint="dark"
        style={[styles.base, { borderRadius }, style]}
      >
        {children}
      </BlurView>
    );
  }

  return (
    <View
      style={[
        styles.base,
        styles.androidFallback,
        Platform.OS === 'web' ? styles.webBlur : null,
        { borderRadius },
        style,
      ]}
    >
      {children}
    </View>
  );
};

const styles = StyleSheet.create({
  base: {
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: COLORS.border,
    backgroundColor: 'rgba(20, 20, 30, 0.78)',
  },
  androidFallback: {
    backgroundColor: 'rgba(18, 18, 28, 0.94)',
  },
  webBlur: {
    backgroundColor: 'rgba(18, 18, 28, 0.80)',
    // @ts-expect-error backdropFilter is valid on react-native-web
    backdropFilter: 'blur(24px) saturate(160%)',
  },
});
