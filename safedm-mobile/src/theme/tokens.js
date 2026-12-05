/**
 * Design tokens — SafeDM mobile.
 * Refondus pour une identité distincte, sobre et professionnelle.
 */

export const colors = {
  // SafeDM brand palette — shared with DESIGN.md and the dashboard.
  blueSignal: "#2F8AF2",
  blueSoft: "#F0F7FF",
  blue200: "#B8D7FA",
  blue600: "#1D6FD1",
  blue800: "#14549E",

  // Compatibility aliases kept for existing screens.
  indigo50: "#F0F7FF",
  indigo100: "#E3F0FE",
  indigo200: "#B8D7FA",
  indigo300: "#8FC0F7",
  indigo400: "#5FA3F4",
  indigo500: "#2F8AF2",
  indigo600: "#1D6FD1",
  indigo700: "#14549E",
  indigo800: "#10447F",
  indigo900: "#0D3868",

  // Legacy technical aliases now use the same SafeDM blue family.
  cyan50: "#F0F7FF",
  cyan100: "#E3F0FE",
  cyan500: "#2F8AF2",
  cyan600: "#1D6FD1",

  // Slate neutre
  slate25: "#FCFCFD",
  slate50: "#F8FAFC",
  slate100: "#EEF2F6",
  slate200: "#E4E7EC",
  slate300: "#D0D5DD",
  slate400: "#98A2B3",
  slate500: "#667085",
  slate600: "#475467",
  slate700: "#344054",
  slate800: "#1D2939",
  slate900: "#101828",

  // Core
  white: "#FFFFFF",
  black: "#000000",
  canvas: "#F2F4F7",
  surface: "#FFFFFF",
  surfaceElevated: "#FFFFFF",
  surfaceMuted: "#EEF2F6",
  border: "#E4E7EC",
  borderSubtle: "#F2F4F7",
  divider: "#E4E7EC",

  // Text
  textPrimary: "#101828",
  textSecondary: "#667085",
  textTertiary: "#667085",
  textMuted: "#98A2B3",
  textInverse: "#FFFFFF",

  // States
  danger: "#F04438",
  dangerSoft: "#FEF3F2",
  dangerBorder: "#FDA29B",
  dangerText: "#B42318",
  warning: "#F79009",
  warningSoft: "#FFFAEB",
  warningBorder: "#FEC84B",
  warningText: "#B54708",
  success: "#12B76A",
  successSoft: "#ECFDF3",
  successBorder: "#6CE9A6",
  successText: "#027A48",
  info: "#2F8AF2",
  infoSoft: "#F0F7FF",

  // Legacy compat
  blue50: "#F0F7FF",
  bluePrimary: "#2F8AF2",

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
