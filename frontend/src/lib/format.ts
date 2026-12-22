import { business } from '../business'
import { sq, type Messages } from '../i18n/sq'

type DateWords = Pick<Messages, 'locale' | 'today' | 'yesterday'>

/** Ora e lokalit, jo ajo e telefonit: një turist sheh të njëjtën orë si në arkë. */
const timeZone = business.timeZone

/**
 * Chrome nuk i ka emrat e muajve në shqip dhe do të shfaqte "M12 14", ndaj i mbajmë vetë.
 * Gjuhët e tjera i formaton shfletuesi.
 */
const albanianMonths = ['janar', 'shkurt', 'mars', 'prill', 'maj', 'qershor', 'korrik', 'gusht', 'shtator', 'tetor', 'nëntor', 'dhjetor']
const albanianShort = ['jan', 'shk', 'mar', 'pri', 'maj', 'qer', 'korr', 'gush', 'sht', 'tet', 'nën', 'dhj']

function formatDate(date: Date, locale: string, options: Intl.DateTimeFormatOptions): string {
  if (locale !== 'sq') return new Intl.DateTimeFormat(locale, { timeZone, ...options }).format(date)
  const zone = options.timeZone ?? timeZone
  const part = (field: 'day' | 'month' | 'year') => Number(new Intl.DateTimeFormat('en', { timeZone: zone, [field]: 'numeric' }).format(date))
  const months = options.month === 'short' ? albanianShort : albanianMonths
  return [options.day && part('day'), months[part('month') - 1], options.year && part('year')].filter(Boolean).join(' ')
}

const dayKey = (date: Date) => new Intl.DateTimeFormat('en-CA', { timeZone, dateStyle: 'short' }).format(date)

export function time(iso: string): string {
  return new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit' }).format(new Date(iso))
}

export function day(iso: string, words: DateWords = sq, now = new Date()): string {
  const date = new Date(iso)
  if (dayKey(date) === dayKey(now)) return words.today
  if (dayKey(date) === dayKey(new Date(now.getTime() - 86_400_000))) return words.yesterday
  return formatDate(date, words.locale, { day: 'numeric', month: 'long' })
}

export function dayTime(iso: string, words: DateWords = sq, now = new Date()): string {
  return `${day(iso, words, now)}, ${time(iso)}`
}

export function fullDate(iso: string, words: Pick<Messages, 'locale'> = sq): string {
  return formatDate(new Date(iso), words.locale, { day: 'numeric', month: 'long', year: 'numeric' })
}

export function month(iso: string, words: Pick<Messages, 'locale'> = sq): string {
  const text = formatDate(new Date(iso), words.locale, { month: 'long', year: 'numeric' })
  return text.charAt(0).toUpperCase() + text.slice(1)
}

/** Për ditë pa orë, si "2026-12-20". */
export function shortDay(isoDate: string): string {
  return formatDate(new Date(`${isoDate}T00:00:00Z`), 'sq', { timeZone: 'UTC', day: 'numeric', month: 'short' })
}

/** Shkrimi shqip: 1 284 dhe 7,6. */
export function number(value: number, digits = 0): string {
  const [whole, fraction] = value.toFixed(digits).split('.')
  const grouped = whole.replace(/\B(?=(\d{3})+$)/g, '\u00a0')
  return fraction ? `${grouped},${fraction}` : grouped
}

export function countdown(seconds: number): string {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}

export function groupBy<T>(items: T[], key: (item: T) => string): [string, T[]][] {
  const groups = new Map<string, T[]>()
  for (const item of items) {
    const name = key(item)
    groups.set(name, [...(groups.get(name) ?? []), item])
  }
  return [...groups]
}
