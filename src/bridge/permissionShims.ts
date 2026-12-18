export type PermissionBridgeMode =
  | "server-proxy"
  | "browser-api"
  | "virtual-sandbox"
  | "virtual-installer"
  | "crypto-storage";

export type PermissionRuntimeStatus = "granted" | "shimmed" | "restricted" | "error";

export interface PermissionShimSpec {
  androidPermission: string;
  shortName: string;
  webBridgeMode: PermissionBridgeMode;
  webApiTarget: string;
  description: string;
  status: PermissionRuntimeStatus;
  detectedInFiles: string[];
  autoSynthesized: boolean;
}

export interface PermissionAuditEntry {
  id: string;
  permission: string;
  action: string;
  detail: string;
  ok: boolean;
  timestampMs: number;
}

const KNOWN_PERMISSION_SHIMS: Record<
  string,
  Omit<PermissionShimSpec, "androidPermission" | "shortName" | "detectedInFiles" | "autoSynthesized">
> = {
  "android.permission.INTERNET": {
    webBridgeMode: "server-proxy",
    webApiTarget: "Fetch API + /api/bridge/proxy & /api/bridge/web-open",
    description:
      "Routes OkHttp / HttpURLConnection calls through the CORS-free Express bridge and SSRF-guarded page reader.",
    status: "granted"
  },
  "android.permission.ACCESS_NETWORK_STATE": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.onLine + NetworkInformation API",
    description:
      "Maps Android ConnectivityManager / NetworkCapabilities checks to live browser connectivity listeners.",
    status: "granted"
  },
  "android.permission.REQUEST_INSTALL_PACKAGES": {
    webBridgeMode: "virtual-installer",
    webApiTarget: "Browser APK PackageInstaller Sheet & Blob Artifact Download",
    description:
      "Translates Android PackageInstaller / FileProvider APK intents into verified artifact inspection and direct download.",
    status: "shimmed"
  },
  "android.permission.CAMERA": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.mediaDevices.getUserMedia({ video: true })",
    description: "Bridges Android CameraX / Camera2 requests to browser WebRTC camera streams.",
    status: "shimmed"
  },
  "android.permission.RECORD_AUDIO": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.mediaDevices.getUserMedia({ audio: true })",
    description: "Bridges Android AudioRecord / MediaRecorder to Web Audio microphone capture.",
    status: "shimmed"
  },
  "android.permission.ACCESS_FINE_LOCATION": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.geolocation.getCurrentPosition",
    description: "Bridges FusedLocationProvider / LocationManager to W3C Geolocation API.",
    status: "shimmed"
  },
  "android.permission.ACCESS_COARSE_LOCATION": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.geolocation",
    description: "Bridges coarse network location requests to browser geolocation.",
    status: "shimmed"
  },
  "android.permission.READ_EXTERNAL_STORAGE": {
    webBridgeMode: "virtual-sandbox",
    webApiTarget: "VirtualFileSystem + File System Access / <input type='file'>",
    description: "Redirects Android external file reads into the isolated browser workspace VFS.",
    status: "granted"
  },
  "android.permission.WRITE_EXTERNAL_STORAGE": {
    webBridgeMode: "virtual-sandbox",
    webApiTarget: "VirtualFileSystem + IndexedDB / localStorage",
    description: "Redirects Android external file writes into persisted browser workspace storage.",
    status: "granted"
  },
  "android.permission.POST_NOTIFICATIONS": {
    webBridgeMode: "browser-api",
    webApiTarget: "Notification API + Studio In-App Toast Queue",
    description: "Bridges NotificationManager alerts to in-app snackbars and Web Notifications.",
    status: "shimmed"
  },
  "android.permission.SYSTEM_ALERT_WINDOW": {
    webBridgeMode: "browser-api",
    webApiTarget: "Fixed Floating Portal Overlay",
    description: "Maps Android WindowManager overlay flags into a constrained DOM portal layer.",
    status: "shimmed"
  },
  "android.permission.VIBRATE": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.vibrate",
    description: "Bridges Vibrator service calls to Web Vibration API with silent fallback.",
    status: "shimmed"
  },
  "android.permission.WAKE_LOCK": {
    webBridgeMode: "browser-api",
    webApiTarget: "navigator.wakeLock.request('screen')",
    description: "Bridges PowerManager WakeLock to Screen Wake Lock API when supported.",
    status: "shimmed"
  }
};

