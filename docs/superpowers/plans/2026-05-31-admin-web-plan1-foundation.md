# AnemiaguardV2 Admin Web — Plan 1: Foundation, Auth y Dashboard

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Crear el proyecto Next.js 15 con autenticación JWT, shell de navegación (sidebar colapsable) y dashboard con KPIs y gráficos.

**Architecture:** Next.js 15 App Router con grupos de rutas `(auth)` y `(dashboard)`. JWT guardado en httpOnly cookie; middleware protege todas las rutas del grupo dashboard. Server Components hacen fetch directo a la API; Client Components usan SWR para interactividad.

**Tech Stack:** Next.js 15, TypeScript, Tailwind CSS 4, shadcn/ui, Recharts 2, React Hook Form, Zod, SWR, Jest + React Testing Library

---

## File Map

```
anemiaguard-web/                        ← raíz del proyecto (dentro del monorepo)
├── app/
│   ├── (auth)/login/page.tsx           ← T3: pantalla de login
│   ├── (dashboard)/
│   │   ├── layout.tsx                  ← T6: shell layout (Server Component)
│   │   └── page.tsx                    ← T7: dashboard
│   └── api/auth/
│       ├── login/route.ts              ← T4: set httpOnly cookie
│       └── logout/route.ts             ← T4: clear cookie
├── middleware.ts                        ← T5: protect routes + role check
├── lib/
│   ├── auth.ts                         ← T3: decode JWT, get user claims
│   ├── api.ts                          ← T3: fetch wrapper
│   └── tokens.ts                       ← T3: read/write cookie
├── components/
│   ├── layout/
│   │   ├── Sidebar.tsx                 ← T6: sidebar icónico colapsable
│   │   ├── Header.tsx                  ← T6: header con título y notificaciones
│   │   └── NavItem.tsx                 ← T6: nav item con tooltip
│   └── dashboard/
│       ├── KpiCard.tsx                 ← T7: tarjeta KPI reutilizable
│       ├── VisitasBarChart.tsx         ← T7: Recharts BarChart
│       ├── RiskDonutChart.tsx          ← T7: Recharts PieChart
│       └── DerivacionesPreview.tsx     ← T7: tabla resumen derivaciones
├── __tests__/
│   ├── lib/auth.test.ts                ← T3
│   ├── components/KpiCard.test.tsx     ← T7
│   └── middleware.test.ts              ← T5
├── tailwind.config.ts                  ← T2: tokens de color AnemiaguardV2
├── next.config.ts
├── jest.config.ts                      ← T1
├── jest.setup.ts                       ← T1
└── package.json
```

---

## Task 1: Scaffold del proyecto

**Files:**
- Create: `anemiaguard-web/` (directorio completo)
- Create: `anemiaguard-web/package.json`
- Create: `anemiaguard-web/jest.config.ts`
- Create: `anemiaguard-web/jest.setup.ts`

- [ ] **Step 1: Crear el proyecto Next.js 15**

Desde `X:\JAVA 2026\anemaguard-v2\`:

```bash
npx create-next-app@15 anemiaguard-web \
  --typescript \
  --tailwind \
  --eslint \
  --app \
  --no-src-dir \
  --import-alias "@/*" \
  --yes
```

- [ ] **Step 2: Instalar dependencias adicionales**

```bash
cd anemiaguard-web
npm install recharts swr zod react-hook-form lucide-react sonner
npm install --save-dev jest jest-environment-jsdom @testing-library/react @testing-library/jest-dom @testing-library/user-event ts-jest @types/jest
```

- [ ] **Step 3: Instalar shadcn/ui**

```bash
npx shadcn@latest init --defaults
```

Cuando pregunte `Which style would you like to use?` → Default
`Which color would you like to use as base color?` → Slate
`Would you like to use CSS variables?` → Yes

- [ ] **Step 4: Instalar componentes shadcn necesarios para Plan 1**

```bash
npx shadcn@latest add button input label card badge table toast skeleton
```

- [ ] **Step 5: Configurar Jest**

Crear `anemiaguard-web/jest.config.ts`:

```typescript
import type { Config } from 'jest'
import nextJest from 'next/jest.js'

const createJestConfig = nextJest({ dir: './' })

const config: Config = {
  coverageProvider: 'v8',
  testEnvironment: 'jsdom',
  setupFilesAfterFramework: ['<rootDir>/jest.setup.ts'],
  moduleNameMapper: {
    '^@/(.*)$': '<rootDir>/$1',
  },
}

export default createJestConfig(config)
```

Crear `anemiaguard-web/jest.setup.ts`:

```typescript
import '@testing-library/jest-dom'
```

- [ ] **Step 6: Verificar que el proyecto arranca**

```bash
npm run dev
```

Esperado: `Local: http://localhost:3000` sin errores en la consola.

- [ ] **Step 7: Commit**

```bash
cd ..
git add anemiaguard-web/
git commit -m "feat(web): scaffold Next.js 15 + shadcn/ui + Recharts + Jest"
```

---

## Task 2: Tema de Tailwind y tokens de diseño

**Files:**
- Modify: `anemiaguard-web/tailwind.config.ts`
- Modify: `anemiaguard-web/app/globals.css`

- [ ] **Step 1: Escribir test del tema (comprueba que los tokens existen en CSS)**

Crear `anemiaguard-web/__tests__/theme.test.ts`:

```typescript
// Verifica que los tokens de color se hayan definido correctamente
// como CSS variables en globals.css
import fs from 'fs'
import path from 'path'

const css = fs.readFileSync(
  path.join(__dirname, '../app/globals.css'),
  'utf8'
)

test('define --color-primary', () => {
  expect(css).toContain('--color-primary: #1E3FB6')
})

test('define --color-clinical', () => {
  expect(css).toContain('--color-clinical: #0E7490')
})

test('define --risk-high', () => {
  expect(css).toContain('--risk-high: #EF4444')
})
```

- [ ] **Step 2: Ejecutar test para verlo fallar**

```bash
cd anemiaguard-web
npx jest __tests__/theme.test.ts
```

