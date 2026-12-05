import React, { useCallback, useEffect, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { IconBadge, IconGlyph } from "../components/Icons";
import Screen from "../components/Screen";
import ScreenHeader from "../components/ScreenHeader";
import { colors, radii, shadow } from "../theme/tokens";
import { loadSecurityRules } from "../services/securityRules";

const TOOLS = [
  { id: "qr", flag: "qr_scanner", title: "Scanner un QR code", subtitle: "Vérifier un QR avant d'ouvrir", icon: "search" },
  { id: "url", flag: "url_analysis", title: "Analyser une URL", subtitle: "Lien reçu ou partagé", icon: "globe" },
  { id: "file", flag: "file_analysis", title: "Analyser un fichier", subtitle: "Vérifier un fichier douteux", icon: "guide" },
  { id: "apk", flag: "apk_analysis", title: "Analyser un APK", subtitle: "Vérifier avant installation", icon: "shield" },
  { id: "leak", flag: "leak_checks", title: "Vérifier une fuite", subtitle: "Mot de passe ou e-mail", icon: "warning" },
  { id: "dns", flag: "dns_protection", title: "Protection DNS", subtitle: "Prototype de vérification locale", icon: "globe" },
];

export default function SecurityCenterScreen({ navigation }) {
  const [flags, setFlags] = useState(null);
  const [version, setVersion] = useState(null);
  const loadRules = useCallback(async () => {
    const rules = await loadSecurityRules();
    setFlags(rules.flags);
    setVersion(rules.version);
  }, []);

  useEffect(() => {
    loadRules();
  }, [loadRules]);

  return (
    <Screen scroll>
      <ScreenHeader title="Centre de sécurité" onBack={() => navigation.goBack()} />
      <Text style={styles.subtitle}>
        Outils pour vérifier un élément avant d'agir. Les outils disponibles restent utilisables hors connexion.
      </Text>

      {TOOLS.map((tool) => (
        (() => {
          const enabled = flags ? flags[tool.flag] === true : true;
          return (
        <Pressable
          key={tool.id}
          style={({ pressed }) => [styles.card, pressed && styles.pressed, !enabled && styles.disabled]}
          disabled={!enabled}
          onPress={() => {
            if (tool.id === "url") navigation.navigate("UrlAnalysis");
            if (tool.id === "qr") navigation.navigate("QrScanner");
            if (tool.id === "file") navigation.navigate("FileAnalysis");
            if (tool.id === "dns") navigation.navigate("DnsProtection");
          }}
        >
          <View style={styles.iconWrap}>
            <IconBadge name={tool.icon} size={44} />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.title}>{tool.title}</Text>
            <Text style={styles.subtitleText}>{tool.subtitle}</Text>
          </View>
          {enabled ? (
            <IconGlyph name="chevron" color={colors.indigo600} size={20} />
          ) : (
            <View style={styles.badge}>
              <Text style={styles.badgeText}>Bientôt</Text>
            </View>
          )}
        </Pressable>
          );
        })()
      ))}
      {version ? <Text style={styles.version}>Règles {version}</Text> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  subtitle: {
    fontSize: 15,
    color: colors.textTertiary,
    lineHeight: 24,
    marginBottom: 18,
  },
  card: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    padding: 16,
    marginBottom: 10,
    ...shadow.soft,
  },
  pressed: { backgroundColor: colors.slate50 },
  disabled: { opacity: 0.7 },
  iconWrap: {
    width: 52,
    height: 52,
    borderRadius: radii.xl,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
  },
  title: {
    fontSize: 16,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.2,
  },
  subtitleText: {
    fontSize: 13,
    color: colors.textTertiary,
    marginTop: 2,
  },
  badge: {
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: radii.pill,
    backgroundColor: colors.slate100,
  },
  badgeText: {
    fontSize: 11,
    fontWeight: "700",
    color: colors.textTertiary,
  },
  version: {
    color: colors.textMuted,
    fontSize: 12,
    textAlign: "center",
    marginTop: 8,
  },
});
