import type { ReactNode } from 'react'

interface StatCardProps {
  label: string
  value: ReactNode
  suffix?: string
  hint?: ReactNode
  icon: ReactNode
  accent?: 'green' | 'gold' | 'blue' | 'ink'
}

export default function StatCard({ label, value, suffix, hint, icon, accent = 'green' }: StatCardProps) {
  return (
    <div className={`stat-card stat-card--${accent}`}>
      <div className="stat-card__top">
        <span className="stat-card__label">{label}</span>
        <span className="stat-card__icon">{icon}</span>
      </div>
      <div className="stat-card__value">
        {value}
        {suffix ? <small>{suffix}</small> : null}
      </div>
      {hint ? <div className="stat-card__hint">{hint}</div> : null}
    </div>
  )
}
