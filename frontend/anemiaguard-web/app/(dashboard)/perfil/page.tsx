import { getToken } from '@/lib/tokens'
import { decodeJwt } from '@/lib/auth'
import { ChangePasswordForm } from '@/components/perfil/ChangePasswordForm'

export default async function PerfilPage() {
  const token = await getToken()
  const user  = token ? decodeJwt(token) : null

  const initials = user?.fullName
    ?.split(' ')
    .map(n => n[0])
    .join('')
    .slice(0, 2)
    .toUpperCase() ?? 'U'

  const primaryRole = user?.roles?.[0] ?? null
  const roleColors: Record<string, { bg: string; color: string }> = {
    SUPER_ADMIN: { bg: '#1E3FB6', color: '#ffffff' },
    ADMIN:       { bg: '#1E3FB6', color: '#ffffff' },
    MEDICO:      { bg: '#0E7490', color: '#ffffff' },
    SUPERVISOR:  { bg: '#7C3AED', color: '#ffffff' },
    PROMOTOR:    { bg: '#16B8E8', color: '#ffffff' },
  }

  return (
    <div className="max-w-[480px] space-y-4">
      {/* ── Profile card ── */}
      <div className="bg-white rounded-2xl border overflow-hidden" style={{ borderColor: 'var(--anemia-border)', boxShadow: '0 1px 4px rgba(0,0,0,0.06)' }}>

        {/* Gradient banner */}
        <div
          className="h-24 w-full"
          style={{ background: 'linear-gradient(135deg, #091428 0%, #0d1f5c 50%, #1635A8 100%)' }}
        />

        {/* Avatar — overlaps banner */}
        <div className="px-6 pb-6">
          <div className="flex items-end gap-4 -mt-9 mb-4">
            <div
              className="w-[68px] h-[68px] rounded-2xl flex items-center justify-center text-[22px] font-extrabold border-4 border-white flex-shrink-0"
              style={{
                background: 'linear-gradient(135deg, #16B8E8, #1E3FB6)',
                color: '#ffffff',
                boxShadow: '0 2px 12px rgba(30,63,182,0.3)',
              }}
            >
              {initials}
            </div>
            <div className="pb-1">
              <p className="font-bold text-[16px] leading-tight" style={{ color: 'var(--text-primary)' }}>
                {user?.fullName ?? 'Usuario'}
              </p>
              <p className="text-[12px] mt-0.5" style={{ color: 'var(--text-muted)' }}>
                {user?.email ?? '—'}
              </p>
            </div>
          </div>

          {/* Roles */}
          <div>
            <p className="text-[10px] font-semibold uppercase tracking-[0.09em] mb-2"
               style={{ color: 'var(--text-muted)' }}>
              Roles asignados
            </p>
            <div className="flex gap-1.5 flex-wrap">
              {user?.roles && user.roles.length > 0 ? user.roles.map(r => {
                const c = roleColors[r] ?? { bg: '#F1F5F9', color: '#475569' }
                return (
                  <span
                    key={r}
                    className="px-3 py-1 rounded-lg text-[12px] font-semibold"
                    style={{ background: c.bg, color: c.color }}
                  >
                    {r}
                  </span>
                )
              }) : (
                <span className="text-[12px]" style={{ color: 'var(--text-muted)' }}>Sin roles</span>
              )}
            </div>
          </div>

          {/* Extra info row */}
          {primaryRole && (
            <div
              className="mt-4 p-3 rounded-xl flex items-center gap-2"
              style={{ background: 'var(--surface-page)', border: '1.5px solid var(--anemia-border)' }}
            >
              <div
                className="w-2 h-2 rounded-full flex-shrink-0"
                style={{ background: roleColors[primaryRole]?.bg ?? '#CBD5E1' }}
              />
              <p className="text-[12px]" style={{ color: 'var(--text-secondary)' }}>
                Cuenta institucional · Silher Corp
              </p>
            </div>
          )}
        </div>
      </div>

      {/* ── Cambiar contraseña ── */}
      <div
        className="bg-white rounded-2xl border p-6"
        style={{ borderColor: 'var(--anemia-border)', boxShadow: '0 1px 4px rgba(0,0,0,0.06)' }}
      >
        <div className="mb-5">
          <h3 className="font-bold text-[15px]" style={{ color: 'var(--text-primary)' }}>
            Cambiar contraseña
          </h3>
          <p className="text-[12px] mt-0.5" style={{ color: 'var(--text-muted)' }}>
            Elige una contraseña segura de al menos 8 caracteres
          </p>
        </div>
        <ChangePasswordForm />
      </div>
    </div>
  )
}
