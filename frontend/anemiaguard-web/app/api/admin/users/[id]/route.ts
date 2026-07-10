import { NextRequest, NextResponse } from 'next/server'
import { getToken } from '@/lib/tokens'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

export async function PATCH(
  req: NextRequest,
  { params }: { params: Promise<{ id: string }> },
) {
  const { id }   = await params
  const token    = await getToken()
  const body     = await req.json()

  const upstream = await fetch(`${API_URL}/api/v1/admin/users/${id}`, {
    method:  'PUT',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(body),
  }).catch(() => null)

  if (!upstream)    return NextResponse.json({ error: 'Sin conexión al servidor' }, { status: 503 })
  if (!upstream.ok) return NextResponse.json({ error: 'Error al actualizar usuario' }, { status: upstream.status })

  return NextResponse.json(await upstream.json())
}
