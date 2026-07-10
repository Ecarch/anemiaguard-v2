import { apiFetch } from '@/lib/api'
import { type NinoDetalleDTO, type VisitResponse } from '@/lib/types'
import ChatPanel from '@/components/chat/ChatPanel'
import Link from 'next/link'

const STATUS_STYLE: Record<string, { bg: string; color: string }> = {
  PENDIENTE:    { bg: '#EEF3FE', color: '#1E3FB6' },
  PENDIENTE_IA: { bg: '#FFFBEB', color: '#B45309' },
  COMPLETADO:   { bg: '#ECFDF5', color: '#047857' },
  ERROR_IA:     { bg: '#FEF2F2', color: '#B91C1C' },
}

function ageMonths(birthDate: string): string {
  const days = Math.floor((Date.now() - new Date(birthDate).getTime()) / 86400000)
  const months = Math.floor(days / 30.4)
  const years = Math.floor(months / 12)
  return years > 0 ? `${years} años ${months % 12} meses` : `${months} meses`
}

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString('es-PE', { day: '2-digit', month: 'short', year: 'numeric' })
}

export default async function NinoDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params

  let visits: VisitResponse[] = []
  let nino: NinoDetalleDTO | null = null

  try {
    const [historialData, ninoData] = await Promise.allSettled([
      apiFetch<VisitResponse[]>(`/api/v1/ninos/${id}/historial`),
      apiFetch<NinoDetalleDTO>(`/api/v1/ninos/${id}`),
    ])
    if (historialData.status === 'fulfilled') visits = historialData.value
    if (ninoData.status === 'fulfilled') nino = ninoData.value
  } catch { /* API not running */ }

  const nombreNino = nino ? `${nino.firstName} ${nino.lastName}` : undefined

  return (
    <div>
      <ChatPanel ninoId={id} nombreNino={nombreNino} />

      {/* Back */}
      <Link href="/ninos" className="inline-flex items-center gap-1.5 mb-4 text-[13px] font-medium"
            style={{ color: 'var(--color-clinical)' }}>
        ← Volver a niños
      </Link>

      {/* Child header card */}
      <div className="bg-white rounded-[10px] border p-5 mb-4"
           style={{ borderColor: 'var(--anemia-border)', borderLeft: '4px solid #0E7490' }}>
        <div className="flex items-start gap-4">
          <div className="w-12 h-12 rounded-full flex items-center justify-center text-xl flex-shrink-0"
               style={{ background: '#ECFEFF' }}>👶</div>
          <div>
            <h2 className="text-[16px] font-bold" style={{ color: 'var(--text-primary)' }}>
              Expediente #{id.slice(0, 8).toUpperCase()}
            </h2>
            <p className="text-[12px] mt-0.5" style={{ color: 'var(--text-muted)' }}>
              {visits.length} visita{visits.length !== 1 ? 's' : ''} registrada{visits.length !== 1 ? 's' : ''}
            </p>
          </div>
        </div>
      </div>

      {/* Visit timeline */}
      <h3 className="text-[14px] font-semibold mb-3" style={{ color: 'var(--text-primary)' }}>
        Historial de visitas
      </h3>

      {visits.length === 0 ? (
        <div className="bg-white rounded-[10px] border py-12 text-center"
             style={{ borderColor: 'var(--anemia-border)' }}>
          <p className="text-3xl mb-2">📋</p>
          <p className="text-[13px] font-medium" style={{ color: 'var(--text-muted)' }}>
            Sin visitas registradas
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {visits.map((v, i) => {
            const st = STATUS_STYLE[v.status] ?? { bg: '#F1F5F9', color: '#64748B' }
            return (
              <div key={v.id} className="bg-white rounded-[10px] border p-4 flex items-start gap-4"
                   style={{ borderColor: 'var(--anemia-border)' }}>
                {/* Timeline dot */}
                <div className="flex flex-col items-center gap-1 flex-shrink-0">
                  <div className="w-8 h-8 rounded-full flex items-center justify-center text-[11px] font-bold text-white"
                       style={{ background: i === 0 ? '#0E7490' : '#CBD5E1' }}>
                    {visits.length - i}
                  </div>
                  {i < visits.length - 1 && (
                    <div className="w-0.5 h-8" style={{ background: '#E2E8F0' }} />
                  )}
                </div>

                {/* Visit info */}
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="text-[13px] font-semibold" style={{ color: 'var(--text-primary)' }}>
                      Visita — {formatDate(v.visitDate)}
                    </span>
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-medium"
                          style={{ background: st.bg, color: st.color }}>
                      {v.status.replace('_', ' ')}
                    </span>
                    {v.isSynced && (
                      <span className="text-[10px]" style={{ color: 'var(--text-muted)' }}>📱 sync</span>
                    )}
                  </div>
                  <div className="flex gap-4 mt-1.5 text-[12px]" style={{ color: 'var(--text-secondary)' }}>
                    {v.weightKg && <span>⚖️ {v.weightKg} kg</span>}
                    {v.heightCm && <span>📏 {v.heightCm} cm</span>}
                    {!v.weightKg && !v.heightCm && <span style={{ color: 'var(--text-muted)' }}>Sin mediciones</span>}
                  </div>
                  {v.notes && (
                    <p className="text-[11px] mt-1 italic" style={{ color: 'var(--text-muted)' }}>
                      {v.notes}
                    </p>
                  )}
                </div>

                {/* Action */}
                {(v.status === 'COMPLETADO' || v.status === 'COMPLETADA') && (
                  <Link href={`/visitas/${v.id}/resultado`}
                        className="flex-shrink-0 text-[11px] font-medium whitespace-nowrap"
                        style={{ color: 'var(--color-clinical)' }}>
                    Ver IA →
                  </Link>
                )}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
