# AnemiaguardV2 — Panel Web Admin/Supervisor

> **Fecha:** 2026-05-31
> **Alcance:** Interfaz web para roles ADMIN, SUPERVISOR y MEDICO
> **Referencia de diseño:** SilherCorp mf-shell (Angular 21 + PrimeNG)
> **Stack elegido:** Next.js 15 App Router + Tailwind CSS + shadcn/ui

---

## 1. Tech Stack

| Capa | Tecnología | Versión |
|---|---|---|
| Framework | Next.js (App Router) | 15.x |
| UI Components | shadcn/ui | latest |
| Estilos | Tailwind CSS | 4.x |
| Gráficos | Recharts | 2.x |
| Tablas | TanStack Table | 8.x |
| Iconos | Lucide React | latest |
| HTTP Client | fetch nativo (Server Components) + SWR (Client) | — |
| Forms | React Hook Form + Zod | latest |
| Runtime | Node.js 22 | — |

---

## 2. Estructura del proyecto

```
anemiaguard-web/           ← nuevo directorio en el monorepo
├── app/
│   ├── (auth)/
│   │   └── login/
│   │       └── page.tsx          ← pantalla de login (pública)
│   ├── (dashboard)/
│   │   ├── layout.tsx            ← Shell: Sidebar + Header (Server Component)
│   │   ├── page.tsx              ← Dashboard principal  /
│   │   ├── usuarios/
│   │   │   └── page.tsx          ← Gestión de usuarios (solo ADMIN)
│   │   ├── ninos/
│   │   │   ├── page.tsx          ← Tabla de niños con filtros
│   │   │   └── [id]/
│   │   │       └── page.tsx      ← Detalle niño + historial de visitas
│   │   ├── visitas/
│   │   │   └── [id]/
│   │   │       └── resultado/
│   │   │           └── page.tsx  ← Resultado IA de una visita
│   │   ├── derivaciones/
│   │   │   └── page.tsx
│   │   ├── reportes/
│   │   │   └── page.tsx
│   │   └── perfil/
│   │       └── page.tsx
│   ├── api/
│   │   └── auth/
│   │       └── [...nextauth]/    ← Route handler para set/clear cookie
│   └── globals.css
├── middleware.ts                  ← Verifica JWT + rol antes de cada ruta
├── lib/
│   ├── api.ts                    ← fetch wrapper hacia Nginx :9090
│   ├── auth.ts                   ← decode JWT, obtener claims (sub, roles)
│   └── tokens.ts                 ← leer/escribir httpOnly cookie
├── components/
│   ├── ui/                       ← shadcn/ui (generados con CLI)
│   ├── layout/
│   │   ├── Sidebar.tsx           ← sidebar icónico colapsable
│   │   ├── Header.tsx            ← header con título, fecha y notificaciones
│   │   └── NavItem.tsx           ← item de sidebar con tooltip
│   ├── dashboard/
│   │   ├── KpiCard.tsx
│   │   ├── VisitasBarChart.tsx   ← Recharts BarChart
│   │   └── RiskDonutChart.tsx    ← Recharts PieChart
│   └── tables/
│       └── DataTable.tsx         ← TanStack Table reutilizable con filtros
├── .env.local                    ← NEXT_PUBLIC_API_URL, JWT_SECRET
├── next.config.ts
├── tailwind.config.ts
└── package.json
```

---

## 3. Sistema de colores

Basado en el design system de SilherCorp con adaptación para salud infantil:

### Paleta principal

```css
/* Sidebar y navegación — identidad SilherCorp */
--color-primary:      #1E3FB6;  /* azul corporativo */
--color-primary-light:#EEF3FE;
--color-accent:       #16B8E8;  /* cyan acento (logo) */

/* Contenido clínico */
--color-clinical:     #0E7490;  /* teal médico */
--color-clinical-light:#ECFEFF;

/* Semáforo de riesgo */
--risk-low:      #10B981;  /* verde  — bajo */
--risk-moderate: #F59E0B;  /* ámbar  — moderado */
--risk-high:     #EF4444;  /* rojo   — alto */

/* Superficies (slate) */
--surface-page:  #F8FAFC;
--surface-card:  #FFFFFF;
--border:        #E2E8F0;
--text-primary:  #0F172A;
--text-secondary:#475569;
--text-muted:    #64748B;
```

### KPI card — color del borde superior por semántica

| KPI | Color del borde |
|---|---|
| Niños registrados | `#0E7490` (teal) |
| Visitas del mes | `#1E3FB6` (azul) |
| Riesgo alto | `#F59E0B` (ámbar) |
| Derivaciones pendientes | `#EF4444` (rojo) |

