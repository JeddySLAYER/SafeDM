const {
  AndroidConfig,
  withAndroidManifest,
  withDangerousMod,
  withMainApplication,
  withMainActivity,
} = require("expo/config-plugins");
const fs = require("fs");
const path = require("path");

const PACKAGE_IMPORT = "import com.safedmmobile.notifications.SafeDMNotificationsPackage";
const PACKAGE_ADD = "packages.add(SafeDMNotificationsPackage())";
const DNS_PACKAGE_IMPORT = "import com.safedmmobile.dns.SafeDMDnsProtectionPackage";
const DNS_PACKAGE_ADD = "packages.add(SafeDMDnsProtectionPackage())";
const MAIN_ACTIVITY_IMPORT =
  "import com.safedmmobile.notifications.SafeDMNotificationsModule\nimport android.content.Intent";
const NOTIFIER_IMPORT =
  "import com.safedmmobile.notifications.SafeDMNotifierModule";

/**
 * Libelles des canaux de notification.
 *
 * Un canal par niveau d'urgence, pour que l'utilisateur puisse les regler
 * separement dans les reglages systeme : couper les alertes de securite ne
 * doit pas faire disparaitre les informations de maintenance.
 */
const CHANNEL_STRINGS = [
  {
    name: "safedm_channel_alerts",
    value: "Alertes de sécurité",
  },
  {
    name: "safedm_channel_alerts_description",
    value: "Menaces et signaux suspects détectés sur cet appareil.",
  },
  {
    name: "safedm_channel_info",
    value: "Informations SafeDM",
  },
  {
    name: "safedm_channel_info_description",
    value: "Modèle local, permissions et état de la protection.",
  },
  {
    name: "safedm_channel_quiet",
    value: "Résumé quotidien",
  },
  {
    name: "safedm_channel_quiet_description",
    value: "Un récapitulatif par jour, sans alerte immédiate.",
  },
];

/** Harnesses + unused classifiers — never ship in the app source set. */
const SKIP_KOTLIN = new Set([
  "FastTextRuntime.kt",
  "LocalTextClassifier.kt",
]);

function shouldSkipKotlinSource(fileName) {
  return fileName.endsWith("Check.kt") || SKIP_KOTLIN.has(fileName);
}

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true });
}

/** Dev builds need cleartext for the Metro/dev-server on the host LAN IP. */
function computeAllowCleartext() {
  return (
    process.env.APP_ENV !== "production" &&
    process.env.EAS_BUILD_PROFILE !== "production" &&
    process.env.EAS_BUILD_PROFILE !== "apk"
  );
}

function packageToRelPath(packageName) {
  return packageName.split(".").join(path.sep);
}

function readKotlinPackage(filePath) {
  const head = fs.readFileSync(filePath, "utf8").slice(0, 4000);
  const match = head.match(/^\s*package\s+([a-zA-Z0-9_.]+)/m);
  return match ? match[1] : "com.safedmmobile.notifications";
}

function copyKotlinSources(projectRoot, platformProjectRoot) {
  const srcDir = path.join(projectRoot, "plugins", "safedm-nls", "android");
  const javaRoot = path.join(
    platformProjectRoot,
    "app",
    "src",
    "main",
    "java",
  );

  for (const file of fs.readdirSync(srcDir)) {
    if (!file.endsWith(".kt")) continue;
    if (shouldSkipKotlinSource(file)) continue;

    const srcPath = path.join(srcDir, file);
    const pkg = readKotlinPackage(srcPath);
    const destDir = path.join(javaRoot, packageToRelPath(pkg));
    ensureDir(destDir);
    fs.copyFileSync(srcPath, path.join(destDir, file));
  }

  const xmlSrc = path.join(
    projectRoot,
    "plugins",
    "safedm-nls",
    "network_security_config.xml",
  );
  const xmlDestDir = path.join(
    platformProjectRoot,
    "app",
    "src",
    "main",
    "res",
    "xml",
  );
  ensureDir(xmlDestDir);

  // A networkSecurityConfig overrides usesCleartextTraffic. The production
  // template forbids cleartext everywhere but the emulator/localhost, which
  // would block the dev server on the host LAN IP (e.g. http://172.16.x.x:8081).
  // In dev builds permit cleartext broadly; release builds keep the template.
  let xmlConfig = fs.readFileSync(xmlSrc, "utf8");
  if (computeAllowCleartext()) {
    xmlConfig = xmlConfig.replace(
      /<base-config cleartextTrafficPermitted="false"\s*\/>/,
      '<base-config cleartextTrafficPermitted="true" />',
    );
    xmlConfig = xmlConfig.replace(
      "Cleartext limited to emulator/localhost. Production API must be HTTPS.",
      "Dev build: cleartext allowed (Metro/dev server). Release builds restrict it.",
    );
  }
  fs.writeFileSync(
    path.join(xmlDestDir, "network_security_config.xml"),
    xmlConfig,
  );
}