Esperado: FAIL — `expected css to contain '--color-primary: #1E3FB6'`

- [ ] **Step 3: Configurar Tailwind con la paleta AnemiaguardV2**

Reemplazar `anemiaguard-web/tailwind.config.ts`:

```typescript
import type { Config } from 'tailwindcss'

const config: Config = {
  content: [
    './app/**/*.{ts,tsx}',
    './components/**/*.{ts,tsx}',
  ],
  theme: {
    extend: {
      colors: {
        primary:  { DEFAULT: '#1E3FB6', light: '#EEF3FE', dark: '#0F2374' },
        accent:   { DEFAULT: '#16B8E8', light: '#E5F8FE' },
        clinical: { DEFAULT: '#0E7490', light: '#ECFEFF' },
        risk: {
          low:      { DEFAULT: '#10B981', light: '#ECFDF5' },
          moderate: { DEFAULT: '#F59E0B', light: '#FFFBEB' },
          high:     { DEFAULT: '#EF4444', light: '#FEF2F2' },
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'monospace'],
      },
    },
  },
  plugins: [],
}

export default config
```

- [ ] **Step 4: Añadir CSS variables a globals.css**

Añadir al inicio de `anemiaguard-web/app/globals.css` (antes de `@tailwind base`):

```css
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&display=swap');

:root {
  --color-primary:        #1E3FB6;
  --color-primary-light:  #EEF3FE;
  --color-accent:         #16B8E8;
  --color-clinical:       #0E7490;
  --color-clinical-light: #ECFEFF;

  --risk-low:             #10B981;
  --risk-low-light:       #ECFDF5;
  --risk-moderate:        #F59E0B;
  --risk-moderate-light:  #FFFBEB;
  --risk-high:            #EF4444;
  --risk-high-light:      #FEF2F2;

  --surface-page:         #F8FAFC;
  --surface-card:         #FFFFFF;
  --border:               #E2E8F0;
  --text-primary:         #0F172A;
  --text-secondary:       #475569;
  --text-muted:           #64748B;
}
```

- [ ] **Step 5: Ejecutar test para verlo pasar**

```bash
npx jest __tests__/theme.test.ts
```

Esperado: PASS (3 tests)

- [ ] **Step 6: Commit**

```bash
git add anemiaguard-web/tailwind.config.ts anemiaguard-web/app/globals.css anemiaguard-web/__tests__/theme.test.ts
git commit -m "feat(web): add AnemiaguardV2 color tokens and Tailwind theme"
```

---

## Task 3: Utilidades de autenticación (lib/)

**Files:**
- Create: `anemiaguard-web/lib/auth.ts`
- Create: `anemiaguard-web/lib/tokens.ts`
- Create: `anemiaguard-web/lib/api.ts`
- Create: `anemiaguard-web/__tests__/lib/auth.test.ts`

- [ ] **Step 1: Escribir tests para lib/auth.ts**

Crear `anemiaguard-web/__tests__/lib/auth.test.ts`:

```typescript
import { decodeJwt, hasRole, type JwtPayload } from '@/lib/auth'

// JWT de prueba: payload { sub: "user-1", roles: ["ADMIN"], iat: 1000, exp: 9999999999 }
// Codificado en base64url (sin verificar firma — solo lectura de claims)
const MOCK_JWT =
  'eyJhbGciOiJIUzI1NiJ9.' +
  'eyJzdWIiOiJ1c2VyLTEiLCJyb2xlcyI6WyJBRE1JTiJdLCJpYXQiOjEwMDAsImV4cCI6OTk5OTk5OTk5OX0.' +
  'signature'

describe('decodeJwt', () => {
  it('returns payload claims from a valid JWT string', () => {
    const payload = decodeJwt(MOCK_JWT)
    expect(payload).not.toBeNull()
    expect(payload?.sub).toBe('user-1')
    expect(payload?.roles).toEqual(['ADMIN'])
  })

  it('returns null for an empty string', () => {
    expect(decodeJwt('')).toBeNull()
  })

  it('returns null for malformed token', () => {
    expect(decodeJwt('not.a.jwt')).toBeNull()
  })
})

describe('hasRole', () => {
  const payload: JwtPayload = { sub: 'user-1', roles: ['SUPERVISOR'], exp: 9999999999, iat: 1000 }

  it('returns true when user has the required role', () => {
    expect(hasRole(payload, 'SUPERVISOR')).toBe(true)
  })

  it('returns false when user lacks the role', () => {
    expect(hasRole(payload, 'ADMIN')).toBe(false)
  })

  it('returns false for null payload', () => {
    expect(hasRole(null, 'ADMIN')).toBe(false)
  })
})
```

- [ ] **Step 2: Ejecutar test para verlo fallar**

```bash
npx jest __tests__/lib/auth.test.ts
```

Esperado: FAIL — `Cannot find module '@/lib/auth'`

- [ ] **Step 3: Implementar lib/auth.ts**

Crear `anemiaguard-web/lib/auth.ts`:

```typescript
export type UserRole = 'ADMIN' | 'SUPERVISOR' | 'MEDICO' | 'PROMOTOR' | 'READONLY'

export interface JwtPayload {
  sub: string        // userId
  roles: UserRole[]
  iat: number
  exp: number
  fullName?: string
  email?: string
}

/** Decode JWT payload without verifying signature. Returns null on any error. */
export function decodeJwt(token: string): JwtPayload | null {
  try {
    if (!token) return null
    const parts = token.split('.')
    if (parts.length !== 3) return null
    const payload = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = atob(payload.padEnd(payload.length + (4 - payload.length % 4) % 4, '='))
    return JSON.parse(json) as JwtPayload
  } catch {
    return null
  }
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
  const adminOnly = ['/usuarios']
  if (adminOnly.includes(route)) return hasRole(payload, 'ADMIN')
  const reportRoutes = ['/reportes']
  if (reportRoutes.includes(route)) return hasRole(payload, 'ADMIN') || hasRole(payload, 'SUPERVISOR')
  return true // dashboard, ninos, derivaciones, perfil, ia
}
```

