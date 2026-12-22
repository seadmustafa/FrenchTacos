import { createContext, use, useEffect, useMemo, useState, type ReactNode } from 'react'
import type { Language } from '../api/types'
import { en } from './en'
import { es } from './es'
import { it } from './it'
import { sq, type Messages } from './sq'

export const languages: Record<Language, Messages> = { SQ: sq, EN: en, IT: it, ES: es }
export const languageCodes = Object.keys(languages) as Language[]

const STORAGE_KEY = 'ft-language'

function initialLanguage(): Language {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved && saved in languages) return saved as Language
  const browser = navigator.language.slice(0, 2).toUpperCase()
  return browser in languages ? (browser as Language) : 'SQ'
}

interface I18n {
  language: Language
  t: Messages
  setLanguage: (language: Language) => void
}

const Context = createContext<I18n | null>(null)

export function I18nProvider({ children }: { children: ReactNode }) {
  const [language, setLanguage] = useState(initialLanguage)
  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, language)
    document.documentElement.lang = language.toLowerCase()
  }, [language])
  const value = useMemo(() => ({ language, t: languages[language], setLanguage }), [language])
  return <Context value={value}>{children}</Context>
}

export function useI18n(): I18n {
  const value = use(Context)
  if (!value) throw new Error('I18nProvider mungon')
  return value
}
