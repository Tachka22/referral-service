import { ArrowUpRight, Check, Copy } from 'lucide-react'
import { useEffect, useRef, useState, type ReactNode } from 'react'

export function Brand() {
  return <div className="brand">
    <span className="brand-icon">C</span>
    <span>Команда №7</span>
  </div>
}

export function Avatar({ login, id }: { login?: string; id: string }) {
  const palette = Array.from(login || id).reduce((sum, letter) => sum + letter.charCodeAt(0), 0) % 4
  return <span aria-hidden="true" className={`avatar avatar-${palette}`}>
    {login ? Array.from(login).slice(0, 2).join('').toLocaleUpperCase('ru') : 'ID'}
  </span>
}

export function CopyButton({ value, label, iconOnly = false }: {
  value: string
  label: string
  iconOnly?: boolean
}) {
  const [status, setStatus] = useState<'idle' | 'copied' | 'failed'>('idle')

  useEffect(() => {
    if (status === 'idle') return
    const timer = window.setTimeout(() => setStatus('idle'), 2400)
    return () => window.clearTimeout(timer)
  }, [status])

  async function copy() {
    try {
      await navigator.clipboard.writeText(value)
      setStatus('copied')
    } catch {
      setStatus('failed')
    }
  }

  const title = status === 'copied' ? 'Скопировано' : label
  return <>
    <button type="button" className={iconOnly ? 'button button-icon' : 'button button-secondary'}
      aria-label={title} title={title} onClick={copy}>
      {status === 'copied' ? <Check size={16} /> : <Copy size={16} />}
      {!iconOnly && title}
    </button>
    <span className="sr-only" aria-live="polite">
      {status === 'failed' ? 'Автоматическое копирование недоступно.' : status === 'copied' ? title : ''}
    </span>
  </>
}

export function Panel({ title, action, children, className = '' }: {
  title: string
  action?: ReactNode
  children: ReactNode
  className?: string
}) {
  return <section className={`panel ${className}`}>
    <div className="panel-heading"><h2>{title}</h2>{action}</div>
    {children}
  </section>
}

export function TextLink({ onClick, children }: { onClick: () => void; children: ReactNode }) {
  return <button type="button" className="text-link" onClick={onClick}>
    {children}<ArrowUpRight size={15} />
  </button>
}

export function Empty({ icon, title, children }: { icon: ReactNode; title: string; children?: ReactNode }) {
  return <div className="empty">
    <span className="empty-icon">{icon}</span>
    <p>{title}</p>
    {children && <div>{children}</div>}
  </div>
}

export function Dialog({ title, onClose, children }: {
  title: string
  onClose: () => void
  children: ReactNode
}) {
  const ref = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = ref.current
    dialog?.showModal()
    return () => { dialog?.close() }
  }, [])

  return <dialog ref={ref} aria-labelledby="dialog-title" onCancel={(event) => {
    event.preventDefault()
    onClose()
  }}>
    <h2 id="dialog-title">{title}</h2>
    {children}
  </dialog>
}