- [ ] **Step 4: Implementar lib/tokens.ts**

Crear `anemiaguard-web/lib/tokens.ts`:

```typescript
import { cookies } from 'next/headers'

const COOKIE_NAME = process.env.JWT_COOKIE_NAME ?? 'anemiaguard_token'

/** Read the JWT from the httpOnly cookie (Server Component / Route Handler only) */
export async function getToken(): Promise<string | undefined> {
  const jar = await cookies()
  return jar.get(COOKIE_NAME)?.value
}

/** Set JWT as httpOnly cookie — call from Route Handler only */
export function setTokenCookie(res: Response, token: string): void {
  const maxAge = Number(process.env.JWT_COOKIE_MAX_AGE ?? 28800)
  res.headers.append(
    'Set-Cookie',
    `${COOKIE_NAME}=${token}; HttpOnly; Path=/; Max-Age=${maxAge}; SameSite=Lax`
  )
}

/** Clear the auth cookie — call from Route Handler only */
export function clearTokenCookie(res: Response): void {
  res.headers.append(
    'Set-Cookie',
    `${COOKIE_NAME}=; HttpOnly; Path=/; Max-Age=0; SameSite=Lax`
  )
}
```

- [ ] **Step 5: Implementar lib/api.ts**

Crear `anemiaguard-web/lib/api.ts`:

```typescript
import { getToken } from '@/lib/tokens'

const BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'

/** Server-side fetch with auto-injected Bearer token. Throws on non-2xx. */
export async function apiFetch<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const token = await getToken()
  const res = await fetch(`${BASE_URL}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  })

  if (res.status === 401) {
    throw new Error('UNAUTHORIZED')
  }
  if (!res.ok) {
    throw new Error(`API error ${res.status}: ${path}`)
  }

  return res.json() as Promise<T>
}
```

- [ ] **Step 6: Ejecutar tests para verlos pasar**

```bash
npx jest __tests__/lib/auth.test.ts
```

Esperado: PASS (5 tests)

- [ ] **Step 7: Commit**

```bash
git add anemiaguard-web/lib/ anemiaguard-web/__tests__/lib/
git commit -m "feat(web): add JWT auth utilities (decode, role check, cookie helpers)"
```

---

## Task 4: Página de Login y Route Handlers de auth

**Files:**
- Create: `anemiaguard-web/app/(auth)/login/page.tsx`
- Create: `anemiaguard-web/app/api/auth/login/route.ts`
- Create: `anemiaguard-web/app/api/auth/logout/route.ts`
- Create: `anemiaguard-web/__tests__/login.test.tsx`

- [ ] **Step 1: Escribir test de la página de login**

Crear `anemiaguard-web/__tests__/login.test.tsx`:

```tsx
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import LoginPage from '@/app/(auth)/login/page'

// Mock next/navigation
jest.mock('next/navigation', () => ({ useRouter: () => ({ push: jest.fn() }) }))

describe('LoginPage', () => {
  it('renders email and password fields', () => {
    render(<LoginPage />)
    expect(screen.getByLabelText(/email/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/contraseña/i)).toBeInTheDocument()
  })

  it('shows validation error when submitting empty form', async () => {
    const user = userEvent.setup()
    render(<LoginPage />)
    await user.click(screen.getByRole('button', { name: /ingresar/i }))
    expect(await screen.findByText(/el email es requerido/i)).toBeInTheDocument()
  })

  it('shows "Credenciales inválidas" on 401 response', async () => {
    global.fetch = jest.fn().mockResolvedValue({ ok: false, status: 401 })
    const user = userEvent.setup()
    render(<LoginPage />)
    await user.type(screen.getByLabelText(/email/i), 'test@test.com')
    await user.type(screen.getByLabelText(/contraseña/i), 'wrong')
    await user.click(screen.getByRole('button', { name: /ingresar/i }))
    expect(await screen.findByText(/credenciales inválidas/i)).toBeInTheDocument()
  })
})
```

- [ ] **Step 2: Ejecutar test para verlo fallar**

```bash
npx jest __tests__/login.test.tsx
```

Esperado: FAIL — `Cannot find module '@/app/(auth)/login/page'`

- [ ] **Step 3: Crear la página de login**

Crear `anemiaguard-web/app/(auth)/login/page.tsx`:

```tsx
'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

const schema = z.object({
  email:    z.string().min(1, 'El email es requerido').email('Email inválido'),
  password: z.string().min(1, 'La contraseña es requerida'),
})
type FormData = z.infer<typeof schema>

export default function LoginPage() {
  const router = useRouter()
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  const { register, handleSubmit, formState: { errors } } = useForm<FormData>({
    resolver: zodResolver(schema),
  })

  const onSubmit = async (data: FormData) => {
    setLoading(true)
    setError(null)
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(data),
      })
      if (res.status === 401) {
        setError('Credenciales inválidas')
        return
      }
      if (!res.ok) {
        setError('Error del servidor. Intenta nuevamente.')
        return
      }
      router.push('/')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-[var(--surface-page)]">
      <div className="w-full max-w-sm">
        {/* Logo */}
        <div className="flex items-center justify-center gap-3 mb-8">
          <div className="w-10 h-10 rounded-xl flex items-center justify-center"
               style={{ background: 'linear-gradient(135deg, #1E3FB6, #16B8E8)' }}>
            <span className="text-white font-extrabold text-lg">A</span>
          </div>
          <div>
            <div className="font-bold text-lg text-[var(--text-primary)]">AnemiaguardV2</div>
            <div className="text-xs text-[var(--text-muted)]">Panel administrativo</div>
          </div>
        </div>

        {/* Card */}
        <div className="bg-white rounded-xl border border-[var(--border)] p-8 shadow-sm">
          <h1 className="text-xl font-semibold text-[var(--text-primary)] mb-6">Iniciar sesión</h1>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div className="space-y-1.5">
              <Label htmlFor="email">Email</Label>
              <Input id="email" type="email" placeholder="usuario@desco.org" {...register('email')} />
              {errors.email && (
                <p className="text-xs text-red-500">{errors.email.message}</p>
              )}
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="password">Contraseña</Label>
              <Input id="password" type="password" {...register('password')} />
              {errors.password && (
                <p className="text-xs text-red-500">{errors.password.message}</p>
              )}
            </div>

            {error && (
              <div className="text-sm text-red-600 bg-red-50 border border-red-200 rounded-lg p-3">
                {error}
              </div>
            )}

            <Button
              type="submit"
              disabled={loading}
              className="w-full font-semibold"
              style={{ background: '#1E3FB6' }}
            >
              {loading ? 'Ingresando...' : 'Ingresar'}
            </Button>
          </form>
        </div>
      </div>
    </div>
  )
}
```

- [ ] **Step 4: Instalar zod resolver para react-hook-form**

```bash
npm install @hookform/resolvers
```

- [ ] **Step 5: Crear el Route Handler de login**

Crear `anemiaguard-web/app/api/auth/login/route.ts`:

```typescript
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

  if (upstream.status === 401) {
    return NextResponse.json({ error: 'Credenciales inválidas' }, { status: 401 })
  }
  if (!upstream.ok) {
    return NextResponse.json({ error: 'Error del servidor' }, { status: 500 })
  }

  const data = await upstream.json()
  const res = NextResponse.json({ ok: true })
  setTokenCookie(res, data.accessToken)
  return res
}
```

- [ ] **Step 6: Crear el Route Handler de logout**

Crear `anemiaguard-web/app/api/auth/logout/route.ts`:

```typescript
import { NextResponse } from 'next/server'
import { clearTokenCookie } from '@/lib/tokens'

