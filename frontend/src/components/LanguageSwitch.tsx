import { Globe } from 'lucide-react'
import type { Language } from '../api/types'
import { languageCodes, languages, useI18n } from '../i18n/context'

export function LanguageTabs() {
  const { language, setLanguage, t } = useI18n()
  return (
    <div className="language-tabs" role="group" aria-label={t.language}>
      {languageCodes.map(code => (
        <button key={code} aria-pressed={code === language} aria-label={languages[code].languageName} onClick={() => setLanguage(code)}>
          {code}
        </button>
      ))}
    </div>
  )
}

export function LanguageMenu({ onChange }: { onChange?: (language: Language) => void }) {
  const { language, setLanguage, t } = useI18n()
  return (
    <label className="language-menu">
      <Globe size={16} aria-hidden />
      <span aria-hidden>{language}</span>
      <select
        aria-label={t.language}
        value={language}
        onChange={event => {
          const next = event.target.value as Language
          setLanguage(next)
          onChange?.(next)
        }}
      >
        {languageCodes.map(code => <option key={code} value={code}>{languages[code].languageName}</option>)}
      </select>
    </label>
  )
}
