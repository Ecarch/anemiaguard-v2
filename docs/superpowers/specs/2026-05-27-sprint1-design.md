# Sprint 1 — Diseño Técnico
**Fecha:** 2026-05-27  
**Proyecto:** AnemiaGuard v2  
**Servicios:** ms-anemiaguard + ms-patient  
**Referencia:** AnemiaGuard_v2_Patrones_y_Estructura_Java.md, AnemiaGuard_v2_Orquestacion.md

---

## Resumen ejecutivo

Sprint 1 entrega tres áreas en orden:

1. **Arquitectura hexagonal** — refactoring completo de packages en ambos servicios, ArchUnit, Value Objects, ProblemDetail, @ValidBirthDate
2. **CRUD clínico** — empadronamiento, búsqueda con Specification, visitas, batch sync, reportes CQRS-lite (ms-patient)
3. **Integración IA** — ACL Feign sync + Outbox Pattern + Redis Streams async completo (ms-patient)

---

## 1. Arquitectura & Reorganización de packages

### 1.1 Hexagonal pragmático

Las entidades JPA mantienen sus anotaciones `@Entity`/`@Table` dentro de `domain/` (pragmatic hexagonal). El dominio **no importa** Spring web, Spring Data ni Feign. La regla ArchUnit refleja esto:

```java
@ArchTest
static final ArchRule domainEsPuro = noClasses()
    .that().resideInAPackage("..domain..")
    .should().dependOnClassesThat().resideInAnyPackage(
        "org.springframework.web..",
        "org.springframework.data..",
        "org.springframework.stereotype..",
        "org.springframework.security..",
        "feign.."
    );
// jakarta.persistence sí permitido (JPA annotations en entidades)
```

### 1.2 Estructura de packages — ms-anemiaguard

**Antes (Sprint 0):**
```
com.anemiaguard/
  domain/model/, domain/repository/, domain/service/
  api/controller/, api/dto/
  security/
  shared/exception/, shared/mapper/
```

**Después (Sprint 1):**
```
com.anemiaguard/
  api/
    auth/  AuthController.java, dto/{LoginRequest, RefreshTokenRequest, AuthResponse, UserResponse}
    admin/ AdminUserController.java, dto/{CreateUserRequest, UpdateUserRequest}
    exception/ GlobalExceptionHandler.java
  application/
    auth/  LoginUseCase.java, RefreshTokenUseCase.java, LogoutUseCase.java
    user/  UserCrudUseCase.java
    port/  AuditPort.java
  domain/
    model/ User.java, Role.java, AuditLog.java, TokenBlacklist.java
    event/ UserLoggedInEvent.java
    exception/ InvalidCredentialsException.java, AccountDisabledException.java
  infrastructure/
    persistence/ UserRepository.java, RoleRepository.java, TokenBlacklistRepository.java, AuditLogRepository.java
  security/   (sin cambio de ubicación)
  shared/
    mapper/ UserMapper.java
    validation/ ValidBirthDate.java, ValidBirthDateValidator.java
```

### 1.3 Estructura de packages — ms-patient

**Antes (Sprint 0):**
```
com.anemiaguard.patient/
  domain/model/, domain/repository/, domain/service/
  api/controller/, api/dto/
  security/
  shared/exception/, shared/mapper/
  infrastructure/specification/
```

