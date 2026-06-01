import { KpiCard } from '@/components/dashboard/KpiCard'
import { VisitasBarChart } from '@/components/dashboard/VisitasBarChart'
import { RiskDonutChart } from '@/components/dashboard/RiskDonutChart'
import Link from 'next/link'

const SEMANAS = [
  { semana: 'S1', visitas: 28 }, { semana: 'S2', visitas: 34 }, { semana: 'S3', visitas: 31 },
  { semana: 'S4', visitas: 42 }, { semana: 'S5', visitas: 38 }, { semana: 'S6', visitas: 51 },
  { semana: 'S7', visitas: 46 }, { semana: 'S8', visitas: 55 }, { semana: 'S9', visitas: 52 },
  { semana: 'S10', visitas: 48 }, { semana: 'S11', visitas: 58 }, { semana: 'S12', visitas: 61 },
]

const DERIVACIONES = [
  { name: 'Ana García Pérez', zone: 'Lima Norte', date: '24 May' },
  { name: 'Carlos López Cruz', zone: 'Callao', date: '22 May' },
  { name: 'Diego Mamani F.', zone: 'Lima Norte', date: '19 May' },
]

export default function DashboardPage() {
  return (
    <div className="space-y-4">
      {/* KPI row */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3.5">
        <KpiCard label="Niños registrados"      value="1,247" accentColor="#0E7490"
                 trend={{ label: '+34 este mes', type: 'up' }} />
        <KpiCard label="Visitas del mes"         value="342"   accentColor="#1E3FB6"
                 trend={{ label: '+12% vs anterior', type: 'up' }} />
        <KpiCard label="Riesgo alto (IA)"        value="89"    accentColor="#F59E0B"
                 trend={{ label: '26% de clasificados', type: 'neutral' }} />
        <KpiCard label="Derivaciones pendientes" value="23"    accentColor="#EF4444"
                 trend={{ label: '5 sin atender >7 días', type: 'down' }} />
      </div>

      {/* Charts row */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5">
        <div className="md:col-span-2">
          <VisitasBarChart data={SEMANAS} />
        </div>
        <RiskDonutChart bajo={171} moderado={82} alto={89} />
      </div>

      {/* Derivaciones preview */}
      <div className="bg-white rounded-[10px] border p-4" style={{ borderColor: 'var(--anemia-border)' }}>
        <div className="flex items-center mb-3">
          <p className="text-[13px] font-semibold" style={{ color: 'var(--text-primary)' }}>
            Derivaciones pendientes recientes
          </p>
          <Link href="/derivaciones" className="ml-auto text-[12px] font-medium"
                style={{ color: 'var(--color-clinical)' }}>
            Ver todas →
          </Link>
        </div>
        <table className="w-full text-[12px] border-collapse">
          <thead>
            <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--anemia-border)' }}>
              {['Niño', 'Zona', 'Riesgo', 'Fecha'].map(h => (
                <th key={h} className="text-left py-2 px-3 font-medium" style={{ color: 'var(--text-muted)' }}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {DERIVACIONES.map((d, i) => (
              <tr key={i} style={{ borderBottom: i < DERIVACIONES.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>{d.name}</td>
                <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>{d.zone}</td>
                <td className="py-2.5 px-3">
                  <span className="px-2 py-0.5 rounded-full font-semibold text-[11px]"
                        style={{ background: '#FEF2F2', color: '#B91C1C' }}>🔴 Alto</span>
                </td>
                <td className="py-2.5 px-3 text-[11px]" style={{ color: 'var(--text-muted)' }}>{d.date}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