function patchStringsXml(platformProjectRoot) {
  const stringsPath = path.join(
    platformProjectRoot,
    "app",
    "src",
    "main",
    "res",
    "values",
    "strings.xml",
  );
  if (!fs.existsSync(stringsPath)) return;
  let contents = fs.readFileSync(stringsPath, "utf8");
  for (const item of CHANNEL_STRINGS) {
    if (contents.includes(`name="${item.name}"`)) continue;
    const value = item.value
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
    contents = contents.replace(
      "</resources>",
      `  <string name="${item.name}">${value}</string>\n</resources>`,
    );
  }
  fs.writeFileSync(stringsPath, contents);
}

function ensurePermission(androidManifest, name) {
  const manifest = androidManifest.manifest;
  if (!manifest["uses-permission"]) manifest["uses-permission"] = [];
  const already = manifest["uses-permission"].some(
    (p) => p.$?.["android:name"] === name,
  );
  if (!already) {
    manifest["uses-permission"].push({ $: { "android:name": name } });
  }
}

function addNotificationListenerService(androidManifest) {
  const app = AndroidConfig.Manifest.getMainApplicationOrThrow(androidManifest);
  if (!app.service) app.service = [];

  const dnsServiceName = ".dns.SafeDMDnsProtectionService";
  const existingDnsService = app.service.find(
    (service) => service.$?.["android:name"] === dnsServiceName,
  );
  if (!existingDnsService) {
    app.service.push({
      $: {
        "android:name": dnsServiceName,
        "android:label": "@string/app_name",
        "android:permission": "android.permission.BIND_VPN_SERVICE",
        "android:exported": "false",
        "android:foregroundServiceType": "specialUse",
      },
      "intent-filter": [
        {
          action: [
            {
              $: {
                "android:name": "android.net.VpnService",
              },
            },
          ],
        },
      ],
    });
  }

  const existing = app.service.find(
    (s) =>
      s.$?.["android:name"] ===
      ".notifications.SafeDMNotificationListenerService",
  );
  if (!existing) {
    app.service.push({
      $: {
        "android:name": ".notifications.SafeDMNotificationListenerService",
        "android:label": "@string/app_name",
        "android:permission":
          "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
        "android:exported": "true",
      },
      "intent-filter": [
        {
          action: [
            {
              $: {
                "android:name":
                  "android.service.notification.NotificationListenerService",
              },
            },
          ],
        },
      ],
    });
  }

  if (!androidManifest.manifest.queries) {
    androidManifest.manifest.queries = [];
  }
  const queries = androidManifest.manifest.queries;
  const hasLauncherQuery = queries.some((q) =>
    JSON.stringify(q).includes("android.intent.category.LAUNCHER"),
  );
  if (!hasLauncherQuery) {
    queries.push({
      intent: [
        {
          action: [{ $: { "android:name": "android.intent.action.MAIN" } }],
          category: [
            { $: { "android:name": "android.intent.category.LAUNCHER" } },
          ],
        },
      ],
    });
  }
  const hasHttpsQuery = queries.some((q) =>
    JSON.stringify(q).includes('"android:scheme":"https"'),
  );
  if (!hasHttpsQuery) {
    queries.push({
      intent: [
        {
          action: [{ $: { "android:name": "android.intent.action.VIEW" } }],
          category: [
            { $: { "android:name": "android.intent.category.BROWSABLE" } },
          ],
          data: [{ $: { "android:scheme": "https" } }],
        },
      ],
    });
  }

  // Cleartext only when Expo build-properties allow it (dev). Release APKs
  // must talk HTTPS (or localhost via network_security_config exceptions).
  if (computeAllowCleartext()) {
    app.$["android:usesCleartextTraffic"] = "true";
  } else {
    delete app.$["android:usesCleartextTraffic"];
  }
  app.$["android:networkSecurityConfig"] = "@xml/network_security_config";
  return androidManifest;
}

