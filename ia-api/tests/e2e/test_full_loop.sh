#!/usr/bin/env bash
# Sprint 2A — End-to-end smoke test (shell version)
# Usage: bash tests/e2e/test_full_loop.sh
# Requires: curl, jq, docker compose stack running on localhost

set -euo pipefail

NGINX="http://localhost:9090"
IA_API="http://localhost:8000"
TIMEOUT=60
POLL_INTERVAL=3

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'
ok()   { echo -e "${GREEN}✓${NC} $*"; }
fail() { echo -e "${RED}✗${NC} $*"; exit 1; }
info() { echo -e "${YELLOW}▸${NC} $*"; }

# ── 0. Stack health ───────────────────────────────────────────────────────────
info "0. Checking stack health..."
curl -sf "${NGINX}/health"      > /dev/null || fail "Nginx not healthy"
curl -sf "${IA_API}/ia/health"  > /dev/null || fail "ia-api not healthy"
ok "Stack is up"

# ── 0b. Confirm ia-api is NOT exposed via Nginx ───────────────────────────────
info "0b. Confirming Nginx does NOT expose /ia/ routes..."
STATUS=$(curl -s -o /dev/null -w "%{http_code}" "${NGINX}/ia/health")
[ "$STATUS" = "404" ] || fail "Nginx must return 404 for /ia/ routes (got $STATUS)"
ok "ia-api correctly blocked at Nginx"

# ── 1. Login ──────────────────────────────────────────────────────────────────
info "1. Logging in as ADMIN..."
# Assumes an admin user exists: admin@anemiaguard.local / Admin1234!
# Create one first if needed: docker exec anemiaguard-postgres psql -U postgres -d anemiaguard \
#   -c "INSERT INTO auth.users(email, password_hash, full_name, is_active) VALUES ..."
TOKEN=$(curl -sf -X POST "${NGINX}/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@anemiaguard.local","password":"Admin1234!"}' \
  | jq -r '.accessToken')
[ -n "$TOKEN" ] || fail "Login failed — check admin user exists in DB"
ok "JWT obtained"

# ── 2. Empadronar niño ────────────────────────────────────────────────────────
BIRTH=$(date -d "400 days ago" +%Y-%m-%d 2>/dev/null || date -v-400d +%Y-%m-%d)
info "2. Empadronar niño (birth_date=$BIRTH)..."
NINO=$(curl -sf -X POST "${NGINX}/api/v1/ninos" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"firstName\":\"ShellTest\",\"lastName\":\"E2E\",\"birthDate\":\"$BIRTH\",\"sex\":\"M\",\"zone\":\"test\",\"district\":\"Lima\",\"consentGiven\":true,\"guardians\":[]}")
NINO_ID=$(echo "$NINO" | jq -r '.id')
[ "$NINO_ID" != "null" ] && [ -n "$NINO_ID" ] || fail "Empadronar failed: $NINO"
ok "Niño creado: $NINO_ID"

# ── 3. Registrar visita ───────────────────────────────────────────────────────
TODAY=$(date +%Y-%m-%d)
info "3. Registrar visita..."
VISITA=$(curl -sf -X POST "${NGINX}/api/v1/visitas" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"childId\":\"$NINO_ID\",\"visitDate\":\"$TODAY\"}")
VISIT_ID=$(echo "$VISITA" | jq -r '.id')
[ -n "$VISIT_ID" ] || fail "Registrar visita failed: $VISITA"
ok "Visita registrada: $VISIT_ID"

# ── 4. Completar visita → dispara OutboxPublisher → ia.jobs ──────────────────
info "4. Completar visita (peso=10.5kg, talla=78cm)..."
STATUS=$(curl -sf -X PUT "${NGINX}/api/v1/visitas/${VISIT_ID}/completar" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"weightKg":10.5,"heightCm":78.0}' \
  -o /dev/null -w "%{http_code}")
[ "$STATUS" = "204" ] || fail "Completar visita failed (HTTP $STATUS)"
ok "Visita completada — OutboxEvent creado"

# ── 5. Poll resultado ─────────────────────────────────────────────────────────
info "5. Polling /visitas/${VISIT_ID}/resultado (timeout=${TIMEOUT}s)..."
ELAPSED=0
RESULTADO=""
while [ $ELAPSED -lt $TIMEOUT ]; do
  RESULTADO=$(curl -sf "${NGINX}/api/v1/visitas/${VISIT_ID}/resultado" \
    -H "Authorization: Bearer $TOKEN")
  ESTADO=$(echo "$RESULTADO" | jq -r '.estado // "null"')
  if [ "$ESTADO" = "CLASIFICADO" ]; then
    break
  fi
  info "  estado=$ESTADO — esperando ${POLL_INTERVAL}s..."
  sleep $POLL_INTERVAL
  ELAPSED=$((ELAPSED + POLL_INTERVAL))
done

ESTADO=$(echo "$RESULTADO" | jq -r '.estado // "null"')
[ "$ESTADO" = "CLASIFICADO" ] || fail "Timeout: visita no alcanzó CLASIFICADO (último estado: $ESTADO)"
ok "Estado: CLASIFICADO"

RISK=$(echo "$RESULTADO"    | jq -r '.riskLevel   // "null"')
PALLOR=$(echo "$RESULTADO"  | jq -r '.pallorLevel // "null"')
ok "riskLevel=$RISK  pallorLevel=$PALLOR"

# ── 6. Derivación si riesgo ALTO ─────────────────────────────────────────────
if [ "$RISK" = "ALTO" ]; then
  info "6. riskLevel=ALTO → verificando derivación automática..."
  DERIVS=$(curl -sf "${NGINX}/api/v1/derivaciones/nino/${NINO_ID}" \
    -H "Authorization: Bearer $TOKEN")
  COUNT=$(echo "$DERIVS" | jq 'length')
  [ "$COUNT" -ge 1 ] || fail "Expected >=1 derivacion for ALTO risk, got $COUNT"
  STATUS_D=$(echo "$DERIVS" | jq -r '.[0].status')
  [ "$STATUS_D" = "PENDIENTE" ] || fail "Expected PENDIENTE derivacion, got $STATUS_D"
  ok "Derivación creada automáticamente (status=PENDIENTE)"
else
  info "6. riskLevel=$RISK → no derivación esperada (sólo ALTO genera derivación)"
fi

echo ""
echo -e "${GREEN}══════════════════════════════════════════════${NC}"
echo -e "${GREEN}  Sprint 2A e2e PASSED — ciclo completo OK    ${NC}"
echo -e "${GREEN}══════════════════════════════════════════════${NC}"
echo "  Visit:    $VISIT_ID"
echo "  Risk:     $RISK"
echo "  Pallor:   $PALLOR"
