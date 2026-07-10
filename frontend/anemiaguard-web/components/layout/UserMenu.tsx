'use client'
import { useEffect, useRef, useState } from 'react'
import { ChevronDown, LogOut, User } from 'lucide-react'
import { useRouter } from 'next/navigation'
import { type JwtPayload } from '@/lib/auth'

interface UserMenuProps {
  user: JwtPayload | null
}

export function UserMenu({ user }: UserMenuProps) {
  const [open, setOpen] = useState(false)
  const ref  = useRef<HTMLDivElement>(null)
  const router = useRouter()

  const initials = user?.fullName
    ?.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase() ?? 'U'

  useEffect(() => {
    const onClickOutside = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false)
    }
    const onEscape = (e: KeyboardEvent) => { if (e.key === 'Escape') setOpen(false) }
    document.addEventListener('mousedown', onClickOutside)
    document.addEventListener('keydown',   onEscape)
    return () => {
      document.removeEventListener('mousedown', onClickOutside)
      document.removeEventListener('keydown',   onEscape)
    }
  }, [])

  const logout = async () => {
    setOpen(false)
    await fetch('/api/auth/logout', { method: 'POST' })
    router.push('/login')
  }

  const goToProfile = () => {
    setOpen(false)
    router.push('/perfil')
  }

  return (
    <div ref={ref} className="relative">

      {/* ── Trigger ──────────────────────────────────────────────────────── */}
      <button
        onClick={() => setOpen(v => !v)}
        className="flex items-center gap-1 cursor-pointer rounded-full"
        aria-expanded={open}
        aria-haspopup="menu"
      >
        <span
          className="w-8 h-8 rounded-full flex items-center justify-center text-[11px] font-bold select-none"
          style={{ background: '#EEF3FE', color: '#1E3FB6' }}
        >
          {initials}
        </span>
        <ChevronDown
          size={12}
          className={`transition-transform duration-150 ${open ? 'rotate-180' : ''}`}
          style={{ color: 'var(--text-muted)' }}
        />
      </button>

      {/* ── Panel ────────────────────────────────────────────────────────── */}
      {open && (
        <div
          role="menu"
          className="absolute right-0 w-56 bg-white border rounded-xl shadow-lg overflow-hidden z-50"
          style={{ borderColor: 'var(--anemia-border)', top: 'calc(100% + 8px)' }}
        >

          {/* Cabecera: avatar + nombre + email */}
          <div className="px-4 py-3 border-b" style={{ borderColor: 'var(--anemia-border)' }}>
            <div className="flex items-center gap-3">
              <span
                className="w-9 h-9 rounded-full flex-shrink-0 flex items-center justify-center text-[12px] font-bold"
                style={{ background: '#EEF3FE', color: '#1E3FB6' }}
              >
                {initials}
              </span>
              <div className="min-w-0">
                <p className="text-[12px] font-semibold truncate" style={{ color: 'var(--text-primary)' }}>
                  {user?.fullName ?? 'Usuario'}
                </p>
                {user?.email && (
                  <p className="text-[10px] truncate" style={{ color: 'var(--text-muted)' }}>
                    {user.email}
                  </p>
                )}
              </div>
            </div>
          </div>

          {/* Mi perfil */}
          <div className="py-1">
            <button
              role="menuitem"
              onClick={goToProfile}
              className="w-full flex items-center gap-2.5 px-4 py-2.5 text-left text-[12px] cursor-pointer transition-colors hover:bg-[#F8FAFC]"
              style={{ color: 'var(--text-secondary)' }}
            >
              <User size={14} style={{ color: 'var(--text-muted)' }} />
              Mi perfil
            </button>
          </div>

          <div className="border-t" style={{ borderColor: 'var(--anemia-border)' }} />

          {/* Cerrar sesión */}
          <div className="py-1">
            <button
              role="menuitem"
              onClick={logout}
              className="w-full flex items-center gap-2.5 px-4 py-2.5 text-left text-[12px] cursor-pointer transition-colors hover:bg-red-50"
              style={{ color: '#EF4444' }}
            >
              <LogOut size={14} />
              Cerrar sesión
            </button>
          </div>

        </div>
      )}
    </div>
  )
}
