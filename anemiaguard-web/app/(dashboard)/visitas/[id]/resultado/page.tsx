import { apiFetch } from '@/lib/api'
import { type ResultadoIaDTO } from '@/lib/types'
import Link from 'next/link'

function PallorBadge({ level }: { level?: string }) {
  const map: Record<string, { bg: string; color: string }> = {
    normal:   { bg: '#ECFDF5', color: '#047857' },
    leve:     { bg: '#FFFBEB', color: '#B45309' },
    moderado: { bg: '#FFF7ED', color: '#9A3412' },
    severo:   { bg: '#FEF2F2', color: '#B91C1C' },
  }
  const s = map[level?.toLowerCase() ?? ''] ?? { bg: '#F1F5F9', color: '#64748B' }
  return (
    <span className="px-2 py-0.5 rounded-full text-[12px] font-semibold capitalize"
          style={{ background: s.bg, color: s.color }}>
      {level ?? 'Sin datos'}
    </span>
  )
}

function RiskBadge({ level }: { level?: string }) {
  const map: Record<string, { bg: string; color: string; icon: string }> = {
    ALTO:     { bg: '#FEF2F2', color: '#B91C1C', icon: '🔴' },
    MODERADO: { bg: '#FFFBEB', color: '#B45309', icon: '🟡' },
    BAJO:     { bg: '#ECFDF5', color: '#047857', icon: '🟢' },
  }
  const s = map[level?.toUpperCase() ?? ''] ?? { bg: '#F1F5F9', color: '#64748B', icon: '⚪' }
  return (
    <div>
      <div className="text-[22px] font-bold capitalize mb-1" style={{ color: s.color }}>
        {level ?? 'Sin clasificar'}
      </div>
      <span className="px-2 py-0.5 rounded-full text-[12px] font-semibold"
            style={{ background: s.bg, color: s.color }}>
        {s.icon} {level ?? '—'}
      </span>
    </div>
  )
}

function ScoreBar({ score, color }: { score?: number; color: string }) {
  const pct = score != null ? Math.round(score * 100) : 0
  return (
    <div className="mt-2">
      <div className="h-1.5 rounded-full" style={{ background: '#E2E8F0' }}>
        <div className="h-1.5 rounded-full transition-all" style={{ width: `${pct}%`, background: color }} />
      </div>
      <div className="text-[12px] font-semibold mt-1" style={{ color: 'var(--text-primary)' }}>
        {score?.toFixed(2) ?? '—'} / 1.00
      </div>
    </div>
  )
}

