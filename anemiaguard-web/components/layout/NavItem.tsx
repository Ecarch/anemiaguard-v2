'use client'
import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { type LucideIcon } from 'lucide-react'

interface NavItemProps { href: string; icon: LucideIcon; label: string }

export function NavItem({ href, icon: Icon, label }: NavItemProps) {
  const pathname = usePathname()
  const active = pathname === href || (href !== '/' && pathname.startsWith(href))
  return (
    <Link href={href} title={label}
      className={[
        'flex items-center gap-3 h-11 rounded-lg px-[11px] overflow-hidden transition-all duration-150 nav-item',
        active ? 'bg-white/20 text-white' : 'text-white/70 hover:bg-white/10 hover:text-white',
      ].join(' ')}
      style={{ width: 44 }}>
      <Icon size={18} className="flex-shrink-0" />
      <span className="text-[13px] font-medium whitespace-nowrap nav-label"
            style={{ opacity: 0, transition: 'opacity 0.15s' }}>
        {label}
      </span>
    </Link>
  )
}
