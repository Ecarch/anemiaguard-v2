import { apiFetch } from '@/lib/api'
import { type UserResponse } from '@/lib/types'
import { UsuariosTable } from '@/components/usuarios/UsuariosTable'
import { PageHeader } from '@/components/layout/PageHeader'

export default async function UsuariosPage() {
  let users: UserResponse[] = []
  try {
    const page = await apiFetch<{ content: UserResponse[] }>('/api/v1/admin/users?size=50')
    users = page.content
  } catch { /* API not running */ }

  return (
    <div>
      <PageHeader
        title="Gestión de usuarios"
        description="Administración de cuentas y roles del sistema"
      />
      <UsuariosTable initialUsers={users} />
    </div>
  )
}