export default async function ResultadoIaPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params

  let resultado: ResultadoIaDTO | null = null
  try {
    resultado = await apiFetch<ResultadoIaDTO>(`/api/v1/visitas/${id}/resultado`)
  } catch { /* API not running */ }

  const r = resultado

  return (
    <div>
      {/* Back */}
      <Link href="/ninos" className="inline-flex items-center gap-1.5 mb-4 text-[13px] font-medium"
            style={{ color: 'var(--color-clinical)' }}>
        ← Volver
      </Link>

      <div className="flex items-center gap-3 mb-5">
        <h2 className="text-[16px] font-bold" style={{ color: 'var(--text-primary)' }}>
          Resultado IA — Visita
        </h2>
        {r && (
          <span className="px-2.5 py-1 rounded-full text-[11px] font-semibold"
                style={{ background: r.estado === 'CLASIFICADO' ? '#ECFDF5' : '#F1F5F9',
                         color:      r.estado === 'CLASIFICADO' ? '#047857' : '#64748B' }}>
            {r.estado?.replace('_', ' ')}
          </span>
        )}
      </div>

      {/* 3-card row */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5 mb-4">

        {/* Palidez */}
        <div className="bg-white rounded-[10px] border p-4"
             style={{ borderColor: 'var(--anemia-border)', borderTop: '3px solid #F59E0B' }}>
          <p className="text-[10px] font-semibold uppercase tracking-[0.06em] mb-3"
             style={{ color: 'var(--text-muted)' }}>Palidez conjuntival</p>
          <PallorBadge level={r?.pallorLevel} />
          <div className="mt-3">
            <p className="text-[11px]" style={{ color: 'var(--text-muted)' }}>Score de palidez</p>
            <ScoreBar score={r?.pallorScore} color="#F59E0B" />
          </div>
          {r?.confidenceScore != null && (
            <p className="text-[10px] mt-2" style={{ color: 'var(--text-muted)' }}>
              Confianza modelo: {Math.round(r.confidenceScore * 100)}%
              {r.confidenceScore === 0 && ' ⚠️ baja — revisar manualmente'}
            </p>
          )}
        </div>

        {/* Riesgo */}
        <div className="bg-white rounded-[10px] border p-4"
             style={{ borderColor: 'var(--anemia-border)', borderTop: '3px solid #EF4444' }}>
          <p className="text-[10px] font-semibold uppercase tracking-[0.06em] mb-3"
             style={{ color: 'var(--text-muted)' }}>Clasificación de riesgo</p>
          <RiskBadge level={r?.riskLevel} />
          {r?.riskLevel && (
            <p className="text-[11px] mt-2" style={{ color: 'var(--text-secondary)' }}>
              Clasificado con Qwen2.5-VL-7B + RAG NTS-CRED
            </p>
          )}
          {r?.modelVersion && (
            <p className="text-[10px] mt-1 font-mono" style={{ color: 'var(--text-muted)' }}>
              {r.modelVersion}
            </p>
          )}
        </div>

        {/* Imagen */}
        <div className="bg-white rounded-[10px] border p-4"
             style={{ borderColor: 'var(--anemia-border)', borderTop: '3px solid #1E3FB6' }}>
          <p className="text-[10px] font-semibold uppercase tracking-[0.06em] mb-3"
             style={{ color: 'var(--text-muted)' }}>Imagen conjuntiva</p>
          {r?.imageId ? (
            <>
              <div className="text-[12px] font-medium mb-1" style={{ color: r?.imageValid ? '#047857' : '#B45309' }}>
                {r?.imageValid ? '✅ Imagen válida' : '⚠️ Calidad baja'}
              </div>
              {r?.captureQualityScore != null && (
                <div className="mt-2">
                  <p className="text-[11px]" style={{ color: 'var(--text-muted)' }}>Score de calidad</p>
                  <ScoreBar score={r.captureQualityScore} color="#0E7490" />
                </div>
              )}
            </>
          ) : (
            <p className="text-[12px]" style={{ color: 'var(--text-muted)' }}>Sin imagen registrada</p>
          )}
        </div>
      </div>

      {/* Justificación */}
      {r?.justificationText && (
        <div className="bg-white rounded-[10px] border p-4 mb-4"
             style={{ borderColor: 'var(--anemia-border)' }}>
          <p className="text-[13px] font-semibold mb-3" style={{ color: 'var(--text-primary)' }}>
            Justificación clínica
          </p>
          <div className="text-[12px] leading-relaxed p-3 rounded-lg"
               style={{ background: '#F8FAFC', borderLeft: '3px solid #0E7490',
                        color: 'var(--text-secondary)' }}>
            {r.justificationText}
          </div>
        </div>
      )}

      {/* Recomendación */}
      {r?.recommendedAction && (
        <div className="bg-white rounded-[10px] border p-4"
             style={{ borderColor: 'var(--anemia-border)' }}>
          <p className="text-[13px] font-semibold mb-2" style={{ color: 'var(--text-primary)' }}>
            Acción recomendada
          </p>
          <div className="text-[12px] p-3 rounded-lg font-medium"
               style={{ background: r?.riskLevel === 'ALTO' ? '#FEF2F2' : '#F0FDF4',
                        color:      r?.riskLevel === 'ALTO' ? '#B91C1C' : '#166534' }}>
            {r.recommendedAction}
          </div>
        </div>
      )}

      {/* Empty state */}
      {!r && (
        <div className="bg-white rounded-[10px] border py-16 text-center"
             style={{ borderColor: 'var(--anemia-border)' }}>
          <p className="text-4xl mb-3">🤖</p>
          <p className="text-[14px] font-medium" style={{ color: 'var(--text-muted)' }}>
            Sin resultados IA disponibles
          </p>
          <p className="text-[12px] mt-1" style={{ color: 'var(--text-muted)' }}>
            La visita aún no ha sido analizada o la API no está disponible
          </p>
        </div>
      )}
    </div>
  )
}
