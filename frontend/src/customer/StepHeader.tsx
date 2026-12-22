import { ChevronLeft } from 'lucide-react'
import { useNavigate } from 'react-router'
import { LanguageMenu } from '../components/LanguageSwitch'
import { useI18n } from '../i18n/context'

export function StepHeader({ text, back, language = true }: { text?: string; back?: string; language?: boolean }) {
  const { t } = useI18n()
  const navigate = useNavigate()
  return (
    <header className="step-header">
      <button className="round" aria-label={t.back} onClick={() => back ? navigate(back) : navigate(-1)}>
        <ChevronLeft size={22} aria-hidden />
      </button>
      <span className="muted">{text}</span>
      {language ? <LanguageMenu /> : <span />}
    </header>
  )
}
