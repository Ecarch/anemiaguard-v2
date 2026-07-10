import { NextRequest, NextResponse } from 'next/server'
import { getToken } from '@/lib/tokens'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

export async function POST(
  req: NextRequest,
  { params }: { params: Promise<{ id: string }> },
) {
  const { id }   = await params
  const token    = await getToken()
  const body     = await req.json().catch(() => ({}))

  const upstream = await fetch(`${API_URL}/api/v1/derivaciones/${id}/atender`, {
    method:  'PUT',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(body),
  }).catch(() => null)

  if (!upstream)   return NextResponse.json({ error: 'Sin conexión al servidor' }, { status: 503 })
  if (!upstream.ok) return NextResponse.json({ error: 'No se pudo atender la derivación' }, { status: upstream.status })

  const data = await upstream.json().catch(() => ({}))
  return NextResponse.json(data)
}
