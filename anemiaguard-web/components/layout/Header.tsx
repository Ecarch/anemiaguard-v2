'use client'
import { Bell } from 'lucide-react'
import { useRouter } from 'next/navigation'
import { type JwtPayload } from '@/lib/auth'

interface HeaderProps { title: string; subtitle?: string; user: JwtPayload | null; pendingCount?: number }

export function Header({ title, subtitle, user, pendingCount = 0 }: HeaderProps) {
  const router = useRouter()
  const logout = async () => { await fetch('/api/auth/logout', { method: 'POST' }); router.push('/login') }
  const initials = user?.fullName?.split(' ').map(n => n[0]).join('').slice(0, 2).toUpperCase() ?? 'U'

  return (
    <header className="h-14 bg-white border-b flex items-center px-6 gap-3 flex-shrink-0"
            style={{ borderColor: 'var(--anemia-border)' }}>
      <div>
        <h1 className="text-[15px] font-bold" style={{ color: 'var(--text-primary)' }}>{title}</h1>
        {subtitle && <p className="text-[11px]" style={{ color: 'var(--text-muted)' }}>{subtitle}</p>}
      </div>
      <div className="flex-1" />
      <button className="relative w-[34px] h-[34px] border rounded-lg flex items-center justify-center"
              style={{ borderColor: 'var(--anemia-border)' }}>
        <Bell size={15} style={{ color: 'var(--text-secondary)' }} />
        {pendingCount > 0 && (
          <span className="absolute top-1.5 right-1.5 w-2 h-2 bg-red-500 rounded-full border-2 border-white" />
        )}
      </button>
      <button onClick={logout} title="Cerrar sesión"
              className="w-8 h-8 rounded-full flex items-center justify-center text-[11px] font-bold cursor-pointer"
              style={{ background: '#EEF3FE', color: '#1E3FB6' }}>
        {initials}
      </button>
    </header>
  )
}
