import { Languages } from "lucide-react";
import { useKovianLanguage } from "../lib/i18n";

/** Compact, accessible language toggle shared by customer-facing screens. */
export function CompactLanguageSwitch() {
  const { language, changeLanguage } = useKovianLanguage();
  const nextLanguage = language === "pt" ? "en" : "pt";

  return (
    <button
      type="button"
      className="secondary-button compact-language-switch"
      onClick={() => changeLanguage(nextLanguage)}
      aria-label={language === "pt" ? "Switch language to English" : "Mudar idioma para português"}
      title={language === "pt" ? "Switch to English" : "Mudar para português"}
    >
      <Languages size={15} aria-hidden="true" />
      <span>{language === "pt" ? "PT-BR" : "EN-US"}</span>
    </button>
  );
}
