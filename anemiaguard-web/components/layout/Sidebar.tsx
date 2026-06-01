'use client'
import { LayoutDashboard, Users, Baby, Activity, BarChart2, Sparkles, UserCircle } from 'lucide-react'
import { NavItem } from './NavItem'

export function Sidebar() {
  const expand = (e: React.MouseEvent<HTMLElement>) => {
    const el = e.currentTarget
    el.style.width = '220px'
    el.querySelectorAll<HTMLElement>('.nav-item').forEach(n => { n.style.width = '192px' })
    el.querySelectorAll<HTMLElement>('.nav-label').forEach(n => { n.style.opacity = '1' })
  }
  const collapse = (e: React.MouseEvent<HTMLElement>) => {
    const el = e.currentTarget
    el.style.width = '64px'
    el.querySelectorAll<HTMLElement>('.nav-item').forEach(n => { n.style.width = '44px' })
    el.querySelectorAll<HTMLElement>('.nav-label').forEach(n => { n.style.opacity = '0' })
  }

  return (
    <aside className="flex flex-col items-center py-3.5 gap-0.5 flex-shrink-0"
           style={{ width: 64, background: '#1E3FB6', transition: 'width 0.2s ease', minHeight: '100vh' }}
           onMouseEnter={expand} onMouseLeave={collapse}>
      <div className="w-[38px] h-[38px] rounded-xl flex items-center justify-center mb-4 flex-shrink-0"
           style={{ background: 'linear-gradient(135deg, #16B8E8, #0EA5E9)' }}>
        <span className="text-white font-extrabold text-base">A</span>
      </div>
      <NavItem href="/"             icon={LayoutDashboard} label="Dashboard" />
      <NavItem href="/usuarios"     icon={Users}           label="Usuarios" />
      <NavItem href="/ninos"        icon={Baby}            label="Niños / Visitas" />
      <NavItem href="/derivaciones" icon={Activity}        label="Derivaciones" />
      <NavItem href="/reportes"     icon={BarChart2}       label="Reportes" />
      <NavItem href="/ia"           icon={Sparkles}        label="Resultados IA" />
      <div className="flex-1" />
      <NavItem href="/perfil"       icon={UserCircle}      label="Mi perfil" />
    </aside>
  )
}
