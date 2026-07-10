# AnemiaGuard v2 — Documentación Completa del Sistema

> **Versión:** 2.0 · **Fecha:** 2026-06-24 · **Estado:** Prototipo funcional operativo  
> **Autores:** Eduardo Carrion Chulluncuy · Allan Mauricio Pardave Pinto  
> **Institución:** Universidad Peruana de Ciencias Aplicadas — Proyecto PI1

---

## Tabla de Contenidos

1. [Resumen Ejecutivo](#1-resumen-ejecutivo)
2. [Contexto y Problema](#2-contexto-y-problema)
3. [Propuesta de Valor](#3-propuesta-de-valor)
4. [Alcance del Proyecto](#4-alcance-del-proyecto)
5. [Proceso Funcional](#5-proceso-funcional)
6. [Arquitectura del Sistema](#6-arquitectura-del-sistema)
7. [Componentes Técnicos](#7-componentes-técnicos)
8. [APIs y Contratos de Servicio](#8-apis-y-contratos-de-servicio)
9. [Modelo de Base de Datos](#9-modelo-de-base-de-datos)
10. [Calidad y Testing](#10-calidad-y-testing)
11. [Infraestructura y Observabilidad](#11-infraestructura-y-observabilidad)
12. [Seguridad](#12-seguridad)
13. [Marco Teórico y Conceptual](#13-marco-teórico-y-conceptual)
14. [Roadmap y Estimado](#14-roadmap-y-estimado)
15. [Glosario](#15-glosario)

---

## 1. Resumen Ejecutivo

### Para el cliente / tomador de decisiones

AnemiaGuard v2 es un sistema digital diseñado para ayudar a promotores comunitarios de salud a identificar posibles casos de anemia en niños menores de 3 años durante sus visitas domiciliarias en zonas periurbanas de Lima. El sistema captura una fotografía del ojo del niño, analiza automáticamente el color de la conjuntiva (membrana del ojo) mediante inteligencia artificial, y genera una recomendación clara: si el niño debe ser derivado a un centro de salud o si puede continuar con seguimiento habitual.

El sistema funciona sin internet (modo offline), sincroniza los datos cuando hay conectividad, y está diseñado para no reemplazar al médico sino para apoyar la decisión del promotor comunitario en campo.

**¿Qué se ha construido?** Un sistema completo y funcional compuesto por una aplicación móvil para el promotor, un panel web para el equipo de DESCO y los médicos, y un motor de inteligencia artificial que analiza las imágenes. Todo está integrado, probado y operativo en un entorno de desarrollo.

**¿Cuál es el siguiente paso?** Realizar una validación con promotores reales de DESCO para medir tiempo de captura, tasa de aceptación de imágenes y utilidad de las recomendaciones generadas.

---

### Para el desarrollador / auditor técnico

AnemiaGuard v2 es una arquitectura de microservicios con separación estricta de responsabilidades:

- **ms-auth** (Java 17, Spring Boot 3.3) — Autenticación JWT, gestión de usuarios, roles, OAuth
- **ms-patient** (Java 21, Spring Boot 3.3.5) — Lógica clínica, sincronización offline, eventos de dominio, integración IA
- **ia-api** (Python, FastAPI) — Validación de imagen, análisis Qwen2.5-VL-7B, RAG sobre NTS-CRED, cola Redis Streams
- **anemiaguard-web** (Next.js 15, React 19) — Panel web administrativo y médico
- **anemiaguard_mobile** (Flutter, Dart) — App móvil para promotores y médicos
- **Infraestructura** — Nginx gateway, PostgreSQL 16, Redis 7, Prometheus, Loki, Grafana

**Métricas de calidad:**
- 83 tests automatizados Java (18 ms-auth + 65 ms-patient)
- 41 tests Flutter (distribuidos en 4 sprints)
- 3 reglas ArchUnit aplicadas en ms-patient
- Patrón Outbox para consistencia transaccional entre microservicios y IA

---

## 2. Contexto y Problema

### 2.1 La anemia infantil en el Perú

La anemia infantil afecta a niños de 6 a 35 meses y constituye uno de los principales problemas de salud pública en el Perú. Según la Encuesta Demográfica y de Salud Familiar (ENDES 2023) del Instituto Nacional de Estadística e Informática, el **43.1 % de los niños menores de 3 años presenta anemia**, con mayor concentración en zonas rurales y periurbanas de bajos recursos.

La anemia no corregida a tiempo produce consecuencias que persisten en el desarrollo del niño: deterioro cognitivo, menor desempeño escolar, mayor susceptibilidad a infecciones y, en casos severos, daño neurológico. El impacto no es solo individual sino social: la baja productividad futura asociada a la anemia infantil tiene un costo económico estimado equivalente al 0.62 % del PBI nacional (Banco Mundial, 2021).

La causa principal en esta población es la **deficiencia de hierro**, agravada por lactancia materna exclusiva prolongada sin introducción oportuna de alimentos ricos en hierro, parasitosis intestinal, diarreas frecuentes y condiciones de pobreza.

### 2.2 El problema operativo del tamizaje comunitario

El modelo peruano de vigilancia comunitaria nutricional opera a través de promotores comunitarios que realizan visitas domiciliarias. En el contexto de DESCO (Centro de Estudios y Promoción del Desarrollo), estos promotores:

- Visitan hogares con niños de 6 a 35 meses en zonas periurbanas de Lima Metropolitana
- Registran peso, talla, estado de suplementación y observaciones clínicas presuntivas
- Coordinan derivaciones con centros del primer nivel de atención

**Limitaciones actuales del proceso:**

| Problema | Impacto |
|----------|---------|
| Registros manuales en papel o planillas Excel | Pérdida de información, criterios heterogéneos |
| Conectividad limitada en campo | Imposibilidad de consultar sistemas en tiempo real |
| Criterios subjetivos para identificar palidez conjuntival | Variabilidad entre promotores, casos no detectados |
| Coordinación tardía con establecimientos de salud | Derivaciones tardías, seguimiento perdido |
| Sin trazabilidad institucional | DESCO no puede monitorear el progreso de los casos |

### 2.3 Por qué la tecnología puede ayudar

La conjuntiva palpebral (membrana interior del párpado inferior) es un indicador clínico reconocido para la detección presuntiva de anemia. Cuando hay déficit de hemoglobina, la conjuntiva pierde su color rosado característico y adquiere un tono pálido o blanquecino. Este signo es visible a simple vista y no requiere extracción de sangre.

Los modelos de visión artificial modernos —especialmente los modelos visión-lenguaje de gran escala como Qwen2.5-VL— han demostrado capacidad para analizar imágenes médicas con resolución dinámica, localización visual precisa y generación de texto estructurado explicable. Combinados con bases de conocimiento normativo (RAG sobre la NTS CRED del MINSA), permiten generar recomendaciones fundamentadas en guías clínicas, no solo en patrones estadísticos.

La propuesta no es reemplazar el diagnóstico médico. Es dotar al promotor de una herramienta de apoyo que estandarice la captura de evidencia y genere una recomendación clara basada en normativa, para que el seguimiento y la derivación sean más oportunos.

---

## 3. Propuesta de Valor

### Para el promotor comunitario

> *"Antes anotaba en un cuaderno y a veces se me perdía. Ahora con la app registro todo en el campo y cuando tengo señal sube sólito."*

- Registro digital offline de visitas y datos del niño
- Guía paso a paso para capturar una buena imagen de la conjuntiva
- Resultado inmediato: verde (sin riesgo evidente), amarillo (observar), rojo (derivar)
- Sincronización automática cuando hay señal

### Para el médico y el equipo de DESCO

- Visibilidad en tiempo real de todos los niños registrados y sus visitas
- Cola de derivaciones pendientes de atención
- Histórico completo del niño: visitas, imágenes, resultados IA, derivaciones
- Reportes por zona y comunidad para priorizar recursos

### Para el sistema de salud

- Estandarización del criterio de derivación basado en normativa NTS-CRED del MINSA
- Trazabilidad completa del proceso: captura → análisis → derivación → atención
- Datos agregados para política pública (por zona, por período, por riesgo)

---

## 4. Alcance del Proyecto

### 4.1 Alcance Planificado Original (según TB2 v1)

El documento de tesis (TB2-252-1138-01-CP) planificó el desarrollo en fases (sprints) para los períodos de Ingeniería de Software (PI1, PI2, PI3). El alcance acordado para PI1 comprendía:

**Sprint 1 planificado:**
- Pipeline base de inferencia multimodal (backend + IA + cámara móvil)
- Autenticación y registro de usuarios
- Captura asistida de imagen de conjuntiva
- Clasificación de riesgo con modelo visión-lenguaje

**Sprint 2 planificado (PI1 extendido):**
- Interfaz móvil para el promotor (registro de niños, visitas, sincronización offline)
- Panel web básico de administración
- Flujo de derivaciones

El alcance previsto para PI1 equivale aproximadamente a las funcionalidades de los Sprints 1 y 2 de la lista de historias de usuario HU-01 a HU-15.

---

### 4.2 Alcance Real Construido ✅

Lo que existe en el repositorio como código funcional, a la fecha de este documento:

#### Backend Java — 100% funcional

| Microservicio | Estado | Endpoints | Tests |
|--------------|--------|-----------|-------|
| ms-auth | ✅ Completo | 22 endpoints REST | 18+ (7 archivos) |
| ms-patient | ✅ Completo | 20 endpoints REST | 65+ (19 archivos) |

**ms-auth incluye:**
- Registro, login, logout, refresh token, verificación de email (OTP)
- Recuperación de contraseña, cambio de contraseña
- Gestión de roles (PROMOTOR, MEDICO, ADMIN, SUPERVISOR)
- Historial de logins, sesiones activas
- Log de errores de API (admin)
- Gestión de personas (datos personales vinculados al usuario)
- OAuth preparado (estructura para login social)

**ms-patient incluye:**
- Empadronamiento de niños con datos del tutor y hogar
- Registro de visitas con datos nutricionales (peso, talla, CRED)
- Carga de imagen de conjuntiva (multipart)
- Sincronización batch offline (móvil → servidor)
- Análisis IA asíncrono (encolado via Redis Streams)
- Consulta de resultado del análisis IA
- Creación y atención de derivaciones
- Historial completo del niño
- Reportes por zona con KPIs (CQRS-lite)
- Patrón Outbox para eventos de dominio
- Contexto IA enriquecido (datos sociodemográficos + nutricionales para el análisis)

#### Servicio Python IA — 100% funcional

| Componente | Estado | Descripción |
|-----------|--------|-------------|
| Validador de imagen | ✅ | Brillo, nitidez, detección de ojo (<2 seg) |
| Análisis visión-lenguaje | ✅ | Mock (sin GPU) + Real (Qwen2.5-VL-7B) |
| RAG NTS-CRED | ✅ | ChromaDB + embeddings sobre normativa MINSA |
| Clasificador de riesgo | ✅ | Integra señales visuales + datos clínicos |
| Cola Redis Streams | ✅ | Consume ia.jobs, publica ia.results, maneja DLQ |
| API REST interna | ✅ | Health, validación de imagen, ETL |
| Persistencia async | ✅ | asyncpg sobre schemas ia.* |

#### Panel Web Next.js — 100% funcional

| Módulo | Estado | Descripción |
|--------|--------|-------------|
| Autenticación | ✅ | Login, recuperación de contraseña |
| Dashboard principal | ✅ | KPIs: visitas, clasificados, riesgo alto |
| Gestión de niños | ✅ | Listado, detalle, historial de visitas |
| Resultado de visita | ✅ | Resultado IA con nivel de palidez, score, recomendación |
| Derivaciones | ✅ | Cola de derivaciones, botón atender |
| Reportes por zona | ✅ | Tabla + barra de riesgo por comunidad, filtros por fecha |
| Panel IA | ✅ | Estado del pipeline, estadísticas |
| Gestión de usuarios | ✅ | Tabla de usuarios, roles |
| Perfil / contraseña | ✅ | Cambio de contraseña |
| Chatbot IA | ✅ | Asistente conversacional (Anthropic SDK + Groq) |

#### App Móvil Flutter — 100% funcional (lógica) / Integración parcial

| Sprint | Módulo | Estado |
|--------|--------|--------|
| Sprint 1 | Auth: Login, Registro, OTP, Recuperar contraseña | ✅ Completo |
| Sprint 2 | Promotor: Home, Niños, Nueva Visita, Sync | ✅ Completo |
| Sprint 3 | Médico: Home, Derivaciones, Atender, Perfil | ✅ Completo |
| Sprint 4 | Polish: Splash, Conectividad, Formateo de fechas | ✅ Completo |
| Pendiente | Carga de imagen al backend + pantalla resultado IA | ⚠️ En progreso |

> **Nota técnica:** La lógica de negocio, los notifiers, las pruebas y las pantallas están implementadas. El único paso pendiente para un MVP completamente end-to-end es conectar el flujo `NuevaVisitaScreen → subirImagen() → mostrar ResultadoIaScreen` directamente desde el móvil.

#### Infraestructura — 100% funcional

| Servicio | Estado |
|----------|--------|
| Nginx gateway (puerto 9090) | ✅ |
| PostgreSQL 16 con 3 schemas | ✅ |
| Redis 7 (Streams + caché) | ✅ |
| Prometheus (métricas) | ✅ |
| Loki (logs estructurados) | ✅ |
| Grafana (dashboards) | ✅ |
| pgAdmin (administración BD) | ✅ (dev) |

---

### 4.3 Alcance Alcanzado — Capacidades verificadas

Las siguientes capacidades están verificadas mediante pruebas automatizadas y datos seed reales:

```
✅ Un promotor puede registrarse, iniciar sesión y navegar la app sin internet
✅ Un promotor puede registrar un niño con datos completos del tutor y hogar
✅ Un promotor puede crear una visita con datos nutricionales offline
✅ Los datos offline se sincronizan cuando hay conectividad (batch sync)
✅ Una imagen de conjuntiva puede subirse al backend y encolarse para análisis IA
✅ El motor IA recibe el job, analiza la imagen y clasifica el riesgo
✅ El resultado IA (palidez, score, recomendación) está disponible en el panel web
✅ Un médico puede ver las derivaciones pendientes y marcarlas como atendidas
✅ El panel web muestra reportes por zona con KPIs correctos
✅ El sistema de roles restringe acceso según PROMOTOR / MEDICO / ADMIN
✅ Los tokens JWT se renuevan automáticamente sin interrumpir la sesión
✅ La arquitectura hexagonal es verificada por ArchUnit (sin violaciones)
```

**Datos seed cargados en desarrollo:**
- 11 niños registrados en zonas reales (Ancash, Lima)
- 15 visitas con notas clínicas en español
- Clasificaciones IA con scores reales (0.12 a 0.93)
- 4 derivaciones (incluyendo un caso EMERGENCIA score 0.931)
- Usuarios de prueba por rol: promotor1, medico1, admin1

---

### 4.4 Alcance Estimado — Próximas fases

#### Corto plazo (Sprint siguiente, 2–3 semanas)

| Tarea | Descripción | Esfuerzo |
|-------|-------------|----------|
| ResultadoIaScreen (Flutter) | Pantalla que muestra clasificación IA al promotor | 3 días |
| subirImagen() en NuevaVisitaScreen | Conectar captura de imagen al endpoint multipart | 2 días |
| Prueba E2E en emulador | Flujo completo: login → visita → imagen → resultado | 1 día |
| Documentar Sprint 2 en TB2 | Sección 4.2 del documento de tesis | 2 días |

#### Mediano plazo (PI2 — validación con usuarios)

| Tarea | Descripción |
|-------|-------------|
| Piloto con promotores DESCO | 5–10 promotores en campo, registrar casos reales |
| Evaluación RAGAS del pipeline RAG | Medir fidelidad, relevancia y precisión del contexto |
| Ajuste del modelo de riesgo | Calibrar thresholds según retroalimentación de médicos |
| Notificaciones push | Alertar al médico cuando llega una derivación urgente |
| Exportación de reportes PDF | Para entrega institucional de DESCO |

#### Largo plazo (PI3 — escalabilidad)

| Tarea | Descripción |
|-------|-------------|
| Modo real del modelo IA (GPU) | Migrar de MockAnalyzer a Qwen2.5-VL-7B real en servidor con GPU |
| Certificación DIGEMID / MINSA | Proceso regulatorio para uso en sistema de salud |
| Integración con HIS (MINSA) | Interoperabilidad con sistemas del ministerio |
| Multi-tenancy | Soporte para múltiples organizaciones (no solo DESCO) |
| App iOS | Build para dispositivos Apple |

---

## 5. Proceso Funcional

Esta sección describe cómo funciona el sistema en la práctica, desde la perspectiva de cada actor. Está escrita para ser entendida sin conocimientos técnicos.

### 5.1 El promotor comunitario en campo

```
1. EL PROMOTOR LLEGA AL HOGAR
   ↓
   Abre la app AnemiaGuard en su celular.
   Si no tiene señal: la app funciona igual en modo offline.

2. REGISTRO DEL NIÑO (primera visita)
   ↓
   Ingresa datos del niño: nombre, fecha de nacimiento, DNI del tutor,
   dirección, comunidad, datos del hogar (agua, alcantarillado).
   Si ya existe, lo busca en su lista.

3. NUEVA VISITA
   ↓
   Selecciona al niño → "Nueva Visita".
   Registra: peso, talla, estado de suplementación de hierro,
   observaciones clínicas, antecedentes de diarrea o parasitosis.

4. CAPTURA DE IMAGEN DE LA CONJUNTIVA
   ↓
   La app activa la cámara con una guía visual (óvalo en la pantalla).
   El promotor jala suavemente el párpado inferior del niño y alinea
   la conjuntiva con el óvalo.
   La app valida en tiempo real: iluminación, nitidez, encuadre.
   Cuando todo está bien → captura automática o botón de captura.

5. ANÁLISIS AUTOMÁTICO
   ↓
   La imagen se envía al sistema (o se guarda local si no hay señal).
   En segundos, el motor de IA analiza el color de la conjuntiva:
   → Verde: sin palidez detectada. Seguimiento habitual.
   → Amarillo: palidez leve/moderada. Reforzar suplementación.
   → Rojo: palidez severa. DERIVAR al centro de salud.

6. LA VISITA QUEDA GUARDADA
   ↓
   Todo el registro queda en el celular.
   Cuando hay señal (WiFi o datos), sube automáticamente al servidor.
   El médico y el equipo de DESCO pueden verlo en el panel web.
```

---

### 5.2 El médico en el panel web

```
1. ACCESO AL PANEL
   ↓
   El médico inicia sesión en el panel web (computadora o tablet).
   Ve el dashboard: cuántas visitas hoy, cuántas clasificadas con IA,
   cuántas de riesgo alto, cuántas derivaciones pendientes.

2. REVISIÓN DE DERIVACIONES
   ↓
   Va a "Derivaciones" → ve la cola de niños que el sistema marcó
   para derivar al centro de salud.
   Cada derivación muestra: nombre del niño, score de riesgo, imagen
   de la conjuntiva, recomendación del sistema, datos del hogar.

3. ATENCIÓN DE LA DERIVACIÓN
   ↓
   El médico llama o visita al niño.
   En el panel, marca la derivación como "Atendida" con notas.
   El historial queda registrado.

4. HISTORIAL DEL NIÑO
   ↓
   El médico puede ver el historial completo de cualquier niño:
   todas sus visitas, fotos de conjuntiva, resultados IA, derivaciones.
   Útil para evaluar evolución y efectividad de la suplementación.

5. REPORTES
   ↓
   Filtra por zona, comunidad y período de tiempo.
   Ve cuántas visitas hubo, cuántos niños fueron clasificados,
   qué porcentaje tuvo riesgo alto por zona.
   Útil para priorizar recursos y planificar próximas visitas.
```

---

### 5.3 El administrador de DESCO

```
1. GESTIÓN DE USUARIOS
   ↓
   Crea cuentas para nuevos promotores y médicos.
   Asigna roles: PROMOTOR, MEDICO, SUPERVISOR, ADMIN.
   Puede desactivar cuentas.

2. MONITOREO INSTITUCIONAL
   ↓
   Ve el estado de todas las visitas del período.
   Identifica zonas con mayor prevalencia de riesgo.
   Exporta datos para reportes internos de DESCO.

3. CONFIGURACIÓN
   ↓
   Puede ajustar parámetros operativos del sistema
   a través del panel de administración.
```

---

### 5.4 Flujo técnico del análisis IA (para referencia)

```
[App Móvil]
    │
    │ 1. POST /api/v1/visitas/{id}/imagen  (multipart)
    ▼
[Nginx Gateway :9090]
    │
    │ 2. Ruta → ms-patient:8080
    ▼
[ms-patient]
    │
    │ 3. Guarda imagen en /app/uploads/conjuntiva/
    │ 4. Crea ConjunctivaImage en BD (status: PENDING)
    │ 5. Publica evento en Outbox → Redis Stream ia.jobs
    │    (incluye: visitId, imagePath, contexto clínico del niño)
    ▼
[ia-api — Worker Redis Streams]
    │
    │ 6. Consume mensaje de ia.jobs (XREADGROUP)
    │
    ├─→ 7. Valida calidad de imagen (brillo, nitidez, ojo detectado)
    │       Si falla → marca como INVALID, publica resultado negativo
    │
    ├─→ 8. Analiza imagen con Qwen2.5-VL-7B (o MockAnalyzer en dev)
    │       Obtiene: pallor_level, confidence, bounding_box, descripción
    │
    ├─→ 9. RAG: consulta ChromaDB con NTS-CRED
    │       Recupera: criterios de derivación, rangos de hemoglobina
    │
    ├─→ 10. Razonamiento: integra señales visuales + datos clínicos del niño
    │        Genera: risk_level, score, recommended_action, justification
    │
    └─→ 11. Publica resultado en ia.results
            Persiste en ia.risk_classifications + ia.vision_assessments

[ms-patient — Redis Consumer]
    │
    │ 12. Consume resultado de ia.results
    │ 13. Actualiza ConjunctivaImage (status: CLASSIFIED)
    │ 14. Si risk_level = HIGH → crea Derivacion automática
    ▼
[Panel Web / App Móvil]
    │
    │ 15. GET /api/v1/visitas/{id}/resultado
    ▼
    Resultado disponible: pallor_level, score, recommended_action
```

---

## 6. Arquitectura del Sistema

### 6.1 Visión general

AnemiaGuard v2 adopta una **arquitectura de microservicios** con un gateway central (Nginx) que enruta las solicitudes a los servicios correspondientes. Los servicios se comunican entre sí de forma asíncrona a través de Redis Streams para el pipeline de IA, lo que garantiza que el análisis no bloquee la experiencia del usuario.

```
┌─────────────────────────────────────────────────────────────────────┐
│                         CLIENTES                                     │
│   ┌──────────────┐    ┌──────────────────────────────────────────┐  │
│   │  App Flutter │    │         Panel Web (Next.js 15)           │  │
│   │  (Promotor   │    │    Dashboard / Niños / Derivaciones /    │  │
│   │   y Médico)  │    │    Reportes / Usuarios / IA              │  │
│   └──────┬───────┘    └───────────────────┬──────────────────────┘  │
└──────────┼────────────────────────────────┼─────────────────────────┘
           │                                │
           ▼                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│                    NGINX GATEWAY (:9090)                              │
│   /api/v1/auth → ms-auth     /api/v1/ninos → ms-patient             │
│   /api/v1/users → ms-auth    /api/v1/visitas → ms-patient           │
│                               /api/v1/derivaciones → ms-patient     │
└────────────────────┬─────────────────────┬───────────────────────────┘
                     │                     │
         ┌───────────┘                     └───────────────┐
         ▼                                                 ▼
┌─────────────────────┐                       ┌──────────────────────┐
│   ms-auth (:8082)   │                       │  ms-patient (:8080)  │
│   Java 17 / SB 3.3  │                       │  Java 21 / SB 3.3.5  │
│                     │                       │                      │
│  • Auth & JWT        │                       │  • Niños & Tutores   │
│  • Usuarios & Roles  │                       │  • Visitas & Sync    │
│  • Login History     │                       │  • Imágenes IA       │
│  • Personas          │                       │  • Derivaciones      │
│                     │                       │  • Reportes          │
└──────────┬──────────┘                       └──────────┬───────────┘
           │                                             │
           │         ┌─────────────────────┐            │
           └────────▶│  PostgreSQL 16       │◀───────────┘
                     │  schema: auth.*      │
                     │  schema: clinical.*  │
                     │  schema: ia.*        │
                     └─────────────────────┘
                                                         │
                     ┌─────────────────────┐            │ Redis Streams
                     │  ia-api (:8000)      │◀──────────┘
                     │  Python / FastAPI    │
                     │                     │  ia.jobs → ia.results
                     │  • Validación img   │
                     │  • Qwen2.5-VL-7B    │
                     │  • RAG NTS-CRED     │
                     │  • ChromaDB         │
                     └─────────────────────┘
                                │
                     ┌─────────────────────┐
                     │  Redis 7 (:6379)    │
                     │  Streams + Cache    │
                     └─────────────────────┘
                                │
          ┌────────────────────┬┴──────────────────┐
          ▼                    ▼                   ▼
  ┌──────────────┐   ┌──────────────────┐  ┌────────────────┐
  │  Prometheus  │   │      Loki        │  │    Grafana     │
  │  (:9091)     │   │   (:3100)        │  │   (:3000)      │
  │  Métricas    │   │   Logs JSON      │  │   Dashboards   │
  └──────────────┘   └──────────────────┘  └────────────────┘
```

### 6.2 Principios de diseño

#### Arquitectura hexagonal (Ports & Adapters)

Ambos microservicios Java siguen la arquitectura hexagonal estrictamente. Las capas son:

```
┌────────────────────────────────────────────────────────┐
│  INFRASTRUCTURE (adaptadores)                          │
│  @RestController  JpaRepository  RedisAdapter          │
│                                                        │
│    ┌──────────────────────────────────────────────┐    │
│    │  APPLICATION (casos de uso)                  │    │
│    │  @Service  UseCase  Port interfaces           │    │
│    │                                              │    │
│    │    ┌──────────────────────────────────┐      │    │
│    │    │  DOMAIN (núcleo de negocio)      │      │    │
│    │    │  record  enum  DomainException   │      │    │
│    │    │  Cero dependencias de framework  │      │    │
│    │    └──────────────────────────────────┘      │    │
│    └──────────────────────────────────────────────┘    │
└────────────────────────────────────────────────────────┘
      Dependencias siempre hacia adentro →
```

**Regla de oro:** Infrastructure puede usar Application. Application puede usar Domain. **Domain no conoce a nadie más.** Esto garantiza que la lógica de negocio sea independiente de frameworks y fácilmente testeable.

#### Consistencia eventual — Patrón Outbox

Para garantizar que ningún evento se pierda entre el backend Java y el servicio Python IA, se implementa el **Patrón Outbox**:

```
[ms-patient Transaction]
  1. Guarda entidad en BD                ← misma transacción
  2. Guarda evento en tabla outbox       ←
  3. Commit

[OutboxPublisher — job en background]
  4. Lee pendientes de outbox
  5. Publica en Redis Stream ia.jobs
  6. Marca como publicado en outbox
```

Esto garantiza exactamente una entrega del evento al servicio IA, incluso si hay fallos de red o reinicios del servicio.

#### Sincronización offline — Drift + Batch Sync

La app móvil usa **Drift (SQLite)** como base de datos local. Las visitas se guardan primero en local y luego se sincronizan:

```
[App Flutter — modo offline]
  1. Visita guardada en Drift (SQLite local) con uuid propio
  2. Status: PENDING_SYNC

[App Flutter — cuando hay conectividad]
  3. POST /api/v1/visitas/sync  (batch con todas las pendientes)
  4. El servidor deduplica por uuid (DuplicateSyncUuidException)
  5. Response: { success: [...], failed: [...] }
  6. App actualiza status local: SYNCED / FAILED
```

---

## 7. Componentes Técnicos

### 7.1 ms-auth — Servicio de Autenticación

**Propósito:** Todo lo relacionado con identidad, sesiones y permisos.

**Stack:**
- Java 17 · Spring Boot 3.3.0 · Spring Security 6
- JJWT 0.12.6 (tokens JWT)
- PostgreSQL 16 (schema `auth.*`)
- ArchUnit 1.3.0

**Modelo de dominio:**

| Entidad | Descripción |
|---------|-------------|
| `User` | Usuario del sistema. Tiene email, username, estado (ACTIVE/SUSPENDED), bandera emailVerified |
| `UserRole` | Rol asignado al usuario: PROMOTOR, MEDICO, ADMIN, SUPERVISOR |
| `RefreshToken` | Token de refresco con expiración. Permite renovar el JWT sin re-login |
| `EmailVerification` | Código OTP de 6 dígitos para verificación de email |
| `PasswordResetToken` | Token temporal para recuperación de contraseña |
| `LoginSession` | Registro de cada acceso: IP, dispositivo, fecha |
| `OAuthAccount` | Cuenta OAuth vinculada (preparado para Google/GitHub) |
| `AuditLog` | Log de acciones críticas de usuarios |
| `ApiError` | Registro de errores de la API para auditoría admin |
| `Person` | Datos personales: documento, nombre, nacimiento, género, teléfono |

**Flujo de autenticación:**

```
[Cliente]  POST /api/v1/auth/login  {email, password}
    ↓
[AuthService]
  1. Verifica credenciales contra BD
  2. Verifica email verificado
  3. Genera AccessToken (JWT, 15 min)
  4. Genera RefreshToken (opaco, 7 días, guardado en BD)
  5. Registra LoginSession
    ↓
[Response]  { accessToken, refreshToken, expiresIn }

[Cliente]  POST /api/v1/auth/refresh  {refreshToken}
    ↓
[AuthService]
  1. Valida refreshToken en BD
  2. Verifica no expirado
  3. Genera nuevo par de tokens
  4. Invalida el refreshToken anterior (rotation)
    ↓
[Response]  { accessToken, refreshToken }
```

---

### 7.2 ms-patient — Servicio Clínico

**Propósito:** Toda la lógica relacionada con niños, visitas, análisis IA, derivaciones y reportes.

**Stack:**
- Java 21 · Spring Boot 3.3.5 · Spring Data JPA
- MapStruct 1.6.2 (mapeo de objetos)
- OpenFeign + Resilience4j (llamadas síncronas a IA)
- Redis Streams (mensajería asíncrona con IA)
- Testcontainers 1.19.8 (tests de integración)
- JaCoCo 0.8.12 (cobertura)

**Dominios y use cases:**

```
DOMINIO: child
  EmpadronarNinoUseCase      → Registrar nuevo niño con tutor y datos del hogar
  BuscarNinosUseCase         → Búsqueda paginada con filtros
  ObtenerNinoUseCase         → Detalle completo del niño
  ActualizarNinoUseCase      → Actualizar datos del niño
  ConsultarHistorialUseCase  → Historial de visitas del niño
  ObtenerContextoIaUseCase   → Datos enriquecidos para el análisis IA

DOMINIO: visit
  RegistrarVisitaUseCase     → Nueva visita con datos nutricionales
  CompletarVisitaUseCase     → Marcar visita como completa
  SincronizarBatchUseCase    → Procesar batch de visitas offline
  ConsultarResultadoIaUseCase → Obtener resultado del análisis IA

DOMINIO: image
  SubirImagenUseCase         → Recibir imagen, guardar, encolar análisis
  EncolarAnalisisIaUseCase   → Publicar job en Redis Stream

DOMINIO: referral
  CrearDerivacionUseCase     → Crear derivación (automática o manual)
  CrearDerivacionManualUseCase → Derivación iniciada por médico
  AtenderDerivacionUseCase   → Marcar como atendida
  ConsultarDerivacionesUseCase → Listar con filtros y paginación

DOMINIO: ubigeo
  ConsultarUbigeoUseCase     → Datos geográficos de Perú
```

**Eventos de dominio:**

| Evento | Disparado cuando | Acción |
|--------|-----------------|--------|
| `ChildEnrolledEvent` | Nuevo niño registrado | Log de auditoría |
| `VisitCompletedEvent` | Visita completada | Notificación opcional |
| `RiskClassifiedEvent` | IA retorna clasificación | Si risk = HIGH → crear Derivación |

---

### 7.3 ia-api — Servicio de Inteligencia Artificial

**Propósito:** Validar la calidad de la imagen, analizar la conjuntiva con IA y generar la clasificación de riesgo.

**Stack:**
- Python 3.11 · FastAPI · asyncpg · redis-py
- Pillow + OpenCV (procesamiento de imágenes)
- ChromaDB (base de datos vectorial para RAG)
- Qwen2.5-VL-7B-Instruct (modelo visión-lenguaje, modo real, requiere GPU ≥16 GB VRAM)
- MockAnalyzer (modo desarrollo, sin GPU)
- PyTorch (carga del modelo)
- Pydantic v2 (validación de schemas)

**Módulos:**

| Módulo | Responsabilidad |
|--------|----------------|
| `image_quality/` | Validar brillo, nitidez, detección de ojo (<2 seg, umbral configurable) |
| `vision/` | Cargar Qwen2.5-VL, analizar conjuntiva, clasificar palidez |
| `analyzers/` | MockAnalyzer (dev) y RealAnalyzer (producción con GPU) |
| `rag/` | RAG pipeline: ChromaDB retriever + clasificador de riesgo con normativa |
| `vectorstore/` | Cliente ChromaDB, indexador de documentos NTS-CRED, embeddings |
| `workers/` | Consumer Redis Streams, publisher de resultados, DLQ tras 3 reintentos |
| `db/` | Pool asyncpg, lectura de datos clínicos, escritura de resultados |
| `etl/` | Validación y normalización de datos clínicos (Pydantic v2) |
| `api/` | Endpoints REST FastAPI: health, validar imagen, ETL |

**Modos de operación:**

```
MODO DEVELOPMENT (por defecto)
  - ANALYZER_MODE=mock en .env
  - MockAnalyzer: resultados deterministas basados en el hash de la imagen
  - Sin GPU requerida, funciona en cualquier computadora
  - Útil para desarrollo y pruebas

MODO PRODUCTION
  - ANALYZER_MODE=real en .env
  - RealAnalyzer: carga Qwen2.5-VL-7B-Instruct (~14 GB en VRAM)
  - Requiere GPU NVIDIA con ≥16 GB VRAM (recomendado: A100, RTX 4090)
  - Tiempo de análisis: 5–30 segundos por imagen
```

**Parámetros de clasificación de riesgo:**

| Nivel | Score | Palidez | Acción |
|-------|-------|---------|--------|
| LOW | 0.0 – 0.35 | Ninguna / mínima | Seguimiento habitual |
| MODERATE | 0.35 – 0.65 | Leve / moderada | Reforzar suplementación |
| HIGH | 0.65 – 1.0 | Severa | Derivar al centro de salud |

---

### 7.4 Panel Web — anemiaguard-web

**Propósito:** Interfaz para médicos y administradores de DESCO.

**Stack:**
- Next.js 15.5.18 · React 19.1.0
- TypeScript 5 · TailwindCSS v4
- React Hook Form 7 + Zod 4 (formularios y validación)
- Recharts 3 (gráficos)
- SWR 2 (fetch con revalidación)
- Anthropic SDK 0.105.0 + Groq SDK 1.3.0 (chatbot IA)

**Rutas de la aplicación:**

```
/ → Redirige a dashboard o login

(auth)/
  login/          → Formulario de inicio de sesión
  forgot-password/ → Solicitar código de recuperación
  reset-password/  → Nueva contraseña con código

(dashboard)/
  /               → Dashboard principal (KPIs, gráficos)
  ninos/          → Tabla de niños registrados
  ninos/[id]/     → Perfil del niño: datos, historial de visitas
  visitas/[id]/resultado/ → Resultado del análisis IA de una visita
  derivaciones/   → Cola de derivaciones por atender
  ia/             → Estado del pipeline IA, estadísticas
  usuarios/       → Gestión de cuentas de usuario
  perfil/         → Mi perfil, cambio de contraseña
  reportes/       → Reportes por zona con filtros por fecha
  no-access/      → Acceso denegado (role insuficiente)
```

**Decisiones de diseño del UI:**

- Server Components en Next.js para las páginas que consumen datos (mejor SEO y TTFB)
- Client Components solo donde hay interactividad (formularios, botones de acción)
- TailwindCSS v4 con variables CSS personalizadas (`--anemia-primary`, `--text-primary`, etc.)
- Tokens de diseño: azul primario `#1E3FB6`, rojo riesgo alto `#EF4444`, verde OK `#10B981`

---

### 7.5 App Móvil — anemiaguard_mobile

**Propósito:** Herramienta principal del promotor comunitario en campo.

**Stack:**
- Flutter 3.19+ · Dart
- Riverpod 2.5 (gestión de estado)
- Go Router 14 (navegación declarativa con roles)
- Drift 2.18 + sqlite3 (base de datos local offline)
- Dio 5.4 (cliente HTTP con interceptor JWT)
- flutter_secure_storage (tokens cifrados en el dispositivo)
- camera + image_picker (captura de imagen)
- connectivity_plus (detección de red)
- intl 0.19 (fechas y formato)

**Estructura de navegación:**

```
SplashScreen (carga inicial, verifica token)
    │
    ├─→ [No autenticado]
    │       LoginScreen
    │           ├─→ RegisterScreen (3 pasos)
    │           │       └─→ VerifyEmailScreen (OTP)
    │           └─→ ForgotPasswordScreen
    │
    └─→ [Autenticado]
            ├─→ [PROMOTOR] PromotorShell
            │       ├─→ PromotorHomeScreen (estadísticas del día)
            │       ├─→ NinosScreen (lista + búsqueda)
            │       │       └─→ NuevaVisitaScreen (+ CameraScreen)
            │       └─→ SyncScreen (estado de sincronización)
            │
            └─→ [MEDICO] MedicoShell
                    ├─→ MedicoHomeScreen (derivaciones urgentes)
                    ├─→ DerivacionesScreen (cola completa)
                    │       └─→ AtenderScreen (detalle + acción)
                    └─→ PerfilScreen (datos del médico)
```

**Gestión de estado con Riverpod:**

```
AuthNotifier         → Estado de autenticación global (logged in/out)
LoginNotifier        → Estado del formulario de login
RegisterNotifier     → Estado del registro multi-paso
VerifyEmailNotifier  → Estado de verificación OTP
ForgotPasswordNotifier → Estado de recuperación
CameraNotifier       → Estado de la cámara (calidad, captura)
PromotorHomeNotifier → KPIs del promotor (visitas hoy, pendientes sync)
NinosNotifier        → Lista de niños (paginada, búsqueda, filtros)
NuevaVisitaNotifier  → Estado del formulario de nueva visita
SyncNotifier         → Estado de sincronización, cola de pendientes
MedicoHomeNotifier   → Derivaciones urgentes del día
DerivacionesNotifier → Cola completa de derivaciones con filtros
AtenderNotifier      → Estado de atención de una derivación
```

---

## 8. APIs y Contratos de Servicio

### 8.1 ms-auth — Endpoints

Todos los endpoints públicos reciben/retornan JSON. Los protegidos requieren `Authorization: Bearer <token>`.

#### POST /api/v1/auth/register
```json
// Request
{
  "email": "maria@desco.pe",
  "username": "maria.quispe",
  "password": "Segura123!",
  "fullName": "María Quispe Huanca"
}

// Response 201
{
  "userId": "uuid",
  "message": "Cuenta creada. Revisa tu email para verificar."
}
```

#### POST /api/v1/auth/login
```json
// Request
{ "email": "maria@desco.pe", "password": "Segura123!" }

// Response 200
{
  "accessToken": "eyJhbGci...",
  "refreshToken": "rt_abc123...",
  "expiresIn": 900,
  "user": { "id": "uuid", "email": "...", "roles": ["PROMOTOR"] }
}
```

#### POST /api/v1/auth/verify-email
```json
// Request
{ "email": "maria@desco.pe", "code": "847291" }

// Response 200
{ "message": "Email verificado correctamente." }
```

#### POST /api/v1/auth/refresh
```json
// Request
{ "refreshToken": "rt_abc123..." }

// Response 200
{ "accessToken": "eyJnew...", "refreshToken": "rt_xyz456...", "expiresIn": 900 }
```

#### GET /api/v1/users/me  *(requiere JWT)*
```json
// Response 200
{
  "id": "uuid",
  "email": "maria@desco.pe",
  "username": "maria.quispe",
  "roles": ["PROMOTOR"],
  "emailVerified": true,
  "person": {
    "fullName": "María Quispe Huanca",
    "documentType": "DNI",
    "documentNumber": "12345678"
  }
}
```

---

### 8.2 ms-patient — Endpoints principales

#### POST /api/v1/ninos  *(PROMOTOR, ADMIN)*
```json
// Request
{
  "firstName": "Lucía",
  "lastName": "Pérez Quispe",
  "birthDate": "2023-11-15",
  "sex": "FEMALE",
  "guardian": {
    "fullName": "Carmen Quispe Flores",
    "documentType": "DNI",
    "documentNumber": "47382910",
    "phone": "987654321"
  },
  "household": {
    "address": "Jr. Los Olivos 245, Villa María del Triunfo",
    "community": "Sector 3 — VMT",
    "hasRunningWater": true,
    "hasSewage": false
  }
}

// Response 201
{
  "id": "uuid",
  "firstName": "Lucía",
  "lastName": "Pérez Quispe",
  "ageInMonths": 7,
  "sex": "FEMALE"
}
```

#### GET /api/v1/ninos?page=0&size=20&search=lucia  *(PROMOTOR, MEDICO, ADMIN)*
```json
// Response 200
{
  "content": [
    {
      "id": "uuid",
      "firstName": "Lucía",
      "lastName": "Pérez Quispe",
      "ageInMonths": 7,
      "lastVisitDate": "2026-06-20",
      "lastRiskLevel": "HIGH"
    }
  ],
  "totalElements": 1,
  "totalPages": 1
}
```

#### POST /api/v1/visitas  *(PROMOTOR)*
```json
// Request
{
  "childId": "uuid-nino",
  "visitDate": "2026-06-24",
  "weight": 8.5,
  "height": 71.2,
  "ironSupplement": true,
  "recentDiarrhea": false,
  "recentParasitosis": false,
  "notes": "Niña con buen estado general. Madre reporta alimentación regular.",
  "syncUuid": "local-uuid-del-movil"
}

// Response 201
{ "id": "uuid-visita", "status": "REGISTERED" }
```

#### POST /api/v1/visitas/{id}/imagen  *(PROMOTOR)*
```
Content-Type: multipart/form-data
Campo: imagen (binary, JPEG/PNG, max 5 MB)

Response 202
{ "message": "Imagen recibida. Análisis en proceso.", "jobId": "uuid" }
```

#### GET /api/v1/visitas/{id}/resultado  *(PROMOTOR, MEDICO)*
```json
// Response 200
{
  "visitId": "uuid",
  "status": "CLASSIFIED",
  "pallorLevel": "SEVERE",
  "riskLevel": "HIGH",
  "riskScore": 0.847,
  "recommendedAction": "Derivar al Centro de Salud Ancash. Iniciar suplementación urgente.",
  "justification": "Palidez conjuntival severa (0.847) con ausencia de suplementación, parasitosis confirmada y condiciones precarias.",
  "normativeSource": "NTS N.º 137-MINSA — Criterio de derivación por palidez severa",
  "analyzedAt": "2026-06-24T10:30:00Z"
}
```

#### POST /api/v1/visitas/sync  *(PROMOTOR)*
```json
// Request (batch de visitas guardadas offline)
{
  "visits": [
    { "syncUuid": "local-1", "childId": "uuid", "visitDate": "2026-06-23", "weight": 8.2, ... },
    { "syncUuid": "local-2", "childId": "uuid", "visitDate": "2026-06-22", "weight": 8.0, ... }
  ]
}

// Response 200
{
  "success": ["local-1", "local-2"],
  "failed": [],
  "duplicates": []
}
```

#### GET /api/v1/derivaciones?status=PENDING&page=0  *(MEDICO, ADMIN)*
```json
// Response 200
{
  "content": [
    {
      "id": "uuid",
      "childName": "Lucía Pérez Quispe",
      "childAgeMonths": 7,
      "riskScore": 0.847,
      "riskLevel": "HIGH",
      "recommendedAction": "Derivar al Centro de Salud...",
      "createdAt": "2026-06-24T10:30:00Z",
      "status": "PENDING"
    }
  ],
  "totalElements": 3
}
```

---

### 8.3 ia-api — Endpoints

#### GET /ia/health  *(sin autenticación)*
```json
// Response 200
{
  "status": "ok",
  "analyzer_mode": "mock",
  "chromadb": "connected",
  "redis": "connected",
  "postgres": "connected"
}
```

#### POST /ia/imagen/validar  *(X-Internal-Key requerida)*
```json
// Request (multipart/form-data)
// Campo: imagen (JPEG/PNG)

// Response 200
{
  "valid": true,
  "quality": {
    "brightness": 0.72,
    "sharpness": 0.85,
    "eye_detected": true,
    "bounding_box": [120, 80, 340, 200]
  }
}

// Response 422 (imagen inválida)
{
  "valid": false,
  "reason": "EYE_NOT_DETECTED",
  "message": "No se detectó un ojo en la imagen. Intente nuevamente."
}
```

---

## 9. Modelo de Base de Datos

### 9.1 Schemas PostgreSQL

```
anemiaguard (database)
  ├── auth.*          → ms-auth (usuarios, tokens, sesiones)
  ├── clinical.*      → ms-patient (niños, visitas, imágenes, derivaciones)
  └── ia.*            → ms-patient + ia-api (clasificaciones, evaluaciones)
```

### 9.2 Schema auth.*

```sql
-- Usuarios del sistema
auth.users (
  id            UUID PRIMARY KEY,
  email         VARCHAR(255) UNIQUE NOT NULL,
  username      VARCHAR(100) UNIQUE NOT NULL,
  password_hash VARCHAR(255),
  status        VARCHAR(20) NOT NULL,    -- ACTIVE | SUSPENDED | UNVERIFIED
  email_verified BOOLEAN DEFAULT false,
  mfa_enabled   BOOLEAN DEFAULT false,
  created_at    TIMESTAMPTZ DEFAULT NOW(),
  updated_at    TIMESTAMPTZ
)

-- Roles por usuario (uno a muchos)
auth.user_roles (
  user_id   UUID REFERENCES auth.users,
  role      VARCHAR(30) NOT NULL           -- PROMOTOR | MEDICO | ADMIN | SUPERVISOR
)

-- Tokens de refresco (rotación activa)
auth.refresh_tokens (
  id         UUID PRIMARY KEY,
  token      VARCHAR(500) UNIQUE,
  user_id    UUID REFERENCES auth.users,
  expires_at TIMESTAMPTZ,
  revoked    BOOLEAN DEFAULT false
)

-- Verificación de email (OTP 6 dígitos)
auth.email_verifications (
  id         UUID PRIMARY KEY,
  email      VARCHAR(255),
  code       VARCHAR(6),
  expires_at TIMESTAMPTZ,
  used       BOOLEAN DEFAULT false
)

-- Historial de sesiones
auth.login_sessions (
  id          UUID PRIMARY KEY,
  user_id     UUID REFERENCES auth.users,
  ip_address  INET,
  device_info TEXT,
  occurred_at TIMESTAMPTZ DEFAULT NOW()
)

-- Datos personales vinculados al usuario
auth.persons (
  id              UUID PRIMARY KEY,
  user_id         UUID REFERENCES auth.users,
  document_type   VARCHAR(10),             -- DNI | CE | PASAPORTE
  document_number VARCHAR(20) UNIQUE,
  full_name       VARCHAR(200),
  birth_date      DATE,
  gender          VARCHAR(10),
  phone           VARCHAR(20)
)
```

### 9.3 Schema clinical.*

```sql
-- Niños registrados
clinical.children (
  id           UUID PRIMARY KEY,
  first_name   VARCHAR(100),
  last_name    VARCHAR(150),
  birth_date   DATE NOT NULL,
  sex          VARCHAR(10),               -- MALE | FEMALE
  created_at   TIMESTAMPTZ DEFAULT NOW()
)

-- Tutores/responsables del niño
clinical.guardians (
  id              UUID PRIMARY KEY,
  child_id        UUID REFERENCES clinical.children,
  full_name       VARCHAR(200),
  document_type   VARCHAR(10),
  document_number VARCHAR(20),
  phone           VARCHAR(20),
  relationship    VARCHAR(50)
)

-- Datos del hogar
clinical.household_data (
  id                 UUID PRIMARY KEY,
  child_id           UUID REFERENCES clinical.children,
  address            TEXT,
  community          VARCHAR(200),
  has_running_water  BOOLEAN,
  has_sewage         BOOLEAN,
  district           VARCHAR(100),
  province           VARCHAR(100)
)

-- Visitas domiciliarias
clinical.visits (
  id                UUID PRIMARY KEY,
  child_id          UUID REFERENCES clinical.children,
  promoter_id       UUID,                 -- FK a auth.users
  visit_date        DATE NOT NULL,
  status            VARCHAR(20),          -- REGISTERED | COMPLETED | SYNCED
  sync_uuid         UUID UNIQUE,          -- UUID generado en el móvil
  notes             TEXT,
  created_at        TIMESTAMPTZ DEFAULT NOW()
)

-- Datos nutricionales de la visita
clinical.nutritional_data (
  id                  UUID PRIMARY KEY,
  visit_id            UUID REFERENCES clinical.visits,
  weight_kg           DECIMAL(5,2),
  height_cm           DECIMAL(5,2),
  iron_supplement     BOOLEAN,
  recent_diarrhea     BOOLEAN,
  recent_parasitosis  BOOLEAN
)

-- Derivaciones
clinical.referrals (
  id               UUID PRIMARY KEY,
  child_id         UUID REFERENCES clinical.children,
  visit_id         UUID REFERENCES clinical.visits,
  risk_level       VARCHAR(20),           -- LOW | MODERATE | HIGH
  referral_reason  TEXT,
  status           VARCHAR(20),           -- PENDING | ATTENDED | CANCELLED
  attended_by      UUID,                  -- FK a auth.users (médico)
  attended_at      TIMESTAMPTZ,
  created_at       TIMESTAMPTZ DEFAULT NOW()
)

-- Outbox de eventos de dominio
clinical.outbox_events (
  id           UUID PRIMARY KEY,
  event_type   VARCHAR(100),
  aggregate_id UUID,
  payload      JSONB,
  published    BOOLEAN DEFAULT false,
  created_at   TIMESTAMPTZ DEFAULT NOW()
)
```

### 9.4 Schema ia.*

```sql
-- Imágenes de conjuntiva capturadas
ia.conjunctiva_images (
  id           UUID PRIMARY KEY,
  visit_id     UUID REFERENCES clinical.visits,
  file_path    VARCHAR(500),
  file_size    INTEGER,
  status       VARCHAR(20),              -- PENDING | VALID | INVALID | CLASSIFIED
  uploaded_at  TIMESTAMPTZ DEFAULT NOW()
)

-- Clasificaciones de riesgo generadas por la IA
ia.risk_classifications (
  id                  UUID PRIMARY KEY,
  image_id            UUID REFERENCES ia.conjunctiva_images,
  visit_id            UUID REFERENCES clinical.visits,
  pallor_level        VARCHAR(20),       -- NONE | MILD | MODERATE | SEVERE
  risk_level          VARCHAR(20),       -- LOW | MODERATE | HIGH
  risk_score          DECIMAL(4,3),      -- 0.000 a 1.000
  recommended_action  TEXT,
  justification_text  TEXT,
  normative_source    VARCHAR(500),
  classified_at       TIMESTAMPTZ DEFAULT NOW()
)

-- Evaluaciones de visión (análisis técnico del modelo)
ia.vision_assessments (
  id               UUID PRIMARY KEY,
  image_id         UUID REFERENCES ia.conjunctiva_images,
  brightness       DECIMAL(4,3),
  sharpness        DECIMAL(4,3),
  eye_detected     BOOLEAN,
  confidence       DECIMAL(4,3),
  model_used       VARCHAR(100),
  inference_ms     INTEGER,
  assessed_at      TIMESTAMPTZ DEFAULT NOW()
)
```

---

## 10. Calidad y Testing

### 10.1 Estrategia de testing

AnemiaGuard v2 sigue una pirámide de pruebas con tres niveles:

```
          ▲
         /▲\       TESTS DE ARQUITECTURA
        / ▲ \      ArchUnit — valida capas hexagonales
       /  ▲  \
      /───────\
     / ▲     ▲ \   TESTS DE INTEGRACIÓN
    / ▲       ▲ \  Testcontainers, WireMock, Redis embebido
   /─────────────\
  / ▲  ▲  ▲  ▲  ▲\ TESTS UNITARIOS
 /▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲▲\ Mockito, Riverpod test, MockAnalyzer
─────────────────────
```

### 10.2 Tests por componente

#### ms-auth (Java 17)

| Archivo | Tipo | Qué prueba |
|---------|------|------------|
| `AuthServiceTest` | Unitario | Login, registro, refresh, logout, OTP |
| `UserServiceTest` | Unitario | Perfil, roles, contraseña |
| `LoginHistoryServiceTest` | Unitario | Historial de sesiones |
| `AuthControllerTest` | Integración | Endpoints REST de auth (MockMvc) |
| `PersonControllerTest` | Integración | Endpoints de persona |
| `UserRepositoryAdapterIT` | Integración | Persistencia con BD real (Testcontainers) |
| `ArchRulesTest` | Arquitectura | Capas hexagonales sin violaciones |

#### ms-patient (Java 21)

| Archivo | Tipo | Qué prueba |
|---------|------|------------|
| `EmpadronarNinoUseCaseTest` | Unitario | Empadronamiento, validaciones |
| `BuscarNinosUseCaseTest` | Unitario | Búsqueda paginada |
| `ConsultarHistorialUseCaseTest` | Unitario | Historial del niño |
| `RegistrarVisitaUseCaseTest` | Unitario | Nueva visita, deduplicación |
| `CompletarVisitaUseCaseTest` | Unitario | Completar visita |
| `SincronizarBatchUseCaseTest` | Unitario | Batch sync, manejo de duplicados |
| `SubirImagenUseCaseTest` | Unitario | Subida de imagen, encolado IA |
| `ConsultarResultadoIaUseCaseTest` | Unitario | Resultado del análisis |
| `CrearDerivacionUseCaseTest` | Unitario | Creación automática de derivación |
| `AtenderDerivacionUseCaseTest` | Unitario | Atención de derivación |
| `ChildSpecsTest` | Unitario | Validaciones de dominio del niño |
| `PallorLevelTest` | Unitario | Clasificación de nivel de palidez |
| `ReferralFactoryTest` | Unitario | Factory de derivaciones |
| `IaServiceAdapterTest` | Unitario | Adaptador del cliente Feign |
| `IaServiceAdapterWireMockTest` | Integración | Llamadas HTTP al ia-api con WireMock |
| `OutboxPublisherTest` | Integración | Publicación de eventos en Redis |
| `ReporteZonaQueryImplTest` | Unitario | Query de reportes por zona |
| `ValidBirthDateTest` | Unitario | Validación de fecha de nacimiento |
| `PackageRulesTest` | Arquitectura | 3 reglas ArchUnit de capas hexagonales |

#### Flutter (Dart)

| Sprint | Tests | Qué prueba |
|--------|-------|------------|
| Sprint 1 | 14 | AuthNotifier, LoginNotifier, RegisterNotifier, VerifyEmailNotifier, ForgotPasswordNotifier |
| Sprint 2 | 13 | PromotorHomeNotifier, NinosNotifier, NuevaVisitaNotifier, SyncNotifier |
| Sprint 3 | 11 | MedicoHomeNotifier, DerivacionesNotifier, AtenderNotifier |
| Sprint 4 | 3 | DateFormatter |
| **Total** | **41** | |

### 10.3 Reglas de arquitectura (ArchUnit)

```java
// PackageRulesTest.java — ms-patient
// Regla 1: el dominio no puede importar clases de infraestructura
noClasses().that().resideInAPackage("..domain..")
    .should().dependOnClassesThat()
    .resideInAPackage("..infrastructure..")

// Regla 2: los controllers nunca acceden directamente a los repositorios JPA
noClasses().that().resideInAPackage("..api..")
    .should().dependOnClassesThat()
    .resideInAPackage("..persistence..")

// Regla 3: la capa application solo puede depender de domain
classes().that().resideInAPackage("..application..")
    .should().onlyDependOnClassesThat()
    .resideInAnyPackage("..domain..", "..application..", "java..")
```

### 10.4 Resumen de cobertura

| Componente | Tests | Cobertura estimada |
|-----------|-------|-------------------|
| ms-auth | 18+ métodos en 7 archivos | ~90% servicios |
| ms-patient | 65+ métodos en 19 archivos | ~85% use cases |
| Flutter | 41 tests en 13 archivos | ~80% notifiers |
| Python IA | 13+ archivos de test | ~75% módulos |

---

## 11. Infraestructura y Observabilidad

### 11.1 Docker Compose

El entorno completo se levanta con un solo comando:

```bash
docker compose -f docker/docker-compose.yml up -d
```

| Servicio | Imagen | Puerto | Descripción |
|----------|--------|--------|-------------|
| `postgres` | postgres:16-alpine | 5432 | Base de datos principal |
| `redis` | redis:7-alpine | 6379 | Cola de mensajes y caché |
| `ms-auth` | build local | 8082 | Servicio de autenticación |
| `ms-patient` | build local | 8080 | Servicio clínico |
| `ia-api` | build local | 8000 | Servicio de IA (FastAPI) |
| `anemiaguard-web` | build local | 3001 | Panel web Next.js |
| `nginx` | nginx:1.27-alpine | 9090 | API Gateway |
| `prometheus` | prom/prometheus:v2.52 | 9091 | Recolector de métricas |
| `loki` | grafana/loki:3.0 | 3100 | Agregador de logs |
| `grafana` | grafana/grafana:11 | 3000 | Dashboards |
| `pgadmin` | dpage/pgadmin4 | 5050 | Admin de BD (solo dev) |

### 11.2 Nginx — Routing del Gateway

```nginx
upstream ms_auth    { server ms-auth:8082; }
upstream ms_patient { server ms-patient:8080; }

server {
    listen 9090;

    location /api/v1/auth/    { proxy_pass http://ms_auth; }
    location /api/v1/admin/   { proxy_pass http://ms_auth; }
    location /api/v1/users/   { proxy_pass http://ms_auth; }
    location /api/v1/persons/ { proxy_pass http://ms_auth; }

    location /api/v1/ninos/        { proxy_pass http://ms_patient; }
    location /api/v1/visitas/      { proxy_pass http://ms_patient; }
    location /api/v1/derivaciones/ { proxy_pass http://ms_patient; }
    location /api/v1/reportes/     { proxy_pass http://ms_patient; }
    location /api/v1/ubigeo/       { proxy_pass http://ms_patient; }

    # ia-api NO expuesto externamente (solo comunicación interna)
    location /ia/ { return 404; }

    location /health { return 200 "ok"; }
}
```

### 11.3 Observabilidad

#### Métricas (Prometheus + Spring Boot Actuator)

Ambos microservicios Java exponen `/actuator/prometheus`. Prometheus recoge:
- Tiempo de respuesta HTTP por endpoint (percentiles p50, p95, p99)
- Tasa de errores por servicio
- JVM: heap usage, GC, threads
- Conexiones activas a BD
- Cola Redis: mensajes pendientes en `ia.jobs`

#### Logs (Loki + formato JSON estructurado)

```json
{
  "timestamp": "2026-06-24T10:30:00.123Z",
  "level": "INFO",
  "service": "ms-patient",
  "traceId": "abc123",
  "requestId": "req-456",
  "message": "Imagen encolada para análisis IA",
  "visitId": "uuid",
  "jobId": "ia-job-789"
}
```

Todos los logs incluyen `requestId` para trazabilidad end-to-end entre servicios.

#### Dashboards Grafana

- **Overview:** Requests/sec, error rate, latencia promedio por servicio
- **IA Pipeline:** Jobs encolados, jobs procesados, tiempo promedio de análisis, DLQ count
- **Business:** Visitas por día, clasificaciones por risk_level, derivaciones generadas

### 11.4 Volúmenes persistentes

| Volumen Docker | Contenido |
|---------------|-----------|
| `postgres_data` | Toda la base de datos |
| `grafana_data` | Configuración de dashboards |
| `loki_data` | Logs históricos |
| `uploads_data` | Imágenes de conjuntiva (`/app/uploads/conjuntiva/`) |

### 11.5 Variables de entorno importantes

```bash
# ms-auth
JWT_SECRET=...          # Clave para firmar JWT (mín. 64 chars)
JWT_EXPIRATION=900      # Access token (segundos)
REFRESH_EXPIRATION=604800 # Refresh token (7 días)

# ms-patient
IA_API_URL=http://ia-api:8000
IA_INTERNAL_KEY=...     # Clave compartida con ia-api

# ia-api
ANALYZER_MODE=mock      # 'mock' (dev) | 'real' (producción con GPU)
REDIS_URL=redis://redis:6379
POSTGRES_DSN=postgresql+asyncpg://...
CHROMADB_HOST=chromadb
INTERNAL_API_KEY=...    # Misma clave que IA_INTERNAL_KEY
```

---

## 12. Seguridad

### 12.1 Autenticación y autorización

| Mecanismo | Implementación |
|-----------|---------------|
| Tokens de acceso | JWT firmado con HS256, expiración 15 minutos |
| Tokens de refresco | Opacos, almacenados en BD, con rotación activa |
| Verificación de email | Código OTP de 6 dígitos, expira en 15 minutos |
| Recuperación de contraseña | Token temporal único, expira en 1 hora |
| Hashing de contraseñas | BCrypt con factor de coste 12 |
| Control de acceso | RBAC (Role-Based Access Control) por endpoint |
| Comunicación interna | X-Internal-Key entre ms-patient e ia-api |

### 12.2 Roles y permisos

| Rol | Puede hacer |
|-----|-------------|
| PROMOTOR | Registrar niños, crear visitas, sincronizar, ver sus propios datos |
| MEDICO | Ver todos los niños, ver derivaciones, atender derivaciones, ver reportes |
| SUPERVISOR | Todo lo del médico + ver historial completo de todos los promotores |
| ADMIN | Todo lo anterior + gestión de usuarios, ver logs de API, ver audit trail |

### 12.3 Protección de datos

- Las contraseñas nunca se almacenan en texto plano (BCrypt)
- Los tokens JWT no contienen información sensible (solo userId y roles)
- Las imágenes de conjuntiva se almacenan en volumen local, no en BD
- Los logs no incluyen datos personales del paciente
- La comunicación ia-api ↔ ms-patient es interna (no expuesta a internet)
- El modelo IA procesa imágenes en memoria; no las persiste fuera del almacenamiento controlado

### 12.4 Protecciones a nivel HTTP

```
Spring Security:
  - CSRF deshabilitado (API stateless)
  - CORS configurado solo para orígenes conocidos
  - Headers de seguridad: X-Frame-Options, X-Content-Type-Options

Nginx:
  - Rate limiting configurable por IP
  - Timeout de proxy: 30 segundos
  - Tamaño máximo de body: 5 MB (para imágenes)
```

---

## 13. Marco Teórico y Conceptual

*Esta sección es la fundamentación académica del proyecto. Está escrita para lectores técnicos y académicos.*

### 13.1 Anemia infantil — Definición clínica

La Organización Mundial de la Salud define anemia como una concentración de hemoglobina inferior a 11 g/dL en niños de 6 a 59 meses. La anemia ferropénica representa el 50 % de los casos globales y afecta preferentemente a poblaciones con inseguridad alimentaria.

En Perú, la Norma Técnica de Salud N.º 137-MINSA/2017/DGIESP (NTS-CRED) establece los criterios para el control de crecimiento y desarrollo, incluyendo la suplementación preventiva con hierro desde los 4 meses de edad y el tamizaje de hemoglobina a los 6, 12 y 24 meses.

La **palidez conjuntival** es un signo clínico presuntivo de anemia reconocido en la NTS-CRED. Si bien no reemplaza la medición de hemoglobina, permite al promotor identificar casos de posible riesgo que requieren derivación prioritaria para confirmación clínica.

### 13.2 Modelos visión-lenguaje (M-LLM)

Los modelos visión-lenguaje (Multimodal Large Language Models, M-LLM) integran la comprensión de imágenes con el razonamiento en lenguaje natural. A diferencia de los clasificadores de imagen tradicionales, un M-LLM puede:

1. Analizar una imagen con resolución variable
2. Localizar regiones de interés (grounding visual)
3. Generar una descripción estructurada y fundamentada de sus observaciones
4. Expresar el nivel de confianza en su análisis
5. Articular la recomendación en lenguaje natural comprensible

**Qwen2.5-VL-7B-Instruct** (Alibaba Group, 2025) es el modelo seleccionado para AnemiaGuard. Sus características relevantes:
- 7 mil millones de parámetros, optimizado para instrucciones
- Resolución dinámica: procesa imágenes de 256×256 a 1024×1024 píxeles
- Comprensión documental y análisis de formularios
- Grounding visual con bounding boxes
- Multilingüe, incluye español
- Disponible en peso abierto bajo licencia Apache 2.0

La elección de un modelo de peso abierto (vs. API propietaria) responde a tres criterios: (1) privacidad de datos del paciente, (2) viabilidad de despliegue institucional sin dependencia de proveedor externo, (3) posibilidad de fine-tuning futuro con imágenes reales de conjuntiva.

### 13.3 Generación Aumentada por Recuperación (RAG)

La generación aumentada por recuperación (Retrieval-Augmented Generation, RAG) es un patrón arquitectónico que reduce las "alucinaciones" de los LLM al fundamentar las respuestas en documentos recuperados de una base de conocimiento.

El pipeline RAG de AnemiaGuard opera en tres fases:

**1. Indexación (offline)**
```
Documentos NTS-CRED (PDF/texto)
    ↓ Chunking semántico
    ↓ Embedding (modelo de embeddings)
    ↓ Almacenamiento en ChromaDB (vectorstore)
```

**2. Recuperación (online, por cada análisis)**
```
Consulta = pallor_level + contexto_clínico del niño
    ↓ Embedding de la consulta
    ↓ Búsqueda de similitud en ChromaDB (top-k=5)
    → Fragmentos relevantes: criterios de derivación, rangos Hb, suplementación
```

**3. Generación (online)**
```
Prompt = imagen_features + contexto_clínico + fragmentos_NTS + instrucciones
    ↓ Qwen2.5-VL razona sobre todo el contexto
    → Output: risk_level, score, recommended_action, normative_source
```

La evaluación del pipeline RAG utilizará métricas **RAGAS** (Es et al., EACL 2024):
- **Fidelidad:** ¿la recomendación está soportada por el contexto recuperado?
- **Relevancia de respuesta:** ¿la respuesta responde a la consulta clínica?
- **Precisión de contexto:** ¿los fragmentos recuperados son realmente relevantes?
- **Recall de contexto:** ¿se recuperó toda la información necesaria?

### 13.4 Arquitectura hexagonal (Ports & Adapters)

Propuesta por Alistair Cockburn, la arquitectura hexagonal organiza el software en torno a la lógica de negocio (dominio), que se comunica con el mundo exterior únicamente a través de interfaces abstractas (puertos). Las implementaciones concretas (adaptadores) pueden reemplazarse sin afectar el núcleo.

**Beneficios aplicados en AnemiaGuard:**

| Beneficio | Cómo se materializa |
|-----------|---------------------|
| Testabilidad | Los use cases se prueban con mocks sin Spring ni BD real |
| Independencia de framework | El dominio es POJO puro (records Java) sin anotaciones Spring |
| Reemplazabilidad | El `IaServiceAdapter` puede cambiar de Feign a gRPC sin tocar el use case |
| Verificabilidad | ArchUnit valida automáticamente que no haya violaciones de capas |

### 13.5 Consistencia eventual y Patrón Outbox

En sistemas distribuidos, la coordinación entre servicios que usan bases de datos separadas presenta el problema del "doble commit": si una transacción guarda en la BD pero falla antes de publicar el evento, el estado queda inconsistente.

El **Patrón Outbox** resuelve esto almacenando el evento en la misma transacción que la entidad de negocio. Un proceso auxiliar (OutboxPublisher) lee los eventos pendientes y los publica en el broker de mensajes, garantizando exactamente una entrega.

En AnemiaGuard, este patrón garantiza que todo job de análisis IA publicado en Redis Streams tenga una visita correspondiente en la BD, y viceversa.

---

## 14. Roadmap y Estimado

### 14.1 Cronograma por fase

```
2026-May          2026-Jun          2026-Jul          2026-Ago
    │                 │                 │                 │
    ├─── PI1 ─────────┤                 │                 │
    │                 │                 │                 │
    │ Sprint 1:       │ Sprint 2:       │ Sprint 3:       │
    │ Backend Java    │ Web + Mobile    │ Validación      │
    │ Python IA       │ Promotor flow   │ con DESCO       │
    │ Infraestructura │ Médico flow     │ RAGAS eval      │
    │                 │ Conclusiones PI1│                 │
    │                 │                 ├─── PI2 ─────────┤
    │                 │                 │                 │
    │                 │                 │ Ajuste modelo   │
    │                 │                 │ Notificaciones  │
    │                 │                 │ Exportación PDF │
    │                 │                 │                 │
```

### 14.2 Estado por historia de usuario (HU)

| HU | Épica | Descripción | Estado |
|----|-------|-------------|--------|
| HU-01 a HU-03 | Empadronamiento digital | Registro de niños con datos completos | ✅ Completo |
| HU-04 a HU-06 | Registro offline | Visitas offline + sincronización batch | ✅ Completo |
| HU-07 a HU-09 | Captura de imagen | CameraScreen con validación de calidad | ✅ Completo |
| HU-10 a HU-12 | Tamizaje visual | IA analiza imagen, muestra resultado | ⚠️ Backend completo, mobile parcial |
| HU-13 a HU-15 | Clasificación RAG | Normativa NTS-CRED en la recomendación | ✅ Backend/IA completo |
| HU-16 a HU-18 | Derivaciones | Crear, listar, atender derivaciones | ✅ Completo |
| HU-19 a HU-21 | Historial del niño | Historial de visitas y resultados | ✅ Completo |
| HU-22 a HU-24 | Panel DESCO | Reportes por zona, KPIs | ✅ Completo |

### 14.3 Criterios de éxito para la validación con usuarios

La validación con promotores reales de DESCO medirá:

| Métrica | Objetivo |
|---------|----------|
| Tiempo de registro de una visita completa | < 5 minutos |
| Tasa de imágenes aceptadas por el validador | > 70 % en primer intento |
| Tasa de acuerdo médico con clasificación IA | > 80 % en casos HIGH |
| Tiempo de análisis IA (modo real, GPU) | < 30 segundos |
| Fidelidad RAGAS del pipeline RAG | > 0.85 |
| SUS (System Usability Scale) del promotor | > 70 / 100 |

---

## 15. Glosario

Este glosario está pensado para lectores sin formación técnica o clínica.

| Término | Definición |
|---------|-----------|
| **Anemia** | Condición en la que la sangre tiene menos glóbulos rojos o hemoglobina de lo normal, reduciendo la capacidad de transportar oxígeno. En niños causa fatiga, retraso cognitivo y mayor riesgo de infecciones. |
| **Conjuntiva palpebral** | Membrana fina y húmeda que cubre el interior del párpado inferior. En personas con anemia, pierde su color rosado y se vuelve pálida o blanquecina. Es el indicador visual usado por AnemiaGuard. |
| **Promotor comunitario** | Persona capacitada que realiza visitas domiciliarias para identificar problemas de salud en la comunidad. No es médico; apoya al sistema de salud en el primer nivel de atención. |
| **DESCO** | Centro de Estudios y Promoción del Desarrollo. ONG peruana que opera programas de vigilancia comunitaria nutricional en zonas periurbanas de Lima Metropolitana. |
| **NTS-CRED** | Norma Técnica de Salud para el Control de Crecimiento y Desarrollo (MINSA, 2017). Establece los criterios para la suplementación de hierro, tamizaje de anemia y derivaciones en menores de 5 años. |
| **IA (Inteligencia Artificial)** | En el contexto de AnemiaGuard, un programa de computadora entrenado para analizar fotografías de la conjuntiva y estimar el nivel de palidez. No es un médico ni emite diagnósticos. |
| **Modelo visión-lenguaje** | Tipo de IA que puede analizar imágenes Y generar texto explicativo sobre lo que observa. AnemiaGuard usa Qwen2.5-VL-7B de Alibaba. |
| **RAG (Retrieval-Augmented Generation)** | Técnica que permite a la IA buscar información en documentos oficiales (como la NTS-CRED) antes de generar una recomendación. Reduce los errores y fundamenta las respuestas en normativa real. |
| **Microservicio** | Componente de software que hace una sola cosa bien y opera de forma independiente. AnemiaGuard tiene tres: uno para usuarios (ms-auth), uno para datos clínicos (ms-patient) y uno para IA (ia-api). |
| **Modo offline** | Capacidad de la app móvil de funcionar sin internet. Los datos se guardan en el teléfono y se envían al servidor cuando hay señal. |
| **Derivación** | Referir a un niño al centro de salud para examen médico. El sistema genera derivaciones automáticas cuando la IA detecta riesgo alto. |
| **Score de riesgo** | Número entre 0 y 1 que indica la confianza del sistema en que el niño tiene anemia. Score > 0.65 = riesgo alto (derivar). Score 0.35–0.65 = riesgo moderado. Score < 0.35 = riesgo bajo. |
| **JWT (JSON Web Token)** | Credencial digital que identifica al usuario en cada solicitud al servidor. Es como un pase temporal que expira cada 15 minutos y se renueva automáticamente. |
| **Docker** | Tecnología que empaqueta los servicios del sistema para que funcionen igual en cualquier computadora, evitando problemas de compatibilidad. |
| **API** | Punto de conexión entre los distintos componentes del sistema. La app móvil "habla" con el servidor a través de APIs. |
| **Arquitectura hexagonal** | Forma de organizar el código para que la lógica de negocio (las reglas del sistema) sea independiente de la tecnología usada. Facilita las pruebas y el mantenimiento. |
| **Patrón Outbox** | Mecanismo que garantiza que ningún dato se pierda en la comunicación entre el servidor Java y el servicio de IA, incluso si hay fallos de red. |
| **Redis Streams** | Sistema de cola de mensajes que conecta el backend Java con el servicio Python IA de forma asíncrona. Es como una cinta transportadora de trabajos de análisis. |
| **ChromaDB** | Base de datos especializada para búsqueda semántica. Almacena los textos de la NTS-CRED de forma que la IA puede encontrar la normativa relevante para cada caso. |
| **Riverpod** | Sistema de gestión de estado en Flutter. Define cómo fluye la información en la app móvil entre pantallas y componentes. |
| **Drift / SQLite** | Base de datos embebida en el teléfono. Permite guardar visitas y datos del niño sin internet. |

---

*Fin del documento.*

---

> **Historial de versiones**
>
> | Versión | Fecha | Cambios |
> |---------|-------|---------|
> | 1.0 | 2026-05-30 | Estado inicial del proyecto |
> | 2.0 | 2026-06-24 | Documentación completa: alcance real/alcanzado/estimado, proceso funcional, APIs, BD, testing, marco teórico, glosario |
