'use client'
import { BarChart, Bar, XAxis, Tooltip, ResponsiveContainer } from 'recharts'

interface Props { data: { semana: string; visitas: number }[] }

export function VisitasBarChart({ data }: Props) {
  return (
    <div className="bg-white rounded-[10px] border p-4" style={{ borderColor: 'var(--anemia-border)' }}>
      <p className="text-[13px] font-semibold mb-3" style={{ color: 'var(--text-primary)' }}>
        Visitas por semana — últimos 3 meses
      </p>
      <ResponsiveContainer width="100%" height={120}>
        <BarChart data={data} margin={{ top: 0, right: 0, bottom: 0, left: 0 }}>
          <XAxis dataKey="semana" tick={{ fontSize: 10, fill: '#94A3B8' }} axisLine={false} tickLine={false} />
          <Tooltip contentStyle={{ fontSize: 12, borderRadius: 6, border: '1px solid #E2E8F0' }}
                   formatter={(v) => [v, 'Visitas']} />
          <Bar dataKey="visitas" fill="#0E7490" radius={[3, 3, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
