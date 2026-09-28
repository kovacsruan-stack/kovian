/**
 * Escapes one CSV field and neutralizes spreadsheet formula-like input.
 * Negative numeric values remain numeric when opened in spreadsheet software.
 */
export function escapeCsvCell(value) {
  const raw = String(value ?? '');
  const trimmed = raw.trimStart();
  const numericNegative = /^-\d+(?:[.,]\d+)?\s*$/.test(trimmed);
  const formulaLike = /^[=+@\t\r]/.test(trimmed) || (trimmed.startsWith('-') && !numericNegative);
  const safe = formulaLike ? "'" + raw : raw;
  return '"' + safe.replace(/"/g, '""') + '"';
}
