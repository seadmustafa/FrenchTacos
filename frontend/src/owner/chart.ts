/** Kufiri i boshtit: numri më i vogël "i rrumbullakët" që ndahet në tre hapa të plotë. */
export function niceMax(value: number): number {
  const step = Math.max(1, value) / 3
  const magnitude = 10 ** Math.floor(Math.log10(step))
  const nice = [1, 2, 5, 10].map(n => n * magnitude).find(n => n >= step && Number.isInteger(n))
  return (nice ?? 1) * 3
}
