import React, { useEffect, useState } from "react";
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from "react-native";
import { CameraView, useCameraPermissions } from "expo-camera";
import Button from "../components/Button";
import { IconGlyph } from "../components/Icons";
import Screen from "../components/Screen";
import ScreenHeader from "../components/ScreenHeader";
import { classifyQrPayload, qrPayloadLabel } from "../services/qrPayload";
import { colors, radii } from "../theme/tokens";

export default function QrScannerScreen({ navigation }) {
  const [permission, requestPermission] = useCameraPermissions();
  const [scanned, setScanned] = useState(null);

  useEffect(() => {
    if (permission && !permission.granted && permission.canAskAgain) {
      requestPermission();
    }
  }, [permission, requestPermission]);

  function onBarcodeScanned({ data }) {
    if (scanned) return;
    const payload = classifyQrPayload(data);
    setScanned(payload);
    if (payload.type === "url") {
      navigation.navigate("UrlAnalysis", { url: payload.url });
    }
  }

  if (!permission) {
    return (
      <Screen contentStyle={styles.center}>
        <ActivityIndicator color={colors.bluePrimary} />
      </Screen>
    );
  }

  if (!permission.granted) {
    return (
      <Screen scroll>
        <ScreenHeader title="Scanner un QR code" onBack={() => navigation.goBack()} />
        <View style={styles.permissionCard}>
          <IconGlyph name="camera" color={colors.indigo600} size={28} />
          <Text style={styles.title}>Autoriser la caméra</Text>
          <Text style={styles.body}>
            SafeDM utilise la caméra uniquement pour lire le QR code visible devant vous.
            Rien n’est envoyé avant votre action.
          </Text>
          {permission.canAskAgain ? (
            <Button label="Autoriser la caméra" onPress={requestPermission} style={styles.button} />
          ) : (
            <Text style={styles.body}>
              L’accès caméra est refusé dans les réglages du téléphone.
            </Text>
          )}
        </View>
      </Screen>
    );
  }

  if (scanned && scanned.type !== "url") {
    return (
      <Screen scroll>
        <ScreenHeader title="QR code lu" onBack={() => navigation.goBack()} />
        <View style={styles.resultCard}>
          <Text style={styles.eyebrow}>{qrPayloadLabel(scanned.type)}</Text>
          <Text style={styles.title}>Aucune ouverture automatique</Text>
          <Text style={styles.body}>
            Ce contenu a été lu, mais SafeDM ne l’exécute pas automatiquement.
          </Text>
          <Text selectable style={styles.payload}>{scanned.value}</Text>
          <Button
            label="Scanner un autre QR code"
            variant="outline"
            onPress={() => setScanned(null)}
            style={styles.button}
          />
        </View>
      </Screen>
    );
  }

  return (
    <Screen>
      <ScreenHeader title="Scanner un QR code" onBack={() => navigation.goBack()} />
      <View style={styles.cameraFrame}>
        <CameraView
          style={StyleSheet.absoluteFill}
          facing="back"
          barcodeScannerSettings={{ barcodeTypes: ["qr"] }}
          onBarcodeScanned={scanned ? undefined : onBarcodeScanned}
        />
        <View style={styles.scanGuide} accessible accessibilityLabel="Zone de lecture du QR code" />
      </View>
      <Text style={styles.helper}>
        Placez le QR code dans le cadre. Le contenu sera vérifié avant toute action.
      </Text>
      <Pressable onPress={() => navigation.goBack()} style={styles.cancel} accessibilityRole="button">
        <Text style={styles.cancelText}>Annuler</Text>
      </Pressable>
    </Screen>
  );
}

const styles = StyleSheet.create({
  center: { alignItems: "center", justifyContent: "center" },
  cameraFrame: {
    height: 360,
    overflow: "hidden",
    borderRadius: radii.xl,
    backgroundColor: colors.slate900,
    position: "relative",
  },
  scanGuide: {
    position: "absolute",
    top: "22%",
    left: "12%",
    right: "12%",
    height: 200,
    borderWidth: 2,
    borderColor: colors.white,
    borderRadius: radii.lg,
  },
  helper: { textAlign: "center", color: colors.textTertiary, fontSize: 14, lineHeight: 21, marginTop: 16 },
  cancel: { alignItems: "center", paddingVertical: 16 },
  cancelText: { color: colors.indigo600, fontWeight: "700" },
  permissionCard: { backgroundColor: colors.surface, borderRadius: radii.lg, padding: 20, borderWidth: 1, borderColor: colors.border },
  resultCard: { backgroundColor: colors.surface, borderRadius: radii.lg, padding: 20, borderWidth: 1, borderColor: colors.border },
  eyebrow: { color: colors.indigo600, fontSize: 12, fontWeight: "800", textTransform: "uppercase", letterSpacing: 0.6 },
  title: { color: colors.textPrimary, fontSize: 18, fontWeight: "800", marginTop: 10 },
  body: { color: colors.textTertiary, fontSize: 14, lineHeight: 21, marginTop: 10 },
  payload: { color: colors.textPrimary, fontSize: 14, lineHeight: 21, marginTop: 16 },
  button: { marginTop: 18 },
});
