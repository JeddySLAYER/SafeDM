import React, { useMemo, useState } from "react";
import { Pressable, StyleSheet, Text, TextInput, View } from "react-native";
import Button from "../components/Button";
import { IconGlyph } from "../components/Icons";
import Screen from "../components/Screen";
import ScreenHeader from "../components/ScreenHeader";
import { confirmDialog } from "../services/appDialog";
import { analyzeUrlLocally } from "../services/localUrlAnalysis";
import { colors, radii } from "../theme/tokens";

export default function UrlAnalysisScreen({ navigation, route }) {
  const [value, setValue] = useState(route?.params?.url || "");
  const local = useMemo(() => analyzeUrlLocally(value), [value]);
  const hasInput = Boolean(value.trim());

  async function continueToRemoteCheck() {
    if (!local.normalizedUrl) return;
    const accepted = await confirmDialog({
      title: "Vérifier avec le serveur ?",
      message:
        "SafeDM enverra uniquement ce lien au backend pour consulter VirusTotal et les signalements connus. Aucun contenu de page ne sera envoyé.",
      confirmLabel: "Vérifier le lien",
      cancelLabel: "Rester hors ligne",
    });
    if (accepted) {
      navigation.navigate("LinkGate", {
        url: local.normalizedUrl,
        autoOpen: false,
      });
    }
  }

  const tone =
    local.status === "DANGEROUS"
      ? { bg: colors.dangerSoft, text: colors.dangerText, label: "Risque élevé" }
      : local.status === "SUSPICIOUS"
        ? { bg: colors.blueSoft, text: colors.indigo700, label: "À vérifier" }
        : { bg: colors.successSoft, text: colors.successText, label: "Aucun signal local" };

  return (
    <Screen scroll>
      <ScreenHeader title="Analyser une URL" onBack={() => navigation.goBack()} />
      <Text style={styles.intro}>
        Vérifiez un lien avant de l’ouvrir. L’analyse locale fonctionne sans réseau.
      </Text>

      <TextInput
        value={value}
        onChangeText={setValue}
        autoCapitalize="none"
        autoCorrect={false}
        keyboardType="url"
        placeholder="https://exemple.com"
        placeholderTextColor={colors.textMuted}
        style={styles.input}
        accessibilityLabel="Lien à analyser"
      />

      {hasInput ? (
        <View style={[styles.result, { backgroundColor: tone.bg }]}>
          <View style={styles.resultHeader}>
            <IconGlyph
              name={local.status === "DANGEROUS" ? "warning" : "shield"}
              color={tone.text}
              size={22}
            />
            <Text style={[styles.resultTitle, { color: tone.text }]}>{tone.label}</Text>
          </View>
          <Text style={styles.domain} numberOfLines={2}>
            {local.domain || local.normalizedUrl}
          </Text>
          {local.reasons.map((reason) => (
            <Text key={reason} style={styles.reason}>
              • {reason}
            </Text>
          ))}
          <Text style={styles.disclaimer}>
            L’analyse locale ne remplace pas une vérification de réputation distante.
          </Text>
        </View>
      ) : null}

      <Button
        label="Vérifier avec VirusTotal"
        onPress={continueToRemoteCheck}
        disabled={!local.normalizedUrl}
        icon={<IconGlyph name="globe" color={colors.white} size={18} />}
        style={styles.primary}
      />
      <Pressable
        onPress={() => setValue("")}
        disabled={!hasInput}
        style={styles.clear}
        accessibilityRole="button"
      >
        <Text style={[styles.clearText, !hasInput && styles.disabledText]}>Effacer</Text>
      </Pressable>
    </Screen>
  );
}

const styles = StyleSheet.create({
  intro: { fontSize: 15, lineHeight: 23, color: colors.textTertiary, marginBottom: 16 },
  input: {
    minHeight: 52,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radii.md,
    paddingHorizontal: 14,
    fontSize: 15,
    color: colors.textPrimary,
    backgroundColor: colors.surface,
  },
  result: { borderRadius: radii.lg, padding: 16, marginTop: 16 },
  resultHeader: { flexDirection: "row", alignItems: "center", gap: 8 },
  resultTitle: { fontSize: 17, fontWeight: "800" },
  domain: { color: colors.textPrimary, fontSize: 14, fontWeight: "700", marginTop: 10 },
  reason: { color: colors.textSecondary, fontSize: 14, lineHeight: 21, marginTop: 8 },
  disclaimer: { color: colors.textMuted, fontSize: 12, lineHeight: 17, marginTop: 14 },
  primary: { marginTop: 18 },
  clear: { alignItems: "center", paddingVertical: 14 },
  clearText: { color: colors.indigo600, fontWeight: "700" },
  disabledText: { color: colors.textMuted },
});
