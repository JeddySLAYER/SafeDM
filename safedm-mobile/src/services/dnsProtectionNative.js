import { NativeEventEmitter, NativeModules, Platform } from "react-native";

const nativeModule = NativeModules.SafeDMDnsProtection;

function unsupportedStatus() {
  return {
    supported: false,
    active: false,
    platform: Platform.OS,
  };
}

export async function getDnsProtectionStatus() {
  if (Platform.OS !== "android" || !nativeModule?.getStatus) {
    return unsupportedStatus();
  }
  try {
    return await nativeModule.getStatus();
  } catch {
    return unsupportedStatus();
  }
}

export async function requestDnsProtectionPermission() {
  if (Platform.OS !== "android" || !nativeModule?.requestPermission) return false;
  try {
    return Boolean(await nativeModule.requestPermission());
  } catch {
    return false;
  }
}

export async function startDnsProtection(blockedDomains) {
  if (Platform.OS !== "android" || !nativeModule?.start) return false;
  try {
    return Boolean(await nativeModule.start(Array.isArray(blockedDomains) ? blockedDomains : []));
  } catch {
    return false;
  }
}

export async function stopDnsProtection() {
  if (Platform.OS !== "android" || !nativeModule?.stop) return false;
  try {
    return Boolean(await nativeModule.stop());
  } catch {
    return false;
  }
}

export function subscribeToDnsProtection(handler) {
  if (Platform.OS !== "android" || !nativeModule) {
    return { remove() {} };
  }
  return new NativeEventEmitter(nativeModule).addListener("SafeDMDnsProtection", handler);
}
