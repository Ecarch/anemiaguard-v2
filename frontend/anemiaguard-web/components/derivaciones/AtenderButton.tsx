'use client'
import { useState } from 'react'
import { useRouter } from 'next/navigation'

export function AtenderButton({ id }: { id: string }) {
  const router   = useRouter()
  const [open, setOpen]       = useState(false)
  const [notes, setNotes]     = useState('')
  const [loading, setLoading] = useState(false)
  const [done, setDone]       = useState(false)
  const [error, setError]     = useState<string | null>(null)

  const confirm = async () => {
    setLoading(true)
    setError(null)
    const res  = await fetch(`/api/derivaciones/${id}/atender`, {
      method:  'POST',
      headers: { 'Content-Type': 'application/json' },
      body:    JSON.stringify({ notes: notes.trim() || undefined }),
    })
    const data = await res.json().catch(() => ({}))
    setLoading(false)
    if (!res.ok) { setError(data.error ?? 'Error al atender'); return }
    setDone(true)
    setOpen(false)
    router.refresh()
  }

  if (done) {
    return <span className="text-[11px] px-2 py-1 font-medium" style={{ color: '#047857' }}>✓ Atendido</span>
  }

  return (
    <>
      <button onClick={() => { setOpen(true); setError(null); setNotes('') }}
              className="text-[11px] px-2 py-1 border rounded hover:bg-cyan-50 transition-colors"
              style={{ borderColor: '#0E7490', color: '#0E7490' }}>
        Atender
      </button>

      {open && (
        <div className="fixed inset-0 flex items-center justify-center z-50"
             style={{ background: 'rgba(15,23,42,0.5)' }}
             onClick={e => { if (e.target === e.currentTarget) setOpen(false) }}>
          <div className="bg-white rounded-xl shadow-2xl w-full max-w-sm p-6"
               style={{ border: '1px solid #E2E8F0' }}>
            <h3 className="font-semibold text-[15px] mb-1" style={{ color: '#0F172A' }}>
              Confirmar atención
            </h3>
            <p className="text-[12px] mb-4" style={{ color: '#64748B' }}>
              Esto marcará la derivación como atendida y registrará la fecha actual.
            </p>

            <label className="block text-[11px] font-semibold uppercase tracking-wide mb-1"
                   style={{ color: '#64748B' }}>
              Observaciones (opcional)
            </label>
            <textarea value={notes} onChange={e => setNotes(e.target.value)} rows={3}
                      placeholder="Notas de la atención…"
                      className="w-full rounded-lg border px-3 py-2 text-[13px] outline-none resize-none"
                      style={{ borderColor: '#E2E8F0', color: '#0F172A' }} />

            {error && <p className="mt-2 text-[12px]" style={{ color: '#B91C1C' }}>{error}</p>}

            <div className="flex gap-2 mt-4">
              <button onClick={() => setOpen(false)}
                      className="flex-1 h-9 rounded-lg text-[13px] font-medium border"
                      style={{ borderColor: '#E2E8F0', color: '#64748B' }}>
                Cancelar
              </button>
              <button onClick={confirm} disabled={loading}
                      className="flex-1 h-9 rounded-lg text-[13px] font-medium text-white transition-colors"
                      style={{ background: loading ? '#67E8F9' : '#0E7490' }}>
                {loading ? 'Procesando…' : 'Confirmar'}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
