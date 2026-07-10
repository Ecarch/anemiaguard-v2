'use client'
import { LayoutDashboard, Users, Baby, Activity, BarChart2, Sparkles, UserCircle } from 'lucide-react'
import { NavItem } from './NavItem'

interface SidebarProps { roles?: string[] }

export function Sidebar({ roles = [] }: SidebarProps) {
  const isAdmin     = roles.includes('ADMIN') || roles.includes('SUPER_ADMIN')
  const canDeriv    = isAdmin || roles.includes('MEDICO') || roles.includes('SUPERVISOR')
  const canReportes = isAdmin || roles.includes('SUPERVISOR')
  const canUsuarios = isAdmin

  const FADE = 'opacity 0.15s ease 0.06s'

  const expand = (e: React.MouseEvent<HTMLElement>) => {
    const el = e.currentTarget
    el.style.width = '232px'
    el.querySelectorAll<HTMLElement>('.nav-item').forEach(n => { n.style.width = '204px' })
    el.querySelectorAll<HTMLElement>('.nav-label').forEach(n => { n.style.opacity = '1' })
    el.querySelectorAll<HTMLElement>('.sb-show').forEach(n => { n.style.opacity = '1' })
  }
  const collapse = (e: React.MouseEvent<HTMLElement>) => {
    const el = e.currentTarget
    el.style.width = '68px'
    el.querySelectorAll<HTMLElement>('.nav-item').forEach(n => { n.style.width = '44px' })
    el.querySelectorAll<HTMLElement>('.nav-label').forEach(n => { n.style.opacity = '0' })
    el.querySelectorAll<HTMLElement>('.sb-show').forEach(n => { n.style.opacity = '0' })
  }

  return (
    <aside
      className="flex flex-col flex-shrink-0 overflow-hidden"
      style={{
        width: 68,
        background: 'linear-gradient(170deg, #091428 0%, #0d1f5c 40%, #1635A8 80%, #1E3FB6 100%)',
        minHeight: '100vh',
        transition: 'width 0.22s cubic-bezier(0.4, 0, 0.2, 1)',
        borderRight: '1px solid rgba(255,255,255,0.05)',
        boxShadow: '2px 0 12px rgba(9,20,40,0.18)',
      }}
      onMouseEnter={expand}
      onMouseLeave={collapse}
    >
      {/* ── Brand ── */}
      <div className="flex items-center gap-3 px-[13px] h-14 flex-shrink-0">
        <div
          className="w-[42px] h-[42px] rounded-xl flex items-center justify-center flex-shrink-0"
          style={{
            background: 'linear-gradient(135deg, #16B8E8, #0EA5E9)',
            boxShadow: '0 2px 10px rgba(22,184,232,0.35)',
          }}
        >
          <span className="text-white font-extrabold text-[15px] select-none tracking-tight">A</span>
        </div>
        <div
          className="sb-show overflow-hidden"
          style={{ opacity: 0, transition: FADE }}
        >
          <div className="text-[13px] font-bold text-white leading-tight whitespace-nowrap tracking-tight">
            AnemiaGuard
          </div>
          <div className="text-[10px] whitespace-nowrap font-medium" style={{ color: 'rgba(255,255,255,0.38)' }}>
            v2 · Silher Corp
          </div>
        </div>
      </div>

      {/* ── Divider ── */}
      <div className="mx-3 mb-0.5" style={{ height: '1px', background: 'rgba(255,255,255,0.07)' }} />

      {/* ── Main nav ── */}
      <div className="flex flex-col flex-1 py-2 gap-0.5 px-3">
        <NavItem href="/"             icon={LayoutDashboard} label="Dashboard" />
        {canUsuarios  && <NavItem href="/usuarios"     icon={Users}           label="Usuarios" />}
        <NavItem href="/ninos"        icon={Baby}            label="Niños / Visitas" />
        {canDeriv     && <NavItem href="/derivaciones" icon={Activity}        label="Derivaciones" />}
        {canReportes  && <NavItem href="/reportes"     icon={BarChart2}       label="Reportes" />}
        <NavItem href="/ia"           icon={Sparkles}        label="Resultados IA" />
      </div>

      {/* ── Footer ── */}
      <div className="px-3 pb-4">
        <div className="mb-1.5" style={{ height: '1px', background: 'rgba(255,255,255,0.07)' }} />
        <NavItem href="/perfil" icon={UserCircle} label="Mi perfil" />
        <div
          className="sb-show mt-2 px-[13px]"
          style={{ opacity: 0, transition: FADE }}
        >
          <p className="text-[9.5px] whitespace-nowrap font-medium" style={{ color: 'rgba(255,255,255,0.24)' }}>
            DIGEMID BPA/BPD · GAMP5 Cat. 4
          </p>
        </div>
      </div>
    </aside>
  )
}