const IMPLIED_CAPABILITY_SHIMS: Record<
  string,
  Omit<PermissionShimSpec, "androidPermission" | "shortName" | "detectedInFiles" | "autoSynthesized">
> = {
  "studio.capability.SECURE_PREFS_STORAGE": {
    webBridgeMode: "crypto-storage",
    webApiTarget: "Namespaced Web Storage Vault (ApkKiln Keyring)",
    description:
      "Bridges Android EncryptedSharedPreferences / MasterKey storage to browser-local scoped storage.",
    status: "granted"
  },
  "studio.capability.LOCAL_PROCESS_TOOLCHAIN": {
    webBridgeMode: "server-proxy",
    webApiTarget: "Express Bridge /api/bridge/local-build Preflight & Packager",
    description:
      "Bridges ProcessBuilder (aapt2 / kotlinc / d8 / apksigner) to server-side toolchain checks & bundle compiler.",
    status: "shimmed"
  },
  "studio.capability.BROWSER_INTENT_VIEW": {
    webBridgeMode: "browser-api",
    webApiTarget: "Safe Anchor / In-App Link Handler (noopener,noreferrer)",
    description:
      "Bridges Android Intent(Intent.ACTION_VIEW) deep links to iframe-safe browser navigation controls.",
    status: "granted"
  }
};

export function extractShortPermissionName(permissionName: string): string {
  const cleaned = permissionName.trim();
  const lastDot = cleaned.lastIndexOf(".");
  return lastDot >= 0 ? cleaned.slice(lastDot + 1) : cleaned;
}

/**
 * Dynamically builds browser shim descriptors for all declared AndroidManifest permissions
 * plus any Android platform capabilities detected in Kotlin source files.
 * Unknown permissions are automatically synthesized into safe virtual sandbox shims so
 * Kotlin updates never break the web bridge.
 */
export function buildPermissionBridgeMatrix(
  manifestPermissions: string[],
  capabilityUsageByPermission: Record<string, string[]>
): PermissionShimSpec[] {
  const ordered = new Set<string>([
    ...manifestPermissions,
    ...Object.keys(capabilityUsageByPermission)
  ]);

  const specs: PermissionShimSpec[] = [];
  for (const perm of ordered) {
    const cleanPerm = perm.trim();
    if (!cleanPerm) continue;
    const known = KNOWN_PERMISSION_SHIMS[cleanPerm] ?? IMPLIED_CAPABILITY_SHIMS[cleanPerm];
    const detectedInFiles = capabilityUsageByPermission[cleanPerm] ?? [];

    if (known) {
      specs.push({
        androidPermission: cleanPerm,
        shortName: extractShortPermissionName(cleanPerm),
        ...known,
        detectedInFiles,
        autoSynthesized: false
      });
    } else {
      specs.push({
        androidPermission: cleanPerm,
        shortName: extractShortPermissionName(cleanPerm),
        webBridgeMode: "virtual-sandbox",
        webApiTarget: `Auto-Synthesized Web Shim (${extractShortPermissionName(cleanPerm)})`,
        description:
          "Automatically virtualized Android permission handler allowing Kotlin modules to run in browser without runtime crashes.",
        status: "shimmed",
        detectedInFiles,
        autoSynthesized: true
      });
    }
  }

  return specs;
}

export function getBrowserNetworkSnapshot(): {
  online: boolean;
  effectiveType: string;
} {
  if (typeof navigator === "undefined") {
    return { online: true, effectiveType: "server" };
  }
  const navWithConn = navigator as Navigator & {
    connection?: { effectiveType?: string };
  };
  return {
    online: navigator.onLine !== false,
    effectiveType: navWithConn.connection?.effectiveType ?? (navigator.onLine ? "4g" : "offline")
  };
}
