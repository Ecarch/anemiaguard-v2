import { KpiCard } from '@/components/dashboard/KpiCard'
import { VisitasBarChart } from '@/components/dashboard/VisitasBarChart'
import { RiskDonutChart } from '@/components/dashboard/RiskDonutChart'
import { PageHeader } from '@/components/layout/PageHeader'
import { apiFetch } from '@/lib/api'
import { type ReferralDTO, type ReporteZonaRow, type Page, type ChildDTO } from '@/lib/types'
import Link from 'next/link'
import { Users, CalendarDays, AlertTriangle, Clock } from 'lucide-react'

const SEMANAS = [
  { semana: 'S1', visitas: 28 }, { semana: 'S2', visitas: 34 }, { semana: 'S3', visitas: 31 },
  { semana: 'S4', visitas: 42 }, { semana: 'S5', visitas: 38 }, { semana: 'S6', visitas: 51 },
  { semana: 'S7', visitas: 46 }, { semana: 'S8', visitas: 55 }, { semana: 'S9', visitas: 52 },
  { semana: 'S10', visitas: 48 }, { semana: 'S11', visitas: 58 }, { semana: 'S12', visitas: 61 },
]

async function getDashboardData() {
  const today    = new Date()
  const firstDay = new Date(today.getFullYear(), today.getMonth(), 1)
  const desde    = firstDay.toISOString().slice(0, 10)
  const hasta    = today.toISOString().slice(0, 10)

  const [ninos, derivaciones, reportes] = await Promise.allSettled([
    apiFetch<Page<ChildDTO>>('/api/v1/ninos?size=1'),
    apiFetch<ReferralDTO[] | { content: ReferralDTO[] }>('/api/v1/derivaciones?status=PENDIENTE'),
    apiFetch<ReporteZonaRow[]>(`/api/v1/reportes/zona?desde=${desde}&hasta=${hasta}`),
  ])

  const totalNinos  = ninos.status === 'fulfilled' ? ninos.value.totalElements : null
  const _deriv      = derivaciones.status === 'fulfilled' ? derivaciones.value : []
  const pendientes  = Array.isArray(_deriv) ? _deriv : (_deriv as { content: ReferralDTO[] }).content ?? []
  const rows        = reportes.status === 'fulfilled' ? reportes.value : []

  const totalVisitas      = rows.reduce((s, r) => s + r.totalVisitas, 0)
  const conClasificacion  = rows.reduce((s, r) => s + r.conClasificacion, 0)
  const riesgoAlto        = rows.reduce((s, r) => s + r.riesgoAlto, 0)
  const sinRiesgoAlto     = conClasificacion - riesgoAlto

  return { totalNinos, pendientes, totalVisitas, conClasificacion, riesgoAlto, sinRiesgoAlto }
}

function formatNum(n: number | null): string {
  return n === null ? '—' : n.toLocaleString('es-PE')
}

function formatDate(iso: string) {
  return new Date(iso).toLocaleDateString('es-PE', { day: '2-digit', month: 'short' })
}

function daysSince(iso: string) {
  return Math.floor((Date.now() - new Date(iso).getTime()) / 86400000)
}

export default async function DashboardPage() {
  const { totalNinos, pendientes, totalVisitas, riesgoAlto, sinRiesgoAlto } = await getDashboardData()

  const pendientesCount = pendientes.length
  const urgentes        = pendientes.filter(d => daysSince(d.referredAt) > 7).length
  const recientes       = pendientes.slice(0, 5)

  return (
    <div className="space-y-4">
      <PageHeader
        title="Panel principal"
        description="Resumen operativo del programa de detección de anemia infantil"
      />

      {/* KPI row */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3.5">
        <KpiCard label="Niños registrados"
                 value={formatNum(totalNinos)}
                 accentColor="#0E7490"
                 icon={Users}
                 trend={{ label: totalNinos !== null ? 'Total registrados' : 'Sin datos', type: 'neutral' }} />
        <KpiCard label="Visitas del mes"
                 value={formatNum(totalVisitas)}
                 accentColor="#1E3FB6"
                 icon={CalendarDays}
                 trend={{ label: totalVisitas > 0 ? 'Mes actual' : 'Sin visitas', type: 'neutral' }} />
        <KpiCard label="Riesgo alto (IA)"
                 value={formatNum(riesgoAlto)}
                 accentColor="#F59E0B"
                 icon={AlertTriangle}
                 trend={{ label: riesgoAlto > 0 ? `de ${riesgoAlto + sinRiesgoAlto} clasificados` : 'Sin clasificaciones', type: 'neutral' }} />
        <KpiCard label="Derivaciones pendientes"
                 value={formatNum(pendientesCount)}
                 accentColor="#EF4444"
                 icon={Clock}
                 trend={{ label: urgentes > 0 ? `${urgentes} sin atender >7 días` : 'Al día', type: urgentes > 0 ? 'down' : 'up' }} />
      </div>

      {/* Charts row */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5">
        <div className="md:col-span-2">
          <VisitasBarChart data={SEMANAS} />
        </div>
        <RiskDonutChart bajo={sinRiesgoAlto} moderado={0} alto={riesgoAlto} />
      </div>

      {/* Derivaciones pendientes recientes */}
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

        {recientes.length === 0 ? (
          <div className="py-8 text-center" style={{ color: 'var(--text-muted)' }}>
            <p className="text-[13px] font-medium">Sin derivaciones pendientes</p>
          </div>
        ) : (
          <table className="w-full text-[12px] border-collapse">
            <thead>
              <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--anemia-border)' }}>
                {['#', 'Centro de salud', 'Días', 'Fecha'].map(h => (
                  <th key={h} className="text-left py-2 px-3 font-medium" style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {recientes.map((d, i) => {
                const dias = daysSince(d.referredAt)
                return (
                  <tr key={d.id} style={{ borderBottom: i < recientes.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                    <td className="py-2.5 px-3 font-mono text-[11px] font-semibold" style={{ color: 'var(--text-muted)' }}>
                      #{i + 1}
                    </td>
                    <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>
                      {d.healthCenter ?? '—'}
                    </td>
                    <td className="py-2.5 px-3">
                      <span className="font-semibold"
                            style={{ color: dias > 7 ? '#B91C1C' : dias > 3 ? '#B45309' : '#047857' }}>
                        {dias}d{dias > 7 ? ' ⚠️' : ''}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-[11px]" style={{ color: 'var(--text-muted)' }}>
                      {formatDate(d.referredAt)}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}
