'use client'
import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { type LucideIcon } from 'lucide-react'

interface NavItemProps { href: string; icon: LucideIcon; label: string }

export function NavItem({ href, icon: Icon, label }: NavItemProps) {
  const pathname = usePathname()
  const active = pathname === href || (href !== '/' && pathname.startsWith(href))
  return (
    <Link
      href={href}
      title={label}
      className="relative flex items-center gap-3 h-11 rounded-lg overflow-hidden transition-all duration-150 nav-item"
      style={{
        width: 44,
        paddingLeft: 13,
        paddingRight: 11,
        background: active ? 'rgba(255,255,255,0.13)' : 'transparent',
        color: active ? '#ffffff' : 'rgba(255,255,255,0.60)',
      }}
      onMouseEnter={e => { if (!active) (e.currentTarget as HTMLElement).style.background = 'rgba(255,255,255,0.08)' }}
      onMouseLeave={e => { if (!active) (e.currentTarget as HTMLElement).style.background = 'transparent' }}
    >
      {/* cyan left accent on active */}
      {active && (
        <span
          className="absolute left-0 rounded-r-full"
          style={{ width: 3, top: '20%', bottom: '20%', background: '#16B8E8' }}
          aria-hidden
        />
      )}
      <Icon size={18} className="flex-shrink-0" style={{ color: active ? '#ffffff' : 'rgba(255,255,255,0.60)' }} />
      <span
        className="text-[13px] font-medium whitespace-nowrap nav-label"
        style={{ opacity: 0, transition: 'opacity 0.15s ease 0.06s' }}
      >
        {label}
      </span>
    </Link>
  )
}
