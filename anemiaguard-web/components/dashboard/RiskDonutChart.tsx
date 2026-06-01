'use client'
import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer } from 'recharts'

interface Props { bajo: number; moderado: number; alto: number }

export function RiskDonutChart({ bajo, moderado, alto }: Props) {
  const total = bajo + moderado + alto
  const data = [
    { name: 'Bajo',     value: bajo,     color: '#10B981' },
    { name: 'Moderado', value: moderado, color: '#F59E0B' },
    { name: 'Alto',     value: alto,     color: '#EF4444' },
  ]
  return (
    <div className="bg-white rounded-[10px] border p-4" style={{ borderColor: 'var(--anemia-border)' }}>
      <p className="text-[13px] font-semibold mb-3" style={{ color: 'var(--text-primary)' }}>
        Distribución riesgo IA
      </p>
      <ResponsiveContainer width="100%" height={110}>
        <PieChart>
          <Pie data={data} cx="50%" cy="50%" innerRadius={34} outerRadius={50} dataKey="value" strokeWidth={2}>
            {data.map((e, i) => <Cell key={i} fill={e.color} />)}
          </Pie>
          <Tooltip formatter={(v) => [`${v} (${Math.round(Number(v) / total * 100)}%)`, '']} />
        </PieChart>
      </ResponsiveContainer>
      <div className="flex flex-col gap-1.5 mt-2">
        {data.map(d => (
          <div key={d.name} className="flex items-center gap-2 text-[12px]">
            <div className="w-2.5 h-2.5 rounded-[3px] flex-shrink-0" style={{ background: d.color }} />
            <span className="flex-1" style={{ color: 'var(--text-secondary)' }}>{d.name}</span>
            <strong style={{ color: 'var(--text-primary)' }}>{Math.round(d.value / total * 100)}%</strong>
          </div>
        ))}
      </div>
    </div>
  )
}
