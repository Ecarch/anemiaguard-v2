interface PageHeaderProps {
  title: string
  description?: string
  action?: React.ReactNode
}

export function PageHeader({ title, description, action }: PageHeaderProps) {
  return (
    <div className="flex items-start justify-between mb-5">
      <div>
        <h1
          className="text-[18px] font-bold leading-snug"
          style={{ color: 'var(--text-primary)', letterSpacing: '-0.015em' }}
        >
          {title}
        </h1>
        {description && (
          <p className="text-[13px] mt-0.5" style={{ color: 'var(--text-muted)' }}>
            {description}
          </p>
        )}
      </div>
      {action && <div className="flex-shrink-0 ml-4">{action}</div>}
    </div>
  )
}
