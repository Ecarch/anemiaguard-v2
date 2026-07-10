import { apiFetch } from '@/lib/api'
import { type Page, type ChildDTO } from '@/lib/types'
import Link from 'next/link'
import { PageHeader } from '@/components/layout/PageHeader'

const PALLOR_META: Record<string, { bg: string; color: string; label: string }> = {
  severo:   { bg: '#FEF2F2', color: '#B91C1C', label: 'Severo'   },
  moderado: { bg: '#FFFBEB', color: '#B45309', label: 'Moderado' },
  leve:     { bg: '#FFF7ED', color: '#C2410C', label: 'Leve'     },
  normal:   { bg: '#ECFDF5', color: '#047857', label: 'Normal'   },
}

const RISK_META: Record<string, { bg: string; color: string }> = {
  alto:     { bg: '#FEF2F2', color: '#B91C1C' },
  moderado: { bg: '#FFFBEB', color: '#B45309' },
  bajo:     { bg: '#ECFDF5', color: '#047857' },
}

interface IaResultSummary {
  childId: string
  firstName: string
  lastName: string
  riskLevel?: string
  pallorLevel?: string
  pallorScore?: number
  zone?: string
}

export default async function IaPage() {
  let children: ChildDTO[] = []
  const iaResults: IaResultSummary[] = []

  try {
    const page = await apiFetch<Page<ChildDTO>>('/api/v1/ninos?size=50')
    children = page.content ?? []
  } catch { /* API no disponible */ }

  // Para cada niño, intentar obtener su último resultado IA via historial de visitas
  // (simplificado: mostramos los niños con link a su historial)
  children.forEach(c => {
    iaResults.push({ childId: c.id, firstName: c.firstName, lastName: c.lastName, zone: c.zone })
  })

  const hasData = iaResults.length > 0

  return (
    <div className="space-y-4">
      <PageHeader
        title="Resultados de IA"
        description="Clasificación de anemia por análisis de palidez conjuntival"
      />

      {/* Info banner */}
      <div
        className="rounded-xl border p-4 flex gap-3.5"
        style={{ borderColor: '#BAE6FD', background: '#F0F9FF' }}
      >
        <div
          className="w-8 h-8 rounded-lg flex items-center justify-center flex-shrink-0 mt-0.5"
          style={{ background: '#0EA5E9', color: '#ffffff', fontSize: 14, fontWeight: 700 }}
        >
          IA
        </div>
        <div>
          <p className="text-[13px] font-semibold mb-0.5" style={{ color: '#0C4A6E' }}>
            Módulo de análisis — Palidez Conjuntival
          </p>
          <p className="text-[12px] leading-relaxed" style={{ color: '#075985' }}>
            El modelo analiza imágenes de conjuntiva ocular y clasifica el nivel de palidez.
            Los resultados completos (imagen, score, justificación normativa) están disponibles
            por visita desde la sección <strong>Niños / Visitas</strong>.
          </p>
        </div>
      </div>

      {/* Escalas de palidez */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
        {Object.entries(PALLOR_META).map(([k, v]) => (
          <div
            key={k}
            className="bg-white rounded-xl border p-3"
            style={{ borderColor: 'var(--anemia-border)', borderLeft: `3px solid ${v.color}` }}
          >
            <span
              className="text-[11px] font-semibold px-2.5 py-0.5 rounded-full inline-block mb-1.5"
              style={{ background: v.bg, color: v.color }}
            >
              {v.label}
            </span>
            <p className="text-[11px] leading-snug" style={{ color: 'var(--text-muted)' }}>
              {k === 'normal'   ? 'Conjuntiva rosada, sin anemia' :
               k === 'leve'    ? 'Ligera palidez, monitorear'    :
               k === 'moderado' ? 'Palidez visible, evaluar'      :
                                  'Palidez intensa, derivar urgente'}
            </p>
          </div>
        ))}
      </div>

      {/* Lista de niños con acceso a resultados */}
      <div className="bg-white rounded-[10px] border overflow-hidden"
           style={{ borderColor: 'var(--anemia-border)' }}>
        <div className="flex items-center px-4 py-3 border-b"
             style={{ borderColor: 'var(--anemia-border)', background: '#F8FAFC' }}>
          <p className="text-[13px] font-semibold" style={{ color: 'var(--text-primary)' }}>
            Niños con historial IA
          </p>
          <span className="ml-2 text-[11px] px-2 py-0.5 rounded-full font-medium"
                style={{ background: '#EEF3FE', color: '#1E3FB6' }}>
            {iaResults.length}
          </span>
          <Link href="/ninos" className="ml-auto text-[12px] font-medium"
                style={{ color: 'var(--color-clinical)' }}>
            Ver todos en Niños →
          </Link>
        </div>

        {!hasData ? (
          <div className="py-14 text-center" style={{ color: 'var(--text-muted)' }}>
            <p className="text-[13px] font-medium">Sin datos disponibles</p>
            <p className="text-[11px] mt-1">La API puede no estar conectada</p>
          </div>
        ) : (
          <table className="w-full text-[12px] border-collapse">
            <thead>
              <tr style={{ borderBottom: '1px solid var(--anemia-border)' }}>
                {['Niño', 'Zona', 'Último resultado IA', ''].map(h => (
                  <th key={h} className="text-left py-2.5 px-4 font-medium"
                      style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {iaResults.map((r, i) => (
                <tr key={r.childId}
                    style={{ borderBottom: i < iaResults.length - 1 ? '1px solid #F1F5F9' : 'none' }}
                    className="hover:bg-slate-50 transition-colors">
                  <td className="py-2.5 px-4 font-medium" style={{ color: 'var(--text-primary)' }}>
                    {r.lastName}, {r.firstName}
                  </td>
                  <td className="py-2.5 px-4" style={{ color: 'var(--text-secondary)' }}>
                    {r.zone ?? '—'}
                  </td>
                  <td className="py-2.5 px-4">
                    <span className="text-[11px] px-2 py-0.5 rounded-full font-medium"
                          style={{ background: '#F1F5F9', color: 'var(--text-muted)' }}>
                      Ver en historial
                    </span>
                  </td>
                  <td className="py-2.5 px-4">
                    <Link href={`/ninos/${r.childId}`}
                          className="text-[11px] font-medium"
                          style={{ color: 'var(--color-clinical)' }}>
                      Ver historial →
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}
