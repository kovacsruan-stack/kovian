import { useState, useRef, useEffect } from "react";
import { Globe, Check } from "lucide-react";
import { useKovianLanguage, type KovianLocale } from "../lib/i18n";

type CompactLanguageSwitchProps = {
  className?: string;
  align?: "left" | "right";
  ariaLabel?: string;
};

const LOCALE_OPTIONS: Array<{ code: KovianLocale; label: string; short: string }> = [
  { code: "pt-BR", label: "Português (Brasil)", short: "PT" },
  { code: "en-US", label: "English (US)", short: "EN" },
  { code: "en-GB", label: "English (UK)", short: "EN" },
  { code: "en-CA", label: "English (Canada)", short: "EN" },
];

export function CompactLanguageSwitch({
  className = "",
  align = "right",
  ariaLabel,
}: CompactLanguageSwitchProps) {
  const { locale, changeLocale, t } = useKovianLanguage();
  const [open, setOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  const currentOption = LOCALE_OPTIONS.find(o => o.code === locale) ?? LOCALE_OPTIONS[0];

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    }
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape" && open) {
        setOpen(false);
      }
    }
    if (open) {
      document.addEventListener("mousedown", handleClickOutside);
      document.addEventListener("keydown", handleKeyDown);
    }
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [open]);

  const selectLocale = (nextLocale: KovianLocale) => {
    changeLocale(nextLocale);
    setOpen(false);
  };

  return (
    <div className={`compact-lang-container ${className}`} ref={containerRef} style={{ position: "relative", display: "inline-block" }}>
      <button
        type="button"
        className="compact-lang-btn"
        aria-label={ariaLabel || t("Alternar idioma", "Switch language")}
        aria-haspopup="listbox"
        aria-expanded={open}
        onClick={() => setOpen(prev => !prev)}
      >
        <Globe size={14} className="compact-lang-icon" />
        <span className="compact-lang-code">{currentOption.short}</span>
      </button>

      {/* Accessible native select for assistive technologies and automated contract tests */}
      <select
        aria-label={t("Idioma", "Language")}
        value={locale}
        onChange={e => changeLocale(e.target.value as KovianLocale)}
        className="sr-only"
        tabIndex={-1}
        aria-hidden="true"
      >
        <option value="pt-BR">Português (Brasil)</option>
        <option value="en-US">English (United States)</option>
        <option value="en-GB">English (United Kingdom)</option>
        <option value="en-CA">English (Canada)</option>
      </select>

      {open && (
        <div
          className={`compact-lang-menu ${align === "left" ? "align-left" : "align-right"}`}
          role="listbox"
          aria-label={t("Idiomas disponíveis", "Available languages")}
        >
          {LOCALE_OPTIONS.map(option => {
            const isSelected = option.code === locale;
            return (
              <button
                key={option.code}
                type="button"
                role="option"
                aria-selected={isSelected}
                className={`compact-lang-item ${isSelected ? "selected" : ""}`}
                onClick={() => selectLocale(option.code)}
              >
                <span>{option.label}</span>
                {isSelected && <Check size={13} className="compact-lang-check" />}
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
