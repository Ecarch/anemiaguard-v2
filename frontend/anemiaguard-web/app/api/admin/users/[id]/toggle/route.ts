import { NextRequest, NextResponse } from 'next/server'
import { getToken } from '@/lib/tokens'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

// action: 'activate' | 'suspend'
export async function POST(
  req: NextRequest,
  { params }: { params: Promise<{ id: string }> },
) {
  const { id }       = await params
  const token        = await getToken()
  const { action }   = await req.json()

  const upstream = await fetch(`${API_URL}/api/v1/users/${id}/${action}`, {
    method:  'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
  }).catch(() => null)

  if (!upstream)    return NextResponse.json({ error: 'Sin conexión al servidor' }, { status: 503 })
  if (!upstream.ok) return NextResponse.json({ error: 'Error al cambiar estado del usuario' }, { status: upstream.status })

  return NextResponse.json(await upstream.json())
}
