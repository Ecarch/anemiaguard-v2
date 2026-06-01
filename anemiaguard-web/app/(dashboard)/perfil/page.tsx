import { getToken } from '@/lib/tokens'
import { decodeJwt } from '@/lib/auth'

export default async function PerfilPage() {
  const token = await getToken()
  const user = token ? decodeJwt(token) : null

  return (
    <div className="max-w-md">
      <div className="bg-white rounded-[10px] border p-6" style={{ borderColor: 'var(--anemia-border)' }}>
        <div className="flex items-center gap-4 mb-6">
          <div className="w-14 h-14 rounded-full flex items-center justify-center text-lg font-bold"
               style={{ background: '#EEF3FE', color: '#1E3FB6' }}>
            {user?.fullName?.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase() ?? 'U'}
          </div>
          <div>
            <p className="font-bold text-[15px]" style={{ color: 'var(--text-primary)' }}>
              {user?.fullName ?? 'Usuario'}
            </p>
            <p className="text-[12px]" style={{ color: 'var(--text-muted)' }}>{user?.email ?? '—'}</p>
          </div>
        </div>

        <div className="space-y-3">
          <div>
            <label className="text-[11px] font-semibold uppercase tracking-wide"
                   style={{ color: 'var(--text-muted)' }}>Roles</label>
            <div className="flex gap-1.5 mt-1.5 flex-wrap">
              {user?.roles?.map(r => (
                <span key={r} className="px-2.5 py-1 rounded text-[12px] font-semibold"
                      style={{ background: '#EEF3FE', color: '#1E3FB6' }}>{r}</span>
              )) ?? <span className="text-[12px]" style={{ color: 'var(--text-muted)' }}>Sin roles</span>}
            </div>
          </div>

          <div className="pt-3 border-t" style={{ borderColor: 'var(--anemia-border)' }}>
            <p className="text-[11px]" style={{ color: 'var(--text-muted)' }}>
              Para cambiar tu contraseña o datos, contacta a un administrador.
            </p>
          </div>
        </div>
      </div>
    </div>
  )
}
