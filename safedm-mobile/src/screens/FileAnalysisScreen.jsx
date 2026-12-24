import React, { useEffect, useState } from "react";
import * as DocumentPicker from "expo-document-picker";
import { StyleSheet, Text, View } from "react-native";
import Button from "../components/Button";
import { IconGlyph } from "../components/Icons";
import Screen from "../components/Screen";
import ScreenHeader from "../components/ScreenHeader";
import { inspectFileWithFingerprint } from "../services/localFileAnalysis";
import { loadSecurityRules } from "../services/securityRules";
import { createFingerprintReport } from "../api/reports";
import { colors, radii } from "../theme/tokens";

export default function FileAnalysisScreen({ navigation }) {
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [rules, setRules] = useState({ knownFileHashes: [], officialApps: [] });
  const [reporting, setReporting] = useState(false);
  const [reported, setReported] = useState(false);

  useEffect(() => {
    loadSecurityRules().then(setRules).catch(() => {
      // Local file analysis remains available when rule refresh is offline.
    });
  }, []);

  async function pickFile() {
    setError("");
    const selection = await DocumentPicker.getDocumentAsync({
      type: "*/*",
      copyToCacheDirectory: true,
      multiple: false,
    });
    if (selection.canceled) return;
    const asset = selection.assets?.[0];
    if (asset) {
      setReported(false);
      setResult(await inspectFileWithFingerprint(asset, rules));
    }
  }

  async function reportFingerprint() {
    if (!result?.sha256) return;
    setReporting(true);
    setError("");
    try {
      await createFingerprintReport({
        // The existing privacy-preserving report contract stores a compact
        // similarity identifier, never the file or its full filename.
        similarityHash: result.sha256.slice(0, 16),
        source: "MANUAL_ANALYSIS",
        severity: result.status === "DANGEROUS" ? "HIGH" : "MEDIUM",
      });
      setReported(true);
    } catch (reportError) {
      setError(reportError.message);
    } finally {
      setReporting(false);
    }
  }

  const tone =
    result?.status === "DANGEROUS"
      ? { bg: colors.dangerSoft, text: colors.dangerText, label: "Risque élevé" }
      : result?.status === "SUSPICIOUS"
        ? { bg: colors.blueSoft, text: colors.indigo700, label: "À vérifier" }
        : { bg: colors.surfaceMuted, text: colors.textSecondary, label: "Analyse limitée" };

  return (
    <Screen scroll>
      <ScreenHeader title="Analyser un fichier" onBack={() => navigation.goBack()} />
      <Text style={styles.intro}>
        Choisissez un fichier avec le sélecteur du téléphone. SafeDM n’envoie pas le fichier au serveur.
      </Text>
      <Button
        label="Choisir un fichier"
        onPress={pickFile}
        icon={<IconGlyph name="guide" color={colors.white} size={18} />}
      />
      {error ? <Text style={styles.error}>{error}</Text> : null}
      {result ? (
        <View style={[styles.card, { backgroundColor: tone.bg }]}>
          <Text style={[styles.status, { color: tone.text }]}>{tone.label}</Text>
          <Text style={styles.name} numberOfLines={3}>{result.name}</Text>
          {result.sha256 ? (
            <Text style={styles.hash} selectable>
              SHA-256 : {result.sha256}
            </Text>
          ) : null}
          {result.catalogMatch ? (
            <Text style={styles.match}>
              Catalogue : {result.catalogMatch.label}
            </Text>
          ) : null}
          {result.reasons.map((reason) => (
            <Text key={reason} style={styles.reason}>• {reason}</Text>
          ))}
          <Text style={styles.note}>
            Cette évaluation locale repose sur le nom, l’extension et les métadonnées disponibles.
            Elle ne remplace pas un antivirus.
          </Text>
          {result.sha256 && !reported ? (
            <Button
              label={reporting ? "Signalement…" : "Signaler cette empreinte"}
              onPress={reportFingerprint}
              disabled={reporting}
              variant="outline"
            />
          ) : null}
          {reported ? <Text style={styles.confirmation}>Empreinte signalée sans envoyer le fichier.</Text> : null}
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  intro: { color: colors.textTertiary, fontSize: 15, lineHeight: 23, marginBottom: 18 },
  card: { borderRadius: radii.lg, padding: 18, marginTop: 18 },
  status: { fontSize: 13, fontWeight: "800", textTransform: "uppercase", letterSpacing: 0.6 },
  name: { color: colors.textPrimary, fontSize: 16, fontWeight: "800", marginTop: 10 },
  reason: { color: colors.textSecondary, fontSize: 14, lineHeight: 21, marginTop: 8 },
  note: { color: colors.textMuted, fontSize: 12, lineHeight: 17, marginTop: 16 },
  hash: { color: colors.textSecondary, fontSize: 12, lineHeight: 18, marginTop: 12 },
  match: { color: colors.dangerText, fontSize: 13, fontWeight: "700", marginTop: 10 },
  confirmation: { color: colors.successText, fontSize: 13, marginTop: 12 },
  error: { color: colors.dangerText, marginTop: 12 },
});
