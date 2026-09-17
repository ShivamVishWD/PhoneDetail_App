import React, { useEffect } from 'react';
import {
  StatusBar,
  StyleSheet,
  Text,
  useColorScheme,
  View,
  PermissionsAndroid,
  NativeEventEmitter,
  NativeModules,
  Platform,
} from 'react-native';
import DeviceInfo from 'react-native-device-info';
import CarrierInfo from 'react-native-carrier-info';
import { SafeAreaProvider } from 'react-native-safe-area-context';

const {
  CallStateModule,
  SimInfoModule,
  InstalledAppsModule,
  OverlayPermissionModule,
  ScreenStateModule,
} = NativeModules;

// Event emitters
const callStateEmitter =
  Platform.OS === 'android' && CallStateModule
    ? new NativeEventEmitter(CallStateModule)
    : null;

const screenStateEmitter =
  Platform.OS === 'android' && ScreenStateModule
    ? new NativeEventEmitter(ScreenStateModule)
    : null;


function App() {
  const isDarkMode = useColorScheme() === 'dark';

  /** Request phone state permission */
  async function requestPhoneStatePermission() {
    if (Platform.OS === 'android') {
      const granted = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.READ_PHONE_STATE,
        {
          title: 'Phone State Permission',
          message: 'This app needs access to your phone state to detect call status.',
          buttonNeutral: 'Ask Me Later',
          buttonNegative: 'Cancel',
          buttonPositive: 'OK',
        }
      );
      return granted === PermissionsAndroid.RESULTS.GRANTED;
    }
    return true;
  }

  /** Request SIM and related permissions */
  const requestSimPermissions = async () => {
    if (Platform.OS === 'android') {
      const granted = await PermissionsAndroid.requestMultiple([
        PermissionsAndroid.PERMISSIONS.READ_PHONE_STATE,
        PermissionsAndroid.PERMISSIONS.READ_PHONE_NUMBERS,
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
        PermissionsAndroid.PERMISSIONS.READ_CALL_LOG,
      ]);
      const allGranted = Object.values(granted).every(val => val === 'granted');
      if (!allGranted) console.warn('⚠️ Some permissions denied:', granted);
      return allGranted;
    }
    return true;
  };

  /** Request overlay permission */
  useEffect(() => {
    if (Platform.OS === 'android') {
      (async () => {
        if (OverlayPermissionModule?.requestOverlayPermission) {
          const granted = await OverlayPermissionModule.requestOverlayPermission();
          console.log('Overlay permission granted?', granted);
        } else {
          console.warn('OverlayPermissionModule not available');
        }
      })();
    }
  }, []);

  /** Fetch installed apps */
  const getInstalledApps = async () => {
    try {
      const apps = await InstalledAppsModule.getInstalledApps();
      console.log('Installed apps:', apps);
      return apps;
    } catch (error) {
      console.error('Error fetching installed apps:', error);
      return [];
    }
  };

  useEffect(() => {
    if (Platform.OS === 'android') {
      getInstalledApps();
    }
  }, []);

  /** Setup CallStateModule listeners */
  useEffect(() => {
    if (Platform.OS !== 'android') return;

    const setupListeners = async () => {
      const hasPermission = await requestPhoneStatePermission();
      if (!hasPermission) {
        console.warn('Phone state permission not granted — skipping CallStateModule init');
        return;
      }

      const subRinging = callStateEmitter.addListener('CallRinging', number =>
        console.log('Incoming call from:', number),
      );
      const subConnected = callStateEmitter.addListener('CallConnected', number =>
        console.log('Call connected with:', number),
      );
      const subDisconnected = callStateEmitter.addListener('CallDisconnected', number =>
        console.log('Call ended with:', number),
      );
      const subOutgoing = callStateEmitter.addListener('OutgoingCallStarted', number =>
        console.log('Outgoing call to:', number),
      );

      try {
        CallStateModule.startListening?.();
      } catch (error) {
        console.error('Error starting CallStateModule listener:', error);
      }

      return () => {
        subRinging.remove();
        subConnected.remove();
        subDisconnected.remove();
        subOutgoing.remove();
      };
    };

    setupListeners();
  }, []);

  /** Fetch SIM info */
  useEffect(() => {
    if (Platform.OS === 'android') {
      (async () => {
        const hasPermission = await requestSimPermissions();
        if (hasPermission) {
          try {
            const simInfo = await SimInfoModule.getSimInfo();
            console.log('📱 SIM Info:', simInfo);
          } catch (e) {
            console.error('Failed to fetch SIM info:', e);
          }
        }
      })();
    }
  }, []);

  /** Collect general device info */
  useEffect(() => {
    console.log('App started');
    (async () => {
      const info = {
        deviceId: DeviceInfo.getDeviceId(),
        deviceName: await DeviceInfo.getDeviceName(),
        systemName: DeviceInfo.getSystemName(),
        systemVersion: DeviceInfo.getSystemVersion(),
        uniqueId: DeviceInfo.getUniqueId(),
        manufacturer: await DeviceInfo.getManufacturer(),
        model: DeviceInfo.getModel(),
        brand: DeviceInfo.getBrand(),
        buildId: DeviceInfo.getBuildId(),
        appVersion: DeviceInfo.getVersion(),
        appBuildNumber: DeviceInfo.getBuildNumber(),
        bundleId: DeviceInfo.getBundleId(),
        readableVersion: DeviceInfo.getReadableVersion(),
        isEmulator: await DeviceInfo.isEmulator(),
        isTablet: DeviceInfo.isTablet(),
        deviceType: DeviceInfo.getDeviceType(),
        power: await DeviceInfo.getPowerState(),
      };
      console.log('🔍 Device Info:', info);
    })();

    if (Platform.OS === 'android') {
      requestPhoneStatePermission();
      requestSimPermissions();
    }

    // Carrier Info
    CarrierInfo.carrierName()
      .then(name => console.log('Carrier Name:', name))
      .catch(e => console.log('Error getting carrier name:', e));

    CarrierInfo.mobileCountryCode()
      .then(mcc => console.log('Mobile Country Code:', mcc))
      .catch(e => console.log('Error getting MCC:', e));

    CarrierInfo.mobileNetworkCode()
      .then(mnc => console.log('Mobile Network Code:', mnc))
      .catch(e => console.log('Error getting MNC:', e));

    CarrierInfo.isoCountryCode()
      .then(code => console.log('ISO Country Code:', code))
      .catch(e => console.log('Error getting ISO code:', e));
  }, []);

  /** 👇 Screen Lock/Unlock Listener Integration */
  useEffect(() => {
    if (Platform.OS !== 'android' || !screenStateEmitter) return;

    try {
      // Start listening to screen state
      ScreenStateModule.startListening();

      const subLocked = screenStateEmitter.addListener('ScreenLocked', () =>
        console.log('🔒 Screen Locked'),
      );
      const subUnlocked = screenStateEmitter.addListener('ScreenUnlocked', () =>
        console.log('🔓 Screen Unlocked'),
      );
      const subOn = screenStateEmitter.addListener('ScreenOn', () =>
        console.log('💡 Screen Turned On'),
      );

      return () => {
        subLocked.remove();
        subUnlocked.remove();
        subOn.remove();
        ScreenStateModule.stopListening();
      };
    } catch (err) {
      console.error('Error setting up ScreenStateModule:', err);
    }
  }, []);

  return (
    <SafeAreaProvider>
      <StatusBar barStyle={isDarkMode ? 'light-content' : 'dark-content'} />
      <AppContent />
    </SafeAreaProvider>
  );
}

function AppContent() {
  return (
    <View style={styles.container}>
      <Text style={{ color: '#000', backgroundColor: 'yellow' }}>
        Hello World
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, justifyContent: 'center', alignItems: 'center' },
});

export default App;
