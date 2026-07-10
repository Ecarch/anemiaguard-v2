'use client'
import Link from 'next/link'
import { useSearchParams } from 'next/navigation'
import { Suspense } from 'react'

function NoAccessContent() {
  const params = useSearchParams()
  const from = params.get('from') ?? 'esta sección'

  const ROUTE_NAMES: Record<string, string> = {
    '/usuarios':     'Gestión de Usuarios',
    '/reportes':     'Reportes por Zona',
    '/derivaciones': 'Derivaciones',
  }
  const sectionName = ROUTE_NAMES[from] ?? from

  return (
    <div className="flex flex-col items-center justify-center min-h-[60vh] text-center px-4">
      <div className="bg-white rounded-[14px] border p-10 max-w-md w-full"
           style={{ borderColor: 'var(--anemia-border)', boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
        <div className="w-16 h-16 rounded-full flex items-center justify-center mx-auto mb-5"
             style={{ background: '#FEF2F2' }}>
          <span className="text-3xl">🔒</span>
        </div>

        <h1 className="text-[17px] font-bold mb-2" style={{ color: 'var(--text-primary)' }}>
          Sin permisos de acceso
        </h1>
        <p className="text-[13px] mb-3" style={{ color: 'var(--text-secondary)' }}>
          Tu rol actual no tiene acceso a
        </p>

        <div className="px-4 py-2 rounded-lg mb-5 inline-block"
             style={{ background: '#FEF2F2', border: '1px solid #FECACA' }}>
          <span className="text-[13px] font-semibold" style={{ color: '#B91C1C' }}>
            {sectionName}
          </span>
        </div>

        <p className="text-[12px] mb-6" style={{ color: 'var(--text-muted)' }}>
          Si crees que deberías tener acceso a esta sección, contacta al administrador del sistema.
        </p>

        <Link href="/"
              className="inline-flex h-10 px-6 rounded-lg text-[13px] font-medium text-white items-center justify-center w-full"
              style={{ background: '#1E3FB6' }}>
          ← Volver al Dashboard
        </Link>
      </div>
    </div>
  )
}

export default function NoAccessPage() {
  return (
    <Suspense>
      <NoAccessContent />
    </Suspense>
  )
}
