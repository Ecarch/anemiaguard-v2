import { Sidebar } from '@/components/layout/Sidebar'
import { Header } from '@/components/layout/Header'
import { getToken } from '@/lib/tokens'
import { decodeJwt } from '@/lib/auth'

export default async function DashboardLayout({
  children,
}: {
  children: React.ReactNode
}) {
  const token = await getToken()
  const user = token ? decodeJwt(token) : null

  return (
    <div className="flex h-screen overflow-hidden" style={{ background: 'var(--surface-page)' }}>
      <Sidebar />
      <div className="flex flex-col flex-1 min-w-0 overflow-hidden">
        {/* Header is kept simple — titles are set per-page via metadata or client components */}
        <Header title="AnemiaguardV2" subtitle="Panel administrativo" user={user} />
        <main className="flex-1 overflow-y-auto p-5 md:px-6">{children}</main>
      </div>
    </div>
  )
}
