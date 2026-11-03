/**
 * Design tokens — SafeDM mobile.
 * Refondus pour une identité distincte, sobre et professionnelle.
 */

export const colors = {
  // Brand
  indigo50: "#F4F6FF",
  indigo100: "#E6E9FF",
  indigo200: "#C7CFFF",
  indigo300: "#A5B0FF",
  indigo400: "#8B96FF",
  indigo500: "#6B7BFF",
  indigo600: "#5562E6",
  indigo700: "#454FCC",
  indigo800: "#383FA3",
  indigo900: "#2F347F",

  // Accent / cyan pour signaux techniques
  cyan50: "#F0FDFF",
  cyan100: "#CCFBFF",
  cyan500: "#06B6D4",
  cyan600: "#0891B2",

  // Slate neutre
  slate25: "#FCFCFD",
  slate50: "#F8FAFC",
  slate100: "#F1F5F9",
  slate200: "#E2E8F0",
  slate300: "#CBD5E1",
  slate400: "#94A3B8",
  slate500: "#64748B",
  slate600: "#475569",
  slate700: "#334155",
  slate800: "#1E293B",
  slate900: "#0F172A",

  // Core
  white: "#FFFFFF",
  black: "#000000",
  canvas: "#F8FAFC",
  surface: "#FFFFFF",
  surfaceElevated: "#FFFFFF",
  surfaceMuted: "#F1F5F9",
  border: "#E2E8F0",
  borderSubtle: "#F1F5F9",
  divider: "#E5E7EB",

  // Text
  textPrimary: "#0F172A",
  textSecondary: "#475569",
  textTertiary: "#64748B",
  textMuted: "#94A3B8",
  textInverse: "#FFFFFF",

  // States
  danger: "#DC2626",
  dangerSoft: "#FEF2F2",
  dangerBorder: "#FCA5A5",
  dangerText: "#991B1B",
  warning: "#F59E0B",
  warningSoft: "#FFFBEB",
  warningBorder: "#FCD34D",
  warningText: "#92400E",
  success: "#059669",
  successSoft: "#F0FDF4",
  successBorder: "#86EFAC",
  successText: "#065F46",
  info: "#2563EB",
  infoSoft: "#EFF6FF",

  // Legacy compat
  blue50: "#F4F6FF",
  blueSoft: "#F4F6FF",
  blue200: "#C7CFFF",
  bluePrimary: "#6B7BFF",
  blue600: "#5562E6",
  blue800: "#383FA3",

  // Pastilles de niveau de risque
  risk: {
    low: { fg: "#065F46", bg: "#F0FDF4" },
    medium: { fg: "#92400E", bg: "#FFFBEB" },
    high: { fg: "#991B1B", bg: "#FEF2F2" },
    unknown: { fg: "#475569", bg: "#F1F5F9" },
  },
};

/** Pastilles de teinte par niveau */
export const levelTint = {
  low: { bg: "#F0FDF4", fg: "#065F46", icon: "shield" },
  medium: { bg: "#FFFBEB", fg: "#92400E", icon: "warning" },
  high: { bg: "#FEF2F2", fg: "#991B1B", icon: "warning" },
  unknown: { bg: "#F1F5F9", fg: "#475569", icon: "clock" },
};

export const radii = {
  xs: 8,
  sm: 12,
  md: 16,
  lg: 20,
  xl: 28,
  "2xl": 32,
  pill: 999,
};

export const spacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  "2xl": 24,
  "3xl": 32,
  "4xl": 40,
  "5xl": 48,
};

export const shadow = {
  soft: {
    shadowColor: "#0F172A",
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.02,
    shadowRadius: 2,
    elevation: 1,
  },
  card: {
    shadowColor: "#0F172A",
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.04,
    shadowRadius: 12,
    elevation: 2,
  },
  elevated: {
    shadowColor: "#0F172A",
    shadowOffset: { width: 0, height: 10 },
    shadowOpacity: 0.06,
    shadowRadius: 20,
    elevation: 4,
  },
};

export const typography = {
  display: { fontSize: 32, fontWeight: "800", letterSpacing: -0.8, color: colors.textPrimary },
  brand: { fontSize: 24, fontWeight: "800", letterSpacing: -0.6, color: colors.textPrimary },
  h1: { fontSize: 28, fontWeight: "800", letterSpacing: -0.6, color: colors.textPrimary },
  h2: { fontSize: 22, fontWeight: "800", letterSpacing: -0.4, color: colors.textPrimary },
  h3: { fontSize: 18, fontWeight: "700", letterSpacing: -0.2, color: colors.textPrimary },
  title: { fontSize: 18, fontWeight: "700", color: colors.textPrimary, letterSpacing: -0.2 },
  subtitle: { fontSize: 15, fontWeight: "400", color: colors.textSecondary, lineHeight: 24 },
  section: { fontSize: 13, fontWeight: "700", color: colors.textTertiary, letterSpacing: 0.6, textTransform: "uppercase" },
  body: { fontSize: 15, fontWeight: "400", color: colors.textPrimary, lineHeight: 24 },
  bodySm: { fontSize: 14, fontWeight: "400", color: colors.textSecondary, lineHeight: 22 },
  label: { fontSize: 15, fontWeight: "600", color: colors.textPrimary },
  caption: { fontSize: 13, fontWeight: "400", color: colors.textTertiary, lineHeight: 20 },
  micro: { fontSize: 12, fontWeight: "500", color: colors.textTertiary },
};

/** Packages surveillés par le NotificationListener (Android). */
export const monitoredPackages = {
  WhatsApp: ["com.whatsapp", "com.whatsapp.w4b"],
  SMS: [
    "com.google.android.apps.messaging",
    "com.android.mms",
    "com.samsung.android.messaging",
  ],
  Email: ["com.google.android.gm", "com.microsoft.office.outlook"],
};
