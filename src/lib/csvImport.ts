/**
 * Utility for parsing, validating, and generating CSV files for customer/student import.
 * Supports comma and semicolon delimiters, quoted cells with delimiters, UTF-8 BOM,
 * formula injection prevention, and automatic column header recognition in Portuguese and English.
 */

export type CustomerCsvRow = {
  fullName: string;
  email?: string;
  phone?: string;
  status?: "ACTIVE" | "ARCHIVED" | "LEAD";
  notes?: string;
  rawLineNumber: number;
};

export type CsvFieldKey = "fullName" | "email" | "phone" | "status" | "notes";

export type ColumnMapping = {
  [key in CsvFieldKey]?: number; // index of the column
};

export type RowValidationError = {
  rowNumber: number;
  field: string;
  value: string;
  message: string;
};

export type ParsedCsvPreview = {
  headers: string[];
  rows: string[][];
  detectedDelimiter: string;
  totalLines: number;
  emptyLinesCount: number;
};

export type ValidatedImportRow = {
  rowNumber: number;
  fullName: string;
  email: string;
  phone: string;
  status: "ACTIVE" | "ARCHIVED" | "LEAD";
  notes: string;
  isValid: boolean;
  isDuplicateInFile: boolean;
  isDuplicateInExisting: boolean;
  errors: string[];
};

export type ImportAnalysis = {
  totalRows: number;
  validRows: ValidatedImportRow[];
  invalidCount: number;
  duplicateCount: number;
  readyToImportCount: number;
};

/**
 * Strips UTF-8 BOM if present.
 */
export function stripBom(text: string): string {
  if (text.charCodeAt(0) === 0xfeff) {
    return text.slice(1);
  }
  return text;
}

/**
 * Auto-detects delimiter (semicolon, comma, or tab) by analyzing the header line.
 */
export function detectDelimiter(csvText: string): string {
  const clean = stripBom(csvText);
  const firstLine = clean.split(/\r\n|\n|\r/)[0] || "";

  // Count outside quotes
  let semicolons = 0;
  let commas = 0;
  let tabs = 0;
  let inQuotes = false;

  for (let i = 0; i < firstLine.length; i++) {
    const char = firstLine[i];
    if (char === '"') {
      inQuotes = !inQuotes;
    } else if (!inQuotes) {
      if (char === ";") semicolons++;
      else if (char === ",") commas++;
      else if (char === "\t") tabs++;
    }
  }

  if (tabs > semicolons && tabs > commas) return "\t";
  return semicolons >= commas && semicolons > 0 ? ";" : ",";
}

/**
 * Standard RFC 4180 CSV parser supporting custom delimiter, multiline quoted fields,
 * escaped quotes (""), and trailing newlines.
 */
export function parseCsvText(text: string, customDelimiter?: string): string[][] {
  const clean = stripBom(text);
  const delimiter = customDelimiter || detectDelimiter(clean);
  const rows: string[][] = [];

  let currentRow: string[] = [];
  let currentCell = "";
  let inQuotes = false;
  let i = 0;

  while (i < clean.length) {
    const char = clean[i];
    const nextChar = clean[i + 1];

    if (char === '"') {
      if (inQuotes && nextChar === '"') {
        currentCell += '"';
        i += 2;
        continue;
      }
      inQuotes = !inQuotes;
      i++;
      continue;
    }

    if (!inQuotes && char === delimiter) {
      currentRow.push(currentCell.trim());
      currentCell = "";
      i++;
      continue;
    }

    if (!inQuotes && (char === "\r" || char === "\n")) {
      if (char === "\r" && nextChar === "\n") {
        i++;
      }
      currentRow.push(currentCell.trim());
      currentCell = "";
      // Only push non-empty rows or rows with at least one non-empty cell
      if (currentRow.some(c => c.length > 0)) {
        rows.push(currentRow);
      }
      currentRow = [];
      i++;
      continue;
    }

    currentCell += char;
    i++;
  }

  if (currentCell.length > 0 || currentRow.length > 0) {
    currentRow.push(currentCell.trim());
    if (currentRow.some(c => c.length > 0)) {
      rows.push(currentRow);
    }
  }

  return rows;
}

/**
 * Guesses column mapping based on standard Portuguese and English headers.
 */
