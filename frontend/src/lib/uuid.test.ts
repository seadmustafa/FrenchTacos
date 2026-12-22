import { expect, it } from 'vitest'
import { uuid } from './uuid'

it('krijon UUID v4 të vlefshme dhe të ndryshme', () => {
  const ids = Array.from({ length: 50 }, uuid)
  for (const id of ids) expect(id).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/)
  expect(new Set(ids).size).toBe(50)
})
