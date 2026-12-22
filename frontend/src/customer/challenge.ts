import type { CodeSent } from '../api/types'

export type Challenge = CodeSent & { from: '/regjistrohu' | '/hyr' }

const KEY = 'ft-challenge'

/** sessionStorage: klienti hap emailin në një aplikacion tjetër dhe kthehet te i njëjti hap. */
export const challengeStore = {
  get: (): Challenge | null => JSON.parse(sessionStorage.getItem(KEY) ?? 'null'),
  set: (challenge: Challenge) => sessionStorage.setItem(KEY, JSON.stringify(challenge)),
  clear: () => sessionStorage.removeItem(KEY),
}
