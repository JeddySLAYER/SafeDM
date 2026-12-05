import React, { useCallback, useEffect, useState } from "react";
import {
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from "react-native";
import { useFocusEffect } from "@react-navigation/native";
import * as Clipboard from "expo-clipboard";
import * as usersApi from "../api/users";
import BrandMark from "../components/BrandMark";
import Button from "../components/Button";
import AppLogo from "../components/AppLogo";
import { IconBadge, IconGlyph } from "../components/Icons";
import RiskBadge from "../components/RiskBadge";
import Screen from "../components/Screen";
import { appDisplayName, fallbackIconForSource } from "../services/appIcons";
import { subscribeAlertsChanged } from "../services/alertsEvents";
import {
  addAlertFromManualAnalysis,
  formatAlertWhen,
  listAlerts,
} from "../services/alertsStore";
import { analyzePastedText } from "../services/messageAnalysis";
import {
  getEnabledPackageNames,
  isNotificationAccessEnabled,
  syncMonitoredPackages,
} from "../services/notificationBridge";
import { getHideSensitivePreview } from "../utils/storage";
import { getDailyTip } from "../content/guideContent";
import { colors, radii, shadow } from "../theme/tokens";
import { getWeeklyDigest, shouldShowWeeklyDigest, markWeeklyDigestSeen } from "../services/weeklyDigest";

const MAX = 1000;
const MIN_ANALYZE = 8;
const VISIBLE_APPS = 4;

function QuickCard({ icon, label, onPress }) {
  return (
    <Pressable
      style={({ pressed }) => [styles.quickCard, pressed && styles.quickCardPressed]}
      onPress={onPress}
      accessibilityRole="button"
    >
      <View style={styles.quickIconWrap}>
        <IconBadge name={icon} size={42} />
      </View>
      <Text style={styles.quickLabel}>{label}</Text>
    </Pressable>
  );
}

export default function HomeScreen({ navigation }) {
  const [alerts, setAlerts] = useState([]);
  const [enabledApps, setEnabledApps] = useState([]);
  const [accessOn, setAccessOn] = useState(false);
  const [accessChecked, setAccessChecked] = useState(false);
  const [draft, setDraft] = useState("");
  const [analyzing, setAnalyzing] = useState(false);
  const [captureError, setCaptureError] = useState("");
  const [hidePreview, setHidePreview] = useState(false);
  const [appsOpen, setAppsOpen] = useState(false);
  const [tip] = useState(() => getDailyTip());
  const [weeklyDigest, setWeeklyDigest] = useState(null);
  const [showWeekly, setShowWeekly] = useState(false);

  const refreshAlerts = useCallback(async () => {
    const items = await listAlerts();
    setAlerts(items.slice(0, 3));
  }, []);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        const [packages, enabled, hide] = await Promise.all([
          getEnabledPackageNames(),
          isNotificationAccessEnabled(),
          getHideSensitivePreview(),
        ]);
        if (!active) return;
        setEnabledApps(packages);
        setAccessOn(enabled);
        setAccessChecked(true);
        setHidePreview(hide);
        await refreshAlerts();

        try {
          const digest = await getWeeklyDigest();
          if (!active) return;
          if (digest && digest.total > 0) {
            setWeeklyDigest(digest);
            const show = await shouldShowWeeklyDigest();
            if (active && show) {
              setShowWeekly(true);
              await markWeeklyDigestSeen();
            }
          }
        } catch {
          /* ignore */
        }

        try {
          const prefs = await usersApi.getMonitoring();
          const remote = (prefs || [])
            .filter((p) => p.enabled && p.application?.package_name)
            .map((p) => p.application.package_name);
          await syncMonitoredPackages(remote);
          if (!active) return;
          setEnabledApps(await getEnabledPackageNames());
        } catch {
          /* hors ligne / non authentifié : l'état local fait foi */
        }
      })();
      return () => {
        active = false;
      };
    }, [refreshAlerts]),
  );

  useEffect(() => subscribeAlertsChanged(refreshAlerts), [refreshAlerts]);

  const visibleApps = enabledApps.slice(0, VISIBLE_APPS);
  const hiddenCount = Math.max(0, enabledApps.length - VISIBLE_APPS);

  async function onPaste() {
    setCaptureError("");
    try {
      const text = await Clipboard.getStringAsync();
      if (!text?.trim()) {
        setCaptureError("Presse-papiers vide.");
        return;
      }
      setDraft(text.trim().slice(0, MAX));
    } catch {
      setCaptureError("Impossible d'accéder au presse-papiers.");
    }
  }

  async function onQuickAnalyze() {
    setCaptureError("");
    const text = draft.trim();
    if (!text) {
      setCaptureError("Collez un message ou un lien à analyser.");
      return;
    }
    // Lien seul → Link Gate (analyse avant ouverture)
    const urlOnly = text.match(/^(https?:\/\/\S+|www\.\S+)$/i);
    if (urlOnly) {
      const url = text.toLowerCase().startsWith("www.")
        ? `https://${text}`
        : text;
      setDraft("");
      navigation.navigate("LinkGate", { url });
      return;
    }
    if (text.length < MIN_ANALYZE) {
      navigation.navigate("ManualAnalysis", { initialContent: text });
      return;
    }
    setAnalyzing(true);
    try {
      const outcome = await analyzePastedText(text);
      if (outcome.requiresAuth) {
        // La verification distante exige un compte. On passe par l'ecran
        // d'analyse, qui affiche l'invitation a se connecter ou a creer un
        // compte — sans perdre le message colle.
        navigation.navigate("ManualAnalysis", { initialContent: text });
        return;
      }
      if (outcome.error) {
        setCaptureError(outcome.error);
        return;
      }
      await addAlertFromManualAnalysis({ content: text, result: outcome.result });
      setDraft("");
      navigation.navigate("AnalysisResult", {
        result: outcome.result,
        originalContent: text,
      });
    } catch {
      setCaptureError(
        "L'analyse du message a échoué.",
      );
    } finally {
      setAnalyzing(false);
    }
  }

  return (
    <Screen scroll edges={["top", "left", "right"]}>
      <View style={styles.topBar}>
        <BrandMark size={32} compact />
        <Pressable
          onPress={() => navigation.navigate("Alerts")}
          hitSlop={10}
          style={styles.iconBtn}
          accessibilityRole="button"
          accessibilityLabel="Voir les alertes"
        >
          <IconGlyph name="bell" color={colors.indigo600} size={22} />
        </Pressable>
      </View>

      <View
        style={[
          styles.heroCard,
          accessOn ? styles.heroOn : styles.heroOff,
        ]}
      >
        <View style={styles.heroHeader}>
          <View style={{ flex: 1 }}>
            <Text style={styles.heroTitle}>
              {accessOn ? "Protection active" : "Protection en configuration"}
            </Text>
            <Text style={styles.heroSub}>
              {enabledApps.length === 0
                ? "Sélectionnez les apps à surveiller"
                : "Analyse locale prioritaire, contenu non envoyé par défaut"}
            </Text>
          </View>
        </View>
        {enabledApps.length > 0 ? (
            <View style={styles.appRow}>
              {visibleApps.map((pkg) => (
                <View key={pkg} style={styles.appChip}>
                  <AppLogo packageName={pkg} size={22} fallbackIcon="bell" />
                  <Text style={styles.appChipLabel} numberOfLines={1}>
                    {appDisplayName(pkg)}
                  </Text>
                </View>
              ))}
              {hiddenCount > 0 ? (
                <Pressable style={styles.moreChip} onPress={() => setAppsOpen(true)}>
                  <Text style={styles.moreChipLabel}>+{hiddenCount}</Text>
                </Pressable>
              ) : null}
            </View>
          ) : null}
          <Text style={styles.protectionMeta}>
            {accessOn ? "Surveillance active sur cet appareil" : "Surveillance à configurer"}
          </Text>
        </View>
      <Modal
        visible={appsOpen}
        transparent
        animationType="slide"
        onRequestClose={() => setAppsOpen(false)}
      >
        <Pressable style={styles.sheetBackdrop} onPress={() => setAppsOpen(false)}>
          <Pressable style={styles.sheet} onPress={() => {}}>
            <Text style={styles.sheetTitle}>Applications surveillées</Text>
            <ScrollView style={{ maxHeight: 360 }}>
              {enabledApps.map((pkg) => (
                <View key={pkg} style={styles.sheetRow}>
                  <AppLogo packageName={pkg} size={36} fallbackIcon="bell" />
                  <Text style={styles.sheetName}>{appDisplayName(pkg)}</Text>
                </View>
              ))}
            </ScrollView>
            <Button
              label="Modifier"
              variant="outline"
              onPress={() => {
                setAppsOpen(false);
                navigation.navigate("Apps");
              }}
              style={{ marginTop: 8 }}
            />
          </Pressable>
        </Pressable>
      </Modal>

      {accessChecked && !accessOn ? (
        <View style={styles.warnBanner}>
          <Text style={styles.warnTitle}>Protection incomplète</Text>
          <Text style={styles.warnBody}>
            L’accès notifications n’est pas actif. Les messages ne sont pas
            analysés automatiquement.
          </Text>
          <Button
            label="Activer l’accès notifications"
            onPress={() => navigation.navigate("Permissions")}
            style={{ marginTop: 12 }}
          />
          <Button
            label="Batterie / arrière-plan"
            variant="outline"
            onPress={() => navigation.navigate("BatteryOptimization")}
            style={{ marginTop: 8 }}
          />
        </View>
      ) : accessChecked && enabledApps.length === 0 ? (
        <View style={styles.warnBanner}>
          <Text style={styles.warnTitle}>Choisissez les applications</Text>
          <Text style={styles.warnBody}>
            La protection locale est prête. Indiquez quelles applications SafeDM
            doit surveiller.
          </Text>
          <Button
            label="Choisir les applications"
            onPress={() => navigation.navigate("Apps")}
            style={{ marginTop: 12 }}
          />
        </View>
      ) : null}

      <View style={styles.captureCard}>
        <View style={styles.captureHeader}>
          <View>
            <Text style={styles.captureTitle}>Vérifier un message</Text>
            <Text style={styles.captureHint}>
              Collez un SMS, WhatsApp, e-mail ou lien suspect
            </Text>
          </View>
        </View>
        <TextInput
          value={draft}
          onChangeText={(v) => setDraft(v.slice(0, MAX))}
          placeholder="Collez un message ou un lien à analyser..."
          placeholderTextColor={colors.textMuted}
          multiline
          textAlignVertical="top"
          style={styles.captureInput}
        />
        <View style={styles.captureActions}>
          <Pressable onPress={onPaste} style={styles.pasteBtn} hitSlop={6}>
            <IconGlyph name="clipboard" color={colors.indigo600} size={16} />
            <Text style={styles.pasteLabel}>Coller depuis le presse-papiers</Text>
          </Pressable>
          <Text style={styles.counter}>
            {draft.length}/{MAX}
          </Text>
        </View>
        {captureError ? (
          <Text style={styles.captureError}>{captureError}</Text>
        ) : null}
        <Button
          label="Analyser maintenant"
          onPress={onQuickAnalyze}
          loading={analyzing}
          icon={<IconGlyph name="shield" color={colors.white} size={18} />}
          style={{ marginTop: 14 }}
        />
        <Pressable
          onPress={() =>
            navigation.navigate("ManualAnalysis", {
              initialContent: draft.trim() || undefined,
            })
          }
          style={styles.expandLink}
        >
          <Text style={styles.link}>Analyse détaillée avec contexte</Text>
        </Pressable>
      </View>

      <Pressable
        style={styles.securityEntry}
        onPress={() => navigation.navigate("SecurityCenter")}
        accessibilityRole="button"
      >
        <View style={styles.securityEntryIcon}>
          <IconBadge name="shield" size={40} />
        </View>
        <View style={{ flex: 1 }}>
          <Text style={styles.securityEntryTitle}>Centre de sécurité</Text>
          <Text style={styles.securityEntryBody}>Scanner, analyser un lien, un fichier ou un APK</Text>
        </View>
        <IconGlyph name="chevron" color={colors.indigo600} size={20} />
      </Pressable>

      {showWeekly && weeklyDigest && weeklyDigest.total > 0 ? (
        <View style={styles.weeklyCard}>
          <View style={styles.weeklyHeader}>
            <View style={styles.weeklyIcon}>
              <IconGlyph name="shield" color={colors.indigo600} size={18} />
            </View>
            <Text style={styles.weeklyTitle}>Bilan hebdomadaire</Text>
            <Pressable onPress={() => setShowWeekly(false)} hitSlop={10}>
              <IconGlyph name="close" color={colors.textMuted} size={18} />
            </Pressable>
          </View>
          <Text style={styles.weeklyBody}>
            Cette semaine : {weeklyDigest.total} message{weeklyDigest.total > 1 ? "s" : ""} à risque
            {weeklyDigest.high > 0 ? `, dont ${weeklyDigest.high} à risque élevé` : ""}.
            {weeklyDigest.topScenario && weeklyDigest.topScenario !== "unknown"
              ? ` Le scénario le plus fréquent était lié à ce type de menace.`
              : ""}
          </Text>
        </View>
      ) : null}

      <Text style={styles.sectionTitle}>Accès rapide</Text>
      <View style={styles.quickRow}>
        <QuickCard
          icon="flag"
          label="Signaler"
          onPress={() => navigation.navigate("DirectReport")}
        />
        <QuickCard
          icon="community"
          label="Communauté"
          onPress={() => navigation.navigate("Community")}
        />
        <QuickCard
          icon="shield"
          label="Diagnostic"
          onPress={() => navigation.navigate("Diagnostics")}
        />
      </View>

      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitleInline}>Alertes récentes</Text>
        <Pressable onPress={() => navigation.navigate("Alerts")}>
          <Text style={styles.link}>Tout voir</Text>
        </Pressable>
      </View>

      {alerts.length === 0 ? (
        <View style={styles.emptyCard}>
          <View style={styles.emptyIconWrap}>
            <IconGlyph name="bell" color={colors.indigo600} size={22} />
          </View>
          <Text style={styles.emptyTitle}>Rien à signaler</Text>
          <Text style={styles.emptyText}>
            Les notifications suspectes détectées apparaîtront ici avec leur analyse.
          </Text>
        </View>
      ) : (
        alerts.map((alert) => (
          <Pressable
            key={alert.id}
            style={({ pressed }) => [styles.alertCard, pressed && styles.alertCardPressed]}
            onPress={() =>
              navigation.navigate("AlertDetail", { alertId: alert.id })
            }
          >
            <AppLogo
              packageName={alert.packageName}
              fallbackIcon={fallbackIconForSource(alert.source)}
              size={44}
            />
            <View style={{ flex: 1 }}>
              <View style={styles.alertTitleRow}>
                <Text style={styles.alertSource}>{alert.source}</Text>
                <RiskBadge level={alert.level || "unknown"} />
              </View>
              <Text style={styles.alertPreview} numberOfLines={1}>
                {hidePreview
                  ? "Contenu masqué dans les paramètres de confidentialité"
                  : alert.preview}
              </Text>
              <Text style={styles.alertWhen}>
                {formatAlertWhen(alert.createdAt)}
                {alert.analyzed ? " · Analysé" : ""}
              </Text>
            </View>
            <IconGlyph name="chevron" color={colors.textMuted} size={18} />
          </Pressable>
        ))
      )}

      {/* Astuce du jour : le guide est une destination de premier plan, mais
          l'accueil doit aussi rappeler le reflexe utile au bon moment. Elle
          ferme l'ecran : les listes (acces rapide, alertes) restent
          groupees, et la carte n'ecrase jamais une alerte recente. */}
      <Pressable
        style={styles.tipCard}
        onPress={() =>
          navigation.navigate("GuideScenario", { scenarioId: tip.id })
        }
        accessibilityRole="button"
        accessibilityLabel={`Astuce du jour : ${tip.title}. ${tip.tagline}`}
      >
        <View style={styles.tipHead}>
          <Text style={styles.tipEyebrow}>Astuce du jour</Text>
          <IconGlyph name="chevron" color={colors.textMuted} size={20} />
        </View>
        <Text style={styles.tipTitle}>{tip.title}</Text>
        <Text style={styles.tipBody}>{tip.tagline}</Text>
      </Pressable>
    </Screen>
  );
}

