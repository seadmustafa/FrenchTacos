import { ApiError } from '../api/client'
import { sq } from '../i18n/sq'

const texts: Record<string, string> = {
  PIN_WRONG: 'PIN-i nuk është i saktë.',
  PIN_LOCKED: 'Shumë prova të gabuara. Provo përsëri pas 5 minutash.',
  PAIRING_INVALID: 'Kodi nuk vlen. Kërkoji pronarit një kod të ri.',
  CARD_NOT_FOUND: 'Nuk u gjet asnjë kartë.',
  PRODUCT_NOT_FOUND: 'Produkti nuk është më aktiv. Zgjidh një tjetër.',
  REWARD_NOT_READY: 'Karta nuk ka ende 9 vula.',
  UNDO_EXPIRED: 'Koha për anulim ka kaluar.',
  LOGIN_WRONG: 'Emaili ose fjalëkalimi nuk është i saktë.',
  CONFLICT: 'Ky emër ekziston tashmë.',
  ...sq.errors,
}

/** Stafi dhe pronari punojnë vetëm në shqip. */
export function staffError(error: unknown): string | null {
  if (!error) return null
  return (error instanceof ApiError && texts[error.code]) || sq.errors.GENERIC
}
