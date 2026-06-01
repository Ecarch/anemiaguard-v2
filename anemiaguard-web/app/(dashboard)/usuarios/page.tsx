import { apiFetch } from '@/lib/api'
import { type UserResponse } from '@/lib/types'

const ROLE_STYLE: Record<string, { bg: string; color: string }> = {
  ADMIN:      { bg: '#EEF3FE', color: '#1E3FB6' },
  SUPERVISOR: { bg: '#F0FDF4', color: '#166534' },
  PROMOTOR:   { bg: '#FDF4FF', color: '#7E22CE' },
  MEDICO:     { bg: '#FFF7ED', color: '#9A3412' },
  READONLY:   { bg: '#F1F5F9', color: '#475569' },
}

export default async function UsuariosPage() {
  let users: UserResponse[] = []
  try {
    const page = await apiFetch<{ content: UserResponse[] }>('/api/v1/admin/users?size=50')
    users = page.content
  } catch { /* API not running */ }

  return (
    <div>
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-[15px] font-semibold" style={{ color: 'var(--text-primary)' }}>
          Gestión de usuarios
        </h2>
        <button className="h-9 px-4 rounded-lg text-[13px] font-medium text-white flex items-center gap-1.5"
                style={{ background: '#1E3FB6' }}>
          + Nuevo usuario
        </button>
      </div>

      <div className="bg-white rounded-[10px] border overflow-hidden" style={{ borderColor: 'var(--anemia-border)' }}>
        {users.length === 0 ? (
          <div className="py-16 text-center" style={{ color: 'var(--text-muted)' }}>
            <p className="text-4xl mb-3">👥</p>
            <p className="text-[14px] font-medium">Sin usuarios registrados</p>
            <p className="text-[12px] mt-1">La API puede no estar disponible</p>
          </div>
        ) : (
          <table className="w-full text-[12px] border-collapse">
            <thead>
              <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--anemia-border)' }}>
                {['Nombre', 'Email', 'Roles', 'Estado', 'Último acceso', ''].map(h => (
                  <th key={h} className="text-left py-2.5 px-3 font-medium"
                      style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {users.map((u, i) => (
                <tr key={u.id} style={{ borderBottom: i < users.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                  <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>
                    {u.fullName}
                  </td>
                  <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>{u.email}</td>
                  <td className="py-2.5 px-3">
                    <div className="flex gap-1 flex-wrap">
                      {u.roles.map(r => {
                        const s = ROLE_STYLE[r] ?? { bg: '#F1F5F9', color: '#475569' }
                        return (
                          <span key={r} className="px-1.5 py-0.5 rounded text-[10px] font-semibold"
                                style={{ background: s.bg, color: s.color }}>{r}</span>
                        )
                      })}
                    </div>
                  </td>
                  <td className="py-2.5 px-3">
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-medium"
                          style={{ background: u.isActive ? '#ECFDF5' : '#F1F5F9',
                                   color: u.isActive ? '#047857' : '#64748B' }}>
                      {u.isActive ? '● Activo' : '○ Inactivo'}
                    </span>
                  </td>
                  <td className="py-2.5 px-3 text-[11px]" style={{ color: 'var(--text-muted)' }}>—</td>
                  <td className="py-2.5 px-3">
                    <button className="text-[11px] px-2 py-1 border rounded"
                            style={{ borderColor: 'var(--anemia-border)', color: 'var(--text-secondary)' }}>
                      Editar
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}
