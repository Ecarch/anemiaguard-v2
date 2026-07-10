'use client'
import { useState } from 'react'
import { Eye, EyeOff, CheckCircle2 } from 'lucide-react'

type ShowState = { current: boolean; nuevo: boolean; confirm: boolean }

export function ChangePasswordForm() {
  const [form, setForm]     = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const [show, setShow]     = useState<ShowState>({ current: false, nuevo: false, confirm: false })
  const [loading, setLoading] = useState(false)
  const [error, setError]   = useState<string | null>(null)
  const [success, setSuccess] = useState(false)

  const toggle = (k: keyof ShowState) => setShow(p => ({ ...p, [k]: !p[k] }))

  const PWD_RX = /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d).{8,128}$/

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!form.currentPassword)              { setError('La contraseña actual es requerida'); return }
    if (!PWD_RX.test(form.newPassword))     { setError('La nueva contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula y un número'); return }
    if (form.newPassword !== form.confirm)  { setError('Las contraseñas no coinciden'); return }
    setLoading(true)
    setError(null)
    const res  = await fetch('/api/auth/change-password', {
      method:  'POST',
      headers: { 'Content-Type': 'application/json' },
      body:    JSON.stringify({ currentPassword: form.currentPassword, newPassword: form.newPassword }),
    })
    const body = await res.json().catch(() => ({}))
    setLoading(false)
    if (!res.ok) { setError(body.error ?? 'Error al cambiar la contraseña'); return }
    setSuccess(true)
    setForm({ currentPassword: '', newPassword: '', confirm: '' })
  }

  if (success) {
    return (
      <div className="flex items-center gap-3 p-4 rounded-xl"
           style={{ background: '#ECFDF5', border: '1px solid #A7F3D0' }}>
        <CheckCircle2 size={20} style={{ color: '#059669', flexShrink: 0 }} />
        <div>
          <p className="font-semibold text-[13px]" style={{ color: '#065F46' }}>Contraseña actualizada</p>
          <button onClick={() => setSuccess(false)} className="text-[12px] underline mt-0.5"
                  style={{ color: '#059669' }}>Cambiar nuevamente</button>
        </div>
      </div>
    )
  }

  const Field = ({
    label, value, field, showKey,
  }: {
    label: string; value: string; field: keyof typeof form; showKey: keyof ShowState
  }) => (
    <div>
      <label className="block text-[11px] font-semibold uppercase tracking-wide mb-1"
             style={{ color: '#64748B' }}>{label}</label>
      <div className="relative">
        <input type={show[showKey] ? 'text' : 'password'} value={value}
               onChange={e => setForm(p => ({ ...p, [field]: e.target.value }))}
               className="w-full rounded-lg border px-3 py-2 pr-10 text-[13px] outline-none"
               style={{ borderColor: '#E2E8F0', color: '#0F172A' }} />
        <button type="button" onClick={() => toggle(showKey)}
                className="absolute right-3 top-1/2 -translate-y-1/2"
                style={{ color: '#94A3B8' }}>
          {show[showKey] ? <EyeOff size={15} /> : <Eye size={15} />}
        </button>
      </div>
    </div>
  )

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <Field label="Contraseña actual" value={form.currentPassword} field="currentPassword" showKey="current" />
      <Field label="Nueva contraseña"  value={form.newPassword}     field="newPassword"     showKey="nuevo" />
      <Field label="Confirmar contraseña nueva" value={form.confirm} field="confirm"         showKey="confirm" />

      {error && (
        <p className="text-[12px] px-3 py-2 rounded-lg" style={{ background: '#FEF2F2', color: '#B91C1C' }}>
          {error}
        </p>
      )}

      <button type="submit" disabled={loading || !form.currentPassword || !form.newPassword || !form.confirm}
              className="w-full h-9 rounded-lg text-[13px] font-medium text-white transition-colors"
              style={{ background: loading ? '#93C5FD' : '#1E3FB6',
                       opacity: (!form.currentPassword || !form.newPassword || !form.confirm) ? 0.6 : 1 }}>
        {loading ? 'Cambiando…' : 'Cambiar contraseña'}
      </button>
    </form>
  )
}