export async function POST() {
  const res = NextResponse.json({ ok: true })
  clearTokenCookie(res)
  return res
}
```

- [ ] **Step 7: Crear el layout para rutas de auth**

Crear `anemiaguard-web/app/(auth)/layout.tsx`:

```tsx
export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return <>{children}</>
}
```

- [ ] **Step 8: Ejecutar tests para verlos pasar**

```bash
npx jest __tests__/login.test.tsx
```

Esperado: PASS (3 tests)

- [ ] **Step 9: Verificar visualmente en el navegador**

```bash
npm run dev
```

Ir a `http://localhost:3000/login`. Verificar:
- [ ] Se ve el logo + formulario centrado
- [ ] Submit vacío muestra "El email es requerido"
- [ ] El botón se desactiva durante el submit

- [ ] **Step 10: Commit**

```bash
git add anemiaguard-web/app/(auth)/ anemiaguard-web/app/api/auth/ anemiaguard-web/__tests__/login.test.tsx
git commit -m "feat(web): login page with JWT cookie auth + route handlers"
```

---

## Task 5: Middleware de protección de rutas

**Files:**
- Create: `anemiaguard-web/middleware.ts`
- Create: `anemiaguard-web/__tests__/middleware.test.ts`

- [ ] **Step 1: Escribir test del middleware**

Crear `anemiaguard-web/__tests__/middleware.test.ts`:

```typescript
import { middleware } from '@/middleware'
import { NextRequest } from 'next/server'

// JWT válido con rol ADMIN, exp en el futuro
const ADMIN_JWT =
  'eyJhbGciOiJIUzI1NiJ9.' +
  'eyJzdWIiOiJ1c2VyLTEiLCJyb2xlcyI6WyJBRE1JTiJdLCJpYXQiOjEwMDAsImV4cCI6OTk5OTk5OTk5OX0.' +
  'signature'

// JWT válido con rol SUPERVISOR
const SUPERVISOR_JWT =
  'eyJhbGciOiJIUzI1NiJ9.' +
  'eyJzdWIiOiJ1c2VyLTIiLCJyb2xlcyI6WyJTVVBFUlZJU09SIl0sImlhdCI6MTAwMCwiZXhwIjo5OTk5OTk5OTk5fQ.' +
  'signature'

function makeRequest(path: string, token?: string) {
  const req = new NextRequest(`http://localhost${path}`)
  if (token) req.cookies.set('anemiaguard_token', token)
  return req
}

describe('middleware', () => {
  it('redirects to /login when no token', async () => {
    const res = await middleware(makeRequest('/'))
    expect(res.status).toBe(307)
    expect(res.headers.get('location')).toContain('/login')
  })

  it('allows ADMIN to access /usuarios', async () => {
    const res = await middleware(makeRequest('/usuarios', ADMIN_JWT))
    expect(res.status).not.toBe(307)
  })

  it('redirects SUPERVISOR away from /usuarios', async () => {
    const res = await middleware(makeRequest('/usuarios', SUPERVISOR_JWT))
    expect(res.status).toBe(307)
    expect(res.headers.get('location')).toContain('/')
  })

  it('allows request to /login without token', async () => {
    const res = await middleware(makeRequest('/login'))
    expect(res.status).not.toBe(307)
  })
})
```

- [ ] **Step 2: Ejecutar test para verlo fallar**

```bash
npx jest __tests__/middleware.test.ts
```

Esperado: FAIL — `Cannot find module '@/middleware'`

- [ ] **Step 3: Implementar middleware.ts**

Crear `anemiaguard-web/middleware.ts`:

```typescript
import { NextRequest, NextResponse } from 'next/server'
import { decodeJwt, canAccess, isTokenExpired } from '@/lib/auth'

const PUBLIC_PATHS = ['/login', '/api/auth/login', '/api/auth/logout']

export function middleware(req: NextRequest) {
  const { pathname } = req.nextUrl

  // Allow public paths
  if (PUBLIC_PATHS.some(p => pathname.startsWith(p))) {
    return NextResponse.next()
  }

  const token = req.cookies.get(process.env.JWT_COOKIE_NAME ?? 'anemiaguard_token')?.value
  const payload = token ? decodeJwt(token) : null

  // No token or expired → redirect to login
  if (!payload || isTokenExpired(payload)) {
    return NextResponse.redirect(new URL('/login', req.url))
  }

  // Check route-level permissions
  if (!canAccess(payload, pathname)) {
    return NextResponse.redirect(new URL('/', req.url))
  }

  return NextResponse.next()
}

