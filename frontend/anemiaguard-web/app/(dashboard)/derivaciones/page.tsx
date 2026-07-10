import { apiFetch } from '@/lib/api'
import { type ReferralDTO } from '@/lib/types'
import Link from 'next/link'
import { AtenderButton } from '@/components/derivaciones/AtenderButton'
import { PageHeader } from '@/components/layout/PageHeader'

function formatDate(iso: string) {
  return new Date(iso).toLocaleDateString('es-PE', { day: '2-digit', month: 'short', year: 'numeric' })
}

function daysSince(iso: string) {
  return Math.floor((Date.now() - new Date(iso).getTime()) / 86400000)
}

export default async function DerivacionesPage({
  searchParams,
}: {
  searchParams: Promise<{ status?: string }>
}) {
  const sp     = await searchParams
  const status = sp.status ?? 'PENDIENTE'

  let derivaciones: ReferralDTO[] = []
  try {
    const raw = await apiFetch<ReferralDTO[] | { content: ReferralDTO[] }>(`/api/v1/derivaciones?status=${status}`)
    derivaciones = Array.isArray(raw) ? raw : (raw as { content: ReferralDTO[] }).content ?? []
  } catch { /* API not running */ }

  const TAB_LABELS: Record<string, string> = {
    PENDIENTE: `Pendientes${status === 'PENDIENTE' ? ` (${derivaciones.length})` : ''}`,
    ATENDIDO: 'Atendidos',
    CANCELADO: 'Cancelados',
  }

  return (
    <div>
      <PageHeader
        title="Derivaciones"
        description="Seguimiento de derivaciones a establecimientos de salud"
      />

      {/* Pill tabs */}
      <div className="flex gap-1.5 mb-4 p-1 rounded-xl w-fit" style={{ background: 'var(--surface-page)', border: '1.5px solid var(--anemia-border)' }}>
        {['PENDIENTE', 'ATENDIDO', 'CANCELADO'].map(s => (
          <a
            key={s}
            href={`/derivaciones?status=${s}`}
            className="px-4 py-1.5 rounded-lg text-[13px] font-semibold transition-all"
            style={{
              background: status === s ? 'var(--color-primary)' : 'transparent',
              color: status === s ? '#ffffff' : 'var(--text-muted)',
            }}
          >
            {TAB_LABELS[s]}
          </a>
        ))}
      </div>

      {/* Table */}
      <div className="bg-white rounded-[10px] border overflow-hidden" style={{ borderColor: 'var(--anemia-border)' }}>
        {derivaciones.length === 0 ? (
          <div className="py-16 text-center" style={{ color: 'var(--text-muted)' }}>
            <p className="text-[14px] font-medium">Sin derivaciones {status.toLowerCase()}s</p>
          </div>
        ) : (
          <table className="w-full text-[12px] border-collapse">
            <thead>
              <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--anemia-border)' }}>
                {['#', 'Fecha', 'Días pendiente', 'Estado', 'Centro de salud', ''].map(h => (
                  <th key={h} className="text-left py-2.5 px-3 font-medium"
                      style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {derivaciones.map((d, i) => {
                const dias = daysSince(d.referredAt)
                return (
                  <tr key={d.id}
                      style={{ borderBottom: i < derivaciones.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                    <td className="py-2.5 px-3 font-mono text-[11px] font-semibold"
                        style={{ color: 'var(--text-muted)' }}>#{i + 1}</td>
                    <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>
                      {formatDate(d.referredAt)}
                    </td>
                    <td className="py-2.5 px-3">
                      <span className="font-semibold"
                            style={{ color: dias > 7 ? '#B91C1C' : dias > 3 ? '#B45309' : '#047857' }}>
                        {dias} día{dias !== 1 ? 's' : ''}
                        {dias > 7 ? ' ⚠️' : ''}
                      </span>
                    </td>
                    <td className="py-2.5 px-3">
                      <span className="px-2 py-0.5 rounded-full text-[11px] font-medium"
                            style={{
                              background: d.status === 'ATENDIDO' ? '#ECFDF5' : d.status === 'CANCELADO' ? '#F1F5F9' : '#FFFBEB',
                              color:      d.status === 'ATENDIDO' ? '#047857' : d.status === 'CANCELADO' ? '#64748B' : '#B45309',
                            }}>
                        {d.status}
                      </span>
                    </td>
                    <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>
                      {d.healthCenter ?? '—'}
                    </td>
                    <td className="py-2.5 px-3">
                      <div className="flex gap-1.5">
                        <Link href={`/visitas/${d.visitId}/resultado`}
                           className="text-[11px] px-2 py-1 border rounded"
                           style={{ borderColor: 'var(--anemia-border)', color: 'var(--text-secondary)' }}>
                          Ver IA
                        </Link>
                        {d.status === 'PENDIENTE' && <AtenderButton id={d.id} />}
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
