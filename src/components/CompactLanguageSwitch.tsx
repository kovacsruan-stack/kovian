import { Languages } from "lucide-react";
import { useKovianLanguage } from "../lib/i18n";

export function CompactLanguageSwitch() {
  const { language, changeLanguage, t } = useKovianLanguage();
  const nextLanguage = language === "pt" ? "en" : "pt";

  return (
    <button
      type="button"
      className="compact-language-switch"
      onClick={() => changeLanguage(nextLanguage)}
      aria-label={t("Mudar idioma para inglês", "Switch language to Portuguese")}
      title={t("Português / English", "English / Português")}
    >
      <Languages size={15} aria-hidden="true" />
      <span>{language === "pt" ? "PT" : "EN"}</span>
    </button>
  );
}
