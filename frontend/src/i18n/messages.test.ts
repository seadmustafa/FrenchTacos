import { expect, it } from 'vitest'
import { en } from './en'
import { es } from './es'
import { it as italian } from './it'
import { sq } from './sq'

it.each([['en', en], ['it', italian], ['es', es]])('%s i ka të gjitha gabimet dhe faqet ligjore', (_, messages) => {
  expect(Object.keys(messages.errors).sort()).toEqual(Object.keys(sq.errors).sort())
  expect(messages.privacyBody).toHaveLength(sq.privacyBody.length)
  expect(messages.termsBody).toHaveLength(sq.termsBody.length)
})