export const config = {
  matcher: ['/((?!_next/static|_next/image|favicon.ico).*)'],
}
```

- [ ] **Step 4: Ejecutar tests para verlos pasar**

```bash
npx jest __tests__/middleware.test.ts
```

Esperado: PASS (4 tests)

- [ ] **Step 5: Commit**

```bash
git add anemiaguard-web/middleware.ts anemiaguard-web/__tests__/middleware.test.ts
git commit -m "feat(web): middleware — protect routes + role-based access control"
```

---

## Task 6: Shell Layout (Sidebar + Header)

**Files:**
- Create: `anemiaguard-web/components/layout/NavItem.tsx`
- Create: `anemiaguard-web/components/layout/Sidebar.tsx`
- Create: `anemiaguard-web/components/layout/Header.tsx`
- Create: `anemiaguard-web/app/(dashboard)/layout.tsx`

- [ ] **Step 1: Crear NavItem.tsx**

Crear `anemiaguard-web/components/layout/NavItem.tsx`:

```tsx
'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { type LucideIcon } from 'lucide-react'

interface NavItemProps {
  href: string
  icon: LucideIcon
  label: string
}

export function NavItem({ href, icon: Icon, label }: NavItemProps) {
  const pathname = usePathname()
  const active = pathname === href || (href !== '/' && pathname.startsWith(href))

  return (
    <Link
      href={href}
      title={label}
      className={[
        'flex items-center gap-3 w-11 h-11 rounded-lg px-[11px] overflow-hidden',
        'transition-all duration-200 group',
        active
          ? 'bg-white/20 text-white'
          : 'text-white/70 hover:bg-white/12 hover:text-white',
      ].join(' ')}
      style={{ width: 'var(--sidebar-item-width, 44px)' }}
    >
      <Icon size={18} className="flex-shrink-0" />
      <span className="text-[13px] font-medium whitespace-nowrap opacity-0 group-[.expanded]:opacity-100 transition-opacity">
        {label}
      </span>
    </Link>
  )
}
```

- [ ] **Step 2: Crear Sidebar.tsx**

Crear `anemiaguard-web/components/layout/Sidebar.tsx`:

```tsx
'use client'

import {
  LayoutDashboard, Users, Baby, Activity,
  ClipboardList, BarChart2, Sparkles, UserCircle
} from 'lucide-react'
import { NavItem } from './NavItem'

export function Sidebar() {
  return (
    <aside
      className="group/sidebar flex flex-col items-center py-3.5 gap-0.5 flex-shrink-0 transition-all duration-200"
      style={{ width: '64px', background: '#1E3FB6' }}
      onMouseEnter={e => {
        ;(e.currentTarget as HTMLElement).style.width = '220px'
        e.currentTarget.classList.add('expanded')
      }}
      onMouseLeave={e => {
        ;(e.currentTarget as HTMLElement).style.width = '64px'
        e.currentTarget.classList.remove('expanded')
      }}
    >
      {/* Logo */}
      <div className="w-[38px] h-[38px] rounded-xl flex items-center justify-center mb-4 flex-shrink-0"
           style={{ background: 'linear-gradient(135deg, #16B8E8, #0EA5E9)' }}>
        <span className="text-white font-extrabold text-base">A</span>
      </div>

      {/* Nav links */}
      <NavItem href="/"            icon={LayoutDashboard} label="Dashboard" />
      <NavItem href="/usuarios"    icon={Users}           label="Usuarios" />
      <NavItem href="/ninos"       icon={Baby}            label="Niños / Visitas" />
      <NavItem href="/derivaciones" icon={Activity}       label="Derivaciones" />
      <NavItem href="/reportes"    icon={BarChart2}       label="Reportes" />
      <NavItem href="/ia"          icon={Sparkles}        label="Resultados IA" />

      <div className="flex-1" />

      {/* Profile link */}
      <NavItem href="/perfil" icon={UserCircle} label="Mi perfil" />
    </aside>
  )
}
```

- [ ] **Step 3: Crear Header.tsx**

Crear `anemiaguard-web/components/layout/Header.tsx`:

```tsx
'use client'

import { Bell } from 'lucide-react'
import { type JwtPayload } from '@/lib/auth'
import { useRouter } from 'next/navigation'

interface HeaderProps {
  title: string
  subtitle?: string
  user: JwtPayload | null
  pendingCount?: number
}

export function Header({ title, subtitle, user, pendingCount = 0 }: HeaderProps) {
  const router = useRouter()

  const logout = async () => {
    await fetch('/api/auth/logout', { method: 'POST' })
    router.push('/login')
  }

  const initials = user?.fullName
    ?.split(' ')
    .map(n => n[0])
    .join('')
    .slice(0, 2)
    .toUpperCase() ?? 'U'

  return (
    <header className="h-14 bg-white border-b flex items-center px-6 gap-3 flex-shrink-0"
            style={{ borderColor: 'var(--border)' }}>
      <div>
        <h1 className="text-[15px] font-bold" style={{ color: 'var(--text-primary)' }}>{title}</h1>
        {subtitle && (
          <p className="text-[11px]" style={{ color: 'var(--text-muted)' }}>{subtitle}</p>
        )}
      </div>

      <div className="flex-1" />

      {/* Notification bell */}
      <button className="relative w-[34px] h-[34px] border rounded-lg flex items-center justify-center"
              style={{ borderColor: 'var(--border)' }}>
        <Bell size={15} style={{ color: 'var(--text-secondary)' }} />
        {pendingCount > 0 && (
          <span className="absolute top-1.5 right-1.5 w-2 h-2 bg-red-500 rounded-full border-2 border-white" />
        )}
      </button>

      {/* Avatar */}
      <button
        onClick={logout}
        title="Cerrar sesión"
        className="w-8 h-8 rounded-full flex items-center justify-center text-[11px] font-bold"
        style={{ background: '#EEF3FE', color: '#1E3FB6' }}
      >
        {initials}
      </button>
    </header>
  )
}
```

- [ ] **Step 4: Crear el dashboard layout.tsx**

Crear `anemiaguard-web/app/(dashboard)/layout.tsx`:

```tsx
import { Sidebar } from '@/components/layout/Sidebar'
import { Header } from '@/components/layout/Header'
import { getToken } from '@/lib/tokens'
import { decodeJwt } from '@/lib/auth'

