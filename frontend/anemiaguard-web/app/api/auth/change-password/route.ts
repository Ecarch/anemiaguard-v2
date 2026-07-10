import { NextRequest, NextResponse } from 'next/server'
import { getToken } from '@/lib/tokens'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

export async function POST(req: NextRequest) {
  const token    = await getToken()
  const body     = await req.json()

  const upstream = await fetch(`${API_URL}/api/v1/users/me/change-password`, {
    method:  'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(body),
  }).catch(() => null)

  if (!upstream)                  return NextResponse.json({ error: 'Sin conexión al servidor' }, { status: 503 })
  if (upstream.status === 400)    return NextResponse.json({ error: 'Contraseña actual incorrecta' }, { status: 400 })
  if (upstream.status === 401)    return NextResponse.json({ error: 'Sesión expirada' }, { status: 401 })
  if (!upstream.ok)               return NextResponse.json({ error: 'Error al cambiar la contraseña' }, { status: 500 })

  return new NextResponse(null, { status: 204 })
}
