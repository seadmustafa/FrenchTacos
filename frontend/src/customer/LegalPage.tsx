import { business } from '../business'
import { useI18n } from '../i18n/context'
import { StepHeader } from './StepHeader'

export function LegalPage({ page }: { page: 'privacy' | 'terms' }) {
  const { t } = useI18n()
  const sections = page === 'privacy' ? t.privacyBody : t.termsBody
  // Faqja hapet edhe në një skedë të re, ku nuk ka histori për t'u kthyer.
  const back = window.history.length > 1 ? undefined : '/'
  return (
    <main className="phone">
      <StepHeader back={back} />
      <article className="pad grow legal">
        <h1 className="display">{page === 'privacy' ? t.privacyNotice : t.terms}</h1>
        {sections.map(([title, text]) => <section key={title}><h2>{title}</h2><p>{text}</p></section>)}
        <p className="small muted">{business.name}, {business.address}. <a href={`mailto:${business.email}`}>{business.email}</a></p>
      </article>
    </main>
  )
}
