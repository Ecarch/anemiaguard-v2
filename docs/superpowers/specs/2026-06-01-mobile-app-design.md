# AnemiaguardV2 — App Mobile

> **Fecha:** 2026-06-01
> **Alcance:** App móvil para roles PROMOTOR y MEDICO
> **Stack:** Flutter · Riverpod · Drift (SQLite) · Dio
> **Referencia de diseño:** Misma paleta que `anemiaguard-web`

---

## 1. Decisiones de arquitectura

| Decisión | Elección | Razón |
|---|---|---|
| Roles | Un solo app, vistas por rol | Mismo APK, código compartido |
| Navegación | Bottom Navigation Bar (4 tabs PROMOTOR, 3 tabs MEDICO) | Acceso con el pulgar, estándar Material 3 |
| Offline | Online-first + offline fallback | Promotores trabajan con internet pero pueden perder señal |
| Cámara | Nativa con guía visual SVG (óvalo + esquinas) | Simple, funciona en gama media |
| Estado | Riverpod (AsyncNotifier) | Type-safe, testeable, sin boilerplate |
| DB local | Drift (SQLite) + `syncUuid` para idempotencia | 20 años de prueba en campo |
| HTTP | Dio + interceptor JWT + retry | Token refresh automático |

---

## 2. Estructura del proyecto

```
anemiaguard_mobile/
├── lib/
│   ├── core/
│   │   ├── theme/        ← tokens de color, tipografía
│   │   ├── network/      ← Dio client + interceptor JWT
│   │   ├── storage/      ← Drift database + DAOs
│   │   ├── auth/         ← JWT flutter_secure_storage
│   │   └── connectivity/ ← detecta online/offline, encola sync
│   ├── features/
│   │   ├── auth/         ← login, register, forgot password
│   │   ├── children/     ← empadronar, listar, historial (PROMOTOR)
│   │   ├── visits/       ← registrar visita, completar, batch sync
│   │   ├── camera/       ← captura conjuntiva con guía visual
│   │   ├── referrals/    ← derivaciones pendientes (MEDICO)
│   │   └── sync/         ← panel de sync, estado de cola
│   └── shared/
│       ├── widgets/      ← componentes reutilizables
│       ├── models/       ← DTOs (Freezed + json_serializable)
│       └── utils/        ← formatters, validators, extensions
├── pubspec.yaml
└── test/
```

---

## 3. Paleta de colores (idéntica a la web)

```dart
// lib/core/theme/app_colors.dart
class AppColors {
  static const primary        = Color(0xFF1E3FB6);
  static const primaryLight   = Color(0xFFEEF3FE);
  static const accent         = Color(0xFF16B8E8);
  static const clinical       = Color(0xFF0E7490);
  static const clinicalLight  = Color(0xFFECFEFF);

  static const riskLow        = Color(0xFF10B981);
  static const riskLowBg      = Color(0xFFF0FDF4);
  static const riskModerate   = Color(0xFFF59E0B);
  static const riskModerateBg = Color(0xFFFFFBEB);
  static const riskHigh       = Color(0xFFEF4444);
  static const riskHighBg     = Color(0xFFFFF1F2);

  static const surfacePage    = Color(0xFFF8FAFC);
  static const surfaceCard    = Color(0xFFFFFFFF);
  static const border         = Color(0xFFF1F5F9);
  static const textPrimary    = Color(0xFF0F172A);
  static const textSecondary  = Color(0xFF475569);
  static const textMuted      = Color(0xFF94A3B8);
}
```

---

## 4. Flujo online / offline

```
Online:   Acción → Dio → API Nginx :9090 → UI actualiza
Offline:  Acción → Drift (SQLite + syncUuid) → "Guardado offline"
Reconexión: ConnectivityProvider detecta → SyncService.push() → POST /api/v1/visitas/sync
```

---

## 5. Pantallas por rol

### PROMOTOR — 4 tabs

| Tab | Pantalla | Descripción |
|---|---|---|
| Inicio | `HomeScreen` | KPIs + lista pendientes (scrollable) + FAB "Nueva visita" flotante |
| Niños | `ChildrenScreen` | Lista con avatar por riesgo + búsqueda + botón agregar |
| Visita | `NewVisitScreen` | Seleccionar niño → formulario → captura imagen |
| Sync | `SyncScreen` | Cola offline, estado, botón sincronizar |

### MEDICO — 3 tabs

| Tab | Pantalla | Descripción |
|---|---|---|
| Inicio | `MedicoHomeScreen` | KPIs + derivaciones urgentes ordenadas por días |
| Derivaciones | `ReferralsScreen` | Lista con tabs Pendientes/Atendidas |
| Perfil | `ProfileScreen` | Info del usuario |

### Auth (ambos roles)

- `LoginScreen` — logo + formulario email/password
- `RegisterScreen` — paso 1/3 (nombre, fecha, sexo, zona, consentimiento)
- `VerifyEmailScreen` — 6 inputs OTP
- `ForgotPasswordScreen`

---

## 6. Diseños de pantallas clave

### 6.1 Home PROMOTOR

