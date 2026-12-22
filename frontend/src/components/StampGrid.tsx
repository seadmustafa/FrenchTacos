import { useI18n } from '../i18n/context'
import { StampMark } from './Brand'

export function StampGrid({ stamps, total = 9 }: { stamps: number; total?: number }) {
  const { t } = useI18n()
  return (
    <div className="stamp-grid" role="img" aria-label={t.stampsOf(stamps, total)}>
      {Array.from({ length: total }, (_, i) =>
        i < stamps
          ? <StampMark key={`filled-${i}`} index={i} className="stamp-in" />
          : <span key={i} className="stamp-empty" aria-hidden>{i + 1}</span>)}
      <span className="stamp-free" aria-hidden>{t.free}</span>
    </div>
  )
}
