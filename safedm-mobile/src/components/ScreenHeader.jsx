import React from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { IconGlyph } from "./Icons";
import { colors, radii, shadow } from "../theme/tokens";

export default function ScreenHeader({ title, subtitle, onBack, rightAction }) {
  return (
    <View style={styles.row}>
      {onBack ? (
        <Pressable onPress={onBack} hitSlop={12} style={styles.actionBtn}>
          <IconGlyph name="back" color={colors.textPrimary} size={24} />
        </Pressable>
      ) : (
        <View style={styles.actionSpacer} />
      )}
      <View style={styles.centerCol}>
        <Text style={styles.title} numberOfLines={1}>
          {title}
        </Text>
        {subtitle ? (
          <Text style={styles.subtitle} numberOfLines={1}>
            {subtitle}
          </Text>
        ) : null}
      </View>
      {rightAction ? (
        <View style={styles.actionBtn}>{rightAction}</View>
      ) : (
        <View style={styles.actionSpacer} />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: "row",
    alignItems: "center",
    marginBottom: 18,
    minHeight: 48,
    gap: 8,
  },
  actionBtn: {
    width: 44,
    height: 44,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    ...shadow.soft,
  },
  actionSpacer: {
    width: 44,
  },
  centerCol: {
    flex: 1,
    alignItems: "center",
  },
  title: {
    fontSize: 17,
    fontWeight: "800",
    color: colors.textPrimary,
    letterSpacing: -0.3,
  },
  subtitle: {
    fontSize: 12,
    color: colors.textTertiary,
    marginTop: 1,
  },
});