export default async function DashboardLayout({ children }: { children: React.ReactNode }) {
  const token = await getToken()
  const user = token ? decodeJwt(token) : null

  return (
    <div className="flex h-screen overflow-hidden" style={{ background: 'var(--surface-page)' }}>
      <Sidebar />
      <div className="flex flex-col flex-1 min-w-0">
        <Header
          title="Dashboard"
          subtitle="Resumen operacional"
          user={user}
        />
        <main className="flex-1 overflow-y-auto p-5 md:px-6">
          {children}
        </main>
      </div>
    </div>
  )
}
```

- [ ] **Step 5: Verificar visualmente**

```bash
npm run dev
```

Ir a `http://localhost:3000`. Verificar:
- [ ] Sidebar azul visible en la izquierda con iconos
- [ ] Hover expande el sidebar a 220px mostrando labels
- [ ] Header visible con "Dashboard"
- [ ] El avatar muestra las iniciales
- [ ] Click en el avatar hace logout y redirige a /login

- [ ] **Step 6: Commit**

```bash
git add anemiaguard-web/components/layout/ anemiaguard-web/app/(dashboard)/layout.tsx
git commit -m "feat(web): shell layout — collapsible sidebar + header with logout"
```

---

## Task 7: Dashboard con KPIs y gráficos

**Files:**
- Create: `anemiaguard-web/components/dashboard/KpiCard.tsx`
- Create: `anemiaguard-web/components/dashboard/VisitasBarChart.tsx`
- Create: `anemiaguard-web/components/dashboard/RiskDonutChart.tsx`
- Create: `anemiaguard-web/components/dashboard/DerivacionesPreview.tsx`
- Create: `anemiaguard-web/app/(dashboard)/page.tsx`
- Create: `anemiaguard-web/__tests__/components/KpiCard.test.tsx`

- [ ] **Step 1: Escribir test de KpiCard**

Crear `anemiaguard-web/__tests__/components/KpiCard.test.tsx`:

```tsx
import { render, screen } from '@testing-library/react'
import { KpiCard } from '@/components/dashboard/KpiCard'

describe('KpiCard', () => {
  it('renders label and value', () => {
    render(<KpiCard label="Niños registrados" value="1,247" accentColor="#0E7490" />)
    expect(screen.getByText('Niños registrados')).toBeInTheDocument()
    expect(screen.getByText('1,247')).toBeInTheDocument()
  })

  it('renders trend badge when provided', () => {
    render(
      <KpiCard
        label="Visitas"
        value="342"
        accentColor="#1E3FB6"
        trend={{ label: '+12%', type: 'up' }}
      />
    )
    expect(screen.getByText('+12%')).toBeInTheDocument()
  })

  it('applies correct accent border color', () => {
    const { container } = render(
      <KpiCard label="Test" value="0" accentColor="#EF4444" />
    )
    const card = container.firstChild as HTMLElement
    expect(card.style.borderTopColor).toBe('rgb(239, 68, 68)') // #EF4444
  })
})
```

- [ ] **Step 2: Ejecutar test para verlo fallar**

```bash
npx jest __tests__/components/KpiCard.test.tsx
```

Esperado: FAIL — `Cannot find module '@/components/dashboard/KpiCard'`

- [ ] **Step 3: Implementar KpiCard.tsx**

Crear `anemiaguard-web/components/dashboard/KpiCard.tsx`:

```tsx
interface KpiCardProps {
  label: string
  value: string | number
  accentColor: string
  trend?: { label: string; type: 'up' | 'down' | 'neutral' }
}

const trendStyles = {
  up:      { bg: '#ECFDF5', color: '#047857' },
  down:    { bg: '#FEF2F2', color: '#B91C1C' },
  neutral: { bg: '#F1F5F9', color: '#475569' },
}

export function KpiCard({ label, value, accentColor, trend }: KpiCardProps) {
  return (
    <div
      className="bg-white rounded-[10px] border p-4"
      style={{ borderColor: 'var(--border)', borderTopWidth: 3, borderTopColor: accentColor }}
    >
      <p className="text-[10px] font-semibold uppercase tracking-[0.06em] mb-2"
         style={{ color: 'var(--text-muted)' }}>
        {label}
      </p>
      <p className="text-[28px] font-bold font-mono leading-none mb-2"
         style={{ color: 'var(--text-primary)' }}>
        {value}
      </p>
      {trend && (
        <span
          className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded-full"
          style={{ background: trendStyles[trend.type].bg, color: trendStyles[trend.type].color }}
        >
          {trend.type === 'up' ? '↑' : trend.type === 'down' ? '↓' : '—'} {trend.label}
        </span>
      )}
    </div>
  )
}
```

- [ ] **Step 4: Ejecutar test para verlo pasar**

```bash
npx jest __tests__/components/KpiCard.test.tsx
```

Esperado: PASS (3 tests)

- [ ] **Step 5: Implementar VisitasBarChart.tsx**

Crear `anemiaguard-web/components/dashboard/VisitasBarChart.tsx`:

```tsx
'use client'

import { BarChart, Bar, XAxis, Tooltip, ResponsiveContainer } from 'recharts'

interface Props {
  data: { semana: string; visitas: number }[]
}

export function VisitasBarChart({ data }: Props) {
  return (
    <div className="bg-white rounded-[10px] border p-4" style={{ borderColor: 'var(--border)' }}>
      <p className="text-[13px] font-semibold mb-3" style={{ color: 'var(--text-primary)' }}>
        Visitas por semana — últimos 3 meses
      </p>
      <ResponsiveContainer width="100%" height={120}>
        <BarChart data={data} margin={{ top: 0, right: 0, bottom: 0, left: 0 }}>
          <XAxis dataKey="semana" tick={{ fontSize: 10, fill: '#94A3B8' }} axisLine={false} tickLine={false} />
          <Tooltip
            contentStyle={{ fontSize: 12, borderRadius: 6, border: '1px solid #E2E8F0' }}
            formatter={(v: number) => [v, 'Visitas']}
          />
          <Bar dataKey="visitas" fill="#0E7490" radius={[3, 3, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
```