---

## 4. Arquitectura de autenticación

### Flujo

1. `POST /api/v1/auth/login` → ms-anemiaguard → `{ accessToken, refreshToken }`
2. Route Handler Next.js guarda `accessToken` en **httpOnly cookie** (no accesible desde JS)
3. `middleware.ts` intercepta cada request a `(dashboard)/*`:
   - Lee cookie → decode JWT (sin verificar firma — verificación en el backend)
   - Sin token → redirect `/login`
   - Token con rol insuficiente → redirect `/` (dashboard)
   - OK → continúa
4. Server Components llaman directamente a la API enviando el JWT en `Authorization: Bearer`

### Variables de entorno

```env
NEXT_PUBLIC_API_URL=http://localhost:9090   # Nginx gateway
JWT_COOKIE_NAME=anemiaguard_token
JWT_COOKIE_MAX_AGE=28800                   # 8 horas (igual que el accessToken)
```

---

## 5. Control de acceso por rol

| Ruta | ADMIN | SUPERVISOR | MEDICO |
|---|---|---|---|
| `/` (dashboard) | ✅ | ✅ | — |
| `/usuarios` | ✅ | — | — |
| `/ninos` | ✅ | ✅ | ✅ |
| `/ninos/[id]` | ✅ | ✅ | ✅ |
| `/visitas/[id]/resultado` | ✅ | ✅ | ✅ |
| `/derivaciones` | ✅ ver+atender | ✅ solo ver | ✅ ver+atender |
| `/reportes` | ✅ | ✅ | — |
| `/perfil` | ✅ | ✅ | ✅ |

El sidebar muestra solo los items accesibles al rol activo. Las rutas no accesibles redirigen a `/`.

---

## 6. Diseño del Layout Shell

### Sidebar (64px colapsado / 240px expandido al hover)

- Fondo: `#1E3FB6`
- Logo: círculo cyan 36px con inicial "A"
- Nav items: 44×44px, hover con `rgba(255,255,255,0.15)`, item activo `rgba(255,255,255,0.2)`
- Tooltip al hover cuando está colapsado (nombre de la sección)
- Avatar del usuario en la parte inferior

### Header (56px de alto)

- Fondo: blanco, borde inferior `#E2E8F0`
- Título de la página actual + subtítulo con período
- Selector de rango de fechas (botón derecho)
- Campana de notificaciones con badge rojo para derivaciones pendientes

---

## 7. Páginas y componentes clave

### 7.1 Dashboard (`/`)

**Datos:** `GET /api/v1/reportes/zona` + conteos desde los endpoints existentes

**Componentes:**
- `KpiCard` × 4: niños totales, visitas del mes, riesgo alto, derivaciones pendientes
- `VisitasBarChart`: visitas por semana últimos 3 meses (Recharts BarChart)
- `RiskDonutChart`: distribución bajo/moderado/alto del período (Recharts PieChart)
- `DerivacionesTable`: top 5 derivaciones pendientes más antiguas con link a sección

### 7.2 Gestión de Usuarios (`/usuarios`) — solo ADMIN

**API:** `GET /api/v1/admin/users` · `POST /api/v1/admin/users` · `PUT /api/v1/admin/users/{id}`

**Componentes:**
- Filtros: búsqueda por nombre/email, dropdown de rol, dropdown de estado activo/inactivo
- `DataTable` con columnas: nombre, email, rol (badge de color), estado, último acceso, acciones
- Modal shadcn `Dialog` para crear/editar usuario con formulario React Hook Form + Zod
- Roles disponibles en el form: PROMOTOR, SUPERVISOR, MEDICO, READONLY (ADMIN no se puede crear desde la web)

### 7.3 Consulta de Niños (`/ninos`)

**API:** `GET /api/v1/ninos?search=&zona=&district=` con paginación

**Componentes:**
- Filtros: nombre, zona, promotor, último riesgo IA
- `DataTable` con columnas: nombre, edad en meses, zona, última visita, riesgo IA (badge semáforo), link historial
- Click en fila → `/ninos/[id]` con historial de visitas

### 7.4 Detalle de Niño (`/ninos/[id]`)

**API:** `GET /api/v1/ninos/{id}/historial`

**Layout:** card con datos del niño (nombre, fecha nacimiento, zona, promotor) + timeline de visitas ordenadas por fecha

### 7.5 Resultado IA (`/visitas/[id]/resultado`)

**API:** `GET /api/v1/visitas/{id}/resultado`

