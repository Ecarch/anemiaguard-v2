# Guía de instalación y arranque — AnemiaGuard v2

Cubre todo lo necesario para levantar el stack completo desde cero: backend, IA, web, mobile y observabilidad.

---

## Tabla de contenidos

1. [Prerequisitos](#1-prerequisitos)
2. [Clonar el repositorio](#2-clonar-el-repositorio)
3. [Crear el archivo .env.local](#3-crear-el-archivo-envlocal)
4. [Levantar el stack Docker](#4-levantar-el-stack-docker)
5. [Cargar datos de prueba](#5-cargar-datos-de-prueba)
6. [Verificar todos los servicios](#6-verificar-todos-los-servicios)
7. [Levantar el web (Next.js)](#7-levantar-el-web-nextjs)
8. [Levantar la app móvil (Flutter)](#8-levantar-la-app-móvil-flutter)
9. [Referencia de URLs y puertos](#9-referencia-de-urls-y-puertos)
10. [Comandos de operación](#10-comandos-de-operación)
11. [Modo GPU real (opcional)](#11-modo-gpu-real-opcional)
12. [Solución de problemas](#12-solución-de-problemas)

---

## 1. Prerequisitos

Instala estas herramientas antes de continuar:

| Herramienta | Versión mínima | Verificar |
|-------------|----------------|-----------|
| Docker Desktop | 4.x | `docker --version` |
| Docker Compose | v2 (incluido en Docker Desktop) | `docker compose version` |
| Java JDK | 17 | `java -version` |
| Flutter SDK | 3.x | `flutter --version` |
| Node.js | 20 | `node --version` |
| Python | 3.11 | `python --version` |
| Git | 2.39+ | `git --version` |

> **Windows**: Docker Desktop debe estar corriendo antes de cualquier comando `docker`.

---

## 2. Clonar el repositorio

```powershell
git clone https://github.com/Ecarch/anemiaguard-v2.git
Set-Location anemiaguard-v2
```

---

## 3. Crear el archivo `.env.local`

El stack Docker lee variables de entorno desde `.env.local`. Crea el archivo en la raíz del repo con este contenido:

```env
# ─── OBLIGATORIO ─────────────────────────────────────────────────────────────
# Generar con: python -c "import secrets; print(secrets.token_hex(64))"
JWT_SECRET=CAMBIA_ESTO_POR_UN_STRING_ALEATORIO_DE_64_CHARS

# ─── BASE DE DATOS ────────────────────────────────────────────────────────────
DB_USER=postgres
DB_PASS=postgres
JAVA_DB_USER=postgres
JAVA_DB_PASS=postgres
PYTHON_DB_PASS=python_password_dev

# ─── REDIS ────────────────────────────────────────────────────────────────────
REDIS_PASS=redis_secret_dev

# ─── COMUNICACIÓN INTERNA (ms-patient ↔ ia-api) ──────────────────────────────
IA_INTERNAL_KEY=internal_key_dev

# ─── MODO IA: mock = sin GPU, real = requiere GPU NVIDIA ─────────────────────
IA_ANALYZER_MODE=mock

# ─── OBSERVABILIDAD ──────────────────────────────────────────────────────────
GRAFANA_PASS=admin

# ─── PGADMIN (solo con --profile dev) ────────────────────────────────────────
PGADMIN_EMAIL=admin@local.dev
PGADMIN_PASS=admin
```

> **Lo único realmente obligatorio es `JWT_SECRET`.** El resto tiene valores por defecto funcionales para desarrollo local.

Para generar un `JWT_SECRET` seguro:

```powershell
python -c "import secrets; print(secrets.token_hex(64))"
```

---

## 4. Levantar el stack Docker

```powershell
# Construir imágenes y levantar todos los contenedores en background
docker compose --env-file .env.local up --build -d
```

Esto levanta **9 contenedores** en este orden de dependencias:

```
postgres ──┬──► ms-anemiaguard ──┬──► ms-patient ──► nginx (gateway)
redis ─────┘                     └──► ia-api ─────────────┘
                                               │
prometheus ──► grafana ◄── loki
```

Los primeros arranques tardan más porque se compilan las imágenes Java y se descargan las dependencias Python. **Espera ~2-3 minutos** antes de verificar.

Para ver los logs en tiempo real mientras arranca:

```powershell
docker compose logs -f ms-anemiaguard ms-patient ia-api
```

### Con pgAdmin (herramienta visual para la BD)

```powershell
docker compose --env-file .env.local --profile dev up --build -d
```

pgAdmin estará disponible en `http://localhost:5050` con las credenciales de `PGADMIN_EMAIL` y `PGADMIN_PASS`.

---

## 5. Cargar datos de prueba

Una vez que postgres y ms-anemiaguard estén healthy, carga el seed de desarrollo:

```powershell
# Copiar el seed al contenedor y ejecutarlo
docker exec -i anemiaguard-postgres psql -U postgres -d anemiaguard < seed_dev.sql
```

El seed incluye: usuarios de prueba por rol, niños registrados, visitas y resultados de ejemplo.

### Usuarios de prueba incluidos en el seed

| Email | Password | Rol | Nombre completo |
|-------|----------|-----|-----------------|
| `superadmin@test.ag` | `SuperAdmin2024!` | SUPER_ADMIN + ADMIN | Carlos Admin Torres |
| `supervisor@test.ag` | `Admin2024!` | SUPERVISOR | Rosa Condori Apaza |
| `medico@test.ag` | `Medico2024!` | MEDICO | Dr. Juan Ccopa Mamani |
| `promotor@test.ag` | `Promotor2024!` | PROMOTOR | María Quispe Huanca |
| `promotor2@test.ag` | `Promotor2024!` | PROMOTOR (zona Norte) | Pedro Flores Condori |

---

## 6. Verificar todos los servicios

Ejecuta estos comandos para confirmar que todo está up:

```powershell
# Gateway Nginx (punto de entrada único para la API)
curl http://localhost:9090/health

# ms-anemiaguard — Auth & usuarios
curl http://localhost:8080/actuator/health

# ms-patient — Datos clínicos
curl http://localhost:8081/actuator/health

# ia-api — Análisis IA (acceso directo, no expuesto vía Nginx)
curl http://localhost:8000/ia/health

# Ver estado de todos los contenedores de una vez
docker compose ps
```

Todos deben responder con `"status":"UP"` o `"status":"OK"`.

### Login de prueba (verificar JWT)

```powershell
curl -X POST http://localhost:9090/api/v1/auth/login `
  -H "Content-Type: application/json" `
  -d '{"email":"superadmin@test.ag","password":"SuperAdmin2024!"}'
```

Debe devolver un JSON con `accessToken`.

---

## 7. Levantar el web (Next.js)

El frontend web **no corre dentro de Docker** en desarrollo — se levanta localmente para hot-reload:

```powershell
Set-Location frontend/anemiaguard-web

# Primera vez: instalar dependencias
npm install

# Crear variables de entorno para el web
# (si quieres apuntar a otro backend, cambia la URL)
echo "NEXT_PUBLIC_API_URL=http://localhost:9090" > .env.local

# Levantar en modo desarrollo
npm run dev
```

El web estará disponible en **`http://localhost:3000`**.

> Por defecto ya apunta a `http://localhost:9090` aunque no crees el `.env.local`. El archivo es necesario solo si cambias la URL del API.

---

## 8. Levantar la app móvil (Flutter)

La app Flutter se conecta al Nginx gateway en el puerto 9090.

```powershell
Set-Location frontend/anemiaguard_mobile

# Primera vez: descargar dependencias
flutter pub get

# Ver emuladores/dispositivos disponibles
flutter devices

# Correr en el emulador Android (10.0.2.2 = localhost del host desde el emulador)
flutter run

# Correr en un dispositivo físico Android conectado por USB
# (asegúrate de tener USB debugging activado)
flutter run -d <device-id>
```

> **Android emulador**: el código ya usa `10.0.2.2:9090` que es cómo el emulador Android accede al `localhost` del PC. No necesitas cambiar nada.
>
> **Dispositivo físico**: cambia `_kBaseUrl` en `lib/core/network/api_client.dart` a la IP de tu máquina en la red local, ej: `http://192.168.1.X:9090/api/v1`.

### Correr los tests Flutter

```powershell
flutter test --reporter expanded
```

---

## 9. Referencia de URLs y puertos

| Servicio | URL local | Descripción |
|----------|-----------|-------------|
| **API Gateway** | `http://localhost:9090` | Punto de entrada único para frontend y mobile |
| `ms-anemiaguard` | `http://localhost:8080` | Auth, usuarios, roles, JWT |
| `ms-patient` | `http://localhost:8081` | Niños, visitas, resultados IA, derivaciones |
| `ia-api` | `http://localhost:8000` | Análisis de palidez conjuntival |
| **Web (Next.js)** | `http://localhost:3000` | Dashboard web (corre fuera de Docker) |
| **Grafana** | `http://localhost:3000` | Dashboards de métricas y logs (user: `admin`) |
| **Prometheus** | `http://localhost:9091` | Métricas raw de los servicios |
| **Loki** | `http://localhost:3100` | Agregador de logs (consultar desde Grafana) |
| **pgAdmin** | `http://localhost:5050` | GUI para PostgreSQL (`--profile dev`) |
| **PostgreSQL** | `localhost:5432` | BD directa (conectar con DBeaver/pgAdmin) |
| **Redis** | `localhost:6379` | Cache y rate-limiting |

> **Conflicto de puertos**: Grafana y Next.js dev usan el mismo puerto 3000. Levanta uno a la vez, o cambia el puerto de Next.js con `npm run dev -- -p 3001`.

### Rutas del API Gateway (Nginx → servicios)

| Ruta | Se enruta a |
|------|-------------|
| `POST /api/v1/auth/login` | ms-anemiaguard |
| `GET/POST /api/v1/users` | ms-anemiaguard |
| `GET/POST /api/v1/admin/**` | ms-anemiaguard |
| `GET/POST /api/v1/ninos` | ms-patient |
| `GET/POST /api/v1/visitas` | ms-patient |
| `GET/POST /api/v1/derivaciones` | ms-patient |
| `GET /api/v1/reportes` | ms-patient |
| `/ia/**` | **bloqueado** (uso interno únicamente) |

---

## 10. Comandos de operación

### Detener todo

```powershell
# Detener contenedores (conserva los volúmenes de datos)
docker compose down

# Detener Y borrar todos los datos (BD, uploads, Grafana)
docker compose down -v
```

### Ver logs

```powershell
# Logs de un servicio específico
docker compose logs -f ms-anemiaguard
docker compose logs -f ms-patient
docker compose logs -f ia-api

# Últimas 100 líneas de todos los servicios
docker compose logs --tail=100
```

### Reiniciar un servicio sin bajar todo

```powershell
docker compose restart ms-patient
```

### Reconstruir solo una imagen después de cambios en el código

```powershell
docker compose up --build -d ms-anemiaguard
```

### Conectarse a la BD directamente

```powershell
docker exec -it anemiaguard-postgres psql -U postgres -d anemiaguard
```

### Ver estado de todos los contenedores

```powershell
docker compose ps
```

---

## 11. Modo GPU real (opcional)

Por defecto `IA_ANALYZER_MODE=mock` — el análisis devuelve resultados simulados sin necesidad de GPU.

Para usar el modelo real **Qwen2.5-VL-7B** se requiere:
- NVIDIA GPU con ≥ 14 GB VRAM
- NVIDIA Container Toolkit instalado

```powershell
# Editar .env.local: cambiar IA_ANALYZER_MODE=real

# Levantar con el override GPU
docker compose -f docker-compose.yml -f docker-compose.gpu.yml `
  --env-file .env.local up --build -d ia-api
```

---

## 12. Solución de problemas

### Los contenedores Java tardan en estar healthy

Normal — Spring Boot + Flyway migrations toman ~60 segundos en el primer arranque. Usa `docker compose ps` para ver el estado y `docker compose logs ms-anemiaguard` para ver si hay errores.

### `ms-patient` no arranca y dice que depende de `ia-api`

`ms-patient` espera que `ia-api` esté healthy antes de arrancar. Si `ia-api` falla, revisa sus logs:

```powershell
docker compose logs ia-api
```

### Puerto 3000 ya está en uso

Grafana usa el 3000. Si también quieres correr Next.js dev:

```powershell
npm run dev -- -p 3001
```

### Flutter no conecta al backend

Verifica que el emulador Android esté corriendo y que Docker tenga el puerto 9090 expuesto:

```powershell
docker compose ps nginx
# Debe mostrar 0.0.0.0:9090->80/tcp
```

### Flyway falla en las migraciones

Si la BD tiene un estado inconsistente (ej: se interrumpió una migración anterior):

```powershell
# Borrar todo y empezar de cero (⚠ elimina todos los datos)
docker compose down -v
docker compose --env-file .env.local up --build -d
docker exec -i anemiaguard-postgres psql -U postgres -d anemiaguard < seed_dev.sql
```

### Regenerar los archivos `.g.dart` de Drift (si hay errores en Flutter)

```powershell
Set-Location frontend/anemiaguard_mobile
dart run build_runner build --delete-conflicting-outputs
```
