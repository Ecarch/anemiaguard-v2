import { NextRequest, NextResponse } from 'next/server'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

export async function POST(req: NextRequest) {
  const { email } = await req.json()

  // Always return 202 — no revelar si el email existe (OWASP)
  try {
    await fetch(`${API_URL}/api/v1/auth/forgot-password`, {
      method:  'POST',
      headers: { 'Content-Type': 'application/json' },
      body:    JSON.stringify({ email }),
    })
  } catch {
    // Silenciar error de red — misma respuesta genérica al cliente
  }

  return NextResponse.json({ ok: true }, { status: 202 })
}
