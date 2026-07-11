# CI/CD en GitHub Actions — AnemiaGuard v2

Guía completa para configurar pipelines automáticos de tests, cobertura y Docker en GitHub.

---

## Tabla de contenidos

1. [Prerequisitos](#1-prerequisitos)
2. [Estructura de archivos](#2-estructura-de-archivos)
3. [CI Java backends](#3-ci-java-backends)
4. [CI Flutter mobile](#4-ci-flutter-mobile)
5. [CI Next.js web](#5-ci-nextjs-web)
6. [CI FastAPI ia-api](#6-ci-fastapi-ia-api)
7. [Docker → GHCR](#7-docker--ghcr)
8. [Secrets en GitHub](#8-secrets-en-github)
9. [Branch Protection](#9-branch-protection)
10. [Commit, push y verificar](#10-commit-push-y-verificar)

---

## 1. Prerequisitos

- [ ] Java 17 instalado localmente
- [ ] Flutter ≥ 3.0 instalado (SDK en PATH)
- [ ] Node.js ≥ 20 instalado
- [ ] Python ≥ 3.11 instalado
- [x] Repo `Ecarch/anemiaguard-v2` creado en GitHub ✓
- [x] Todos los commits pusheados a `main` ✓

> **Sin secretos para CI básico.** Testcontainers levanta Postgres automáticamente en `ubuntu-latest`. El `GITHUB_TOKEN` para GHCR lo provee GitHub sin configuración extra.

---

## 2. Estructura de archivos

Crea el directorio `.github/workflows/` en la raíz del monorepo:

```powershell
New-Item -ItemType Directory -Force "X:\JAVA 2026\anemiaguard-v2\.github\workflows"
```

Al final tendrás estos 5 archivos:

| Archivo | Qué hace | Se activa cuando cambia |
|---------|----------|------------------------|
| `ci-java.yml` | Build + tests Java (Testcontainers + JaCoCo) | `ms-anemiaguard/` o `ms-patient/` |
| `ci-flutter.yml` | 41 tests Flutter + analyzer | `frontend/anemiaguard_mobile/` |
| `ci-web.yml` | Build Next.js 15 | `frontend/anemiaguard-web/` |
| `ci-ia.yml` | Pytest FastAPI | `ia-api/` |
| `docker-publish.yml` | Build + push images a GHCR | Push a `main` (Java + ia-api) |

---

## 3. CI Java backends

Corre en paralelo para `ms-anemiaguard` y `ms-patient`. Testcontainers levanta Postgres automáticamente; no necesitas configurar ningún servicio extra.

**`.github/workflows/ci-java.yml`**

```yaml
name: CI — Java Backends

on:
  push:
    branches: [ main ]
    paths:
      - 'ms-anemiaguard/**'
      - 'ms-patient/**'
  pull_request:
    paths:
      - 'ms-anemiaguard/**'
      - 'ms-patient/**'

jobs:
  ms-anemiaguard:
    name: ms-anemiaguard
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up Java 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: temurin
          cache: maven

      - name: Build & Test
        run: cd ms-anemiaguard && mvn clean verify -B
        # -B = batch mode (sin colores ANSI, mejor para logs de CI)
        # Testcontainers usa Docker del runner — sin config extra
        # mvn verify corre: unit tests + IT tests + JaCoCo report

      - name: Upload JaCoCo report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: jacoco-ms-anemiaguard
          path: ms-anemiaguard/target/site/jacoco/

  ms-patient:
    name: ms-patient
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up Java 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: temurin
          cache: maven

      - name: Build & Test
        run: cd ms-patient && mvn clean verify -B

      - name: Upload JaCoCo report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: jacoco-ms-patient
          path: ms-patient/target/site/jacoco/
```

> El reporte JaCoCo se descarga desde **Actions → tu run → Artifacts** en GitHub.

---

## 4. CI Flutter mobile

Corre los 41 tests y el analyzer de Dart. Si alguno falla, el PR no se puede mergear (con Branch Protection activo).

**`.github/workflows/ci-flutter.yml`**

```yaml
name: CI — Flutter Mobile

on:
  push:
    branches: [ main ]
    paths: [ 'frontend/anemiaguard_mobile/**' ]
  pull_request:
    paths: [ 'frontend/anemiaguard_mobile/**' ]

jobs:
  test:
    name: Flutter Tests & Analyze
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up Flutter
        uses: subosito/flutter-action@v2
        with:
          flutter-version: '3.x'
          channel: stable
          cache: true

      - name: Get dependencies
        working-directory: frontend/anemiaguard_mobile
        run: flutter pub get

      - name: Analyze
        working-directory: frontend/anemiaguard_mobile
        run: flutter analyze --fatal-infos

      - name: Run tests
        working-directory: frontend/anemiaguard_mobile
        run: flutter test --reporter expanded
```

---

## 5. CI Next.js web

Instala dependencias con `npm ci` (reproducible, usa el lock file) y hace el build de producción.

**`.github/workflows/ci-web.yml`**

```yaml
name: CI — Next.js Web

on:
  push:
    branches: [ main ]
    paths: [ 'frontend/anemiaguard-web/**' ]
  pull_request:
    paths: [ 'frontend/anemiaguard-web/**' ]

jobs:
  build:
    name: Next.js Build
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up Node.js 20
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: npm
          cache-dependency-path: frontend/anemiaguard-web/package-lock.json

      - name: Install dependencies
        working-directory: frontend/anemiaguard-web
        run: npm ci

      - name: Build
        working-directory: frontend/anemiaguard-web
        run: npm run build
        env:
          NEXT_TELEMETRY_DISABLED: 1
          # Si el build necesita variables en tiempo de compilación:
          # NEXT_PUBLIC_API_URL: ${{ secrets.NEXT_PUBLIC_API_URL }}
```

---

## 6. CI FastAPI ia-api

Corre los tests de pytest contra el módulo de inferencia IA.

**`.github/workflows/ci-ia.yml`**

```yaml
name: CI — FastAPI ia-api

on:
  push:
    branches: [ main ]
    paths: [ 'ia-api/**' ]
  pull_request:
    paths: [ 'ia-api/**' ]

jobs:
  test:
    name: pytest
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up Python 3.11
        uses: actions/setup-python@v5
        with:
          python-version: '3.11'
          cache: pip
          cache-dependency-path: ia-api/requirements.txt

      - name: Install dependencies
        working-directory: ia-api
        run: pip install -r requirements.txt

      - name: Run tests
        working-directory: ia-api
        run: pytest tests/ -v --tb=short
        env:
          PYTHONPATH: .
```

---

## 7. Docker → GHCR

Construye y publica las imágenes en `ghcr.io/ecarch/` con cada push a `main`. El `GITHUB_TOKEN` lo provee GitHub automáticamente — sin secrets manuales.

**`.github/workflows/docker-publish.yml`**

```yaml
name: Docker — Publish to GHCR

on:
  push:
    branches: [ main ]
    paths:
      - 'ms-anemiaguard/**'
      - 'ms-patient/**'
      - 'ia-api/**'

permissions:
  contents: read
  packages: write   # necesario para push a ghcr.io

jobs:
  publish:
    runs-on: ubuntu-latest
    strategy:
      matrix:
        include:
          - service: ms-anemiaguard
            context: ./ms-anemiaguard
          - service: ms-patient
            context: ./ms-patient
          - service: ia-api
            context: ./ia-api

    steps:
      - uses: actions/checkout@v4

      - name: Log in to GHCR
        uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}

      - name: Build & push ${{ matrix.service }}
        uses: docker/build-push-action@v5
        with:
          context: ${{ matrix.context }}
          push: true
          tags: |
            ghcr.io/ecarch/${{ matrix.service }}:latest
            ghcr.io/ecarch/${{ matrix.service }}:${{ github.sha }}
```

Las imágenes quedan disponibles en `https://github.com/Ecarch?tab=packages`.

---

## 8. Secrets en GitHub

Para CI básico **no necesitas configurar ninguno**. Estos son los que necesitarás si agregas deployment:

**Ruta:** Settings → Secrets and variables → Actions → **New repository secret**

| Secret | Descripción | Cuándo lo necesitas |
|--------|-------------|---------------------|
| `JWT_SECRET` | String aleatorio ≥ 64 chars | Deploy a staging/producción |
| `POSTGRES_PASSWORD` | Password de la BD de producción | Deploy a servidor |
| `POSTGRES_URL` | JDBC URL completa de producción | Deploy a servidor |
| `NEXT_PUBLIC_API_URL` | URL del API gateway para build Next.js | Si el build necesita la URL |

---

## 9. Branch Protection

Configura esto **después** de que los primeros workflows hayan corrido exitosamente, para que GitHub reconozca los status checks.

1. Ir a **Settings → Branches → Add branch protection rule**
2. Branch name pattern: `main`
3. Activar **Require status checks to pass before merging**
4. Buscar y agregar los checks: `ms-anemiaguard`, `ms-patient`, `Flutter Tests & Analyze`, `Next.js Build`, `pytest`
5. Activar **Require branches to be up to date before merging**
6. (Opcional) Activar **Require a pull request before merging** si quieres peer review
7. Click **Create**

> Los checks solo aparecen en el buscador después de haber corrido al menos una vez. Si no los ves, haz el paso 10 primero y vuelve aquí.

---

## 10. Commit, push y verificar

```powershell
Set-Location "X:\JAVA 2026\anemiaguard-v2"

# Agregar todos los workflows
git add .github/

# Verificar qué se va a comitear
git status

# Comitear
git commit -m "ci: add GitHub Actions workflows for all services"

# Push
git push
```

### Dónde ver los resultados

| Qué quieres ver | URL |
|-----------------|-----|
| Todos los runs | `github.com/Ecarch/anemiaguard-v2/actions` |
| Reporte JaCoCo | Actions → Run → Artifacts → *jacoco-ms-\** |
| Docker images | `github.com/Ecarch?tab=packages` |
| Status en PRs | Sección "Checks" de cada Pull Request |

---

*AnemiaGuard v2 · Ecarch · 2026*
