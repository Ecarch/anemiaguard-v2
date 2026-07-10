'use client'
import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { type UserResponse } from '@/lib/types'

const NAME_RX  = /^[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ\s]{2,80}$/
const EMAIL_RX = /^[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}$/
const PHONE_RX = /^\+?[0-9\s\-]{7,15}$/
const PWD_RX   = /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d).{8,128}$/

const ROLE_STYLE: Record<string, { bg: string; color: string }> = {
  ADMIN:      { bg: '#EEF3FE', color: '#1E3FB6' },
  SUPERVISOR: { bg: '#F0FDF4', color: '#166534' },
  PROMOTOR:   { bg: '#FDF4FF', color: '#7E22CE' },
  MEDICO:     { bg: '#FFF7ED', color: '#9A3412' },
  READONLY:   { bg: '#F1F5F9', color: '#475569' },
}

type NewUserForm = { fullName: string; email: string; password: string; role: string }

export function UsuariosTable({ initialUsers }: { initialUsers: UserResponse[] }) {
  const router   = useRouter()
  const [users, setUsers]     = useState<UserResponse[]>(initialUsers)
  const [editing, setEditing] = useState<UserResponse | null>(null)
  const [creating, setCreating] = useState(false)

  // Edit state
  const [editName,  setEditName]  = useState('')
  const [editPhone, setEditPhone] = useState('')
  const [editLoad,  setEditLoad]  = useState(false)
  const [editErr,   setEditErr]   = useState<string | null>(null)

  // New user state
  const [newForm,  setNewForm]  = useState<NewUserForm>({ fullName: '', email: '', password: '', role: 'PROMOTOR' })
  const [newLoad,  setNewLoad]  = useState(false)
  const [newErr,   setNewErr]   = useState<string | null>(null)
  const [newDone,  setNewDone]  = useState(false)

  /* ── Helpers ── */
  const openEdit = (u: UserResponse) => {
    setEditing(u)
    setEditName(u.fullName)
    setEditPhone((u as UserResponse & { phone?: string }).phone ?? '')
    setEditErr(null)
  }

  /* ── Edit: save name/phone ── */
  const handleSave = async () => {
    if (!editing) return
    const name = editName.trim()
    const phone = editPhone.trim()
    if (!NAME_RX.test(name)) {
      setEditErr('El nombre solo debe contener letras y espacios (mínimo 2 caracteres)')
      return
    }
    if (phone && !PHONE_RX.test(phone)) {
      setEditErr('Teléfono inválido. Solo dígitos, +, espacios o guiones (7–15 caracteres)')
      return
    }
    setEditLoad(true); setEditErr(null)
    const res  = await fetch(`/api/admin/users/${editing.id}`, {
      method:  'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body:    JSON.stringify({ fullName: editName, phone: editPhone || undefined }),
    })
    const data = await res.json().catch(() => ({}))
    setEditLoad(false)
    if (!res.ok) { setEditErr(data.error ?? 'Error al actualizar'); return }
    setUsers(prev => prev.map(u => u.id === editing.id ? { ...u, fullName: data.fullName ?? editName } : u))
    setEditing(null)
  }

  /* ── Edit: toggle active/suspend ── */
  const handleToggle = async () => {
    if (!editing) return
    const action = editing.isActive ? 'suspend' : 'activate'
    setEditLoad(true); setEditErr(null)
    const res  = await fetch(`/api/admin/users/${editing.id}/toggle`, {
      method:  'POST',
      headers: { 'Content-Type': 'application/json' },
      body:    JSON.stringify({ action }),
    })
    const data = await res.json().catch(() => ({}))
    setEditLoad(false)
    if (!res.ok) { setEditErr(data.error ?? 'Error al cambiar estado'); return }
    const newActive = !editing.isActive
    setEditing(p => p ? { ...p, isActive: newActive } : null)
    setUsers(prev => prev.map(u => u.id === editing.id ? { ...u, isActive: newActive } : u))
  }

  /* ── Create user ── */
  const handleCreate = async () => {
    const name = newForm.fullName.trim()
    const email = newForm.email.trim()
    if (!NAME_RX.test(name)) {
      setNewErr('El nombre solo debe contener letras y espacios (mínimo 2 caracteres)')
      return
    }
    if (!EMAIL_RX.test(email)) {
      setNewErr('Formato de correo inválido (usuario@dominio.com)')
      return
    }
    if (!PWD_RX.test(newForm.password)) {
      setNewErr('La contraseña debe tener mínimo 8 caracteres, una mayúscula, una minúscula y un número')
      return
    }
    setNewLoad(true); setNewErr(null)
    const res  = await fetch('/api/admin/users', {
      method:  'POST',
      headers: { 'Content-Type': 'application/json' },
      body:    JSON.stringify(newForm),
    })
    const data = await res.json().catch(() => ({}))
    setNewLoad(false)
    if (!res.ok) { setNewErr(data.error ?? 'Error al crear usuario'); return }
    setNewDone(true)
    router.refresh()
  }

  const closeCreate = () => {
    setCreating(false); setNewDone(false)
    setNewForm({ fullName: '', email: '', password: '', role: 'PROMOTOR' })
    setNewErr(null)
  }

  /* ── Render ── */
  return (
    <div>
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-[15px] font-semibold" style={{ color: 'var(--text-primary)' }}>
          Gestión de usuarios
        </h2>
        <button onClick={() => { setCreating(true); setNewDone(false); setNewErr(null) }}
                className="h-9 px-4 rounded-lg text-[13px] font-medium text-white flex items-center gap-1.5"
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
                {['Nombre', 'Email', 'Roles', 'Estado', ''].map(h => (
                  <th key={h} className="text-left py-2.5 px-3 font-medium" style={{ color: 'var(--text-muted)' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {users.map((u, i) => (
                <tr key={u.id} style={{ borderBottom: i < users.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                  <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>{u.fullName}</td>
                  <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>{u.email}</td>
                  <td className="py-2.5 px-3">
                    <div className="flex gap-1 flex-wrap">
                      {u.roles.map(r => {
                        const s = ROLE_STYLE[r] ?? { bg: '#F1F5F9', color: '#475569' }
                        return <span key={r} className="px-1.5 py-0.5 rounded text-[10px] font-semibold"
                                     style={{ background: s.bg, color: s.color }}>{r}</span>
                      })}
                    </div>
                  </td>
                  <td className="py-2.5 px-3">
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-medium"
                          style={{ background: u.isActive ? '#ECFDF5' : '#F1F5F9',
                                   color:      u.isActive ? '#047857' : '#64748B' }}>
                      {u.isActive ? '● Activo' : '○ Inactivo'}
                    </span>
                  </td>
                  <td className="py-2.5 px-3">
                    <button onClick={() => openEdit(u)}
                            className="text-[11px] px-2 py-1 border rounded hover:bg-slate-50 transition-colors"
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

      {/* ── Edit Modal ── */}
      {editing && (
        <div className="fixed inset-0 flex items-center justify-center z-50"
             style={{ background: 'rgba(15,23,42,0.5)' }}
             onClick={e => { if (e.target === e.currentTarget) setEditing(null) }}>
          <div className="bg-white rounded-xl shadow-2xl w-full max-w-md" style={{ border: '1px solid #E2E8F0' }}>

            {/* Header */}
            <div className="p-5 border-b" style={{ borderColor: '#E2E8F0' }}>
              <p className="font-semibold text-[15px]" style={{ color: '#0F172A' }}>Editar usuario</p>
              <p className="text-[12px] mt-0.5" style={{ color: '#64748B' }}>{editing.email}</p>
            </div>

            {/* Body */}
            <div className="p-5 space-y-4">
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wide mb-1"
                       style={{ color: '#64748B' }}>Nombre completo</label>
                <input value={editName} onChange={e => setEditName(e.target.value)}
                       className="w-full rounded-lg border px-3 py-2 text-[13px] outline-none"
                       style={{ borderColor: '#E2E8F0', color: '#0F172A' }} />
              </div>
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wide mb-1"
                       style={{ color: '#64748B' }}>Teléfono (opcional)</label>
                <input value={editPhone} onChange={e => setEditPhone(e.target.value)}
                       placeholder="+51 9XX XXX XXX"
                       className="w-full rounded-lg border px-3 py-2 text-[13px] outline-none"
                       style={{ borderColor: '#E2E8F0', color: '#0F172A' }} />
              </div>
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wide mb-2"
                       style={{ color: '#64748B' }}>Roles actuales</label>
                <div className="flex gap-1.5 flex-wrap">
                  {editing.roles.map(r => {
                    const s = ROLE_STYLE[r] ?? { bg: '#F1F5F9', color: '#475569' }
                    return <span key={r} className="px-2 py-0.5 rounded text-[11px] font-semibold"
                                 style={{ background: s.bg, color: s.color }}>{r}</span>
                  })}
                </div>
              </div>
              {/* Status toggle */}
              <div className="flex items-center justify-between py-3 border-t" style={{ borderColor: '#F1F5F9' }}>
                <div>
                  <p className="text-[13px] font-medium" style={{ color: '#0F172A' }}>Estado</p>
                  <p className="text-[11px]" style={{ color: '#64748B' }}>
                    {editing.isActive ? 'La cuenta está activa' : 'La cuenta está suspendida'}
                  </p>
                </div>
                <button onClick={handleToggle} disabled={editLoad}
                        className="h-8 px-3 rounded-lg text-[12px] font-medium transition-colors"
                        style={{
                          background: editing.isActive ? '#FEF2F2' : '#ECFDF5',
                          color:      editing.isActive ? '#B91C1C' : '#047857',
                        }}>
                  {editing.isActive ? 'Suspender' : 'Activar'}
                </button>
              </div>
              {editErr && <p className="text-[12px]" style={{ color: '#B91C1C' }}>{editErr}</p>}
            </div>

            {/* Footer */}
            <div className="p-5 pt-0 flex gap-2">
              <button onClick={() => setEditing(null)}
                      className="flex-1 h-9 rounded-lg text-[13px] font-medium border"
                      style={{ borderColor: '#E2E8F0', color: '#64748B' }}>
                Cancelar
              </button>
              <button onClick={handleSave} disabled={editLoad || !editName.trim()}
                      className="flex-1 h-9 rounded-lg text-[13px] font-medium text-white transition-colors"
                      style={{ background: editLoad ? '#93C5FD' : '#1E3FB6',
                               opacity: !editName.trim() ? 0.6 : 1 }}>
                {editLoad ? 'Guardando…' : 'Guardar cambios'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ── Nuevo Usuario Modal ── */}
      {creating && (
        <div className="fixed inset-0 flex items-center justify-center z-50"
             style={{ background: 'rgba(15,23,42,0.5)' }}
             onClick={e => { if (e.target === e.currentTarget) closeCreate() }}>
          <div className="bg-white rounded-xl shadow-2xl w-full max-w-md" style={{ border: '1px solid #E2E8F0' }}>

            <div className="p-5 border-b" style={{ borderColor: '#E2E8F0' }}>
              <p className="font-semibold text-[15px]" style={{ color: '#0F172A' }}>Nuevo usuario</p>
              <p className="text-[12px] mt-0.5" style={{ color: '#64748B' }}>
                El usuario podrá iniciar sesión inmediatamente.
              </p>
            </div>

            {newDone ? (
              <div className="p-5">
                <div className="flex items-center gap-3 p-4 rounded-xl mb-4"
                     style={{ background: '#ECFDF5', border: '1px solid #A7F3D0' }}>
                  <span style={{ color: '#059669', fontSize: 20 }}>✓</span>
                  <p className="text-[13px] font-medium" style={{ color: '#065F46' }}>Usuario creado correctamente</p>
                </div>
                <button onClick={closeCreate}
                        className="w-full h-9 rounded-lg text-[13px] font-medium border"
                        style={{ borderColor: '#E2E8F0', color: '#64748B' }}>
                  Cerrar
                </button>
              </div>
            ) : (
              <>
                <div className="p-5 space-y-4">
                  {[
                    { label: 'Nombre completo *', key: 'fullName', type: 'text', ph: 'María García' },
                    { label: 'Email *',           key: 'email',    type: 'email', ph: 'usuario@minsa.gob.pe' },
                    { label: 'Contraseña temporal *', key: 'password', type: 'password', ph: 'Mín. 8 caracteres' },
                  ].map(f => (
                    <div key={f.key}>
                      <label className="block text-[11px] font-semibold uppercase tracking-wide mb-1"
                             style={{ color: '#64748B' }}>{f.label}</label>
                      <input type={f.type} placeholder={f.ph}
                             value={(newForm as Record<string, string>)[f.key]}
                             onChange={e => setNewForm(p => ({ ...p, [f.key]: e.target.value }))}
                             className="w-full rounded-lg border px-3 py-2 text-[13px] outline-none"
                             style={{ borderColor: '#E2E8F0', color: '#0F172A' }} />
                    </div>
                  ))}
                  <div>
                    <label className="block text-[11px] font-semibold uppercase tracking-wide mb-1"
                           style={{ color: '#64748B' }}>Rol *</label>
                    <select value={newForm.role} onChange={e => setNewForm(p => ({ ...p, role: e.target.value }))}
                            className="w-full rounded-lg border px-3 py-2 text-[13px] outline-none"
                            style={{ borderColor: '#E2E8F0', color: '#0F172A' }}>
                      {['PROMOTOR', 'MEDICO', 'SUPERVISOR', 'ADMIN', 'READONLY'].map(r => (
                        <option key={r} value={r}>{r}</option>
                      ))}
                    </select>
                  </div>
                  {newErr && <p className="text-[12px] px-3 py-2 rounded-lg" style={{ background: '#FEF2F2', color: '#B91C1C' }}>{newErr}</p>}
                </div>
                <div className="p-5 pt-0 flex gap-2">
                  <button onClick={closeCreate}
                          className="flex-1 h-9 rounded-lg text-[13px] font-medium border"
                          style={{ borderColor: '#E2E8F0', color: '#64748B' }}>
                    Cancelar
                  </button>
                  <button onClick={handleCreate}
                          disabled={newLoad || !newForm.fullName || !newForm.email || newForm.password.length < 8}
                          className="flex-1 h-9 rounded-lg text-[13px] font-medium text-white transition-colors"
                          style={{ background: newLoad ? '#93C5FD' : '#1E3FB6',
                                   opacity: (!newForm.fullName || !newForm.email || newForm.password.length < 8) ? 0.6 : 1 }}>
                    {newLoad ? 'Creando…' : 'Crear usuario'}
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
