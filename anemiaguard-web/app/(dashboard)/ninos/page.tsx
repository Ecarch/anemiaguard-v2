import { apiFetch } from '@/lib/api'
import { type ChildDTO, type Page } from '@/lib/types'
import Link from 'next/link'

const RISK_BADGE: Record<string, { bg: string; color: string; label: string }> = {
  ALTO:     { bg: '#FEF2F2', color: '#B91C1C', label: '🔴 Alto' },
  MODERADO: { bg: '#FFFBEB', color: '#B45309', label: '🟡 Moderado' },
  BAJO:     { bg: '#ECFDF5', color: '#047857', label: '🟢 Bajo' },
}

function ageMonths(birthDate: string): number {
  const diff = Date.now() - new Date(birthDate).getTime()
  return Math.floor(diff / (1000 * 60 * 60 * 24 * 30.4))
}

interface SearchParams {
  search?: string
  zona?: string
  page?: string
}

export default async function NinosPage({ searchParams }: { searchParams: Promise<SearchParams> }) {
  const sp = await searchParams
  const params = new URLSearchParams()
  if (sp.search) params.set('search', sp.search)
  if (sp.zona)   params.set('zona', sp.zona)
  params.set('page', sp.page ?? '0')
  params.set('size', '20')

  let data: Page<ChildDTO> | null = null
  try {
    data = await apiFetch<Page<ChildDTO>>(`/api/v1/ninos?${params}`)
  } catch { /* API not running — show empty state */ }

  const children = data?.content ?? []
  const total    = data?.totalElements ?? 0

  return (
    <div>
      {/* Filters */}
      <form className="flex gap-2 mb-4 flex-wrap" method="get">
        <input name="search" defaultValue={sp.search} placeholder="🔍 Nombre del niño..."
               className="h-9 border rounded-lg px-3 text-[13px] outline-none flex-1 min-w-[180px] max-w-[260px]"
               style={{ borderColor: 'var(--anemia-border)', color: 'var(--text-primary)' }} />
        <input name="zona" defaultValue={sp.zona} placeholder="Zona..."
               className="h-9 border rounded-lg px-3 text-[13px] outline-none w-[140px]"
               style={{ borderColor: 'var(--anemia-border)', color: 'var(--text-primary)' }} />
        <button type="submit" className="h-9 px-4 rounded-lg text-[13px] font-medium text-white"
                style={{ background: '#1E3FB6' }}>
          Buscar
        </button>
        {(sp.search || sp.zona) && (
          <Link href="/ninos" className="h-9 px-4 rounded-lg text-[13px] font-medium flex items-center"
             style={{ border: '1px solid var(--anemia-border)', color: 'var(--text-secondary)' }}>
            Limpiar
          </Link>
        )}
        <span className="ml-auto text-[12px] flex items-center" style={{ color: 'var(--text-muted)' }}>
          {total.toLocaleString()} niños
        </span>
      </form>

      {/* Table */}
      <div className="bg-white rounded-[10px] border overflow-hidden" style={{ borderColor: 'var(--anemia-border)' }}>
        {children.length === 0 ? (
          <div className="py-16 text-center" style={{ color: 'var(--text-muted)' }}>
            <p className="text-4xl mb-3">👶</p>
            <p className="text-[14px] font-medium">No se encontraron niños</p>
            <p className="text-[12px] mt-1">Ajusta los filtros de búsqueda</p>
          </div>
        ) : (
          <table className="w-full text-[12px] border-collapse">
            <thead>
              <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--anemia-border)' }}>
                {['Código', 'Nombre', 'Edad', 'Sexo', 'Zona', 'Último riesgo IA', ''].map(h => (
                  <th key={h} className="text-left py-2.5 px-3 font-medium"
                      style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {children.map((c, i) => (
                <tr key={c.id} style={{ borderBottom: i < children.length - 1 ? '1px solid #F1F5F9' : 'none' }}
                    className="hover:bg-slate-50 transition-colors">
                  <td className="py-2.5 px-3 font-mono text-[11px]"
                      style={{ color: 'var(--text-muted)' }}>{c.codigoNino?.slice(0, 8)}…</td>
                  <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>
                    {c.lastName}, {c.firstName}
                  </td>
                  <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>
                    {ageMonths(c.birthDate)} m
                  </td>
                  <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>
                    {c.sex === 'M' ? '♂ M' : '♀ F'}
                  </td>
                  <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>
                    {c.zone ?? '—'}
                  </td>
                  <td className="py-2.5 px-3">
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-medium"
                          style={{ background: '#F1F5F9', color: 'var(--text-muted)' }}>
                      Sin datos
                    </span>
                  </td>
                  <td className="py-2.5 px-3">
                    <Link href={`/ninos/${c.id}`} className="text-[11px] font-medium"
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

      {/* Pagination */}
      {data && data.totalPages > 1 && (
        <div className="flex items-center justify-between mt-3">
          <span className="text-[12px]" style={{ color: 'var(--text-muted)' }}>
            Pág. {(data.number + 1)} de {data.totalPages}
          </span>
          <div className="flex gap-2">
            {data.number > 0 && (
              <Link href={`/ninos?${new URLSearchParams({ ...sp, page: String(data.number - 1) })}`}
                    className="h-8 px-3 border rounded-lg text-[12px] flex items-center"
                    style={{ borderColor: 'var(--anemia-border)', color: 'var(--text-secondary)' }}>
                ← Anterior
              </Link>
            )}
            {data.number < data.totalPages - 1 && (
              <Link href={`/ninos?${new URLSearchParams({ ...sp, page: String(data.number + 1) })}`}
                    className="h-8 px-3 border rounded-lg text-[12px] flex items-center"
                    style={{ borderColor: 'var(--anemia-border)', color: 'var(--text-secondary)' }}>
                Siguiente →
              </Link>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
