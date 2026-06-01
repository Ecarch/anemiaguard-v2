export type UserRole = 'ADMIN' | 'SUPERVISOR' | 'MEDICO' | 'PROMOTOR' | 'READONLY'

export interface JwtPayload {
  sub: string
  roles: UserRole[]
  iat: number
  exp: number
  fullName?: string
  email?: string
}

export function decodeJwt(token: string): JwtPayload | null {
  try {
    if (!token) return null
    const parts = token.split('.')
    if (parts.length !== 3) return null
    const payload = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = atob(payload.padEnd(payload.length + (4 - payload.length % 4) % 4, '='))
    return JSON.parse(json) as JwtPayload
  } catch { return null }
}

export function hasRole(payload: JwtPayload | null, role: UserRole): boolean {
  return payload?.roles?.includes(role) ?? false
}

export function isTokenExpired(payload: JwtPayload | null): boolean {
  if (!payload) return true
  return Date.now() / 1000 > payload.exp
}

export function canAccess(payload: JwtPayload | null, route: string): boolean {
  if (!payload) return false
  if (route.startsWith('/usuarios')) return hasRole(payload, 'ADMIN')
  if (route.startsWith('/reportes')) return hasRole(payload, 'ADMIN') || hasRole(payload, 'SUPERVISOR')
  return true
}
