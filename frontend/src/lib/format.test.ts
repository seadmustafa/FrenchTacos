import { describe, expect, it } from 'vitest'
import { niceMax } from '../owner/chart'
import { countdown, day, dayTime, fullDate, groupBy, month, number, shortDay } from './format'

const now = new Date('2026-12-20T12:42:00Z')

describe('datat', () => {
  it('përdor orën e Tiranës, jo atë të pajisjes', () => {
    expect(dayTime('2026-12-20T12:42:00Z', undefined, now)).toBe('Sot, 13:42')
    // 23:30 UTC më 19 dhjetor është tashmë 20 dhjetor në Tiranë.
    expect(day('2026-12-19T23:30:00Z', undefined, now)).toBe('Sot')
    expect(day('2026-12-19T22:30:00Z', undefined, now)).toBe('Dje')
  })

  it('shkruan muajt në shqip', () => {
    expect(day('2026-12-14T18:05:00Z', undefined, now)).toBe('14 dhjetor')
    expect(month('2026-11-28T12:00:00Z')).toBe('Nëntor 2026')
    expect(fullDate('2026-09-04T10:00:00Z')).toBe('4 shtator 2026')
    expect(shortDay('2026-12-20')).toBe('20 dhj')
  })
})

it('shkruan numrat si në shqip', () => {
  expect(number(1284)).toBe('1\u00a0284')
  expect(number(7.62, 1)).toBe('7,6')
  expect(number(97)).toBe('97')
})

it('numëron mbrapsht me sekonda dyshifrore', () => {
  expect(countdown(42)).toBe('0:42')
  expect(countdown(119)).toBe('1:59')
})

it('grupon duke ruajtur renditjen', () => {
  expect(groupBy([3, 1, 4, 5], n => (n % 2 ? 'tek' : 'çift'))).toEqual([['tek', [3, 1, 5]], ['çift', [4]]])
})

it.each([[0, 3], [3, 3], [4, 6], [17, 30], [60, 60], [61, 150]])('boshti për %i mbaron te %i', (value, max) => {
  expect(niceMax(value)).toBe(max)
})
