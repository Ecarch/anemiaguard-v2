import { apiFetch } from '@/lib/api'
import { type ReporteZonaRow } from '@/lib/types'

export default async function ReportesPage({
  searchParams,
}: {
  searchParams: Promise<{ desde?: string; hasta?: string; zona?: string }>
}) {
  const sp = await searchParams
  const now = new Date()
  const firstOfMonth = new Date(now.getFullYear(), now.getMonth(), 1).toISOString().slice(0, 10)
  const today = now.toISOString().slice(0, 10)

  const desde = sp.desde ?? firstOfMonth
  const hasta = sp.hasta ?? today

  let rows: ReporteZonaRow[] = []
  try {
    const params = new URLSearchParams({ desde, hasta })
    if (sp.zona) params.set('zona', sp.zona)
    rows = await apiFetch<ReporteZonaRow[]>(`/api/v1/reportes/zona?${params}`)
  } catch { /* API not running */ }

  const totals = rows.reduce((acc, r) => ({
    visitas: acc.visitas + r.totalVisitas,
    clasificadas: acc.clasificadas + r.conClasificacion,
    alto: acc.alto + r.riesgoAlto,
  }), { visitas: 0, clasificadas: 0, alto: 0 })

  return (
    <div>
      {/* Filters */}
      <form className="flex gap-2 items-center flex-wrap mb-4" method="get">
        <label className="text-[12px]" style={{ color: 'var(--text-muted)' }}>Desde</label>
        <input type="date" name="desde" defaultValue={desde}
               className="h-9 border rounded-lg px-3 text-[13px] outline-none"
               style={{ borderColor: 'var(--anemia-border)' }} />
        <label className="text-[12px]" style={{ color: 'var(--text-muted)' }}>Hasta</label>
        <input type="date" name="hasta" defaultValue={hasta}
               className="h-9 border rounded-lg px-3 text-[13px] outline-none"
               style={{ borderColor: 'var(--anemia-border)' }} />
        <input name="zona" defaultValue={sp.zona} placeholder="Zona (opcional)"
               className="h-9 border rounded-lg px-3 text-[13px] outline-none w-[160px]"
               style={{ borderColor: 'var(--anemia-border)' }} />
        <button type="submit" className="h-9 px-4 rounded-lg text-[13px] font-medium text-white"
                style={{ background: '#1E3FB6' }}>
          Aplicar
        </button>
      </form>

      {/* Summary KPIs */}
      {rows.length > 0 && (
        <div className="grid grid-cols-3 gap-3 mb-4">
          {[
            { label: 'Total visitas', value: totals.visitas, color: '#1E3FB6' },
            { label: 'Con clasificación IA', value: totals.clasificadas, color: '#0E7490' },
            { label: 'Riesgo alto', value: totals.alto, color: '#EF4444' },
          ].map(k => (
            <div key={k.label} className="bg-white rounded-[10px] border p-4"
                 style={{ borderColor: 'var(--anemia-border)', borderTop: `3px solid ${k.color}` }}>
              <p className="text-[10px] font-semibold uppercase tracking-[0.06em] mb-1"
                 style={{ color: 'var(--text-muted)' }}>{k.label}</p>
              <p className="text-[28px] font-bold font-mono" style={{ color: 'var(--text-primary)' }}>
                {k.value}
              </p>
            </div>
          ))}
        </div>
      )}

      {/* Table */}
      <div className="bg-white rounded-[10px] border overflow-hidden" style={{ borderColor: 'var(--anemia-border)' }}>
        {rows.length === 0 ? (
          <div className="py-16 text-center" style={{ color: 'var(--text-muted)' }}>
            <p className="text-4xl mb-3">📋</p>
            <p className="text-[14px] font-medium">Sin datos para el período seleccionado</p>
          </div>
        ) : (
          <table className="w-full text-[12px] border-collapse">
            <thead>
              <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--anemia-border)' }}>
                {['Zona', 'Total visitas', 'Con IA', 'Riesgo alto', '% Riesgo alto'].map(h => (
                  <th key={h} className="text-left py-2.5 px-3 font-medium"
                      style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((r, i) => {
                const pct = r.totalVisitas > 0 ? Math.round(r.riesgoAlto / r.totalVisitas * 100) : 0
                const barColor = pct > 30 ? '#EF4444' : pct > 15 ? '#F59E0B' : '#10B981'
                return (
                  <tr key={r.zone} style={{ borderBottom: i < rows.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                    <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>
                      {r.zone ?? 'Sin zona'}
                    </td>
                    <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>{r.totalVisitas}</td>
                    <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>{r.conClasificacion}</td>
                    <td className="py-2.5 px-3 font-semibold" style={{ color: pct > 25 ? '#B91C1C' : 'var(--text-primary)' }}>
                      {r.riesgoAlto}
                    </td>
                    <td className="py-2.5 px-3">
                      <div className="flex items-center gap-2">
                        <div className="w-16 h-1.5 rounded-full" style={{ background: '#E2E8F0' }}>
                          <div className="h-1.5 rounded-full" style={{ width: `${pct}%`, background: barColor }} />
                        </div>
                        <span className="text-[11px] font-semibold" style={{ color: barColor }}>{pct}%</span>
                      </div>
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
