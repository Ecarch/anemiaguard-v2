'use client'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ArrowLeft, Mail, CheckCircle2 } from 'lucide-react'
import Link from 'next/link'

const EMAIL_RX = /^[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}$/

const schema = z.object({
  email: z
    .string()
    .min(1, 'El correo es requerido')
    .regex(EMAIL_RX, 'Formato de correo inválido (usuario@dominio.com)'),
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

export default function ForgotPasswordPage() {
  const [sent,    setSent]    = useState(false)
  const [loading, setLoading] = useState(false)
  const [sentTo,  setSentTo]  = useState('')

  const { register, handleSubmit, formState: { errors } } =
    useForm<FormData>({ resolver: zodResolver(schema) })

  const onSubmit = async ({ email }: FormData) => {
    setLoading(true)
    try {
      await fetch('/api/auth/forgot-password', {
        method:  'POST',
        headers: { 'Content-Type': 'application/json' },
        body:    JSON.stringify({ email }),
      })
      // Siempre mostramos éxito (OWASP: no revelar si el email existe)
      setSentTo(email)
      setSent(true)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div
      className="min-h-screen flex items-center justify-center px-4 py-12"
      style={{ background: C.surface }}
    >
      <div className="w-full max-w-[400px]">

        {/* Logo */}
        <div className="flex items-center gap-3 mb-10">
          <div
            className="w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0"
            style={{ background: `linear-gradient(135deg, ${C.blue}, ${C.cyan})` }}
          >
            <span className="text-white font-extrabold text-base select-none">A</span>
          </div>
          <div>
            <div className="text-sm font-semibold" style={{ color: C.text }}>AnemiaGuard</div>
            <div className="text-[11px]" style={{ color: C.muted }}>
              Sistema de Vigilancia Nutricional
            </div>
          </div>
        </div>

        <div className="bg-white rounded-2xl border p-8" style={{ borderColor: C.border }}>

          {!sent ? (
            <>
              {/* Encabezado */}
              <div className="mb-7">
                <div
                  className="w-11 h-11 rounded-xl flex items-center justify-center mb-5"
                  style={{ background: '#EEF3FE' }}
                >
                  <Mail size={20} style={{ color: C.blue }} />
                </div>
                <p
                  className="text-[11px] font-semibold uppercase tracking-[0.13em] mb-1.5"
                  style={{ color: C.cyan }}
                >
                  Recuperar acceso
                </p>
                <h1 className="font-bold" style={{ fontSize: '22px', color: C.text }}>
                  Restablecer contraseña
                </h1>
                <p className="text-sm mt-2 leading-relaxed" style={{ color: C.muted }}>
                  Ingresa tu correo institucional y te enviaremos un enlace para crear una nueva contraseña.
                </p>
              </div>

              {/* Formulario */}
              <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
                <div className="space-y-1.5">
                  <label
                    htmlFor="email"
                    className="block text-sm font-medium"
                    style={{ color: C.text }}
                  >
                    Correo electrónico
                  </label>
                  <input
                    id="email"
                    type="email"
                    placeholder="usuario@minsa.gob.pe"
                    autoComplete="email"
                    {...register('email')}
                    className="ag-input"
                    style={{ borderColor: errors.email ? '#EF4444' : C.border }}
                  />
                  {errors.email && (
                    <p className="text-xs text-red-500">{errors.email.message}</p>
                  )}
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full h-11 rounded-[10px] font-semibold text-sm text-white transition-opacity cursor-pointer disabled:opacity-60"
                  style={{ background: C.blue }}
                >
                  {loading ? 'Enviando enlace…' : 'Enviar enlace de recuperación'}
                </button>
              </form>

              <p className="text-center text-xs mt-4" style={{ color: C.muted }}>
                El enlace expira en 30 minutos.
              </p>
            </>
          ) : (
            /* Estado: enlace enviado */
            <div className="text-center py-2">
              <div
                className="w-14 h-14 rounded-2xl flex items-center justify-center mx-auto mb-5"
                style={{ background: '#F0FDF4' }}
              >
                <CheckCircle2 size={28} style={{ color: '#10B981' }} />
              </div>
              <h2 className="font-bold text-lg mb-2" style={{ color: C.text }}>
                Enlace enviado
              </h2>
              <p className="text-sm leading-relaxed" style={{ color: C.muted }}>
                Si <span className="font-medium" style={{ color: C.text }}>{sentTo}</span> está registrado,
                recibirás un correo con las instrucciones. Revisa también tu carpeta de spam.
              </p>
              <p className="text-xs mt-3" style={{ color: C.muted }}>
                El enlace expira en 30 minutos.
              </p>
            </div>
          )}
        </div>

        {/* Volver al login */}
        <div className="flex justify-center mt-6">
          <Link
            href="/login"
            className="flex items-center gap-1.5 text-sm font-medium transition-opacity hover:opacity-70"
            style={{ color: C.muted }}
          >
            <ArrowLeft size={14} />
            Volver al inicio de sesión
          </Link>
        </div>
      </div>

    </div>
  )
}
