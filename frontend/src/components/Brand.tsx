export function Logo({ size = 24 }: { size?: number }) {
  return (
    <span className="logo" style={{ fontSize: size }} role="img" aria-label="French Tacos">
      <span aria-hidden>French</span>
      <span aria-hidden>Tacos</span>
    </span>
  )
}

/** Vula "FT", pak e rrotulluar si një vulë e vënë me dorë. */
export function StampMark({ index = 0, className = '' }: { index?: number; className?: string }) {
  return (
    <span className={`stamp-mark ${className}`} aria-hidden>
      <span style={{ rotate: `${[-10, 7, -4, 10, -8][index % 5]}deg` }}>FT</span>
    </span>
  )
}

const burstPoints = Array.from({ length: 40 }, (_, i) => {
  const radius = i % 2 ? 41 : 50
  const angle = (i * Math.PI) / 20
  return `${(50 + radius * Math.sin(angle)).toFixed(2)},${(50 - radius * Math.cos(angle)).toFixed(2)}`
}).join(' ')

export function Starburst({ className = '', children }: { className?: string; children: React.ReactNode }) {
  return (
    <span className={`starburst ${className}`}>
      <svg viewBox="0 0 100 100" aria-hidden><polygon points={burstPoints} fill="currentColor" /></svg>
      <span>{children}</span>
    </span>
  )
}
