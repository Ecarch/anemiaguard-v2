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
  zone?: string
  district?: string
  consentGiven: boolean
  createdAt: string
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
  estado: string       // SIN_DATOS_IA | IMAGEN_SUBIDA | EVALUADO | CLASIFICADO
  imageId?: string
  storagePath?: string
  captureQualityScore?: number
  imageValid?: boolean
  pallorScore?: number
  pallorLevel?: string // normal | leve | moderado | severo
  confidenceScore?: number
  modelVersion?: string
  assessedAt?: string
  classificationId?: string
  riskLevel?: string   // BAJO | MODERADO | ALTO
  justificationText?: string
  recommendedAction?: string
  classifiedAt?: string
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
  zone: string
  totalVisitas: number
  conClasificacion: number
  riesgoAlto: number
}
