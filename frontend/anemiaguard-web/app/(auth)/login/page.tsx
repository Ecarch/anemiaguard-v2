'use client'
import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Eye, EyeOff } from 'lucide-react'

const EMAIL_RX = /^[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}$/

const schema = z.object({
  email: z
    .string()
    .min(1, 'El correo es requerido')
    .regex(EMAIL_RX, 'Formato de correo inválido (usuario@dominio.com)'),
  password: z
    .string()
    .min(8, 'La contraseña debe tener al menos 8 caracteres'),
})
type FormData = z.infer<typeof schema>

const C = {
  navy:    '#091428',
  cyan:    '#16B8E8',
  blue:    '#1E3FB6',
  slate:   '#94A3B8',
  muted:   '#475569',
  border:  '#E2E8F0',
  surface: '#F8FAFC',
  text:    '#0F172A',
} as const

export default function LoginPage() {
  const router = useRouter()
  const [apiError,     setApiError]     = useState<string | null>(null)
  const [loading,      setLoading]      = useState(false)
  const [showPassword, setShowPassword] = useState(false)

  const { register, handleSubmit, formState: { errors } } =
    useForm<FormData>({ resolver: zodResolver(schema) })

  const onSubmit = async (data: FormData) => {
    setLoading(true)
    setApiError(null)
    try {
      const res  = await fetch('/api/auth/login', {
        method:  'POST',
        headers: { 'Content-Type': 'application/json' },
        body:    JSON.stringify(data),
      })
      const body = await res.json().catch(() => ({}))
      if (res.status === 401) { setApiError('Credenciales inválidas'); return }
      if (res.status === 429) { setApiError(body.error ?? 'Demasiados intentos. Espera un momento.'); return }
      if (!res.ok)            { setApiError(body.error ?? 'Error del servidor. Intenta nuevamente.'); return }
      router.push('/')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen flex" style={{ fontFamily: 'Inter, sans-serif' }}>

      {/* ══════════════════════════════════════════════════════════════
          PANEL IZQUIERDO — identidad de marca y dato de impacto
      ══════════════════════════════════════════════════════════════ */}
      <aside
        className="hidden lg:flex lg:w-5/12 xl:w-[44%] flex-col justify-between p-12 relative overflow-hidden flex-shrink-0"
        style={{ background: C.navy }}
      >
        {/* Textura puntillada sutil */}
        <div
          className="absolute inset-0 pointer-events-none"
          style={{
            backgroundImage: `radial-gradient(circle, rgba(255,255,255,0.055) 1px, transparent 1px)`,
            backgroundSize: '28px 28px',
          }}
        />
        {/* Resplandor cyan en esquina inferior */}
        <div
          className="absolute bottom-0 left-0 w-80 h-80 pointer-events-none"
          style={{
            background: `radial-gradient(ellipse at bottom left, rgba(22,184,232,0.11), transparent 70%)`,
          }}
        />

        {/* Logo */}
        <div className="relative z-10 flex items-center gap-3">
          <div
            className="w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0"
            style={{ background: `linear-gradient(135deg, ${C.blue}, ${C.cyan})` }}
          >
            <span className="text-white font-extrabold text-base select-none">A</span>
          </div>
          <div>
            <div className="text-sm font-semibold text-white tracking-tight">AnemiaGuard</div>
            <div className="text-[11px] tracking-wide" style={{ color: C.muted }}>
              Sistema de Vigilancia Nutricional
            </div>
          </div>
        </div>

        {/* Estadística hero */}
        <div className="relative z-10 space-y-6">
          <div>
            <div
              className="font-extrabold leading-none tracking-tight"
              style={{ fontSize: 'clamp(72px, 9vw, 104px)', color: C.cyan }}
            >
              43<span style={{ fontSize: '48%', verticalAlign: 'super', lineHeight: 0 }}>%</span>
            </div>

            <p className="font-semibold leading-snug mt-3 text-white" style={{ fontSize: '18px' }}>
              de niños menores de<br />3 años en el Perú<br />padece anemia.
            </p>

            <div className="mt-6 w-10 h-[2px]" style={{ background: C.cyan }} />

            <p className="mt-4 text-sm leading-relaxed" style={{ color: C.slate }}>
              Detección temprana por análisis de<br />
              palidez conjuntival con inteligencia<br />
              artificial y gestión clínica integrada.
            </p>
          </div>

          <p
            className="text-[10px] font-semibold uppercase tracking-[0.14em]"
            style={{ color: C.muted }}
          >
            Fuente: INEI · Encuesta Demográfica 2022
          </p>
        </div>

        {/* Pie */}
        <div className="relative z-10 text-[11px]" style={{ color: C.muted }}>
          AnemiaGuard v2.0 · Silher Corp · MINSA DIGEMID BPA
        </div>
      </aside>

      {/* ══════════════════════════════════════════════════════════════
          PANEL DERECHO — formulario
      ══════════════════════════════════════════════════════════════ */}
      <main className="flex-1 flex items-center justify-center px-6 py-12 bg-white">
        <div className="w-full max-w-[380px]">

          {/* Logo móvil (oculto en desktop) */}
          <div className="flex lg:hidden items-center gap-3 mb-10">
            <div
              className="w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0"
              style={{ background: `linear-gradient(135deg, ${C.blue}, ${C.cyan})` }}
            >
              <span className="text-white font-extrabold text-base select-none">A</span>
            </div>
            <div>
              <div className="text-sm font-semibold" style={{ color: C.text }}>AnemiaGuard</div>
              <div className="text-[11px]" style={{ color: '#64748B' }}>
                Sistema de Vigilancia Nutricional
              </div>
            </div>
          </div>

          {/* Encabezado */}
          <div className="mb-8">
            <p
              className="text-[11px] font-semibold uppercase tracking-[0.13em] mb-2"
              style={{ color: C.cyan }}
            >
              Panel administrativo
            </p>
            <h1 className="font-bold" style={{ fontSize: '28px', color: C.text, lineHeight: 1.2 }}>
              Iniciar sesión
            </h1>
          </div>

          {/* Formulario */}
          <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">

            {/* Email */}
            <div className="space-y-1.5">
              <label htmlFor="email" className="block text-sm font-medium" style={{ color: C.text }}>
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

            {/* Contraseña */}
            <div className="space-y-1.5">
              <label htmlFor="password" className="block text-sm font-medium" style={{ color: C.text }}>
                Contraseña
              </label>
              <div className="relative">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  {...register('password')}
                  className="ag-input pr-11"
                  style={{ borderColor: errors.password ? '#EF4444' : C.border }}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(v => !v)}
                  aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                  tabIndex={-1}
                  className="absolute right-3 top-1/2 -translate-y-1/2 cursor-pointer transition-opacity hover:opacity-60"
                  style={{ color: '#94A3B8' }}
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
              {errors.password && (
                <p className="text-xs text-red-500">{errors.password.message}</p>
              )}
            </div>

            {/* Error de API */}
            {apiError && (
              <div className="text-sm text-red-600 bg-red-50 border border-red-200 rounded-lg px-4 py-3">
                {apiError}
              </div>
            )}

            {/* CTA */}
            <button
              type="submit"
              disabled={loading}
              className="w-full h-11 rounded-[10px] font-semibold text-sm text-white transition-opacity cursor-pointer disabled:opacity-60 mt-1"
              style={{ background: C.blue, letterSpacing: '0.01em' }}
            >
              {loading ? 'Verificando credenciales…' : 'Ingresar al sistema'}
            </button>
          </form>

          {/* Recuperación */}
          <p className="text-center text-sm mt-6" style={{ color: '#64748B' }}>
            ¿Olvidaste tu contraseña?{' '}
            <a
              href="/forgot-password"
              className="font-semibold transition-opacity hover:opacity-70"
              style={{ color: C.blue }}
            >
              Restablécela
            </a>
          </p>
        </div>
      </main>

      {/* Estilos de inputs con focus ring en azul primario */}
      <style>{`
        .ag-input {
          display: block;
          width: 100%;
          height: 44px;
          padding: 0 14px;
          border-radius: 10px;
          border: 1.5px solid;
          background: ${C.surface};
          font-size: 14px;
          color: ${C.text};
          font-family: Inter, sans-serif;
          outline: none;
          transition: border-color 150ms ease, box-shadow 150ms ease, background 150ms ease;
        }
        .ag-input::placeholder { color: #94A3B8; }
        .ag-input:focus {
          border-color: ${C.blue} !important;
          box-shadow: 0 0 0 3px rgba(30, 63, 182, 0.10);
          background: #ffffff;
        }
      `}</style>
    </div>
  )
}
