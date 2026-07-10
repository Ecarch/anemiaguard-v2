import { NextRequest } from 'next/server'
import Groq from 'groq-sdk'
import { getToken } from '@/lib/tokens'
import type { NinoContextoIaResponse } from '@/lib/types'

export const runtime = 'nodejs'

const BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:9090'
const groq = new Groq({ apiKey: process.env.GROQ_API_KEY })

export async function POST(req: NextRequest) {
  const token = await getToken()
  if (!token) {
    return new Response('Unauthorized', { status: 401 })
  }

  const body = await req.json()
  const { ninoId, pregunta, historial = [] } = body as {
    ninoId: string
    pregunta: string
    historial: { role: 'user' | 'assistant'; content: string }[]
  }

  if (!ninoId || !pregunta?.trim()) {
    return new Response('ninoId y pregunta son requeridos', { status: 400 })
  }

  let contexto: NinoContextoIaResponse
  try {
    const res = await fetch(`${BASE_URL}/api/v1/ninos/${ninoId}/contexto-ia`, {
      headers: { Authorization: `Bearer ${token}` },
    })
    if (!res.ok) {
      return new Response('Error obteniendo contexto del paciente', { status: res.status })
    }
    contexto = (await res.json()) as NinoContextoIaResponse
  } catch {
    return new Response('No se pudo conectar con el servicio de pacientes', { status: 503 })
  }

  const systemPrompt = buildSystemPrompt(contexto)

  const messages: Groq.Chat.ChatCompletionMessageParam[] = [
    { role: 'system', content: systemPrompt },
    ...historial.map((m) => ({ role: m.role as 'user' | 'assistant', content: m.content })),
    { role: 'user', content: pregunta },
  ]

  const stream = new ReadableStream({
    async start(controller) {
      const enc = new TextEncoder()
      try {
        const completion = await groq.chat.completions.create({
          model: 'llama-3.3-70b-versatile',
          messages,
          max_tokens: 600,
          stream: true,
        })

        for await (const chunk of completion) {
          const text = chunk.choices[0]?.delta?.content ?? ''
          if (text) {
            controller.enqueue(
              enc.encode(`data: ${JSON.stringify({ text })}\n\n`)
            )
          }
        }

        controller.enqueue(enc.encode('data: [DONE]\n\n'))
        controller.close()
      } catch {
        controller.enqueue(enc.encode('data: [ERROR]\n\n'))
        controller.close()
      }
    },
  })

  return new Response(stream, {
    headers: {
      'Content-Type': 'text/event-stream',
      'Cache-Control': 'no-cache',
      Connection: 'keep-alive',
    },
  })
}

function buildSystemPrompt(c: NinoContextoIaResponse): string {
  const hbLines = c.visitas
    .filter((v) => v.correctedHbGdl != null || v.hemoglobinGdl != null)
    .map((v) => `• ${v.visitDate}: ${v.correctedHbGdl ?? v.hemoglobinGdl} g/dL`)
    .join('\n')

  const prediccionTexto = c.prediccion
    ? `Tendencia: ${c.prediccion.tendencia}.${
        c.prediccion.semanasEstimadas != null
          ? ` Semanas estimadas para alcanzar Hb normal (≥11 g/dL): ${Math.round(c.prediccion.semanasEstimadas)}.`
          : ''
      }`
    : 'Datos insuficientes para calcular tendencia.'

  const ultimaVisita = c.visitas[0]
  const ultimaEval = ultimaVisita
    ? `Palidez: ${ultimaVisita.pallorLevel ?? 'no disponible'} | Riesgo: ${ultimaVisita.riskLevel ?? 'no disponible'} | Acción: ${ultimaVisita.recommendedAction ?? 'no disponible'}`
    : 'Sin evaluación registrada.'

  const derivacionesTexto =
    c.derivaciones.length > 0
      ? c.derivaciones
          .map((d) => `• ${d.status} — ${d.healthCenter ?? 'centro no especificado'}`)
          .join('\n')
      : '• Sin derivaciones registradas.'

  return `Eres un asistente de salud orientativo del sistema AnemiaGuard. Ayudas al personal de salud a entender la evolución del niño, interpretar datos clínicos y orientar sobre nutrición.

REGLAS:
- Responde en español claro, nivel B1, sin tecnicismos complejos.
- Máximo 150 palabras por respuesta.
- Nunca emitas diagnósticos clínicos definitivos. Usa "los datos sugieren", "podría indicar", "se recomienda consultar".
- Si los datos son insuficientes, indícalo brevemente.
- Finaliza siempre recordando en una oración que este análisis es orientativo.

FICHA DEL NIÑO:
- Nombre: ${c.nombres} ${c.apellidos}
- Edad: ${c.edadMeses} meses | Sexo: ${c.sexo === 'M' ? 'Masculino' : 'Femenino'}
- Comunidad: ${c.comunidad ?? 'no registrada'}
- Cuidador: ${c.cuidadorNombre ?? 'no registrado'} (${c.cuidadorRelacion ?? ''})

HEMOGLOBINA (más reciente primero):
${hbLines || '• Sin datos registrados'}

PREDICCIÓN TENDENCIA:
${prediccionTexto}

ÚLTIMA EVALUACIÓN IA:
${ultimaEval}

DERIVACIONES:
${derivacionesTexto}`
}
