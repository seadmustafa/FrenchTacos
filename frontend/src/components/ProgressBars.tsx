/** Nëntë segmente; {@code next} thekson vulën që do të shtohet tani. */
export function ProgressBars({ stamps, total = 9, next = false }: { stamps: number; total?: number; next?: boolean }) {
  return (
    <div className="progress-bars" aria-hidden>
      {Array.from({ length: total }, (_, i) => (
        <span key={i} className={i < stamps ? 'on' : next && i === stamps ? 'next' : ''} />
      ))}
    </div>
  )
}
