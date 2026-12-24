import React, { useEffect, useMemo, useState } from "react";
import { StyleSheet, Text, TextInput, View } from "react-native";
import Button from "../components/Button";
import Screen from "../components/Screen";
import ScreenHeader from "../components/ScreenHeader";
import { loadSecurityRules } from "../services/securityRules";
import { evaluateDnsHostname } from "../services/localDnsProtection";
import {
  getDnsProtectionStatus,
  requestDnsProtectionPermission,
  startDnsProtection,
  stopDnsProtection,
} from "../services/dnsProtectionNative";
import { colors, radii } from "../theme/tokens";

export default function DnsProtectionScreen({ navigation }) {
  const [value, setValue] = useState("");
  const [blocklists, setBlocklists] = useState({});
  const [rulesReady, setRulesReady] = useState(false);
  const [nativeStatus, setNativeStatus] = useState({ supported: false, active: false });
  const [nativeBusy, setNativeBusy] = useState(false);

  useEffect(() => {
    Promise.all([loadSecurityRules(), getDnsProtectionStatus()])
      .then(([rules, status]) => {
        setBlocklists(rules.blocklists || {});
        setNativeStatus(status);
      })
      .finally(() => setRulesReady(true));
  }, []);

  const result = useMemo(
    () => evaluateDnsHostname(value, blocklists),
    [value, blocklists],
  );
  const hasInput = Boolean(value.trim());
  const isBlocked = result.status === "BLOCK";
  const blockedDomains = Array.isArray(blocklists.dns) ? blocklists.dns : [];

  async function toggleNativeProtection() {
    setNativeBusy(true);
    try {
      if (nativeStatus.active) {
        await stopDnsProtection();
        setNativeStatus(await getDnsProtectionStatus());
        return;
      }
      const permitted = await requestDnsProtectionPermission();
      if (!permitted) return;
      await startDnsProtection(blockedDomains);
      setNativeStatus(await getDnsProtectionStatus());
    } finally {
      setNativeBusy(false);
    }
  }

  return (
    <Screen scroll>
      <ScreenHeader title="Protection DNS" onBack={() => navigation.goBack()} />
      <Text style={styles.intro}>
        Prototype local : vérifiez un domaine contre la liste distribuée par SafeDM,
        sans intercepter les requêtes du téléphone.
      </Text>
      <TextInput
        value={value}
        onChangeText={setValue}
        autoCapitalize="none"
        autoCorrect={false}
        keyboardType="url"
        placeholder="exemple.com"
        placeholderTextColor={colors.textMuted}
        style={styles.input}
        accessibilityLabel="Domaine à vérifier"
      />
      {hasInput ? (
        <View style={[styles.result, { backgroundColor: isBlocked ? colors.dangerSoft : colors.successSoft }]}>
          <Text style={[styles.title, { color: isBlocked ? colors.dangerText : colors.successText }]}>
            {isBlocked ? "Domaine bloqué dans le prototype" : "Aucune correspondance locale"}
          </Text>
          <Text style={styles.domain}>{result.hostname}</Text>
          {result.reasons.map((reason) => <Text style={styles.reason} key={reason}>• {reason}</Text>)}
        </View>
      ) : null}
      <Text style={styles.note}>
        {rulesReady
          ? "La liste locale est disponible. La protection globale reste désactivée."
          : "Chargement de la liste locale…"}
      </Text>
      <Button
        label={nativeStatus.active ? "Désactiver la protection système" : "Activer la protection système"}
        onPress={toggleNativeProtection}
        loading={nativeBusy}
        disabled={!rulesReady || !nativeStatus.supported}
        variant={nativeStatus.active ? "outline" : "primary"}
      />
      <Text style={styles.nativeStatus}>
        {!nativeStatus.supported
          ? "Protection système disponible uniquement dans le development build Android."
          : nativeStatus.active
            ? "Protection système active : le DNS est vérifié localement."
            : "Protection système inactive : aucune requête n'est interceptée."}
      </Text>
      <Button label="Effacer" variant="ghost" onPress={() => setValue("")} disabled={!hasInput} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  intro: { color: colors.textTertiary, fontSize: 15, lineHeight: 23, marginBottom: 16 },
  input: { minHeight: 52, borderWidth: 1, borderColor: colors.border, borderRadius: radii.md, paddingHorizontal: 14, fontSize: 15, color: colors.textPrimary, backgroundColor: colors.surface },
  result: { borderRadius: radii.lg, padding: 16, marginTop: 16 },
  title: { fontSize: 17, fontWeight: "800" },
  domain: { color: colors.textPrimary, fontSize: 14, fontWeight: "700", marginTop: 10 },
  reason: { color: colors.textSecondary, fontSize: 14, lineHeight: 21, marginTop: 8 },
  note: { color: colors.textMuted, fontSize: 12, lineHeight: 17, marginTop: 16, marginBottom: 8 },
  nativeStatus: { color: colors.textSecondary, fontSize: 13, lineHeight: 19, marginTop: 12, marginBottom: 8 },
});