**Layout (de arriba hacia abajo, todos fijos excepto la lista):**
- `StatusBar` 34px
- `AppBar` 60px — "Buenos días" + nombre + campana (badge rojo) a la DERECHA
- `KpiGrid` 100px — 2 tarjetas: "Niños a cargo" (teal) + "Sin sincronizar" (rojo)
- `SectionLabel` 30px — "PENDIENTES HOY · N"
- `ListView` flex:1 — scrollable, items agrupados en card único con divisores
- `BottomNav` 72px

**FAB "Nueva visita":**
- `position: absolute`, bottom 14px, right 16px, `z-index` alto
- Tamaño: pill pequeño `padding: 8px 12px`
- Color: `#1E3FB6`, icono `+` 13px, texto 11px 700
- Superpuesto encima de la lista

**Item de pendiente:**
```
[Avatar 38×38 coloreado] | Nombre (12px 700 ellipsis) + Zona (10px) | Badge riesgo
```
Avatares: rojo=Alto, ámbar=Moderado, verde=Bajo, gris=Sin análisis

### 6.2 Pantalla Cámara

**Fondo:** `#000` puro (no azul oscuro)

**Top bar:**
- Botón cerrar: círculo `rgba(255,255,255,.15)` + icono `×` blanco
- Título centrado: "Conjuntiva ocular"
- Botón flash derecho: círculo similar

**Viewfinder (SVG):**
```svg
<!-- Esquinas 90° perfectas con stroke-linecap="square" -->
<path d="M18 50 L18 18 L50 18" stroke="white" stroke-width="2.5" stroke-linecap="square"/>
<!-- Óvalo proporciones reales de ojo (rx:66, ry:41 → ratio 1.6:1) -->
<ellipse cx="111" cy="91" rx="66" ry="41" stroke="#16B8E8" stroke-width="2"/>
<!-- Línea de escaneo central -->
<line x1="52" y1="91" x2="170" y2="91" stroke="#16B8E8" stroke-dasharray="5 4" opacity=".45"/>
```

**Botón shutter:**
```
Anillo exterior: rgba(255,255,255,.4) 3px border
Interior: círculo blanco sólido
Tamaño: 72×72px perfectamente circular
```

**Controles inferior:**
- Galería | Shutter | Flip cámara — separados con `gap: 56px`

### 6.3 Empadronar Niño (Paso 1/3)

**Stepper visual:**
- 3 dots + 2 líneas de conexión
- Activo: `#1E3FB6`, Completado: `#0E7490`, Pendiente: `#F1F5F9`

**Campos Paso 1:**
- Nombre(s), Apellidos, Fecha nacimiento + selector Sexo (M/F chips), Zona
- Checkbox consentimiento con fondo verde

---

## 7. Dependencias Flutter (pubspec.yaml)

```yaml
dependencies:
  flutter_riverpod: ^2.5.1
  drift: ^2.18.0
  sqlite3_flutter_libs: ^0.5.24
  dio: ^5.4.3
  flutter_secure_storage: ^9.2.2
  connectivity_plus: ^6.0.3
  freezed_annotation: ^2.4.1
  json_annotation: ^4.9.0
  camera: ^0.11.0
  image: ^4.2.0
  go_router: ^14.2.0
  intl: ^0.19.0

dev_dependencies:
  build_runner: ^2.4.11
  drift_dev: ^2.18.0
  freezed: ^2.5.2
  json_serializable: ^6.8.0
  flutter_test:
    sdk: flutter
  mocktail: ^1.0.4
```

---

## 8. Integración con backend

El app consume la API REST de AnemiaguardV2 vía Nginx `:9090`.

| Endpoint | Feature |
|---|---|
| `POST /api/v1/auth/login` | Login |
| `POST /api/v1/auth/register` | Registro (ms-auth) |
| `POST /api/v1/auth/verify-email` | OTP (ms-auth) |
| `GET /api/v1/ninos` | Lista niños |
| `POST /api/v1/ninos` | Empadronar |
| `POST /api/v1/visitas` | Nueva visita |
| `PUT /api/v1/visitas/{id}/completar` | Completar visita |
| `POST /api/v1/visitas/{id}/imagen` | Subir imagen (multipart) |
| `POST /api/v1/visitas/sync` | Batch sync offline |
| `GET /api/v1/derivaciones?status=PENDIENTE` | Derivaciones médico |
| `PUT /api/v1/derivaciones/{id}/atender` | Atender derivación |

---

## 9. Offline — flujo de sync

```dart
// SyncService — se dispara al recuperar conectividad
class SyncService {
  Future<SyncResult> push() async {
    final pending = await db.visitDao.findUnsyncedVisits();
    return apiClient.post('/api/v1/visitas/sync', {
      'items': pending.map((v) => v.toSyncItem()).toList(),
    });
  }
}
```

- `syncUuid` generado en cliente (UUIDv4) — garantiza idempotencia en el backend
- Drift tabla `local_visits` con campo `isSynced: bool`
- `ConnectivityPlus` observable → dispara `SyncService.push()` automáticamente

---

*AnemiaguardV2 · App Mobile · 2026-06-01 · DESCO — UPC 2026*
