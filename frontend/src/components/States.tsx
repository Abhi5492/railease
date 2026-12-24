import { motion } from 'motion/react'
import type { ReactNode } from 'react'
import { AlertTriangle, RotateCw } from 'lucide-react'
import { cn } from '../lib/format'

export function Skeleton({ className }: { className?: string }) {
  return <div className={cn('skeleton rounded-xl', className)} />
}

/** Friendly empty state with a gently floating icon. */
export function EmptyState({ icon, title, children }: { icon: ReactNode; title: string; children?: ReactNode }) {
  return (
    <div className="glass flex flex-col items-center rounded-3xl px-6 py-16 text-center">
      <motion.div
        animate={{ y: [0, -8, 0] }}
        transition={{ duration: 3.2, repeat: Infinity, ease: 'easeInOut' }}
        className="grid h-16 w-16 place-items-center rounded-2xl bg-panel-hi text-signal ring-1 ring-line-hi"
      >
        {icon}
      </motion.div>
      <h3 className="mt-5 font-display text-xl font-semibold">{title}</h3>
      {children && <div className="mt-2 max-w-md text-sm text-muted">{children}</div>}
    </div>
  )
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="glass flex flex-col items-center rounded-3xl border-danger/30 px-6 py-12 text-center">
      <AlertTriangle className="text-danger" />
      <p className="mt-3 max-w-md text-sm text-muted">{message}</p>
      {onRetry && (
        <button onClick={onRetry} className="mt-5 inline-flex items-center gap-2 rounded-xl border border-line-hi px-4 py-2 text-sm hover:bg-panel">
          <RotateCw size={14} /> Try again
        </button>
      )}
    </div>
  )
}
