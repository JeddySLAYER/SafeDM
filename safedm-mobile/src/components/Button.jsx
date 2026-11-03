import React from "react";
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from "react-native";
import { colors, radii, shadow } from "../theme/tokens";

export default function Button({
  label,
  onPress,
  variant = "primary",
  disabled = false,
  loading = false,
  icon,
  style,
  accessibilityLabel,
  size = "md",
}) {
  const isPrimary = variant === "primary";
  const isOutline = variant === "outline";
  const isSoft = variant === "soft";
  const isGhost = variant === "ghost";
  const isDark = variant === "dark";
  const isSubtle = variant === "subtle";
  const sm = size === "sm";

  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel || label}
      disabled={disabled || loading}
      onPress={onPress}
      style={({ pressed }) => [
        styles.base,
        sm && styles.baseSm,
        isPrimary && styles.primary,
        isOutline && styles.outline,
        isSoft && styles.soft,
        isSubtle && styles.subtle,
        isDark && styles.dark,
        isGhost && styles.ghost,
        (disabled || loading) && styles.disabled,
        pressed && !disabled && !loading && styles.pressed,
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator
          color={
            isPrimary || isDark
              ? colors.white
              : isOutline || isSoft || isSubtle
                ? colors.indigo600
                : colors.textSecondary
          }
        />
      ) : (
        <View style={styles.row}>
          {icon}
          <Text
            style={[
              styles.label,
              sm && styles.labelSm,
              isPrimary && styles.labelOnPrimary,
              isOutline && styles.labelOutline,
              isSoft && styles.labelSoft,
              isSubtle && styles.labelSubtle,
              isDark && styles.labelOnPrimary,
              isGhost && styles.labelGhost,
            ]}
          >
            {label}
          </Text>
        </View>
      )}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  base: {
    minHeight: 52,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 22,
    flexDirection: "row",
  },
  baseSm: {
    minHeight: 42,
    paddingHorizontal: 16,
  },
  primary: {
    backgroundColor: colors.indigo600,
    ...shadow.card,
  },
  outline: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.indigo200,
  },
  soft: {
    backgroundColor: colors.indigo50,
  },
  subtle: {
    backgroundColor: colors.surfaceMuted,
  },
  dark: {
    backgroundColor: colors.slate900,
  },
  ghost: {
    backgroundColor: "transparent",
  },
  disabled: {
    opacity: 0.4,
  },
  pressed: {
    transform: [{ scale: 0.99 }],
    opacity: 0.95,
  },
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: 8,
  },
  label: {
    fontSize: 16,
    fontWeight: "700",
    letterSpacing: -0.1,
  },
  labelSm: {
    fontSize: 14,
    fontWeight: "700",
  },
  labelOnPrimary: {
    color: colors.white,
  },
  labelOutline: {
    color: colors.indigo700,
  },
  labelSoft: {
    color: colors.indigo700,
  },
  labelSubtle: {
    color: colors.slate700,
  },
  labelGhost: {
    color: colors.indigo700,
  },
});