**Después (Sprint 1):**
```
com.anemiaguard.patient/
  api/
    child/  ChildController.java, dto/{EmpadronamientoRequest, ChildDTO, GuardianDTO}
    visit/  VisitController.java, BatchSyncController.java, dto/...
    image/  ImageController.java, dto/...
    report/ ReporteZonaController.java, dto/ReporteZonaRow.java
    exception/ GlobalExceptionHandler.java
  application/
    child/  EmpadronarNinoUseCase.java, BuscarNinosUseCase.java, ConsultarHistorialUseCase.java
    visit/  RegistrarVisitaUseCase.java, SincronizarBatchUseCase.java, CompletarVisitaUseCase.java
    image/  SubirImagenUseCase.java, EncolarAnalisisIaUseCase.java
    referral/ CrearDerivacionUseCase.java
    port/   ImageStorage.java, IaService.java, EventPublisher.java
  domain/
    child/  Child.java (Aggregate Root), Guardian.java, HouseholdData.java, Sex.java (enum),
            spec/ChildSpecs.java, event/ChildEnrolledEvent.java
    visit/  Visit.java (Aggregate Root), NutritionalData.java, ConjunctivaImage.java,
            VisitStatus.java (enum), event/VisitCompletedEvent.java
    ia/     VisionAssessment.java, RiskClassification.java,
            PallorLevel.java (VO), RiskLevel.java (enum)
    referral/ Referral.java, ReferralStatus.java (enum), ReferralFactory.java
    shared/ DomainEvent.java (sealed interface), DomainException.java
  infrastructure/
    persistence/
      child/   ChildRepository.java, GuardianRepository.java, HouseholdDataRepository.java
      visit/   VisitRepository.java, NutritionalDataRepository.java
      ia/      VisionAssessmentRepository.java, RiskClassificationRepository.java
      referral/ ReferralRepository.java
      outbox/  OutboxEvent.java, OutboxRepository.java, OutboxPublisher.java
    feign/     IaServiceClient.java, IaServiceAdapter.java, FeignInterceptor.java
    messaging/ RedisStreamPublisher.java, IaResultConsumer.java
    config/    RedisConfig.java, FeignConfig.java, ResilienceConfig.java
  security/
    JwtAuthenticationFilter.java (con MDC request_id — mismo patrón ms-anemiaguard)
    SecurityConfig.java
    MdcRequestIdFilter.java   (NUEVO — extraído del filter de JWT)
  shared/
    mapper/    ChildMapper.java, VisitMapper.java
    pagination/ PageMapper.java
    validation/ ValidBirthDate.java, ValidBirthDateValidator.java
    hash/      HashUtils.java
    query/     ReporteZonaQuery.java (interface), ReporteZonaQueryImpl.java (JdbcTemplate)
```

### 1.4 Value Objects

```java
// domain/ia/PallorLevel.java
public record PallorLevel(String value) {
    public PallorLevel {
        if (!Set.of("normal", "leve", "moderado", "severo").contains(value))
            throw new DomainException("pallor.invalid", "Nivel de palidez inválido: " + value);
    }
    public boolean esRiesgo() { return !value.equals("normal"); }
}

// domain/ia/RiskLevel.java  — enum con semántica
public enum RiskLevel {
    BAJO, MODERADO, ALTO;
    public boolean requiereDerivacion() { return this == ALTO; }
}

// domain/child/Sex.java — enum
public enum Sex { M, F }
```