const styles = StyleSheet.create({
  heroCard: {
    borderRadius: radii["2xl"],
    padding: 18,
    marginBottom: 20,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
  },
  heroOn: {
    backgroundColor: colors.blueSoft,
    borderColor: colors.blue200,
  },
  heroOff: {
    backgroundColor: colors.surface,
    borderColor: colors.border,
  },
  heroHeader: {
    flexDirection: "row",
    alignItems: "center",
  },
  heroTitle: {
    color: colors.textPrimary,
    fontSize: 18,
    fontWeight: "800",
    letterSpacing: -0.2,
  },
  heroSub: {
    color: colors.textSecondary,
    fontSize: 13,
    lineHeight: 19,
    marginTop: 4,
  },
  protectionMeta: {
    color: colors.blue800,
    fontSize: 12,
    fontWeight: "700",
    marginTop: 12,
  },
  topBar: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    marginBottom: 16,
  },
  statusCard: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    borderRadius: radii.lg,
    padding: 14,
    marginBottom: 12,
  },
  statusOn: { backgroundColor: colors.blueSoft },
  statusOff: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
  },
  statusDot: { width: 10, height: 10, borderRadius: 5 },
  statusTitle: { fontSize: 15, fontWeight: "700", color: colors.textPrimary },
  statusSub: { fontSize: 13, color: colors.textSecondary, marginTop: 2 },
  appRow: { flexDirection: "row", flexWrap: "wrap", gap: 6, marginTop: 10 },
  appChip: {
    flexDirection: "row",
    alignItems: "center",
    gap: 6,
    maxWidth: "46%",
    backgroundColor: colors.white,
    borderRadius: radii.pill,
    paddingVertical: 4,
    paddingHorizontal: 8,
  },
  appChipLabel: { fontSize: 12, fontWeight: "600", color: colors.textPrimary, flexShrink: 1 },
  moreChip: {
    minWidth: 36,
    height: 30,
    borderRadius: radii.pill,
    backgroundColor: colors.white,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 10,
  },
  moreChipLabel: { fontWeight: "700", color: colors.bluePrimary, fontSize: 13 },
  sheetBackdrop: {
    flex: 1,
    justifyContent: "flex-end",
    backgroundColor: "rgba(16, 24, 40, 0.45)",
  },
  sheet: {
    backgroundColor: colors.surface,
    borderTopLeftRadius: radii.xl,
    borderTopRightRadius: radii.xl,
    padding: 20,
    paddingBottom: 28,
    maxHeight: "70%",
  },
  sheetTitle: { fontSize: 18, fontWeight: "700", color: colors.textPrimary, marginBottom: 12 },
  sheetRow: { flexDirection: "row", alignItems: "center", gap: 12, paddingVertical: 8 },
  sheetName: { fontSize: 15, fontWeight: "600", color: colors.textPrimary },
  warnBanner: {
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    padding: 16,
    marginBottom: 16,
    borderWidth: 1,
    borderColor: colors.border,
  },
  warnTitle: { fontSize: 15, fontWeight: "700", color: colors.textPrimary },
  warnBody: {
    fontSize: 13,
    color: colors.textSecondary,
    marginTop: 6,
    lineHeight: 19,
  },
  captureCard: {
    borderRadius: radii["2xl"],
    padding: 18,
    marginBottom: 24,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    ...shadow.card,
  },
  captureHeader: {
    flexDirection: "row",
    justifyContent: "space-between",
    marginBottom: 14,
  },
  captureTitle: {
    fontSize: 17,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.2,
  },
  captureHint: {
    fontSize: 13,
    lineHeight: 18,
    color: colors.textTertiary,
    marginTop: 2,
  },
  captureInput: {
    minHeight: 96,
    maxHeight: 150,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radii.xl,
    padding: 14,
    fontSize: 15,
    lineHeight: 23,
    color: colors.textPrimary,
    backgroundColor: colors.slate50,
  },
  captureActions: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    marginTop: 10,
  },
  pasteBtn: {
    flexDirection: "row",
    alignItems: "center",
    gap: 8,
  },
  pasteLabel: {
    color: colors.indigo600,
    fontWeight: "700",
    fontSize: 13,
  },
  counter: { fontSize: 12, color: colors.textMuted },
  captureError: { color: colors.danger, marginTop: 10, fontSize: 13 },
  securityEntry: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    padding: 14,
    marginBottom: 22,
    ...shadow.soft,
  },
  securityEntryIcon: {
    width: 52,
    height: 52,
    borderRadius: radii.xl,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
  },
  securityEntryTitle: {
    fontSize: 15,
    fontWeight: "800",
    color: colors.textPrimary,
  },
  securityEntryBody: {
    fontSize: 13,
    lineHeight: 18,
    color: colors.textTertiary,
    marginTop: 3,
  },
  expandLink: { alignItems: "center", marginTop: 12 },
  sectionHeader: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginBottom: 12,
    marginTop: 4,
  },
  sectionTitleInline: {
    fontSize: 17,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.2,
  },
  sectionTitle: {
    fontSize: 17,
    fontWeight: "800",
    color: colors.textPrimary,
    marginBottom: 12,
    marginTop: 20,
    letterSpacing: -0.2,
  },
  link: { color: colors.indigo600, fontWeight: "700", fontSize: 13 },
  emptyCard: {
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    padding: 18,
    marginBottom: 8,
    backgroundColor: colors.surface,
    alignItems: "center",
    ...shadow.soft,
  },
  emptyIconWrap: {
    width: 48,
    height: 48,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
    marginBottom: 10,
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: "800",
    color: colors.textPrimary,
    marginBottom: 4,
  },
  emptyText: { color: colors.textTertiary, lineHeight: 20, textAlign: "center", paddingHorizontal: 8 },
  alertCard: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    padding: 14,
    marginBottom: 10,
    backgroundColor: colors.surface,
    ...shadow.soft,
  },
  alertCardPressed: {
    backgroundColor: colors.slate50,
  },
  alertTitleRow: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginBottom: 4,
  },
  alertSource: { fontWeight: "800", color: colors.textPrimary, letterSpacing: -0.1 },
  alertPreview: { color: colors.textTertiary, fontSize: 13 },
  alertWhen: { color: colors.textMuted, fontSize: 12, marginTop: 4 },
  quickRow: { flexDirection: "row", gap: 10 },
  tipCard: {
    backgroundColor: colors.indigo50,
    borderRadius: radii["2xl"],
    padding: 18,
    marginTop: 22,
    borderWidth: 1,
    borderColor: colors.indigo100,
  },
  tipHead: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    marginBottom: 6,
  },
  tipEyebrow: {
    fontSize: 11,
    fontWeight: "800",
    color: colors.indigo700,
    textTransform: "uppercase",
    letterSpacing: 0.6,
  },
  tipTitle: {
    fontSize: 16,
    fontWeight: "800",
    color: colors.textPrimary,
    marginBottom: 4,
    letterSpacing: -0.2,
  },
  tipBody: {
    fontSize: 13,
    color: colors.textTertiary,
    lineHeight: 20,
  },
  quickCard: {
    flex: 1,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    borderRadius: radii.xl,
    paddingVertical: 14,
    paddingHorizontal: 10,
    alignItems: "center",
    gap: 10,
    minHeight: 104,
    backgroundColor: colors.surface,
    ...shadow.soft,
  },
  quickCardPressed: {
    backgroundColor: colors.slate50,
  },
  quickIconWrap: {
    width: 48,
    height: 48,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
  },
  quickLabel: {
    fontSize: 12,
    fontWeight: "700",
    color: colors.textPrimary,
    textAlign: "center",
  },
  weeklyCard: {
    backgroundColor: colors.indigo50,
    borderRadius: radii.xl,
    padding: 14,
    marginBottom: 16,
    borderWidth: 1,
    borderColor: colors.indigo100,
  },
  weeklyHeader: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    marginBottom: 6,
  },
  weeklyIcon: {
    width: 32,
    height: 32,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.white,
  },
  weeklyTitle: {
    flex: 1,
    fontSize: 14,
    fontWeight: "800",
    color: colors.textPrimary,
  },
  weeklyBody: {
    fontSize: 13,
    color: colors.textTertiary,
    lineHeight: 19,
  },
});
