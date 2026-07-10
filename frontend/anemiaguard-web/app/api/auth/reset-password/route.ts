import { NextRequest, NextResponse } from 'next/server'

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

export async function POST(req: NextRequest) {
  const { token, newPassword } = await req.json()

  const upstream = await fetch(`${API_URL}/api/v1/auth/reset-password`, {
    method:  'POST',
    headers: { 'Content-Type': 'application/json' },
    body:    JSON.stringify({ token, newPassword }),
  })

  if (upstream.status === 401) {
    return NextResponse.json(
      { error: 'El enlace es inválido o ya expiró. Solicita uno nuevo.' },
      { status: 401 },
    )
  }
  if (!upstream.ok) {
    return NextResponse.json(
      { error: 'Error del servidor. Intenta nuevamente.' },
      { status: 500 },
    )
  }

  return new NextResponse(null, { status: 204 })
}
