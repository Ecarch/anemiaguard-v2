import { NextRequest, NextResponse } from 'next/server'
import { decodeJwt, canAccess, isTokenExpired } from '@/lib/auth'

const PUBLIC_PATHS = ['/login', '/register', '/verify-email', '/forgot-password', '/reset-password', '/api/auth/']

export function middleware(req: NextRequest) {
  const { pathname } = req.nextUrl
  if (PUBLIC_PATHS.some(p => pathname.startsWith(p))) return NextResponse.next()

  const token = req.cookies.get(process.env.JWT_COOKIE_NAME ?? 'anemiaguard_token')?.value
  const payload = token ? decodeJwt(token) : null

  if (!payload || isTokenExpired(payload)) return NextResponse.redirect(new URL('/login', req.url))
  if (!canAccess(payload, pathname)) {
    const denied = new URL('/no-access', req.url)
    denied.searchParams.set('from', pathname)
    return NextResponse.redirect(denied)
  }
  return NextResponse.next()
}

export const config = { matcher: ['/((?!_next/static|_next/image|favicon.ico).*)'] }
