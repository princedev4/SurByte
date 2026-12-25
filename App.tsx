import React, { useEffect, useState } from 'react';
import { Platform, Pressable, StyleSheet, Text, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { LinearGradient } from 'expo-linear-gradient';
import { BlurView } from 'expo-blur';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaProvider, useSafeAreaInsets } from 'react-native-safe-area-context';
import { PlayerProvider, usePlayer } from './src/context/PlayerContext';
import { HomeScreen } from './src/screens/HomeScreen';
import { SearchScreen } from './src/screens/SearchScreen';
import { LibraryScreen } from './src/screens/LibraryScreen';
import { MiniPlayer } from './src/components/MiniPlayer';
import { NowPlayingModal } from './src/components/NowPlayingModal';
import { PlaylistSheet } from './src/components/PlaylistSheet';
import { SettingsModal } from './src/components/SettingsModal';
import { UpdateModal } from './src/components/UpdateModal';
import { UpdateInfo, checkForAppUpdate } from './src/services/updater';
import { COLORS, DEFAULT_PALETTE } from './src/theme/tokens';
import { TabName } from './src/types/music';

const TABS: {
  id: TabName;
  label: string;
  icon: keyof typeof Ionicons.glyphMap;
  activeIcon: keyof typeof Ionicons.glyphMap;
}[] = [
  { id: 'home', label: 'Home', icon: 'home-outline', activeIcon: 'home' },
  { id: 'search', label: 'Search', icon: 'search-outline', activeIcon: 'search' },
  { id: 'library', label: 'Library', icon: 'library-outline', activeIcon: 'library' },
];

