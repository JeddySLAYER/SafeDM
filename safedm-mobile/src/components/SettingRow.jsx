import React from "react";
import { Pressable, StyleSheet, Switch, Text, View } from "react-native";
import AppLogo from "./AppLogo";
import { IconGlyph } from "./Icons";
import { colors, radii, shadow } from "../theme/tokens";

export default function SettingRow({
  icon,
  iconUri,
  packageName,
  title,
  subtitle,
  valueText,
  onPress,
  switchValue,
  onSwitchChange,
  showChevron = false,
  iconColor = colors.indigo600,
}) {
  const interactive = Boolean(onPress) && switchValue === undefined;

  const content = (
    <>
      <View style={styles.iconWrap}>
        <AppLogo
          uri={iconUri}
          packageName={packageName}
          fallbackIcon={icon || "bell"}
          size={22}
          tintColor={iconColor}
        />
      </View>
      <View style={styles.textCol}>
        <Text style={styles.title}>{title}</Text>
        {subtitle ? <Text style={styles.subtitle}>{subtitle}</Text> : null}
      </View>
      {valueText ? <Text style={styles.value}>{valueText}</Text> : null}
      {switchValue !== undefined ? (
        <Switch
          value={switchValue}
          onValueChange={onSwitchChange}
          accessibilityRole="switch"
          accessibilityLabel={title}
          accessibilityState={{ checked: switchValue }}
          trackColor={{ false: colors.slate200, true: colors.indigo300 }}
          thumbColor={switchValue ? colors.indigo600 : colors.white}
        />
      ) : null}
      {showChevron || interactive ? (
        <IconGlyph name="chevron" color={colors.textMuted} size={20} />
      ) : null}
    </>
  );

  if (interactive) {
    return (
      <Pressable
        style={({ pressed }) => [styles.row, pressed && styles.pressed]}
        onPress={onPress}
        accessibilityRole="button"
        accessibilityLabel={subtitle ? `${title}. ${subtitle}` : title}
      >
        {content}
      </Pressable>
    );
  }

  return <View style={styles.row}>{content}</View>;
}

const styles = StyleSheet.create({
  row: {
    flexDirection: "row",
    alignItems: "center",
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    borderWidth: 1,
    borderColor: colors.borderSubtle,
    paddingHorizontal: 16,
    paddingVertical: 14,
    gap: 14,
    marginBottom: 10,
    ...shadow.soft,
  },
  pressed: {
    backgroundColor: colors.slate50,
  },
  iconWrap: {
    width: 38,
    height: 38,
    borderRadius: radii.pill,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.indigo50,
  },
  textCol: {
    flex: 1,
  },
  title: {
    fontSize: 15,
    fontWeight: "700",
    color: colors.textPrimary,
    letterSpacing: -0.1,
  },
  subtitle: {
    fontSize: 13,
    color: colors.textTertiary,
    marginTop: 2,
    lineHeight: 18,
  },
  value: {
    fontSize: 13,
    color: colors.textTertiary,
    marginRight: 2,
  },
});
