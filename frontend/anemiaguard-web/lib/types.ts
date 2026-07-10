// ── Shared API types (mirrors backend DTOs) ──────────────────────────────────

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface ChildDTO {
  id: string
  codigoNino: string
  firstName: string
  lastName: string
  birthDate: string    // ISO date "YYYY-MM-DD"
  sex: 'M' | 'F'
  ubigeoCodigo?: string
  comunidad?: string
  address?: string
  dniNino?: string
  consentGiven: boolean
  createdAt: string
  updatedAt?: string
}

export interface VisitResponse {
  id: string
  childId: string
  promotorId: string
  visitDate: string
  status: string       // PENDIENTE | PENDIENTE_IA | COMPLETADO | ERROR_IA
  weightKg?: number
  heightCm?: number
  notes?: string
  isSynced: boolean
  syncUuid?: string
  createdAt: string
}

export interface ResultadoIaDTO {
  visitId: string
  estado: string            // SIN_DATOS_IA | IMAGEN_SUBIDA | EVALUADO | CLASIFICADO
  imageId?: string
  storagePath?: string
  captureQualityScore?: number
  imageValid?: boolean
  pallorScore?: number
  pallorLevel?: string      // normal | leve | moderado | severo
  confidenceScore?: number
  confiabilidadNivel?: string  // alta | media | baja
  sugerirRecaptura?: boolean
  modelVersion?: string
  assessedAt?: string
  classificationId?: string
  riskLevel?: string        // BAJO | MODERADO | ALTO
  justificationText?: string
  recommendedAction?: string
  classifiedAt?: string
}

export interface ImagenUploadResponse {
  imageId: string
  valid: boolean
  qualityScore: number
  analisisEncolado: boolean
  failedReasons: string[]
}

export interface ReferralDTO {
  id: string
  visitId: string
  childId?: string
  classificationId?: string
  referredById: string
  healthCenter?: string
  referralReason?: string
  status: 'PENDIENTE' | 'ATENDIDO' | 'CANCELADO'
  referredAt: string
  attendedAt?: string
}

export interface UserResponse {
  id: string
  email: string
  fullName: string
  phone?: string
  isActive: boolean
  roles: string[]
  createdAt: string
}

export interface ReporteZonaRow {
  comunidad: string
  totalVisitas: number
  conClasificacion: number
  riesgoAlto: number
}

export interface TendenciaMesRow {
  anio: number
  mes: number
  totalVisitas: number
  promedioHbGdl: number | null
  casosRiesgoAlto: number
}

export interface DepartamentoDTO { codigo: string; nombre: string }
export interface ProvinciaDTO    { codigo: string; nombre: string }
export interface DistritoDTO     { codigo: string; nombre: string }

export interface NinoDetalleDTO {
  id: string
  codigoNino: string
  firstName: string
  lastName: string
  birthDate: string
  sex: 'M' | 'F'
  ubigeoCodigo?: string
  comunidad?: string
  address?: string
  dniNino?: string
  consentGiven: boolean
  createdAt: string
  updatedAt?: string
  guardians: GuardianDetalleDTO[]
}

export interface GuardianDetalleDTO {
  id: string
  fullName: string
  relationship: string
  phone?: string
  dni?: string
  email?: string
  isPrimary: boolean
}

// ── Chatbot IA — contexto del niño ────────────────────────────────────────────

export interface VisitaContextoDto {
  visitId: string
  visitDate: string
  hemoglobinGdl?: number
  correctedHbGdl?: number
  weightKg?: number
  heightCm?: number
  status: string
  pallorLevel?: string
  confiabilidadNivel?: string
  riskLevel?: string
  recommendedAction?: string
}

export interface DerivacionContextoDto {
  healthCenter?: string
  status: string
  referredAt: string
  attendedAt?: string
}

export interface PrediccionHbDto {
  pendienteGdlDia: number
  semanasEstimadas?: number
  tendencia: 'mejorando' | 'empeorando' | 'estable' | 'normal'
}

export interface NinoContextoIaResponse {
  ninoId: string
  codigoNino: string
  nombres: string
  apellidos: string
  fechaNacimiento: string
  edadMeses: number
  sexo: 'M' | 'F'
  ubigeoCodigo?: string
  comunidad?: string
  cuidadorNombre?: string
  cuidadorRelacion?: string
  cuidadorTelefono?: string
  visitas: VisitaContextoDto[]
  totalVisitas: number
  ultimaEvaluacion?: string
  derivaciones: DerivacionContextoDto[]
  prediccion?: PrediccionHbDto
}

export interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
}