export function autoDetectColumnMapping(headers: string[]): ColumnMapping {
  const mapping: ColumnMapping = {};

  const cleanHeaders = headers.map(h =>
    h
      .toLowerCase()
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/[^a-z0-9]/g, "")
  );

  cleanHeaders.forEach((h, idx) => {
    if (mapping.fullName === undefined && (
      h.includes("nome") ||
      h.includes("aluno") ||
      h.includes("aluna") ||
      h.includes("cliente") ||
      h.includes("fullname") ||
      h === "name"
    )) {
      mapping.fullName = idx;
    } else if (mapping.email === undefined && (
      h.includes("email") ||
      h.includes("mail")
    )) {
      mapping.email = idx;
    } else if (mapping.phone === undefined && (
      h.includes("telefone") ||
      h.includes("celular") ||
      h.includes("whatsapp") ||
      h.includes("contato") ||
      h.includes("phone") ||
      h.includes("tel") ||
      h.includes("mobile")
    )) {
      mapping.phone = idx;
    } else if (mapping.status === undefined && (
      h.includes("status") ||
      h.includes("situacao") ||
      h.includes("estado")
    )) {
      mapping.status = idx;
    } else if (mapping.notes === undefined && (
      h.includes("obs") ||
      h.includes("observac") ||
      h.includes("nota") ||
      h.includes("comentario") ||
      h.includes("notes")
    )) {
      mapping.notes = idx;
    }
  });

  return mapping;
}

/**
 * Validates a single email address.
 */
export function isValidEmail(email: string): boolean {
  if (!email) return true; // Optional unless required
  const regex = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
  return regex.test(email) && email.length <= 320;
}

/**
 * Cleans and normalizes phone number (digits only, or standard + prefix).
 */
export function normalizePhone(phone: string): string {
  if (!phone) return "";
  const cleaned = phone.replace(/[^\d+]/g, "").trim();
  return cleaned;
}

/**
 * Normalizes email for case-insensitive duplicate matching.
 */
export function normalizeEmail(email: string): string {
  return (email || "").trim().toLowerCase();
}

/**
 * Normalizes status text to ACTIVE, ARCHIVED, or LEAD.
 */
export function normalizeStatus(rawStatus?: string): "ACTIVE" | "ARCHIVED" | "LEAD" {
  if (!rawStatus) return "ACTIVE";
  const s = rawStatus.trim().toUpperCase();
  if (s === "ATIVO" || s === "ACTIVE" || s === "SIM") return "ACTIVE";
  if (s === "ARQUIVADO" || s === "ARCHIVED" || s === "INATIVO" || s === "INACTIVE") return "ARCHIVED";
  if (s === "LEAD" || s === "PROSPECT" || s === "INTERESSADO") return "LEAD";
  return "ACTIVE";
}

/**
 * Validates parsed CSV rows against mapping and existing database/demo customers.
 */
export function validateImportRows(
  dataRows: string[][],
  mapping: ColumnMapping,
  existingCustomers: Array<{ fullName: string; email?: string | null; phone?: string | null }> = []
): ImportAnalysis {
  const validRows: ValidatedImportRow[] = [];
  const seenEmails = new Set<string>();
  const seenPhones = new Set<string>();
  const seenNames = new Set<string>();

  const existingEmailSet = new Set(
    existingCustomers.map(c => normalizeEmail(c.email || "")).filter(Boolean)
  );
  const existingPhoneSet = new Set(
    existingCustomers.map(c => normalizePhone(c.phone || "")).filter(Boolean)
  );
  const existingNameSet = new Set(
    existingCustomers.map(c => c.fullName.trim().toLocaleLowerCase("pt-BR"))
  );

  let invalidCount = 0;
  let duplicateCount = 0;

  dataRows.forEach((row, index) => {
    const rowNumber = index + 2; // +1 for 0-index, +1 for header line
    const fullName = mapping.fullName !== undefined ? (row[mapping.fullName] || "").trim() : "";
    const email = mapping.email !== undefined ? (row[mapping.email] || "").trim() : "";
    const phone = mapping.phone !== undefined ? (row[mapping.phone] || "").trim() : "";
    const statusRaw = mapping.status !== undefined ? (row[mapping.status] || "").trim() : "";
    const notes = mapping.notes !== undefined ? (row[mapping.notes] || "").trim() : "";

    const errors: string[] = [];

    // Validation 1: Full name is mandatory
    if (!fullName) {
      errors.push("Nome completo é obrigatório");
    } else if (fullName.length < 2) {
      errors.push("Nome deve ter pelo menos 2 caracteres");
    } else if (fullName.length > 120) {
      errors.push("Nome excede o limite de 120 caracteres");
    }

    // Validation 2: Email format if provided
    if (email && !isValidEmail(email)) {
      errors.push("Formato de e-mail inválido ou excede 320 caracteres");
    }

    // Validation 3: Phone format if provided
    const cleanPhone = normalizePhone(phone);
    if (phone && cleanPhone.replace(/\D/g, "").length < 8) {
      errors.push("Telefone inválido (mínimo 8 dígitos)");
    } else if (phone && cleanPhone.length > 40) {
      errors.push("Telefone excede o limite de 40 caracteres");
    }
    if (notes.length > 1000) {
      errors.push("Observações excedem o limite de 1.000 caracteres");
    }

    // Check email and phone independently: one matching field is enough to identify a duplicate.
    let isDuplicateInFile = false;
    const normEmail = normalizeEmail(email);
    if (normEmail) {
      if (seenEmails.has(normEmail)) {
        isDuplicateInFile = true;
        errors.push("E-mail duplicado dentro do próprio arquivo");
      } else {
        seenEmails.add(normEmail);
      }
    }
    if (cleanPhone) {
      if (seenPhones.has(cleanPhone)) {
        isDuplicateInFile = true;
        errors.push("Telefone duplicado dentro do próprio arquivo");
      } else {
        seenPhones.add(cleanPhone);
      }
    }
    if (fullName) {
      const normalizedName = fullName.trim().toLocaleLowerCase("pt-BR");
      if (seenNames.has(normalizedName)) {
        isDuplicateInFile = true;
        errors.push("Nome duplicado no arquivo");
      } else {
        seenNames.add(normalizedName);
      }
    }

    // Compare each available contact field against existing records independently.
    let isDuplicateInExisting = false;
    if (normEmail && existingEmailSet.has(normEmail)) {
      isDuplicateInExisting = true;
      errors.push("E-mail já cadastrado na empresa");
    }
    if (cleanPhone && existingPhoneSet.has(cleanPhone)) {
      isDuplicateInExisting = true;
      errors.push("Telefone já cadastrado na empresa");
    }
    if (fullName && existingNameSet.has(fullName.trim().toLocaleLowerCase("pt-BR"))) {
      isDuplicateInExisting = true;
      errors.push("Cliente com este nome já existe na empresa");
    }

    const isValid = errors.length === 0;
    if (!isValid) invalidCount++;
    if (isDuplicateInFile || isDuplicateInExisting) duplicateCount++;

    validRows.push({
      rowNumber,
      fullName,
      email,
      phone: cleanPhone || phone,
      status: normalizeStatus(statusRaw),
      notes,
      isValid,
      isDuplicateInFile,
      isDuplicateInExisting,
      errors,
    });
  });

  const readyToImportCount = validRows.filter(r => r.isValid).length;

  return {
    totalRows: dataRows.length,
    validRows,
    invalidCount,
    duplicateCount,
    readyToImportCount,
  };
}

