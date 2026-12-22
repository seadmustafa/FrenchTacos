import { ApiError } from '../api/client'
import { useI18n } from '../i18n/context'

export function Loading() {
  const { t } = useI18n()
  return <div className="loading" role="status" aria-label={t.loading}><span className="spinner" /></div>
}

export function useErrorText(): (error: unknown) => string {
  const { t } = useI18n()
  return error => (error instanceof ApiError && t.errors[error.code]) || t.errors.GENERIC
}

export function ErrorText({ error }: { error: unknown }) {
  const text = useErrorText()
  return error ? <p className="error-text" role="alert">{text(error)}</p> : null
}

export function LoadFailed({ error, retry }: { error: unknown; retry: () => void }) {
  const { t } = useI18n()
  return (
    <div className="load-failed">
      <ErrorText error={error} />
      <button className="link" onClick={retry}>{t.retry}</button>
    </div>
  )
}
