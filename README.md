# AnemiaGuard v2

Sistema de tamizaje de anemia infantil por palidez conjuntival — UPC 2026 / DESCO.

## Stack

| Servicio | Tecnología | Puerto |
|---|---|---|
| `ms-anemiaguard` | Java 21 + Spring Boot 3.3 | 8080 |
| `ms-patient` | Java 21 + Spring Boot 3.3 | 8081 |
| `ia-api` | Python 3.11 + FastAPI | 8000 |
| Nginx gateway | nginx:1.27-alpine | 9090 |
| PostgreSQL | postgres:16 | 5432 |
| Redis | redis:7 | 6379 |
| Grafana | grafana:11 | 3000 |

## Arranque rápido

```bash
# 1. Variables de entorno
cp .env.example .env.local
# Edita .env.local con tus valores (mínimo: JWT_SECRET, IA_INTERNAL_KEY)

# 2. Levantar stack completo (modo mock — sin GPU)
docker compose --env-file .env.local up --build -d

# 3. Verificar servicios
curl http://localhost:9090/health          # Nginx gateway
curl http://localhost:8080/actuator/health # ms-anemiaguard
curl http://localhost:8081/actuator/health # ms-patient
curl http://localhost:8000/ia/health       # ia-api (acceso directo, no vía Nginx)

# 4. Login de prueba
curl -X POST http://localhost:9090/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@test.local","password":"Admin1234!"}'
```

## Modo real (GPU requerida — Qwen2.5-VL-7B)

```bash
docker compose -f docker-compose.yml -f docker-compose.gpu.yml \
  --env-file .env.local up --build -d ia-api
```

Requiere NVIDIA GPU con ≥ 14 GB VRAM y NVIDIA Container Toolkit instalado.

## Estructura

```
anemiaguard-v2/
├── ms-anemiaguard/      # Auth, usuarios, roles, JWT
├── ms-patient/         # Niños, visitas, resultados IA, derivaciones
├── ia-api/             # Análisis de palidez conjuntival (Python + Qwen2.5-VL)
├── infra/              # nginx, prometheus, loki, promtail
├── grafana/            # Dashboards y datasources
├── docs/               # Planes de implementación y specs
├── docker-compose.yml
└── docker-compose.gpu.yml
```

## Documentación técnica

- `docs/superpowers/specs/` — Diseño técnico por sprint
- `docs/superpowers/plans/` — Planes de implementación
- `ia-api/README.md` — Requisitos GPU y modos de operación