const SurByteShell: React.FC = () => {
  const insets = useSafeAreaInsets();
  const [activeTab, setActiveTab] = useState<TabName>('home');
  const [availableUpdate, setAvailableUpdate] = useState<UpdateInfo | null>(null);
  const [updateModalVisible, setUpdateModalVisible] = useState(false);

  // Silently check GitHub Releases for a newer APK on startup
  useEffect(() => {
    let active = true;
    const timer = setTimeout(() => {
      checkForAppUpdate()
        .then((info) => {
          if (active && info.hasUpdate) {
            setAvailableUpdate(info);
            setUpdateModalVisible(true);
          }
        })
        .catch(() => undefined);
    }, 2500);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, []);
  const {
    currentTrack,
    accentColor,
    playlists,
    playlistSheetTrack,
    playlistSheetVisible,
    closePlaylistSheet,
    createPlaylist,
    addTrackToPlaylist,
    removeTrackFromPlaylist,
    settings,
    settingsVisible,
    closeSettings,
    updateSettings,
    clearHistory,
  } = usePlayer();

  const ambientTop = currentTrack?.palette.secondary ?? DEFAULT_PALETTE.secondary;

  return (
    <View style={styles.root}>
      <StatusBar style="light" />

      {/* Ambient artwork-driven background gradient */}
      <LinearGradient
        colors={[ambientTop, '#0C0C14', COLORS.bg]}
        locations={[0, 0.34, 0.72]}
        style={StyleSheet.absoluteFill}
      />
      <View style={styles.vignette} pointerEvents="none" />

      {/* Active Tab Screen */}
      <View style={styles.screenArea}>
        {activeTab === 'home' && <HomeScreen />}
        {activeTab === 'search' && <SearchScreen />}
        {activeTab === 'library' && <LibraryScreen />}
      </View>

      {/* Floating Mini-Player + Translucent Bottom Tab Bar */}
      <View
        style={[
          styles.bottomDock,
          { paddingBottom: Math.max(insets.bottom, 10) },
        ]}
        pointerEvents="box-none"
      >
        <LinearGradient
          colors={['rgba(9,9,14,0)', 'rgba(9,9,14,0.88)', 'rgba(9,9,14,0.98)']}
          locations={[0, 0.48, 1]}
          style={styles.dockFade}
          pointerEvents="none"
        />
        <MiniPlayer />

        <View style={styles.tabBarWrap}>
          {Platform.OS === 'ios' ? (
            <BlurView intensity={45} tint="dark" style={styles.tabBarBlur}>
              <TabButtons
                activeTab={activeTab}
                accentColor={accentColor}
                onSelect={setActiveTab}
              />
            </BlurView>
          ) : (
            <View
              style={[
                styles.tabBarBlur,
                styles.androidTabBar,
                Platform.OS === 'web' ? styles.webTabBlur : null,
              ]}
            >
              <TabButtons
                activeTab={activeTab}
                accentColor={accentColor}
                onSelect={setActiveTab}
              />
            </View>
          )}
        </View>
      </View>

      {/* Modals */}
      <NowPlayingModal />
      <PlaylistSheet
        visible={playlistSheetVisible}
        track={playlistSheetTrack}
        playlists={playlists}
        accentColor={accentColor}
        onClose={closePlaylistSheet}
        onCreatePlaylist={createPlaylist}
        onAddToPlaylist={addTrackToPlaylist}
        onRemoveFromPlaylist={removeTrackFromPlaylist}
      />
      <SettingsModal
        visible={settingsVisible}
        settings={settings}
        accentColor={accentColor}
        onClose={closeSettings}
        onUpdateSettings={updateSettings}
        onClearHistory={clearHistory}
      />
      <UpdateModal
        visible={updateModalVisible}
        update={availableUpdate}
        accentColor={accentColor}
        onClose={() => setUpdateModalVisible(false)}
      />
    </View>
  );
};

const TabButtons: React.FC<{
  activeTab: TabName;
  accentColor: string;
  onSelect: (tab: TabName) => void;
}> = ({ activeTab, accentColor, onSelect }) => (
  <View style={styles.tabRow}>
    {TABS.map((tab) => {
      const focused = activeTab === tab.id;
      return (
        <Pressable
          key={tab.id}
          onPress={() => onSelect(tab.id)}
          style={styles.tabItem}
        >
          <Ionicons
            name={focused ? tab.activeIcon : tab.icon}
            size={22}
            color={focused ? accentColor : COLORS.textMuted}
          />
          <Text
            style={[
              styles.tabLabel,
              { color: focused ? accentColor : COLORS.textMuted },
            ]}
          >
            {tab.label}
          </Text>
        </Pressable>
      );
    })}
  </View>
);

export default function App() {
  return (
    <SafeAreaProvider>
      <PlayerProvider>
        <SurByteShell />
      </PlayerProvider>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  root: {
    flex: 1,
    backgroundColor: COLORS.bg,
  },
  vignette: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    backgroundColor: 'rgba(9,9,14,0.48)',
  },
  screenArea: {
    flex: 1,
  },
  bottomDock: {
    position: 'absolute',
    left: 0,
    right: 0,
    bottom: 0,
    paddingTop: 22,
  },
  dockFade: {
    position: 'absolute',
    left: 0,
    right: 0,
    top: 0,
    bottom: 0,
  },
  tabBarWrap: {
    paddingHorizontal: 12,
  },
  tabBarBlur: {
    borderRadius: 24,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
    backgroundColor: 'rgba(15,15,24,0.78)',
  },
  androidTabBar: {
    backgroundColor: 'rgba(14,14,22,0.95)',
  },
  webTabBlur: {
    backgroundColor: 'rgba(14,14,22,0.82)',
    // @ts-expect-error backdropFilter is valid on react-native-web
    backdropFilter: 'blur(24px) saturate(160%)',
  },
  tabRow: {
    flexDirection: 'row',
    height: 62,
    alignItems: 'center',
    justifyContent: 'space-around',
  },
  tabItem: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 3,
    height: '100%',
  },
  tabLabel: {
    fontSize: 11,
    fontWeight: '700',
  },
});