function patchMainApplication(contents) {
  let next = contents;
  if (!next.includes(PACKAGE_IMPORT)) {
    if (next.includes("import com.facebook.react.PackageList")) {
      next = next.replace(
        "import com.facebook.react.PackageList",
        `import com.facebook.react.PackageList\n${PACKAGE_IMPORT}`,
      );
    } else if (next.includes("package com.safedmmobile")) {
      next = next.replace(
        /package com\.safedmmobile\s*/,
        `package com.safedmmobile\n\n${PACKAGE_IMPORT}\n`,
      );
    }
  }

  if (!next.includes(PACKAGE_ADD)) {
    if (next.includes("PackageList(this).packages.apply")) {
      next = next.replace(
        /PackageList\(this\)\.packages\.apply\s*\{/,
        `PackageList(this).packages.apply {\n              ${PACKAGE_ADD}`,
      );
    } else if (next.includes("packages = PackageList(this).packages")) {
      next = next.replace(
        "packages = PackageList(this).packages",
        `packages = PackageList(this).packages\n            ${PACKAGE_ADD}`,
      );
    }
  }
  if (!next.includes(DNS_PACKAGE_IMPORT)) {
    next = next.replace(
      "import com.safedmmobile.notifications.SafeDMNotificationsPackage",
      `import com.safedmmobile.notifications.SafeDMNotificationsPackage\n${DNS_PACKAGE_IMPORT}`,
    );
  }
  if (!next.includes(DNS_PACKAGE_ADD)) {
    next = next.replace(
      PACKAGE_ADD,
      `${PACKAGE_ADD}\n              ${DNS_PACKAGE_ADD}`,
    );
  }
  return next;
}

function patchMainActivity(contents) {
  let next = contents;
  if (!next.includes("import com.safedmmobile.notifications.SafeDMNotificationsModule")) {
    if (next.includes("import android.os.Bundle")) {
      next = next.replace(
        "import android.os.Bundle",
        `import android.os.Bundle
import android.content.Intent
import com.safedmmobile.notifications.SafeDMNotificationsModule`,
      );
    } else {
      next = next.replace(
        "package com.safedmmobile",
        `package com.safedmmobile

${MAIN_ACTIVITY_IMPORT}`,
      );
    }
  }
  if (!next.includes(NOTIFIER_IMPORT)) {
    next = next.replace(
      "import com.safedmmobile.notifications.SafeDMNotificationsModule",
      `import com.safedmmobile.notifications.SafeDMNotificationsModule
${NOTIFIER_IMPORT}`,
    );
  }
  if (!next.includes("override fun onNewIntent")) {
    next = next.replace(
      /override fun getMainComponentName\(\): String = "main"/,
      `override fun getMainComponentName(): String = "main"

  override fun onNewIntent(intent: Intent?) {
    super.onNewIntent(intent)
    setIntent(intent)
    SafeDMNotificationsModule.onNewIntent(intent)
    SafeDMNotifierModule.onNewIntent(intent)
  }`,
    );
  }
  if (!next.includes("captureLaunchIntent")) {
    // L'application a pu etre ouverte en touchant une notification : le bundle
    // JS n'est pas encore pret, on garde le payload pour lui.
    next = next.replace(
      /super\.onCreate\([^)]*\)/,
      (match) =>
        `${match}
    SafeDMNotifierModule.captureLaunchIntent(intent)`,
    );
  }
  return next;
}

function withSafeDMNotifications(config) {
  config = withDangerousMod(config, [
    "android",
    async (cfg) => {
      copyKotlinSources(cfg.modRequest.projectRoot, cfg.modRequest.platformProjectRoot);
      patchStringsXml(cfg.modRequest.platformProjectRoot);
      return cfg;
    },
  ]);

  config = withAndroidManifest(config, (cfg) => {
    // Android 13 (API 33) exige une autorisation explicite pour afficher une
    // notification. Sans elle, l'analyse locale continue de fonctionner mais
    // l'utilisateur n'est prevenu de rien.
    ensurePermission(cfg.modResults, "android.permission.POST_NOTIFICATIONS");
    // Sans cette permission, le dialogue systeme "Ne pas optimiser la
    // batterie" ne s'ouvre jamais et le bouton "Autoriser en arriere-plan"
    // ne fait rien. Declare aussi dans app.config.js, mais un `prebuild`
    // peut regenerer le manifeste : on le reapplique ici pour etre sur.
    ensurePermission(
      cfg.modResults,
      "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
    );
    ensurePermission(cfg.modResults, "android.permission.FOREGROUND_SERVICE");
    ensurePermission(cfg.modResults, "android.permission.FOREGROUND_SERVICE_SPECIAL_USE");
    cfg.modResults = addNotificationListenerService(cfg.modResults);
    return cfg;
  });

  config = withMainApplication(config, (cfg) => {
    if (cfg.modResults.language === "kt" || cfg.modResults.contents) {
      cfg.modResults.contents = patchMainApplication(cfg.modResults.contents);
    }
    return cfg;
  });

  config = withMainActivity(config, (cfg) => {
    if (cfg.modResults.contents) {
      cfg.modResults.contents = patchMainActivity(cfg.modResults.contents);
    }
    return cfg;
  });

  return config;
}

module.exports = withSafeDMNotifications;
