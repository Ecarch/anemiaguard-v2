import { cookies } from 'next/headers'

const COOKIE_NAME = process.env.JWT_COOKIE_NAME ?? 'anemiaguard_token'

export async function getToken(): Promise<string | undefined> {
  const jar = await cookies()
  return jar.get(COOKIE_NAME)?.value
}

export function setTokenCookie(res: Response, token: string): void {
  const maxAge = Number(process.env.JWT_COOKIE_MAX_AGE ?? 28800)
  res.headers.append('Set-Cookie',
    `${COOKIE_NAME}=${token}; HttpOnly; Path=/; Max-Age=${maxAge}; SameSite=Lax`)
}

export function clearTokenCookie(res: Response): void {
  res.headers.append('Set-Cookie',
    `${COOKIE_NAME}=; HttpOnly; Path=/; Max-Age=0; SameSite=Lax`)
}