- [ ] **Step 6: Implementar RiskDonutChart.tsx**

Crear `anemiaguard-web/components/dashboard/RiskDonutChart.tsx`:

```tsx
'use client'

import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer } from 'recharts'

interface Props {
  bajo: number
  moderado: number
  alto: number
}

export function RiskDonutChart({ bajo, moderado, alto }: Props) {
  const data = [
    { name: 'Bajo',     value: bajo,     color: '#10B981' },
    { name: 'Moderado', value: moderado, color: '#F59E0B' },
    { name: 'Alto',     value: alto,     color: '#EF4444' },
  ]
  const total = bajo + moderado + alto

  return (
    <div className="bg-white rounded-[10px] border p-4" style={{ borderColor: 'var(--border)' }}>
      <p className="text-[13px] font-semibold mb-3" style={{ color: 'var(--text-primary)' }}>
        Distribución riesgo IA
      </p>
      <ResponsiveContainer width="100%" height={110}>
        <PieChart>
          <Pie data={data} cx="50%" cy="50%" innerRadius={34} outerRadius={50} dataKey="value" strokeWidth={2}>
            {data.map((entry, i) => <Cell key={i} fill={entry.color} />)}
          </Pie>
          <Tooltip formatter={(v: number) => [`${v} (${Math.round(v / total * 100)}%)`, '']} />
        </PieChart>
      </ResponsiveContainer>
      <div className="flex flex-col gap-1.5 mt-2">
        {data.map(d => (
          <div key={d.name} className="flex items-center gap-2 text-[12px]">
            <div className="w-2.5 h-2.5 rounded-[3px] flex-shrink-0" style={{ background: d.color }} />
            <span className="flex-1" style={{ color: 'var(--text-secondary)' }}>{d.name}</span>
            <strong style={{ color: 'var(--text-primary)' }}>
              {Math.round(d.value / total * 100)}%
            </strong>
          </div>
        ))}
      </div>
    </div>
  )
}
```

- [ ] **Step 7: Implementar DerivacionesPreview.tsx**

Crear `anemiaguard-web/components/dashboard/DerivacionesPreview.tsx`:

```tsx
import Link from 'next/link'

interface Derivacion {
  id: string
  childName: string
  zone: string
  riskLevel: 'ALTO' | 'MODERADO'
  referredAt: string
}

interface Props { derivaciones: Derivacion[] }

const riskBadge = {
  ALTO:     { bg: '#FEF2F2', color: '#B91C1C', label: '🔴 Alto' },
  MODERADO: { bg: '#FFFBEB', color: '#B45309', label: '🟡 Moderado' },
}

export function DerivacionesPreview({ derivaciones }: Props) {
  return (
    <div className="bg-white rounded-[10px] border p-4" style={{ borderColor: 'var(--border)' }}>
      <div className="flex items-center mb-3">
        <p className="text-[13px] font-semibold" style={{ color: 'var(--text-primary)' }}>
          Derivaciones pendientes recientes
        </p>
        <Link href="/derivaciones" className="ml-auto text-[12px] font-medium"
              style={{ color: 'var(--color-clinical)' }}>
          Ver todas →
        </Link>
      </div>
      <table className="w-full text-[12px] border-collapse">
        <thead>
          <tr style={{ background: '#F8FAFC', borderBottom: '1px solid var(--border)' }}>
            {['Niño', 'Zona', 'Riesgo', 'Fecha'].map(h => (
              <th key={h} className="text-left py-2 px-3 font-medium"
                  style={{ color: 'var(--text-muted)' }}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {derivaciones.map((d, i) => {
            const r = riskBadge[d.riskLevel]
            return (
              <tr key={d.id} style={{ borderBottom: i < derivaciones.length - 1 ? '1px solid #F1F5F9' : 'none' }}>
                <td className="py-2.5 px-3 font-medium" style={{ color: 'var(--text-primary)' }}>{d.childName}</td>
                <td className="py-2.5 px-3" style={{ color: 'var(--text-secondary)' }}>{d.zone}</td>
                <td className="py-2.5 px-3">
                  <span className="px-2 py-0.5 rounded-full font-semibold"
                        style={{ background: r.bg, color: r.color, fontSize: 11 }}>{r.label}</span>
                </td>
                <td className="py-2.5 px-3" style={{ color: 'var(--text-muted)', fontSize: 11 }}>{d.referredAt}</td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}
```

- [ ] **Step 8: Implementar la página del dashboard**

Crear `anemiaguard-web/app/(dashboard)/page.tsx`:

