import { useEffect, useState, useRef, type ChangeEvent } from "react";
import {
  FileSpreadsheet,
  Upload,
  Download,
  AlertTriangle,
  CheckCircle2,
  XCircle,
  ArrowRight,
  ArrowLeft,
  X,
  FileCheck,
  ShieldCheck,
  RotateCcw,
} from "lucide-react";
import { useKovianLanguage } from "../lib/i18n";
import {
  parseCsvText,
  detectDelimiter,
  autoDetectColumnMapping,
  validateImportRows,
  generateSampleCsv,
  generateRejectionReport,
  downloadCsvFile,
  type ColumnMapping,
  type ImportAnalysis,
  type CustomerCsvRow,
} from "../lib/csvImport";
import { importCustomersFromCsv, type Customer, type ApiClientOptions } from "../lib/api";

type CsvImportModalProps = {
  isOpen: boolean;
  onClose: () => void;
  tenantSlug?: string;
  apiOptions?: ApiClientOptions;
  isDemo?: boolean;
  existingCustomers: Array<{ fullName: string; email?: string | null; phone?: string | null }>;
  onSuccess: (importedCount: number, newCustomers?: any[]) => void;
};

type Step = 1 | 2 | 3 | 4;

export function CsvImportModal({
  isOpen,
  onClose,
  tenantSlug,
  apiOptions,
  isDemo = false,
  existingCustomers = [],
  onSuccess,
}: CsvImportModalProps) {
  const { t } = useKovianLanguage();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const activeReaderRef = useRef<FileReader | null>(null);
  const fileReadGenerationRef = useRef(0);

  const [step, setStep] = useState<Step>(1);
  const [file, setFile] = useState<File | null>(null);
  const [csvRawText, setCsvRawText] = useState<string>("");
  const [delimiter, setDelimiter] = useState<string>(";");
  const [headers, setHeaders] = useState<string[]>([]);
  const [rawRows, setRawRows] = useState<string[][]>([]);
  const [mapping, setMapping] = useState<ColumnMapping>({});
  const [analysis, setAnalysis] = useState<ImportAnalysis | null>(null);
  const [ignoreDuplicates, setIgnoreDuplicates] = useState(true);

  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState("");
  const [completedSummary, setCompletedSummary] = useState<{
    imported: number;
    duplicates: number;
    rejected: number;
  } | null>(null);

  useEffect(() => {
    if (isOpen) return;
    fileReadGenerationRef.current += 1;
    activeReaderRef.current?.abort();
    activeReaderRef.current = null;
  }, [isOpen]);

  useEffect(() => () => {
    fileReadGenerationRef.current += 1;
    activeReaderRef.current?.abort();
  }, []);

  if (!isOpen) return null;

  // STEP 1: Handle File Selection
  const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
    setErrorMsg("");
    const selected = e.target.files?.[0];
    if (!selected) return;
    e.target.value = "";

    activeReaderRef.current?.abort();
    const generation = ++fileReadGenerationRef.current;
    activeReaderRef.current = null;
    setFile(null);
    setCsvRawText("");
    setHeaders([]);
    setRawRows([]);
    setMapping({});
    setAnalysis(null);
    setStep(1);

    if (!selected.name.toLowerCase().endsWith(".csv")) {
      setErrorMsg(t("Por favor, selecione um arquivo no formato CSV (.csv).", "Please select a CSV format file (.csv)."));
      return;
    }

    if (selected.size > 2 * 1024 * 1024) {
      setErrorMsg(t("O arquivo excede o limite máximo permitido de 2 MB.", "The file exceeds the maximum allowed size of 2 MB."));
      return;
    }

    setFile(selected);
    const reader = new FileReader();
    activeReaderRef.current = reader;
    reader.onload = (event) => {
      if (generation !== fileReadGenerationRef.current) return;
      activeReaderRef.current = null;
      const content = (event.target?.result as string) || "";
      setCsvRawText(content);

      const detected = detectDelimiter(content);
      setDelimiter(detected);

      const parsed = parseCsvText(content, detected);
      if (parsed.length < 2) {
        setErrorMsg(t("O arquivo CSV deve conter um cabeçalho e pelo menos uma linha de dados.", "The CSV file must contain a header and at least one data row."));
        return;
      }

      if (parsed.length > 1001) {
        setErrorMsg(t("O arquivo contém mais de 1000 linhas. Por favor, divida o arquivo em lotes menores.", "The file contains more than 1000 rows. Please split it into smaller batches."));
        return;
      }

      const fileHeaders = parsed[0];
      const dataRows = parsed.slice(1);

      setHeaders(fileHeaders);
      setRawRows(dataRows);

      const detectedMapping = autoDetectColumnMapping(fileHeaders);
      setMapping(detectedMapping);
    };

    reader.onerror = () => {
      if (generation !== fileReadGenerationRef.current) return;
      activeReaderRef.current = null;
      setErrorMsg(t("Não foi possível ler o arquivo selecionado.", "Could not read the selected file."));
    };

    reader.readAsText(selected, "UTF-8");
  };

  const handleDownloadSample = () => {
    const sample = generateSampleCsv(delimiter);
    downloadCsvFile(sample, "kovian-modelo-alunos-clientes.csv");
  };

  const goToStep2 = () => {
    if (!file || rawRows.length === 0) {
      setErrorMsg(t("Selecione um arquivo CSV válido antes de avançar.", "Select a valid CSV file before proceeding."));
      return;
    }
    setErrorMsg("");
    setStep(2);
  };

  // STEP 2: Column Mapping
  const handleMappingChange = (field: keyof ColumnMapping, columnIndex: number | "") => {
    setMapping((prev) => {
      const updated = { ...prev };
      if (columnIndex === "") {
        delete updated[field];
      } else {
        updated[field] = columnIndex;
      }
      return updated;
    });
  };

  const goToStep3 = () => {
    if (mapping.fullName === undefined) {
      setErrorMsg(t("A coluna 'Nome completo' é obrigatória. Por favor, associe uma coluna da planilha.", "The 'Full name' column is required. Please map a column from your sheet."));
      return;
    }

    setErrorMsg("");
    // Validate rows
    const validationResult = validateImportRows(rawRows, mapping, existingCustomers);
    setAnalysis(validationResult);
    setStep(3);
  };

  // STEP 3: Download Rejection Report
  const handleDownloadErrorReport = () => {
    if (!analysis) return;
    const report = generateRejectionReport(analysis.validRows, delimiter);
    downloadCsvFile(report, "kovian-erros-importacao.csv");
  };

  // STEP 4: Confirm and Execute Import
  const handleExecuteImport = async () => {
    if (!analysis) return;
    setLoading(true);
    setErrorMsg("");

    // Filter candidate rows based on ignoreDuplicates setting
    const candidateRows = analysis.validRows.filter((r) => {
      if (!r.isValid) return false;
      if (r.isDuplicateInFile || r.isDuplicateInExisting) {
        return false; // Skip duplicate if ignoreDuplicates is true
      }
      return true;
    });

    const itemsToImport = candidateRows.map((r) => ({
      fullName: r.fullName,
      email: r.email || null,
      phone: r.phone || null,
      status: r.status,
      notes: r.notes || null,
    }));

    if (isDemo) {
      // Demo mode: persist to local state
      try {
        const demoCustomers = itemsToImport.map((item, idx) => ({
          id: Date.now() + idx,
          name: item.fullName,
          email: item.email || "aluno@demo.local",
          phone: item.phone || "(11) 90000-0000",
          status: item.status === "ACTIVE" ? "Ativo" : "Arquivado",
          notes: item.notes || "",
        }));

        setCompletedSummary({
          imported: demoCustomers.length,
          duplicates: analysis.duplicateCount,
          rejected: analysis.invalidCount,
        });

        onSuccess(demoCustomers.length, demoCustomers);
        setStep(4);
      } catch (err) {
        setErrorMsg(t("Erro ao salvar registros na demonstração.", "Error saving records to demo."));
      } finally {
        setLoading(false);
      }
      return;
    }

    // Real API mode
    if (!tenantSlug || !apiOptions) {
      setErrorMsg(t("Configuração do workspace ausente para importação.", "Workspace configuration missing for import."));
      setLoading(false);
      return;
    }

    try {
      const result = await importCustomersFromCsv(
        tenantSlug,
        itemsToImport,
        ignoreDuplicates,
        apiOptions
      );

      setCompletedSummary({
        imported: result.importedCount,
        duplicates: result.duplicateCount,
        rejected: result.rejectedCount,
      });

      onSuccess(result.importedCount, result.importedCustomers);
      setStep(4);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : t("Falha ao comunicar com o servidor durante a importação.", "Failed to communicate with server during import.")
      );
    } finally {
      setLoading(false);
    }
  };

  const handleReset = () => {
    setStep(1);
    setFile(null);
    setCsvRawText("");
    setHeaders([]);
    setRawRows([]);
    setMapping({});
    setAnalysis(null);
    setCompletedSummary(null);
    setErrorMsg("");
    if (fileInputRef.current) fileInputRef.current.value = "";
  };

  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <section
        className="modal-card csv-import-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="csv-import-title"
        style={{ maxWidth: "800px", width: "95vw", maxHeight: "90vh", display: "flex", flexDirection: "column" }}
      >
        {/* Header */}
        <header className="modal-header" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", borderBottom: "1px solid #eef2f6", paddingBottom: "14px" }}>
          <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
            <span style={{ display: "grid", placeItems: "center", width: "36px", height: "36px", borderRadius: "10px", background: "#E6FBF4", color: "#008F78" }}>
              <FileSpreadsheet size={20} />
            </span>
            <div>
              <h2 id="csv-import-title" style={{ margin: 0, fontSize: "17px", fontWeight: "800", color: "#0f172a" }}>
                {t("Importar clientes por planilha", "Import customers from a spreadsheet")}
              </h2>
              <span style={{ fontSize: "12px", color: isDemo ? "#b45309" : "#64748b" }}>
                {isDemo
                  ? t("Demonstração: os dados ficam neste navegador.", "Demo: data stays in this browser.")
                  : t("Os registros serão salvos na sua empresa.", "Records will be saved to your workspace.")}
              </span>
            </div>
          </div>
          <button className="icon-button" aria-label={t("Fechar", "Close")} onClick={onClose}>
            <X size={18} />
          </button>
        </header>

        {/* Stepper Wizard Progress */}
        <div style={{ display: "flex", alignItems: "center", gap: "8px", padding: "12px 0", borderBottom: "1px solid #f1f5f9", fontSize: "12px", fontWeight: 700, color: "#64748b" }}>
          <span style={{ color: step >= 1 ? "#008F78" : "inherit" }}>1. {t("Arquivo e Modelo", "File & Template")}</span>
          <span>&rsaquo;</span>
          <span style={{ color: step >= 2 ? "#008F78" : "inherit" }}>2. {t("Mapear Colunas", "Map Columns")}</span>
          <span>&rsaquo;</span>
          <span style={{ color: step >= 3 ? "#008F78" : "inherit" }}>3. {t("Prévia e Validação", "Preview & Validate")}</span>
          <span>&rsaquo;</span>
          <span style={{ color: step >= 4 ? "#008F78" : "inherit" }}>4. {t("Conclusão", "Completion")}</span>
        </div>

        {/* Error Alert */}
        {errorMsg && (
          <div style={{ padding: "10px 14px", margin: "12px 0 0", borderRadius: "8px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", fontSize: "13px", display: "flex", alignItems: "center", gap: "8px" }} role="alert">
            <AlertTriangle size={16} style={{ flexShrink: 0 }} />
            <span>{errorMsg}</span>
          </div>
        )}

        {/* Modal Body / Scrollable Content */}
        <div style={{ flex: 1, overflowY: "auto", padding: "16px 0" }}>
          {/* ETAPA 1 */}
          {step === 1 && (
            <div style={{ display: "grid", gap: "20px" }}>
              <div style={{ background: "#f8fafc", border: "1px solid #e2e8f0", borderRadius: "12px", padding: "16px", display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: "12px" }}>
                <div>
                  <strong style={{ display: "block", fontSize: "14px", color: "#1e293b", marginBottom: "4px" }}>
                    {t("Precisa do modelo padrão?", "Need the standard template?")}
                  </strong>
                  <p style={{ margin: 0, fontSize: "12px", color: "#64748b" }}>
                    {t("Baixe nossa planilha de exemplo com as colunas já formatadas em UTF-8 com suporte a acentos.", "Download our example sheet with preformatted columns in UTF-8 supporting accents.")}
                  </p>
                </div>
                <button
                  type="button"
                  className="secondary-button"
                  onClick={handleDownloadSample}
                  style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
                >
                  <Download size={15} />
                  <span>{t("Baixar modelo CSV", "Download CSV template")}</span>
                </button>
              </div>

              {/* Upload Drop Zone */}
              <div
                onClick={() => fileInputRef.current?.click()}
                style={{
                  border: "2px dashed #cbd5e1",
                  borderRadius: "14px",
                  padding: "36px 20px",
                  textAlign: "center",
                  background: file ? "#f0fdf4" : "#ffffff",
                  cursor: "pointer",
                  transition: "all 0.15s ease",
                }}
              >
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".csv,text/csv"
                  onChange={handleFileChange}
                  style={{ display: "none" }}
                />
                <span style={{ display: "grid", placeItems: "center", width: "48px", height: "48px", margin: "0 auto 12px", borderRadius: "50%", background: file ? "#dcfce7" : "#E6FBF4", color: "#008F78" }}>
                  <Upload size={22} />
                </span>
                {file ? (
                  <div>
                    <strong style={{ display: "block", color: "#166534", fontSize: "15px" }}>{file.name}</strong>
                    <span style={{ fontSize: "12px", color: "#15803d" }}>
                      {(file.size / 1024).toFixed(1)} KB · {rawRows.length} {t("linhas de dados identificadas", "data rows detected")}
                    </span>
                  </div>
                ) : (
                  <div>
                    <strong style={{ display: "block", color: "#334155", fontSize: "14px", marginBottom: "4px" }}>
                      {t("Clique aqui ou arraste seu arquivo CSV", "Click here or drag your CSV file")}
                    </strong>
                    <span style={{ fontSize: "12px", color: "#64748b" }}>
                      {t("Formatos aceitos: CSV separado por vírgula (,) ou ponto e vírgula (;). Máximo 2 MB e 1000 linhas.", "Accepted formats: Comma (,) or semicolon (;) separated CSV. Max 2 MB and 1000 rows.")}
                    </span>
                  </div>
                )}
              </div>

              {/* Delimiter confirmation */}
              {file && (
                <div style={{ display: "flex", alignItems: "center", gap: "10px", fontSize: "12px", color: "#475569" }}>
                  <span>{t("Separador detectado:", "Detected delimiter:")}</span>
                  <select
                    value={delimiter}
                    onChange={(e) => {
                      const newDelim = e.target.value;
                      setDelimiter(newDelim);
                      const reParsed = parseCsvText(csvRawText, newDelim);
                      if (reParsed.length > 1) {
                        setHeaders(reParsed[0]);
                        setRawRows(reParsed.slice(1));
                        setMapping(autoDetectColumnMapping(reParsed[0]));
                      }
                    }}
                    style={{ padding: "4px 8px", borderRadius: "6px", border: "1px solid #cbd5e1" }}
                  >
                    <option value=";">Ponto e vírgula (;)</option>
                    <option value=",">Vírgula (,)</option>
                  </select>
                </div>
              )}
            </div>
          )}

          {/* ETAPA 2 */}
          {step === 2 && (
            <div style={{ display: "grid", gap: "16px" }}>
              <p style={{ margin: 0, fontSize: "13px", color: "#475569" }}>
                {t(
                  "Associe as colunas da sua planilha aos campos do KOVIAN. O campo 'Nome completo' é obrigatório.",
                  "Map the columns from your sheet to KOVIAN fields. 'Full name' is mandatory."
                )}
              </p>

              <div style={{ display: "grid", gap: "12px" }}>
                {/* Full Name */}
                <div style={{ display: "grid", gridTemplateColumns: "180px 1fr", alignItems: "center", gap: "12px" }}>
                  <label style={{ fontSize: "13px", fontWeight: 700, color: "#1e293b" }}>
                    {t("Nome Completo", "Full Name")} <span style={{ color: "#b91c1c" }}>*</span>
                  </label>
                  <select
                    value={mapping.fullName !== undefined ? mapping.fullName : ""}
                    onChange={(e) => handleMappingChange("fullName", e.target.value === "" ? "" : Number(e.target.value))}
                    style={{ padding: "8px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                  >
                    <option value="">-- {t("Selecione a coluna", "Select column")} --</option>
                    {headers.map((h, i) => (
                      <option key={i} value={i}>
                        {h} {rawRows[0]?.[i] ? `(Ex: ${rawRows[0][i].slice(0, 20)})` : ""}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Email */}
                <div style={{ display: "grid", gridTemplateColumns: "180px 1fr", alignItems: "center", gap: "12px" }}>
                  <label style={{ fontSize: "13px", fontWeight: 700, color: "#1e293b" }}>
                    {t("E-mail", "Email")}
                  </label>
                  <select
                    value={mapping.email !== undefined ? mapping.email : ""}
                    onChange={(e) => handleMappingChange("email", e.target.value === "" ? "" : Number(e.target.value))}
                    style={{ padding: "8px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                  >
                    <option value="">-- {t("Ignorar esta coluna", "Ignore this column")} --</option>
                    {headers.map((h, i) => (
                      <option key={i} value={i}>
                        {h} {rawRows[0]?.[i] ? `(Ex: ${rawRows[0][i].slice(0, 20)})` : ""}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Phone */}
                <div style={{ display: "grid", gridTemplateColumns: "180px 1fr", alignItems: "center", gap: "12px" }}>
                  <label style={{ fontSize: "13px", fontWeight: 700, color: "#1e293b" }}>
                    {t("Telefone / Celular", "Phone / Mobile")}
                  </label>
                  <select
                    value={mapping.phone !== undefined ? mapping.phone : ""}
                    onChange={(e) => handleMappingChange("phone", e.target.value === "" ? "" : Number(e.target.value))}
                    style={{ padding: "8px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                  >
                    <option value="">-- {t("Ignorar esta coluna", "Ignore this column")} --</option>
                    {headers.map((h, i) => (
                      <option key={i} value={i}>
                        {h} {rawRows[0]?.[i] ? `(Ex: ${rawRows[0][i].slice(0, 20)})` : ""}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Status */}
                <div style={{ display: "grid", gridTemplateColumns: "180px 1fr", alignItems: "center", gap: "12px" }}>
                  <label style={{ fontSize: "13px", fontWeight: 700, color: "#1e293b" }}>
                    {t("Status / Situação", "Status")}
                  </label>
                  <select
                    value={mapping.status !== undefined ? mapping.status : ""}
                    onChange={(e) => handleMappingChange("status", e.target.value === "" ? "" : Number(e.target.value))}
                    style={{ padding: "8px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                  >
                    <option value="">-- {t("Padrão: Ativo (ACTIVE)", "Default: Active")} --</option>
                    {headers.map((h, i) => (
                      <option key={i} value={i}>
                        {h} {rawRows[0]?.[i] ? `(Ex: ${rawRows[0][i].slice(0, 20)})` : ""}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Notes */}
                <div style={{ display: "grid", gridTemplateColumns: "180px 1fr", alignItems: "center", gap: "12px" }}>
                  <label style={{ fontSize: "13px", fontWeight: 700, color: "#1e293b" }}>
                    {t("Observações / Notas", "Notes / Comments")}
                  </label>
                  <select
                    value={mapping.notes !== undefined ? mapping.notes : ""}
                    onChange={(e) => handleMappingChange("notes", e.target.value === "" ? "" : Number(e.target.value))}
                    style={{ padding: "8px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                  >
                    <option value="">-- {t("Ignorar esta coluna", "Ignore this column")} --</option>
                    {headers.map((h, i) => (
                      <option key={i} value={i}>
                        {h} {rawRows[0]?.[i] ? `(Ex: ${rawRows[0][i].slice(0, 20)})` : ""}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </div>
          )}

          {/* ETAPA 3 */}
          {step === 3 && analysis && (
            <div style={{ display: "grid", gap: "16px" }}>
              {/* Summary Cards */}
              <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(130px, 1fr))", gap: "10px" }}>
                <div style={{ padding: "12px", background: "#f8fafc", borderRadius: "10px", border: "1px solid #e2e8f0" }}>
                  <small style={{ color: "#64748b", fontSize: "11px" }}>{t("Total de linhas", "Total rows")}</small>
                  <strong style={{ display: "block", fontSize: "18px", color: "#0f172a", marginTop: "2px" }}>{analysis.totalRows}</strong>
                </div>
                <div style={{ padding: "12px", background: "#f0fdf4", borderRadius: "10px", border: "1px solid #bbf7d0" }}>
                  <small style={{ color: "#166534", fontSize: "11px" }}>{t("Prontos para importar", "Ready to import")}</small>
                  <strong style={{ display: "block", fontSize: "18px", color: "#15803d", marginTop: "2px" }}>{analysis.readyToImportCount}</strong>
                </div>
                <div style={{ padding: "12px", background: analysis.duplicateCount > 0 ? "#fffbeb" : "#f8fafc", borderRadius: "10px", border: "1px solid #fef3c7" }}>
                  <small style={{ color: "#92400e", fontSize: "11px" }}>{t("Duplicados", "Duplicates")}</small>
                  <strong style={{ display: "block", fontSize: "18px", color: "#b45309", marginTop: "2px" }}>{analysis.duplicateCount}</strong>
                </div>
                <div style={{ padding: "12px", background: analysis.invalidCount > 0 ? "#fef2f2" : "#f8fafc", borderRadius: "10px", border: "1px solid #fecaca" }}>
                  <small style={{ color: "#991b1b", fontSize: "11px" }}>{t("Com erros", "Invalid")}</small>
                  <strong style={{ display: "block", fontSize: "18px", color: "#dc2626", marginTop: "2px" }}>{analysis.invalidCount}</strong>
                </div>
              </div>

              {/* Duplicate policy switcher */}
              <div style={{ background: "#f8fafc", border: "1px solid #e2e8f0", borderRadius: "10px", padding: "12px 14px", display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: "10px" }}>
                <div>
                  <strong style={{ fontSize: "13px", color: "#1e293b" }}>{t("Tratamento de duplicados:", "Duplicate handling:")}</strong>
                  <p style={{ margin: 0, fontSize: "11.5px", color: "#64748b" }}>
                    {t("Como proceder quando um cliente com mesmo e-mail ou telefone já existir?", "What to do if a client with the same email or phone already exists?")}
                  </p>
                </div>
                <div style={{ display: "flex", gap: "8px" }}>
                  <button
                    type="button"
                    onClick={() => setIgnoreDuplicates(true)}
                    className={ignoreDuplicates ? "primary-button" : "secondary-button"}
                    style={{ fontSize: "12px", padding: "6px 12px", minHeight: "34px" }}
                  >
                    {t("Ignorar duplicados", "Skip duplicates")}
                  </button>
                  <button
                    type="button"
                    onClick={() => setIgnoreDuplicates(false)}
                    className={!ignoreDuplicates ? "primary-button" : "secondary-button"}
                    style={{ fontSize: "12px", padding: "6px 12px", minHeight: "34px" }}
                  >
                    {t("Rejeitar lote com duplicados", "Reject if duplicates")}
                  </button>
                </div>
              </div>

              {/* Action for Error CSV Download if any errors exist */}
              {analysis.invalidCount > 0 && (
                <div style={{ display: "flex", justifyContent: "flex-end" }}>
                  <button
                    type="button"
                    onClick={handleDownloadErrorReport}
                    className="secondary-button"
                    style={{ fontSize: "12px", padding: "6px 12px", display: "inline-flex", alignItems: "center", gap: "6px", color: "#991b1b" }}
                  >
                    <Download size={14} />
                    <span>{t("Baixar planilha com erros para correção", "Download error sheet for review")}</span>
                  </button>
                </div>
              )}

              {/* Preview Table */}
              <div style={{ border: "1px solid #e2e8f0", borderRadius: "10px", overflow: "hidden", maxHeight: "260px", overflowY: "auto" }}>
                <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "12px", textAlign: "left" }}>
                  <thead style={{ background: "#f8fafc", borderBottom: "1px solid #e2e8f0", position: "sticky", top: 0, zIndex: 1 }}>
                    <tr>
                      <th style={{ padding: "8px 10px", width: "45px" }}>{t("Linha", "Row")}</th>
                      <th style={{ padding: "8px 10px" }}>{t("Nome Completo", "Full Name")}</th>
                      <th style={{ padding: "8px 10px" }}>{t("E-mail", "Email")}</th>
                      <th style={{ padding: "8px 10px" }}>{t("Telefone", "Phone")}</th>
                      <th style={{ padding: "8px 10px" }}>{t("Status", "Status")}</th>
                      <th style={{ padding: "8px 10px" }}>{t("Resultado", "Result")}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {analysis.validRows.slice(0, 100).map((r) => (
                      <tr key={r.rowNumber} style={{ borderBottom: "1px solid #f1f5f9", background: !r.isValid ? "#fff5f5" : r.isDuplicateInExisting ? "#fffdf5" : "inherit" }}>
                        <td style={{ padding: "8px 10px", color: "#64748b" }}>{r.rowNumber}</td>
                        <td style={{ padding: "8px 10px", fontWeight: 600 }}>{r.fullName || <span style={{ color: "#dc2626" }}>--</span>}</td>
                        <td style={{ padding: "8px 10px", color: "#475569" }}>{r.email || "--"}</td>
                        <td style={{ padding: "8px 10px", color: "#475569" }}>{r.phone || "--"}</td>
                        <td style={{ padding: "8px 10px" }}>
                          <span style={{ padding: "2px 6px", borderRadius: "4px", fontSize: "10px", fontWeight: 700, background: r.status === "ACTIVE" ? "#dcfce7" : "#f1f5f9", color: r.status === "ACTIVE" ? "#166534" : "#475569" }}>
                            {r.status}
                          </span>
                        </td>
                        <td style={{ padding: "8px 10px" }}>
                          {r.isValid ? (
                            <span style={{ color: "#166534", display: "inline-flex", alignItems: "center", gap: "4px", fontWeight: 600 }}>
                              <CheckCircle2 size={13} /> {t("Válido", "Valid")}
                            </span>
                          ) : (
                            <span style={{ color: "#dc2626", display: "inline-flex", alignItems: "center", gap: "4px", fontWeight: 600 }} title={r.errors.join("; ")}>
                              <XCircle size={13} /> {r.errors[0]}
                            </span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {analysis.validRows.length > 100 && (
                <small style={{ color: "#64748b", textAlign: "center", display: "block" }}>
                  {t(`Exibindo as primeiras 100 linhas de ${analysis.validRows.length}.`, `Displaying first 100 rows of ${analysis.validRows.length}.`)}
                </small>
              )}
            </div>
          )}

          {/* ETAPA 4: Conclusão */}
          {step === 4 && completedSummary && (
            <div style={{ textAlign: "center", padding: "24px 0" }}>
              <span style={{ display: "grid", placeItems: "center", width: "56px", height: "56px", margin: "0 auto 16px", borderRadius: "50%", background: "#E6FBF4", color: "#008F78" }}>
                <CheckCircle2 size={32} />
              </span>
              <h3 style={{ fontSize: "20px", fontWeight: "800", color: "#0f172a", margin: "0 0 8px" }}>
                {t("Importação Concluída com Sucesso!", "Import Successfully Completed!")}
              </h3>
              <p style={{ fontSize: "14px", color: "#475569", maxWidth: "480px", margin: "0 auto 20px" }}>
                {t(
                  `${completedSummary.imported} alunos/clientes foram cadastrados no seu CRM. Nenhum convite de acesso foi disparado automaticamente.`,
                  `${completedSummary.imported} customers/students were added to your CRM. No portal invites were sent automatically.`
                )}
              </p>

              <div style={{ display: "inline-flex", gap: "16px", background: "#f8fafc", border: "1px solid #e2e8f0", padding: "12px 20px", borderRadius: "10px", margin: "0 auto 24px", fontSize: "13px" }}>
                <div>
                  <strong style={{ display: "block", color: "#166534" }}>{completedSummary.imported}</strong>
                  <span style={{ color: "#64748b" }}>{t("Importados", "Imported")}</span>
                </div>
                <div style={{ borderLeft: "1px solid #cbd5e1", paddingLeft: "16px" }}>
                  <strong style={{ display: "block", color: "#b45309" }}>{completedSummary.duplicates}</strong>
                  <span style={{ color: "#64748b" }}>{t("Duplicados ignorados", "Duplicates skipped")}</span>
                </div>
                <div style={{ borderLeft: "1px solid #cbd5e1", paddingLeft: "16px" }}>
                  <strong style={{ display: "block", color: "#dc2626" }}>{completedSummary.rejected}</strong>
                  <span style={{ color: "#64748b" }}>{t("Rejeitados por erro", "Rejected errors")}</span>
                </div>
              </div>

              {completedSummary.rejected > 0 && (
                <div style={{ marginBottom: "20px" }}>
                  <button
                    type="button"
                    onClick={handleDownloadErrorReport}
                    className="secondary-button"
                    style={{ fontSize: "12px", display: "inline-flex", alignItems: "center", gap: "6px", color: "#991b1b" }}
                  >
                    <Download size={14} />
                    <span>{t("Baixar planilha de linhas rejeitadas", "Download rejected rows sheet")}</span>
                  </button>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Modal Footer Actions */}
        <footer className="modal-footer" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", borderTop: "1px solid #eef2f6", paddingTop: "14px", marginTop: "auto" }}>
          <div>
            {step === 2 && (
              <button
                type="button"
                className="secondary-button"
                onClick={() => setStep(1)}
                style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
              >
                <ArrowLeft size={14} /> {t("Voltar", "Back")}
              </button>
            )}
            {step === 3 && (
              <button
                type="button"
                className="secondary-button"
                onClick={() => setStep(2)}
                style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
              >
                <ArrowLeft size={14} /> {t("Voltar ao Mapeamento", "Back to Mapping")}
              </button>
            )}
          </div>

          <div style={{ display: "flex", gap: "8px" }}>
            {step < 4 ? (
              <>
                <button type="button" className="secondary-button" onClick={onClose} disabled={loading}>
                  {t("Cancelar", "Cancel")}
                </button>
                {step === 1 && (
                  <button
                    type="button"
                    className="primary-button"
                    onClick={goToStep2}
                    disabled={!file}
                    style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
                  >
                    <span>{t("Avançar para Mapeamento", "Continue to Mapping")}</span>
                    <ArrowRight size={14} />
                  </button>
                )}
                {step === 2 && (
                  <button
                    type="button"
                    className="primary-button"
                    onClick={goToStep3}
                    style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
                  >
                    <span>{t("Validar e Pré-visualizar", "Validate & Preview")}</span>
                    <ArrowRight size={14} />
                  </button>
                )}
                {step === 3 && (
                  <button
                    type="button"
                    className="primary-button"
                    onClick={handleExecuteImport}
                    disabled={loading || (analysis?.readyToImportCount ?? 0) === 0}
                    style={{ display: "inline-flex", alignItems: "center", gap: "6px" }}
                  >
                    <FileCheck size={16} />
                    <span>
                      {loading
                        ? t("Importando…", "Importing…")
                        : t(`Concluir e Importar (${analysis?.readyToImportCount ?? 0})`, `Import (${analysis?.readyToImportCount ?? 0})`)}
                    </span>
                  </button>
                )}
              </>
            ) : (
              <button type="button" className="primary-button" onClick={onClose}>
                {t("Ir para a lista de clientes", "Go to Customer List")}
              </button>
            )}
          </div>
        </footer>
      </section>
    </div>
  );
}