/**
 * Escapes a cell for CSV export to protect against formula injection and delimiters.
 * If text starts with =, +, -, @, or tab/return, prepends a single quote.
 */
export function escapeCsvCell(value: unknown): string {
  if (value === null || value === undefined) return '""';
  const str = String(value);
  // Protection against spreadsheet formula injection
  const formulaRegex = /^[\s\u0000-\u0020]*[=+\-@]/;
  const safeStr = formulaRegex.test(str) ? `'${str}` : str;
  return `"${safeStr.replace(/"/g, '""')}"`;
}

/**
 * Generates the sample/template CSV for user download.
 * Uses semicolon delimiter by default (standard for Excel in PT/BR/EU).
 */
export function generateSampleCsv(delimiter = ";"): string {
  const headers = ["Nome Completo", "E-mail", "Telefone", "Status", "Observações"];
  const rows = [
    ["João Carlos da Silva", "joao.silva@exemplo.com", "(31) 98765-4321", "Ativo", "Turma Funcional - manhã"],
    ["Maria Conceição Santos", "maria.santos@exemplo.com", "(38) 99887-1122", "Ativo", "Turma Funcional - noite"],
    ["Ana Beatriz Ferreira", "ana.ferreira@exemplo.com", "(38) 97654-3210", "Lead", "Interesse no Funcional Kids"],
    ["Carlos Eduardo Lima", "carlos.lima@exemplo.com", "(38) 98822-3344", "Ativo", "Personal Trainer"],
  ];

  const headerLine = headers.map(escapeCsvCell).join(delimiter);
  const dataLines = rows.map(r => r.map(escapeCsvCell).join(delimiter)).join("\r\n");

  // Include UTF-8 BOM so Excel opens it with accents correctly
  return `\uFEFF${headerLine}\r\n${dataLines}\r\n`;
}

/**
 * Generates a rejected rows CSV report with line numbers and reasons.
 */
export function generateRejectionReport(rows: ValidatedImportRow[], delimiter = ";"): string {
  const headers = ["Linha", "Nome", "E-mail", "Telefone", "Motivo da Rejeição"];
  const rejected = rows.filter(r => !r.isValid);

  const lines = rejected.map(r => [
    String(r.rowNumber),
    r.fullName,
    r.email,
    r.phone,
    r.errors.join("; "),
  ]);

  const headerLine = headers.map(escapeCsvCell).join(delimiter);
  const dataLines = lines.map(r => r.map(escapeCsvCell).join(delimiter)).join("\r\n");

  return `\uFEFF${headerLine}\r\n${dataLines}\r\n`;
}

/**
 * Triggers a client-side file download for CSV content.
 */
export function downloadCsvFile(content: string, filename: string): void {
  const blob = new Blob([content], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.setAttribute("href", url);
  link.setAttribute("download", filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
