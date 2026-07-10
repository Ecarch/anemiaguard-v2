'use client'

import { useRef, useState } from 'react'
import type { ChatMessage } from '@/lib/types'

const SUGERENCIAS = [
  { label: '📈 Evolución', pregunta: '¿Cómo va la evolución de hemoglobina de este niño?' },
  { label: '🥦 Nutrición', pregunta: '¿Qué alimentos recomiendas para mejorar sus niveles de hierro?' },
  { label: '🔮 Predicción', pregunta: '¿Cuándo podría alcanzar niveles normales de hemoglobina?' },
]

interface Props {
  ninoId: string
  nombreNino?: string
}

export default function ChatPanel({ ninoId, nombreNino }: Props) {
  const [open, setOpen]         = useState(false)
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [input, setInput]       = useState('')
  const [loading, setLoading]   = useState(false)
  const bottomRef               = useRef<HTMLDivElement>(null)

  async function sendMessage(pregunta: string) {
    if (!pregunta.trim() || loading) return

    const userMsg: ChatMessage = { id: crypto.randomUUID(), role: 'user', content: pregunta }
    const allMessages = [...messages, userMsg]
    setMessages(allMessages)
    setInput('')
    setLoading(true)

    const assistantId = crypto.randomUUID()
    setMessages((prev) => [
      ...prev,
      { id: assistantId, role: 'assistant', content: '' },
    ])

    try {
      const res = await fetch('/api/chat/paciente', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ninoId,
          pregunta,
          historial: allMessages.slice(-8).map((m) => ({ role: m.role, content: m.content })),
        }),
      })

      if (!res.ok || !res.body) {
        throw new Error('Error en la respuesta del servidor')
      }

      const reader  = res.body.getReader()
      const decoder = new TextDecoder()
      let buffer    = ''

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() ?? ''

        for (const line of lines) {
          if (!line.startsWith('data: ')) continue
          const payload = line.slice(6)
          if (payload === '[DONE]') break
          if (payload === '[ERROR]') {
            setMessages((prev) =>
              prev.map((m) =>
                m.id === assistantId
                  ? { ...m, content: 'No se pudo obtener respuesta del asistente. Verifica tu conexión e intenta nuevamente.' }
                  : m
              )
            )
            break
          }
          try {
            const { text } = JSON.parse(payload) as { text: string }
            setMessages((prev) =>
              prev.map((m) =>
                m.id === assistantId ? { ...m, content: m.content + text } : m
              )
            )
          } catch { /* ignorar líneas malformadas */ }
        }
      }
    } catch {
      setMessages((prev) =>
        prev.map((m) =>
          m.id === assistantId
            ? { ...m, content: 'Ocurrió un error al consultar el asistente. Intenta nuevamente.' }
            : m
        )
      )
    } finally {
      setLoading(false)
      setTimeout(() => bottomRef.current?.scrollIntoView({ behavior: 'smooth' }), 50)
    }
  }

  return (
    <>
      {/* Botón flotante */}
      <button
        onClick={() => setOpen(true)}
        aria-label="Abrir asistente IA"
        style={{
          position: 'fixed',
          bottom: 28,
          right: 28,
          zIndex: 50,
          width: 52,
          height: 52,
          borderRadius: '50%',
          background: 'var(--color-clinical, #0E7490)',
          color: '#fff',
          border: 'none',
          cursor: 'pointer',
          fontSize: 22,
          boxShadow: '0 4px 16px rgba(14,116,144,0.4)',
          display: open ? 'none' : 'flex',
          alignItems: 'center',
          justifyContent: 'center',
        }}
      >
        💬
      </button>

      {/* Panel de chat */}
      {open && (
        <div
          style={{
            position: 'fixed',
            bottom: 16,
            right: 16,
            zIndex: 50,
            width: 380,
            maxWidth: 'calc(100vw - 32px)',
            height: 560,
            maxHeight: 'calc(100vh - 32px)',
            display: 'flex',
            flexDirection: 'column',
            background: '#fff',
            borderRadius: 14,
            boxShadow: '0 8px 40px rgba(0,0,0,0.18)',
            border: '1px solid var(--anemia-border, #E2E8F0)',
            overflow: 'hidden',
          }}
        >
          {/* Header */}
          <div
            style={{
              padding: '14px 16px',
              borderBottom: '1px solid var(--anemia-border, #E2E8F0)',
              background: 'var(--color-clinical, #0E7490)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              flexShrink: 0,
            }}
          >
            <div>
              <p style={{ margin: 0, fontSize: 13, fontWeight: 700, color: '#fff' }}>
                Asistente IA
              </p>
              {nombreNino && (
                <p style={{ margin: 0, fontSize: 11, color: 'rgba(255,255,255,0.75)', marginTop: 1 }}>
                  {nombreNino}
                </p>
              )}
            </div>
            <button
              onClick={() => setOpen(false)}
              aria-label="Cerrar asistente"
              style={{
                background: 'rgba(255,255,255,0.15)',
                border: 'none',
                borderRadius: 6,
                color: '#fff',
                cursor: 'pointer',
                padding: '4px 8px',
                fontSize: 14,
                lineHeight: 1,
              }}
            >
              ✕
            </button>
          </div>

          {/* Mensajes */}
          <div
            style={{
              flex: 1,
              overflowY: 'auto',
              padding: '12px 14px',
              display: 'flex',
              flexDirection: 'column',
              gap: 10,
            }}
          >
            {messages.length === 0 && (
              <div style={{ textAlign: 'center', paddingTop: 24 }}>
                <p style={{ fontSize: 28, margin: 0 }}>🩺</p>
                <p style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-primary, #0F172A)', marginTop: 8 }}>
                  Asistente de evolución
                </p>
                <p style={{ fontSize: 12, color: 'var(--text-muted, #64748B)', marginTop: 4, lineHeight: 1.5 }}>
                  Pregunta sobre la evolución del niño, nutrición o predicción de mejora.
                </p>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 6, marginTop: 16 }}>
                  {SUGERENCIAS.map((s) => (
                    <button
                      key={s.label}
                      onClick={() => sendMessage(s.pregunta)}
                      style={{
                        background: '#F0FDFA',
                        border: '1px solid #99F6E4',
                        borderRadius: 8,
                        padding: '8px 12px',
                        fontSize: 12,
                        color: '#0F766E',
                        cursor: 'pointer',
                        textAlign: 'left',
                        fontWeight: 500,
                      }}
                    >
                      {s.label} — <span style={{ fontWeight: 400 }}>{s.pregunta}</span>
                    </button>
                  ))}
                </div>
              </div>
            )}

            {messages.map((m) => (
              <div
                key={m.id}
                style={{
                  display: 'flex',
                  justifyContent: m.role === 'user' ? 'flex-end' : 'flex-start',
                }}
              >
                <div
                  style={{
                    maxWidth: '82%',
                    padding: '9px 12px',
                    borderRadius: m.role === 'user' ? '12px 12px 4px 12px' : '12px 12px 12px 4px',
                    background: m.role === 'user'
                      ? 'var(--color-clinical, #0E7490)'
                      : '#F8FAFC',
                    color: m.role === 'user' ? '#fff' : 'var(--text-primary, #0F172A)',
                    fontSize: 13,
                    lineHeight: 1.55,
                    border: m.role === 'assistant' ? '1px solid var(--anemia-border, #E2E8F0)' : 'none',
                    whiteSpace: 'pre-wrap',
                    wordBreak: 'break-word',
                  }}
                >
                  {m.content === '' && m.role === 'assistant' ? (
                    loading
                      ? <span style={{ opacity: 0.5 }}>Escribiendo…</span>
                      : <span style={{ opacity: 0.6, color: '#EF4444', fontSize: 12 }}>Sin respuesta. Intenta de nuevo.</span>
                  ) : (
                    m.content
                  )}
                </div>
              </div>
            ))}
            <div ref={bottomRef} />
          </div>

          {/* Input */}
          <div
            style={{
              padding: '10px 12px',
              borderTop: '1px solid var(--anemia-border, #E2E8F0)',
              flexShrink: 0,
            }}
          >
            <form
              onSubmit={(e) => { e.preventDefault(); sendMessage(input) }}
              style={{ display: 'flex', gap: 8 }}
            >
              <input
                value={input}
                onChange={(e) => setInput(e.target.value)}
                placeholder="Escribe una pregunta…"
                disabled={loading}
                style={{
                  flex: 1,
                  padding: '8px 12px',
                  border: '1px solid var(--anemia-border, #E2E8F0)',
                  borderRadius: 8,
                  fontSize: 13,
                  outline: 'none',
                  background: '#fff',
                  color: 'var(--text-primary, #0F172A)',
                }}
              />
              <button
                type="submit"
                disabled={loading || !input.trim()}
                style={{
                  padding: '8px 14px',
                  background: loading || !input.trim()
                    ? '#CBD5E1'
                    : 'var(--color-clinical, #0E7490)',
                  color: '#fff',
                  border: 'none',
                  borderRadius: 8,
                  cursor: loading || !input.trim() ? 'not-allowed' : 'pointer',
                  fontSize: 16,
                  flexShrink: 0,
                }}
              >
                ↑
              </button>
            </form>
            <p style={{ margin: '6px 0 0', fontSize: 10, color: 'var(--text-muted, #64748B)', lineHeight: 1.4 }}>
              Este asistente es orientativo. No constituye diagnóstico clínico.
            </p>
          </div>
        </div>
      )}
    </>
  )
}
