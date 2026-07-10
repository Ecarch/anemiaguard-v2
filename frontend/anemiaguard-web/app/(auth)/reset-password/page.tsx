'use client'
import { Suspense, useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Eye, EyeOff, KeyRound, CheckCircle2, AlertTriangle } from 'lucide-react'
import Link from 'next/link'

const PWD_RX = /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d).{8,128}$/

const schema = z.object({
  newPassword: z
    .string()
    .min(8, 'Mínimo 8 caracteres')
    .max(128, 'Máximo 128 caracteres')
    .regex(PWD_RX, 'Debe incluir mayúscula, minúscula y un número'),
  confirm: z.string().min(1, 'Confirma la contraseña'),
}).refine(d => d.newPassword === d.confirm, {
  message: 'Las contraseñas no coinciden',
  path:    ['confirm'],
})
type FormData = z.infer<typeof schema>

const C = {
  cyan:    '#16B8E8',
  blue:    '#1E3FB6',
  border:  '#E2E8F0',
  surface: '#F8FAFC',
  text:    '#0F172A',
  muted:   '#64748B',
} as const

/* ── Componente interno (usa useSearchParams → debe estar en Suspense) ── */
function ResetContent() {
  const router       = useRouter()
  const searchParams = useSearchParams()
  const token        = searchParams.get('token')

  const [done,         setDone]         = useState(false)
  const [loading,      setLoading]      = useState(false)
  const [apiError,     setApiError]     = useState<string | null>(null)
  const [showNew,      setShowNew]      = useState(false)
  const [showConfirm,  setShowConfirm]  = useState(false)

  const { register, handleSubmit, formState: { errors } } =
    useForm<FormData>({ resolver: zodResolver(schema) })

  /* Token ausente o malformado */
  if (!token) {
    return (
      <div className="text-center py-2">
        <div
          className="w-14 h-14 rounded-2xl flex items-center justify-center mx-auto mb-5"
          style={{ background: '#FEF2F2' }}
        >
          <AlertTriangle size={26} style={{ color: '#EF4444' }} />
        </div>
        <h2 className="font-bold text-lg mb-2" style={{ color: C.text }}>
          Enlace inválido
        </h2>
        <p className="text-sm leading-relaxed mb-6" style={{ color: C.muted }}>
          Este enlace no es válido o ha expirado.<br />
          Solicita uno nuevo desde el login.
        </p>
        <Link
          href="/forgot-password"
          className="inline-block h-11 px-6 rounded-[10px] font-semibold text-sm text-white transition-opacity hover:opacity-80"
          style={{ background: C.blue, lineHeight: '44px' }}
        >
          Solicitar nuevo enlace
        </Link>
      </div>
    )
  }

  const onSubmit = async ({ newPassword }: FormData) => {
    setLoading(true)
    setApiError(null)
    try {
      const res = await fetch('/api/auth/reset-password', {
        method:  'POST',
        headers: { 'Content-Type': 'application/json' },
        body:    JSON.stringify({ token, newPassword }),
      })
      if (res.status === 401) {
        const body = await res.json().catch(() => ({}))
        setApiError(body.error ?? 'El enlace es inválido o ya expiró.')
        return
      }
      if (!res.ok) {
        setApiError('Error del servidor. Intenta nuevamente.')
        return
      }
      setDone(true)
    } finally {
      setLoading(false)
    }
  }

  if (done) {
    return (
      <div className="text-center py-2">
        <div
          className="w-14 h-14 rounded-2xl flex items-center justify-center mx-auto mb-5"
          style={{ background: '#F0FDF4' }}
        >
          <CheckCircle2 size={28} style={{ color: '#10B981' }} />
        </div>
        <h2 className="font-bold text-lg mb-2" style={{ color: C.text }}>
          Contraseña actualizada
        </h2>
        <p className="text-sm leading-relaxed mb-6" style={{ color: C.muted }}>
          Tu contraseña fue cambiada correctamente.<br />
          Ya puedes ingresar al sistema.
        </p>
        <button
          onClick={() => router.push('/login')}
          className="w-full h-11 rounded-[10px] font-semibold text-sm text-white transition-opacity cursor-pointer hover:opacity-90"
          style={{ background: C.blue }}
        >
          Ir al inicio de sesión
        </button>
      </div>
    )
  }

  return (
    <>
      {/* Encabezado */}
      <div className="mb-7">
        <div
          className="w-11 h-11 rounded-xl flex items-center justify-center mb-5"
          style={{ background: '#EEF3FE' }}
        >
          <KeyRound size={20} style={{ color: C.blue }} />
        </div>
        <p
          className="text-[11px] font-semibold uppercase tracking-[0.13em] mb-1.5"
          style={{ color: C.cyan }}
        >
          Nueva contraseña
        </p>
        <h1 className="font-bold" style={{ fontSize: '22px', color: C.text }}>
          Restablecer contraseña
        </h1>
        <p className="text-sm mt-2 leading-relaxed" style={{ color: C.muted }}>
          Elige una contraseña segura de al menos 8 caracteres.
        </p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">

        {/* Nueva contraseña */}
        <div className="space-y-1.5">
          <label htmlFor="newPassword" className="block text-sm font-medium" style={{ color: C.text }}>
            Nueva contraseña
          </label>
          <div className="relative">
            <input
              id="newPassword"
              type={showNew ? 'text' : 'password'}
              autoComplete="new-password"
              {...register('newPassword')}
              className="ag-input pr-11"
              style={{ borderColor: errors.newPassword ? '#EF4444' : C.border }}
            />
            <button
              type="button"
              onClick={() => setShowNew(v => !v)}
              tabIndex={-1}
              aria-label={showNew ? 'Ocultar contraseña' : 'Mostrar contraseña'}
              className="absolute right-3 top-1/2 -translate-y-1/2 cursor-pointer transition-opacity hover:opacity-60"
              style={{ color: '#94A3B8' }}
            >
              {showNew ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>
          {errors.newPassword && (
            <p className="text-xs text-red-500">{errors.newPassword.message}</p>
          )}
        </div>

        {/* Confirmar contraseña */}
        <div className="space-y-1.5">
          <label htmlFor="confirm" className="block text-sm font-medium" style={{ color: C.text }}>
            Confirmar contraseña
          </label>
          <div className="relative">
            <input
              id="confirm"
              type={showConfirm ? 'text' : 'password'}
              autoComplete="new-password"
              {...register('confirm')}
              className="ag-input pr-11"
              style={{ borderColor: errors.confirm ? '#EF4444' : C.border }}
            />
            <button
              type="button"
              onClick={() => setShowConfirm(v => !v)}
              tabIndex={-1}
              aria-label={showConfirm ? 'Ocultar contraseña' : 'Mostrar contraseña'}
              className="absolute right-3 top-1/2 -translate-y-1/2 cursor-pointer transition-opacity hover:opacity-60"
              style={{ color: '#94A3B8' }}
            >
              {showConfirm ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>
          {errors.confirm && (
            <p className="text-xs text-red-500">{errors.confirm.message}</p>
          )}
        </div>

        {apiError && (
          <div className="text-sm text-red-600 bg-red-50 border border-red-200 rounded-lg px-4 py-3">
            {apiError}{' '}
            {apiError.includes('expiró') && (
              <Link href="/forgot-password" className="font-semibold underline" style={{ color: C.blue }}>
                Solicitar uno nuevo
              </Link>
            )}
          </div>
        )}

        <button
          type="submit"
          disabled={loading}
          className="w-full h-11 rounded-[10px] font-semibold text-sm text-white transition-opacity cursor-pointer disabled:opacity-60"
          style={{ background: C.blue }}
        >
          {loading ? 'Guardando…' : 'Guardar nueva contraseña'}
        </button>
      </form>
    </>
  )
}

/* ── Página pública (envuelve ResetContent en Suspense) ─────────────── */
export default function ResetPasswordPage() {
  return (
    <div
      className="min-h-screen flex items-center justify-center px-4 py-12"
      style={{ background: '#F8FAFC' }}
    >
      <div className="w-full max-w-[400px]">

        {/* Logo */}
        <div className="flex items-center gap-3 mb-10">
          <div
            className="w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0"
            style={{ background: 'linear-gradient(135deg, #1E3FB6, #16B8E8)' }}
          >
            <span className="text-white font-extrabold text-base select-none">A</span>
          </div>
          <div>
            <div className="text-sm font-semibold" style={{ color: '#0F172A' }}>AnemiaGuard</div>
            <div className="text-[11px]" style={{ color: '#64748B' }}>
              Sistema de Vigilancia Nutricional
            </div>
          </div>
        </div>

        <div className="bg-white rounded-2xl border p-8" style={{ borderColor: '#E2E8F0' }}>
          <Suspense fallback={<div className="h-48" />}>
            <ResetContent />
          </Suspense>
        </div>

        <div className="flex justify-center mt-6">
          <Link
            href="/login"
            className="text-sm font-medium transition-opacity hover:opacity-70"
            style={{ color: '#64748B' }}
          >
            ← Volver al inicio de sesión
          </Link>
        </div>
      </div>

    </div>
  )
}
