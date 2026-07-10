import { type LucideIcon } from 'lucide-react'

interface KpiCardProps {
  label: string
  value: string | number
  accentColor: string
  icon?: LucideIcon
  trend?: { label: string; type: 'up' | 'down' | 'neutral' }
}

const trendStyles = {
  up:      { bg: '#ECFDF5', color: '#047857' },
  down:    { bg: '#FEF2F2', color: '#B91C1C' },
  neutral: { bg: '#F1F5F9', color: '#475569' },
}

export function KpiCard({ label, value, accentColor, icon: Icon, trend }: KpiCardProps) {
  return (
    <div
      className="bg-white rounded-xl border p-4 transition-shadow hover:shadow-md cursor-default"
      style={{
        borderColor: 'var(--anemia-border)',
        borderLeft: `3px solid ${accentColor}`,
        boxShadow: '0 1px 3px rgba(0,0,0,0.05)',
      }}
    >
      <div className="flex items-start justify-between mb-2.5">
        <p className="text-[10px] font-semibold uppercase tracking-[0.08em]"
           style={{ color: 'var(--text-muted)' }}>
          {label}
        </p>
        {Icon && (
          <div
            className="w-7 h-7 rounded-lg flex items-center justify-center flex-shrink-0"
            style={{ background: `${accentColor}1A` }}
          >
            <Icon size={14} style={{ color: accentColor }} />
          </div>
        )}
      </div>
      <p
        className="text-[30px] font-bold leading-none mb-2.5"
        style={{ color: 'var(--text-primary)', fontVariantNumeric: 'tabular-nums' }}
      >
        {value}
      </p>
      {trend && (
        <span
          className="inline-flex items-center gap-1 text-[11px] font-semibold px-2 py-0.5 rounded-full"
          style={{ background: trendStyles[trend.type].bg, color: trendStyles[trend.type].color }}
        >
          {trend.type === 'up' ? '↑' : trend.type === 'down' ? '↓' : '–'} {trend.label}
        </span>
      )}
    </div>
  )
}
