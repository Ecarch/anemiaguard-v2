import Link from 'next/link'

export default function IaPage() {
  return (
    <div className="bg-white rounded-[10px] border py-16 text-center"
         style={{ borderColor: 'var(--anemia-border)' }}>
      <p className="text-4xl mb-3">🤖</p>
      <p className="text-[15px] font-semibold mb-1" style={{ color: 'var(--text-primary)' }}>
        Resultados IA
      </p>
      <p className="text-[13px]" style={{ color: 'var(--text-muted)' }}>
        Accede a los resultados por niño desde{' '}
        <Link href="/ninos" style={{ color: 'var(--color-clinical)', fontWeight: 600 }}>
          Niños / Visitas
        </Link>
      </p>
    </div>
  )
}