### 1.5 ProblemDetail (RFC 9457) — GlobalExceptionHandler

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DomainException.class)
    ProblemDetail handleDomain(DomainException ex, HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(BAD_REQUEST, ex.getMessage());
        pd.setProperty("requestId", MDC.get("request_id"));
        pd.setProperty("errorCode", ex.getCode());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException ex) { ... }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail handleForbidden(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(FORBIDDEN, "Acceso denegado");
    }
}
```

### 1.6 @ValidBirthDate

```java
@Constraint(validatedBy = ValidBirthDateValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidBirthDate {
    String message() default "Edad del niño debe estar entre 180 y 1080 días";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

public class ValidBirthDateValidator implements ConstraintValidator<ValidBirthDate, LocalDate> {
    public boolean isValid(LocalDate date, ConstraintValidatorContext ctx) {
        if (date == null) return true; // @NotNull handles null
        long days = ChronoUnit.DAYS.between(date, LocalDate.now());
        return days >= 180 && days <= 1080;
    }
}
```

### 1.7 MdcRequestIdFilter (ms-patient)

`MdcRequestIdFilter extends OncePerRequestFilter` — separado de `JwtAuthenticationFilter` para mantener SRP. Se registra antes que el filtro JWT. Lee `X-Request-Id` (viene de Nginx) o genera UUID, escribe en `MDC("request_id")`, lo retorna en response header. Tiene `finally { MDC.clear() }`.

### 1.8 ArchUnit — PackageRulesTest

Tres reglas en ambos servicios:
1. `domainEsPuro` — domain no importa Spring web/data/Feign (JPA sí permitido)
2. `controllersNoLlamanARepos` — api/ no importa infrastructure/persistence/
3. `capasRespetadas` — layered architecture enforcement via ArchUnit API

---

## 2. CRUD Clínico — ms-patient

### 2.1 Aggregate Root: Child

```java
@Entity
@Table(name = "children", schema = "clinical")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Child {
    // ... fields
    
    public static Child empadronar(EmpadronamientoRequest req, UUID promotorId) {
        return Child.builder()
            .firstName(req.firstName())
            .lastName(req.lastName())
            .birthDate(req.birthDate())
            .sex(req.sex())
            .promotorId(promotorId)
            .consentGiven(req.consentGiven())
            .build();
    }
    
    public void addGuardian(Guardian g) { /* validación invariantes */ }
}
```

### 2.2 EmpadronarNinoUseCase (Facade)

```java
@Service
@RequiredArgsConstructor
@Transactional
public class EmpadronarNinoUseCase {
    private final ChildRepository childRepo;
    private final GuardianRepository guardianRepo;
    private final HouseholdDataRepository householdRepo;
    private final ApplicationEventPublisher events;
    private final ChildMapper mapper;

    public ChildDTO execute(EmpadronamientoRequest req, UUID promotorId) {
        Child child = Child.empadronar(req, promotorId);
        childRepo.save(child);
        req.guardians().forEach(g -> guardianRepo.save(Guardian.from(child.getId(), g)));
        if (req.household() != null)
            householdRepo.save(HouseholdData.from(child.getId(), req.household()));
        events.publishEvent(new ChildEnrolledEvent(child.getId(), promotorId, Instant.now()));
        return mapper.toDTO(child);
    }
}
```

### 2.3 ChildSpecs (Specification Pattern)

```java
public final class ChildSpecs {
    public static Specification<Child> nameContains(String q) {
        return (r, qb, cb) -> q == null ? null
            : cb.or(
                cb.like(cb.lower(r.get("firstName")), "%" + q.toLowerCase() + "%"),
                cb.like(cb.lower(r.get("lastName")),  "%" + q.toLowerCase() + "%")
            );
    }
    public static Specification<Child> hasZone(String zone) {
        return (r, q, cb) -> zone == null ? null : cb.equal(r.get("zone"), zone);
    }
    public static Specification<Child> hasDistrict(String district) { ... }
    public static Specification<Child> ownedBy(UUID promotorId) {
        return (r, q, cb) -> promotorId == null ? null : cb.equal(r.get("promotorId"), promotorId);
    }
}
```

`BuscarNinosUseCase` aplica `ownedBy(currentUser)` para PROMOTOR; SUPERVISOR/ADMIN reciben `null` (sin filtro de promotor).

### 2.4 RegistrarVisitaUseCase y CompletarVisitaUseCase

`RegistrarVisita` crea visita con status `PENDIENTE`.  
`CompletarVisita` valida peso/talla, guarda `NutritionalData`, cambia status a `PENDIENTE_IA`, y persiste un `OutboxEvent(ANALIZAR_CONJUNTIVA, visitId, payload)` en la misma transacción. Este evento dispara el flujo IA async.

### 2.5 SincronizarBatchUseCase — idempotencia

Cada item del batch tiene `syncUuid`. Para que el fallo de un item no rollbackee los demás, el procesamiento usa un helper `@Service` separado con `@Transactional(propagation = REQUIRES_NEW)` — Spring solo intercepta llamadas entre beans distintos:

```java
// SincronizarBatchUseCase.java — sin @Transactional propio
public SyncBatchResponse execute(SyncBatchRequest req, UUID promotorId) {
    SyncResult result = new SyncResult();
    for (SyncVisitaItem item : req.items()) {
        try {
            syncItemService.processItem(item, promotorId); // bean separado
            result.addCreated();
        } catch (DuplicateKeyException e) {
            result.addDuplicate(item.syncUuid());
        } catch (Exception e) {
            result.addError(item.syncUuid(), e.getMessage());
        }
    }
    return new SyncBatchResponse(result.created(), result.duplicates(), result.errors());
}

// SyncItemService.java — bean separado para REQUIRES_NEW
@Service
@RequiredArgsConstructor
public class SyncItemService {
    private final VisitRepository visitRepo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processItem(SyncVisitaItem item, UUID promotorId) {
        if (visitRepo.existsBySyncUuid(item.syncUuid()))
            throw new DuplicateKeyException("sync_uuid ya existe");
        visitRepo.save(Visit.fromSync(item, promotorId));
    }
}
```

### 2.6 ReporteZonaQuery (CQRS-lite)

```java
public interface ReporteZonaQuery {
    List<ReporteZonaRow> ejecutar(LocalDate desde, LocalDate hasta, String zona);
}

@Repository
@RequiredArgsConstructor
public class ReporteZonaQueryImpl implements ReporteZonaQuery {
    private final JdbcTemplate jdbc;

    public List<ReporteZonaRow> ejecutar(LocalDate desde, LocalDate hasta, String zona) {
        return jdbc.query("""
            SELECT v.zone,
                   COUNT(v.id)                                           AS total_visitas,
                   COUNT(rc.id)                                          AS con_clasificacion,
                   SUM(CASE WHEN rc.risk_level = 'alto' THEN 1 ELSE 0 END) AS riesgo_alto
            FROM clinical.visits v
            LEFT JOIN ia.risk_classifications rc ON rc.visit_id = v.id
            WHERE v.visit_date BETWEEN ? AND ?
              AND (? IS NULL OR v.zone = ?)
            GROUP BY v.zone
            ORDER BY riesgo_alto DESC
            """, rowMapper(), desde, hasta, zona, zona);
    }
}
```

Solo accesible a roles `SUPERVISOR` y `ADMIN` via `@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")`.

---

## 3. Integración IA — Feign ACL + Outbox + Redis Streams

### 3.1 IaServiceClient + IaServiceAdapter (ACL)

```java
// infrastructure/feign/IaServiceClient.java — espejo del JSON externo de Python
@FeignClient(name = "ia-service", url = "${ia.service.url}", configuration = FeignConfig.class)
interface IaServiceClient {
    @PostMapping("/ia/imagen/validar")
    IaImagenResponseExterno validarImagen(@RequestBody IaImagenRequestExterno req);
    
    @PostMapping("/ia/etl/normalizar")
    IaEtlResponseExterno normalizar(@RequestBody IaEtlRequestExterno req);
}

// application/port/IaService.java — puerto del dominio
public interface IaService {
    ImagenValidacionResult validarImagen(UUID visitId, String storagePath);
}

// infrastructure/feign/IaServiceAdapter.java — ACL, implementa el puerto
@Component
@RequiredArgsConstructor
public class IaServiceAdapter implements IaService {
    private final IaServiceClient client;

    @CircuitBreaker(name = "iaService", fallbackMethod = "fallbackValidar")
    public ImagenValidacionResult validarImagen(UUID visitId, String storagePath) {
        IaImagenResponseExterno ext = client.validarImagen(
            new IaImagenRequestExterno(visitId.toString(), storagePath));
        return new ImagenValidacionResult(
            ext.isValid(),
            new QualityScore(ext.score()),
            ext.failedReasons() == null ? List.of() : ext.failedReasons()
        );
    }

    private ImagenValidacionResult fallbackValidar(UUID visitId, String path, Throwable t) {
        log.warn("ia-api no disponible para visit {}, marcando PENDIENTE_VALIDACION", visitId, t);
        return ImagenValidacionResult.pendiente(visitId);
    }
}
```

### 3.2 FeignInterceptor

Añade `X-Internal-Key` (autenticación entre servicios) y `X-Request-Id` (del MDC) a todas las calls Feign hacia Python. Python no necesita JWT.

### 3.3 V004__outbox.sql

```sql
CREATE TABLE clinical.outbox_events (
    id             UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    aggregate_type VARCHAR(50)  NOT NULL,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(100) NOT NULL,
    payload        JSONB        NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at   TIMESTAMPTZ
);
CREATE INDEX idx_outbox_unpublished
    ON clinical.outbox_events(created_at)
    WHERE published_at IS NULL;
```

### 3.4 OutboxEvent entity + OutboxRepository

```java
@Entity
@Table(name = "outbox_events", schema = "clinical")
// fields: id, aggregateType, aggregateId, eventType, payload (JSONB), createdAt, publishedAt

// OutboxRepository extends JpaRepository<OutboxEvent, UUID>
List<OutboxEvent> findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();
```

### 3.5 OutboxPublisher (@Scheduled)

```java
@Service
@RequiredArgsConstructor
public class OutboxPublisher {
    private final OutboxRepository repo;
    private final RedisStreamPublisher streamPublisher;

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void publishPending() {
        repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc().forEach(event -> {
            try {
                streamPublisher.publish("ia.jobs", event.getPayloadAsMap());
                event.setPublishedAt(Instant.now());
                repo.save(event);
            } catch (Exception e) {
                log.error("Error publicando outbox event {}: {}", event.getId(), e.getMessage());
                // El evento queda sin publishedAt → próximo ciclo reintenta
            }
        });
    }
}
```

### 3.6 RedisStreamPublisher

```java
@Component
@RequiredArgsConstructor
public class RedisStreamPublisher {
    private final StringRedisTemplate redisTemplate;

    public RecordId publish(String stream, Map<String, String> fields) {
        return redisTemplate.opsForStream().add(stream, fields);
    }
}
```

### 3.7 IaResultConsumer (@Scheduled + XREADGROUP)

```java
@Component
@RequiredArgsConstructor
public class IaResultConsumer {
    private static final String STREAM    = "ia.results";
    private static final String GROUP     = "java-consumers";
    private static final String CONSUMER  = "ms-patient-1";
    private static final int    MAX_RETRY = 3;

    private final StringRedisTemplate redis;
    private final VisitRepository visitRepo;
    private final RiskClassificationRepository riskRepo;
    private final ApplicationEventPublisher events;

    @PostConstruct
    void ensureConsumerGroup() {
        try {
            redis.opsForStream().createGroup(STREAM, ReadOffset.from("0"), GROUP);
        } catch (Exception ignored) { /* grupo ya existe */ }
    }

    @Scheduled(fixedDelay = 1000)
    public void consume() {
        // Sin @Transactional aquí — cada record tiene su propia transacción en processRecord()
        List<MapRecord<String, String, String>> records = redis.opsForStream()
            .read(Consumer.from(GROUP, CONSUMER),
                  StreamReadOptions.empty().count(10),
                  StreamOffset.create(STREAM, ReadOffset.lastConsumed()));

        for (MapRecord<String, String, String> record : records) {
            recordProcessor.processRecord(record); // bean separado con @Transactional
        }
    }

    // IaRecordProcessor.java — bean separado para aislar transacciones por record
    @Transactional
    public void processRecord(MapRecord<String, String, String> record) {
        try {
            UUID visitId = UUID.fromString(record.getValue().get("visitId"));
            String riskStr = record.getValue().get("riskLevel");

            visitRepo.updateStatus(visitId, VisitStatus.COMPLETADO);

            if (RiskLevel.valueOf(riskStr).requiereDerivacion()) {
                RiskClassification rc = riskRepo.findByVisitId(visitId)
                    .orElseThrow(() -> new DomainException("risk.notfound", "No se encontró clasificación"));
                events.publishEvent(new RiskClassifiedEvent(visitId, rc.getId(), RiskLevel.valueOf(riskStr)));
            }

            redis.opsForStream().acknowledge(STREAM, GROUP, record.getId());
        } catch (Exception e) {
            log.error("Error procesando ia.results message {}: {}", record.getId(), e.getMessage());
            // XNACK implícito — el mensaje queda pending para reintento
            // Después de MAX_RETRY, mover a ia.dlq y marcar visits.status = ERROR_IA
        }
    }
}
```

### 3.8 RiskClassifiedEvent + @EventListener → ReferralFactory

```java
// domain/shared/DomainEvent.java
public sealed interface DomainEvent permits
    ChildEnrolledEvent, VisitCompletedEvent, RiskClassifiedEvent { ... }

// domain/ia/event/RiskClassifiedEvent.java
public record RiskClassifiedEvent(UUID visitId, UUID classificationId, RiskLevel riskLevel)
    implements DomainEvent { ... }

// application/referral/CrearDerivacionUseCase.java
@Service
@RequiredArgsConstructor
public class CrearDerivacionUseCase {
    private final RiskClassificationRepository riskRepo;
    private final VisitRepository visitRepo;
    private final ReferralRepository referralRepo;

    @EventListener
    @Transactional
    public void onRiskClassified(RiskClassifiedEvent event) {
        if (!event.riskLevel().requiereDerivacion()) return;
        RiskClassification rc = riskRepo.findById(event.classificationId()).orElseThrow();
        Visit visit = visitRepo.findById(event.visitId()).orElseThrow();
        Referral referral = ReferralFactory.fromRiskClassification(rc, visit);
        referralRepo.save(referral);
    }
}
```

`ReferralFactory` valida que el `riskLevel == ALTO` y lanza `DomainException` si no (nunca se llama directamente desde fuera del flujo IA).

---

## 4. Testing

### 4.1 Estrategia por capa

| Capa | Tipo de test | Herramientas |
|---|---|---|
| `domain/` | Unitarios puros | JUnit 5, sin Spring |
| `application/` | Unitarios con mocks | JUnit 5 + Mockito |
| `api/` | Slice tests | `@WebMvcTest` + MockMvc + `@WithMockUser` |
| `infrastructure/persistence/` | Slice tests | `@DataJpaTest` + TestContainers PG16 |
| `infrastructure/feign/` | Mocked | WireMock |
| `infrastructure/messaging/` | Integration | TestContainers Redis |
| `architecture/` | ArchUnit | `@AnalyzeClasses` |
| E2E | `@SpringBootTest` full | TestContainers PG16 + Redis |

### 4.2 Tests críticos de Sprint 1

- `ChildSpecsTest` — verifica cada spec en aislamiento + composición
- `EmpadronarNinoUseCaseTest` — mock repos + verifica evento publicado
- `OutboxPublisherTest` — verifica que after commit, evento se marca published
- `IaResultConsumerTest` — TestContainers Redis, verifica XREADGROUP + ACK + ReferralFactory invocation
- `PackageRulesTest` — ArchUnit green en ambos servicios
- `ValidBirthDateTest` — boundary test 180 días / 1080 días
- `IaServiceAdapterTest` — WireMock para Python, verifica traducción ACL

---

## 5. Dependencias nuevas a añadir

### ms-patient `pom.xml`

```xml
<!-- Redis (ya en stack) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<!-- ArchUnit -->
<dependency>
    <groupId>com.tngtech.archunit</groupId>
    <artifactId>archunit-junit5</artifactId>
    <version>1.3.0</version>
    <scope>test</scope>
</dependency>

<!-- WireMock para tests de Feign -->
<dependency>
    <groupId>org.wiremock</groupId>
    <artifactId>wiremock-standalone</artifactId>
    <version>3.6.0</version>
    <scope>test</scope>
</dependency>
```

### ms-anemiaguard `pom.xml`

```xml
<!-- ArchUnit -->
<dependency>
    <groupId>com.tngtech.archunit</groupId>
    <artifactId>archunit-junit5</artifactId>
    <version>1.3.0</version>
    <scope>test</scope>
</dependency>
```

---

## 6. Migraciones Flyway — Sprint 1

| Versión | Servicio | Contenido |
|---|---|---|
| V001–V003 | ms-anemiaguard / ms-patient | Ya aplicadas en Sprint 0 |
| V004 | ms-patient | `clinical.outbox_events` table + unpublished index |

---

## 7. application.yml — cambios Sprint 1

### ms-patient (nuevo)

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASS:redis_secret}

scheduling:
  outbox-delay-ms: 1000
  ia-result-delay-ms: 1000
```

### Redis en docker-compose

El servicio `redis` ya existe. ms-patient necesita las variables `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASS` en su bloque `environment`.

---

*AnemiaGuard v2 · Sprint 1 Design Spec · 2026-05-27*