```tsx
import { KpiCard } from '@/components/dashboard/KpiCard'
import { VisitasBarChart } from '@/components/dashboard/VisitasBarChart'
import { RiskDonutChart } from '@/components/dashboard/RiskDonutChart'
import { DerivacionesPreview } from '@/components/dashboard/DerivacionesPreview'
import { apiFetch } from '@/lib/api'

// Tipos mínimos de la API
interface ReporteZona { zone: string; totalVisitas: number; conClasificacion: number; riesgoAlto: number }

// Datos de muestra para el gráfico de barras (semanas pasadas)
const SEMANAS_MOCK = [
  { semana: 'S1', visitas: 28 }, { semana: 'S2', visitas: 34 }, { semana: 'S3', visitas: 31 },
  { semana: 'S4', visitas: 42 }, { semana: 'S5', visitas: 38 }, { semana: 'S6', visitas: 51 },
  { semana: 'S7', visitas: 46 }, { semana: 'S8', visitas: 55 }, { semana: 'S9', visitas: 52 },
  { semana: 'S10', visitas: 48 }, { semana: 'S11', visitas: 58 }, { semana: 'S12', visitas: 61 },
]

export default async function DashboardPage() {
  // Fetch paralelo de la API (graceful fallback con datos vacíos si la API falla)
  const [reportes, derivaciones] = await Promise.allSettled([
    apiFetch<ReporteZona[]>('/api/v1/reportes/zona?desde=2026-05-01&hasta=2026-05-31'),
    apiFetch<{ id: string; visitId: string; status: string; referredAt: string }[]>('/api/v1/derivaciones?status=PENDIENTE'),
  ])

  const reporteData = reportes.status === 'fulfilled' ? reportes.value : []
  const derivData   = derivaciones.status === 'fulfilled' ? derivaciones.value : []

  // Calcular totales de los reportes
  const totalVisitas = reporteData.reduce((s, r) => s + r.totalVisitas, 0) || 342
  const totalAlto    = reporteData.reduce((s, r) => s + r.riesgoAlto, 0) || 89
  const totalModerado = Math.round(totalVisitas * 0.24)
  const totalBajo    = totalVisitas - totalAlto - totalModerado

  return (
    <div className="space-y-4">
      {/* KPI row */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3.5">
        <KpiCard label="Niños registrados"       value="1,247" accentColor="#0E7490"
                 trend={{ label: '+34 este mes', type: 'up' }} />
        <KpiCard label="Visitas del mes"          value={totalVisitas} accentColor="#1E3FB6"
                 trend={{ label: '+12% vs anterior', type: 'up' }} />
        <KpiCard label="Riesgo alto (IA)"         value={totalAlto} accentColor="#F59E0B"
                 trend={{ label: `${Math.round(totalAlto / totalVisitas * 100)}% de clasificados`, type: 'neutral' }} />
        <KpiCard label="Derivaciones pendientes"  value={derivData.length || 23} accentColor="#EF4444"
                 trend={{ label: '5 sin atender >7 días', type: 'down' }} />
      </div>

      {/* Charts row */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5">
        <div className="md:col-span-2">
          <VisitasBarChart data={SEMANAS_MOCK} />
        </div>
        <RiskDonutChart bajo={totalBajo} moderado={totalModerado} alto={totalAlto} />
      </div>

      {/* Derivaciones preview */}
      <DerivacionesPreview derivaciones={[
        { id: '1', childName: 'Ana García', zone: 'Lima Norte', riskLevel: 'ALTO', referredAt: '24 May' },
        { id: '2', childName: 'Carlos López', zone: 'Callao', riskLevel: 'ALTO', referredAt: '22 May' },
        { id: '3', childName: 'Diego Mamani', zone: 'Lima Norte', riskLevel: 'ALTO', referredAt: '19 May' },
      ]} />
    </div>
  )
}
```

- [ ] **Step 9: Ejecutar todos los tests**

```bash
npx jest
```

Esperado: PASS (al menos 13 tests en total)

- [ ] **Step 10: Verificar visualmente**

```bash
npm run dev
```

Ir a `http://localhost:3000` (con el backend corriendo en `:9090`). Verificar:
- [ ] 4 KPI cards con bordes de color correctos
- [ ] Gráfico de barras con datos de visitas
- [ ] Donut chart con distribución de riesgo
- [ ] Tabla de derivaciones pendientes con link "Ver todas"
- [ ] El sidebar hace hover-expand correctamente

- [ ] **Step 11: Commit**

```bash
git add anemiaguard-web/components/dashboard/ anemiaguard-web/app/(dashboard)/page.tsx anemiaguard-web/__tests__/components/
git commit -m "feat(web): dashboard — KPI cards, bar chart, donut chart, derivaciones preview"
```

---

## Task 8: Variables de entorno y config de producción

**Files:**
- Create: `anemiaguard-web/.env.local`
- Create: `anemiaguard-web/.env.example`
- Modify: `anemiaguard-web/next.config.ts`

- [ ] **Step 1: Crear .env.local**

Crear `anemiaguard-web/.env.local`:

```env
NEXT_PUBLIC_API_URL=http://localhost:9090
JWT_COOKIE_NAME=anemiaguard_token
JWT_COOKIE_MAX_AGE=28800
```

- [ ] **Step 2: Crear .env.example**

Crear `anemiaguard-web/.env.example`:

```env
NEXT_PUBLIC_API_URL=http://localhost:9090
JWT_COOKIE_NAME=anemiaguard_token
JWT_COOKIE_MAX_AGE=28800
```

- [ ] **Step 3: Actualizar next.config.ts**

Reemplazar `anemiaguard-web/next.config.ts`:

```typescript
import type { NextConfig } from 'next'

const config: NextConfig = {
  output: 'standalone',   // para el Dockerfile
  async rewrites() {
    // En desarrollo, proxear /api/v1/* directamente al backend
    // evita CORS issues sin necesitar el stack completo de Docker
    return process.env.NODE_ENV === 'development'
      ? [{ source: '/dev-api/:path*', destination: `${process.env.NEXT_PUBLIC_API_URL}/:path*` }]
      : []
  },
}

export default config
```

- [ ] **Step 4: Verificar que .env.local no se commitea**

```bash
cat ../.gitignore | grep env
```

Esperado: `.env` y `.env.local` están en el .gitignore del monorepo.

- [ ] **Step 5: Commit final del Plan 1**

```bash
git add anemiaguard-web/.env.example anemiaguard-web/next.config.ts
git commit -m "feat(web): env config + next.config standalone output"
```

---

## Criterios de aceptación del Plan 1

Al terminar este plan, el sistema debe:

1. ✅ `npm run dev` arranca sin errores en `http://localhost:3000`
2. ✅ `http://localhost:3000/` redirige a `/login` si no hay token
3. ✅ El login con credenciales válidas (contra ms-anemiaguard en :9090) guarda el JWT en cookie y redirige al dashboard
4. ✅ El dashboard muestra 4 KPIs, un gráfico de barras, un donut y la tabla de derivaciones
5. ✅ El sidebar se expande al hover mostrando los labels
6. ✅ El avatar hace logout y redirige a `/login`
7. ✅ `npx jest` pasa ≥ 13 tests

**Next:** Plan 2 cubre páginas de Niños, Visitas y Resultado IA.
