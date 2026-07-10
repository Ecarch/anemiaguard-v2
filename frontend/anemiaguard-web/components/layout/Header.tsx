'use client'
import { Bell } from 'lucide-react'
import { type JwtPayload } from '@/lib/auth'
import { UserMenu } from './UserMenu'

interface HeaderProps { user: JwtPayload | null; pendingCount?: number }

export function Header({ user, pendingCount = 0 }: HeaderProps) {
  return (
    <header
      className="h-14 bg-white border-b flex items-center px-5 gap-2 flex-shrink-0"
      style={{ borderColor: 'var(--anemia-border)', boxShadow: '0 1px 0 rgba(0,0,0,0.04)' }}
    >
      <div className="flex-1" />
      <button
        className="relative w-[34px] h-[34px] rounded-lg flex items-center justify-center transition-colors"
        style={{ border: '1.5px solid var(--anemia-border)' }}
        onMouseEnter={e => (e.currentTarget.style.background = 'var(--surface-page)')}
        onMouseLeave={e => (e.currentTarget.style.background = 'transparent')}
        title="Notificaciones"
        aria-label="Notificaciones"
      >
        <Bell size={15} style={{ color: 'var(--text-secondary)' }} />
        {pendingCount > 0 && (
          <span className="absolute top-[7px] right-[7px] w-[7px] h-[7px] bg-red-500 rounded-full border-[1.5px] border-white" />
        )}
      </button>
      <UserMenu user={user} />
    </header>
  )
}
