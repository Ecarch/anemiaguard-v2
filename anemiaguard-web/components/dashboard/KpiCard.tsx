interface KpiCardProps {
  label: string
  value: string | number
  accentColor: string
  trend?: { label: string; type: 'up' | 'down' | 'neutral' }
}

const trendStyles = {
  up:      { bg: '#ECFDF5', color: '#047857' },
  down:    { bg: '#FEF2F2', color: '#B91C1C' },
  neutral: { bg: '#F1F5F9', color: '#475569' },
}

export function KpiCard({ label, value, accentColor, trend }: KpiCardProps) {
  return (
    <div className="bg-white rounded-[10px] border p-4"
         style={{ borderColor: 'var(--anemia-border)', borderTopWidth: 3, borderTopColor: accentColor }}>
      <p className="text-[10px] font-semibold uppercase tracking-[0.06em] mb-2"
         style={{ color: 'var(--text-muted)' }}>{label}</p>
      <p className="text-[28px] font-bold font-mono leading-none mb-2"
         style={{ color: 'var(--text-primary)' }}>{value}</p>
      {trend && (
        <span className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded-full"
              style={{ background: trendStyles[trend.type].bg, color: trendStyles[trend.type].color }}>
          {trend.type === 'up' ? '↑' : trend.type === 'down' ? '↓' : '—'} {trend.label}
        </span>
      )}
    </div>
  )
}