**Componentes:**
- 3 tarjetas con borde de color semántico:
  - **Palidez conjuntival**: nivel + barra de score (0-1) + confianza del modelo
  - **Clasificación de riesgo**: nivel + factores determinantes como badges
  - **Derivación**: estado (PENDIENTE/ATENDIDO) + botón "Marcar atendida" para MEDICO/ADMIN
- Sección de justificación clínica (texto del RAG)
- Acordeón con fragmentos NTS-CRED usados (paginados, máx 2 visibles por defecto)

### 7.6 Derivaciones (`/derivaciones`)

**API:** `GET /api/v1/derivaciones?status=PENDIENTE` · `PUT /api/v1/derivaciones/{id}/atender`

**Componentes:**
- Tabs: Pendientes / Atendidas / Todas
- `DataTable`: niño, zona, riesgo, fecha, estado, acciones (ver resultado IA / marcar atendida)
- Filtro por rango de fechas y por zona

### 7.7 Reportes por Zona (`/reportes`)

**API:** `GET /api/v1/reportes/zona?desde=&hasta=&zona=`

**Componentes:**
- Selectores: rango de fechas (desde/hasta), zona (opcional)
- Tabla: zona, total visitas, con clasificación, riesgo alto, % riesgo alto
- `BarChart` comparativo por zona
- Botón exportar CSV (generado en cliente con los datos de la tabla)

### 7.8 Login (`/login`)

**API:** `POST /api/v1/auth/login`

**Diseño:** centrado, logo AnemiaguardV2, formulario email + password, botón azul, manejo de error 401 inline

---

## 8. Convenciones técnicas

### Fetching de datos

```typescript
// Server Component (preferido) — sin exposición del token al cliente
async function NinosPage() {
  const token = cookies().get('anemiaguard_token')?.value
  const ninos = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/v1/ninos`, {
    headers: { Authorization: `Bearer ${token}` },
    next: { revalidate: 60 }  // cache 1 minuto
  })
  return <NinosTable data={await ninos.json()} />
}

// Client Component (formularios, filtros interactivos)
'use client'
const { data } = useSWR('/api/ninos', fetcher)  // fetcher pasa cookie automáticamente
```

### Manejo de errores

- 401 de la API → logout automático (limpiar cookie + redirect a `/login`)
- 403 (rol insuficiente) → toast de error shadcn `Sonner`
- 500 → error boundary de Next.js + pantalla de error genérica

### Validación de formularios

```typescript
// Ejemplo: schema de creación de usuario con Zod
const createUserSchema = z.object({
  email:    z.string().email('Email inválido'),
  password: z.string().min(8, 'Mínimo 8 caracteres'),
  fullName: z.string().min(2),
  roles:    z.array(z.enum(['PROMOTOR','SUPERVISOR','MEDICO','READONLY'])).min(1)
})
```

---

## 9. Integración con backend existente

El panel web consume la API REST de AnemiaguardV2 vía el **Nginx gateway** en `:9090`.

| Endpoint usado | Página |
|---|---|
| `POST /api/v1/auth/login` | Login |
| `GET /api/v1/admin/users` | Usuarios |
| `POST /api/v1/admin/users` | Nuevo usuario |
| `PUT /api/v1/admin/users/{id}` | Editar usuario |
| `POST /api/v1/admin/users/{id}/roles` | Asignar rol |
| `GET /api/v1/ninos` | Niños |
| `GET /api/v1/ninos/{id}/historial` | Detalle niño |
| `GET /api/v1/visitas/{id}/resultado` | Resultado IA |
| `GET /api/v1/derivaciones` | Derivaciones |
| `PUT /api/v1/derivaciones/{id}/atender` | Atender derivación |
| `GET /api/v1/reportes/zona` | Reportes |

**No se necesitan cambios en el backend** — todos los endpoints ya existen.

---

## 10. Despliegue

### Desarrollo local

```bash
cd anemiaguard-web
npm install
npm run dev        # http://localhost:3000
# El backend corre en docker compose en localhost:9090
```

### Producción (Docker)

```dockerfile
FROM node:22-alpine AS builder
WORKDIR /app
COPY . .
RUN npm ci && npm run build

FROM node:22-alpine AS runner
COPY --from=builder /app/.next/standalone ./
EXPOSE 3000
CMD ["node", "server.js"]
```

Se añadirá al `docker-compose.yml` como servicio `anemiaguard-web` en el puerto `3001`, accesible vía Nginx en `/`.

---

*AnemiaguardV2 · Panel Admin Web · Sprint Frontend · 2026-05-31*
