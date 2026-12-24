/** 0.824 → « 82.4% » ; valeur absente → « N/D ». */
export function formatRate(value) {
  if (value == null || Number.isNaN(Number(value))) return "N/D";
  return `${(Number(value) * 100).toFixed(1)}%`;
}
