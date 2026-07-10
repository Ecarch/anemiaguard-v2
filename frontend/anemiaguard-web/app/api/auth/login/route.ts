import { NextRequest, NextResponse } from 'next/server'
import { setTokenCookie } from '@/lib/tokens'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

export async function POST(req: NextRequest) {
  const { email, password } = await req.json()
  const upstream = await fetch(`${API_URL}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
  if (upstream.status === 401) return NextResponse.json({ error: 'Credenciales inválidas' }, { status: 401 })
  if (upstream.status === 429) return NextResponse.json({ error: 'Demasiados intentos. Espera un momento e inténtalo de nuevo.' }, { status: 429 })
  if (!upstream.ok) return NextResponse.json({ error: 'Error del servidor' }, { status: 500 })
  const data = await upstream.json()
  const res = NextResponse.json({ ok: true })
  setTokenCookie(res, data.accessToken)
  return res
}
