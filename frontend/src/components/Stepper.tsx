import { motion } from 'motion/react'
import { Check } from 'lucide-react'
import { cn } from '../lib/format'

const STEPS = ['Seats', 'Passengers', 'Ticket']

/** Booking progress. The bar fills toward the current step. */
export function Stepper({ current }: { current: number }) {
  return (
    <div className="flex items-center gap-3">
      {STEPS.map((label, i) => {
        const done = i < current
        const active = i === current
        return (
          <div key={label} className="flex flex-1 items-center gap-3 last:flex-none">
            <div className="flex items-center gap-2">
              <motion.span
                initial={false}
                animate={{ scale: active ? 1.08 : 1 }}
                className={cn(
                  'grid h-7 w-7 place-items-center rounded-full text-xs font-bold ring-1',
                  done && 'bg-rail text-ink ring-rail',
                  active && 'bg-signal text-ink ring-signal shadow-[0_0_20px_-4px] shadow-signal',
                  !done && !active && 'bg-panel text-muted ring-line-hi',
                )}
              >
                {done ? <Check size={14} strokeWidth={3} /> : i + 1}
              </motion.span>
              <span className={cn('text-sm font-medium', active ? 'text-fg' : 'text-muted')}>{label}</span>
            </div>
            {i < STEPS.length - 1 && (
              <div className="relative h-px flex-1 bg-line-hi">
                <motion.div
                  className="absolute inset-y-0 left-0 bg-gradient-to-r from-rail to-signal"
                  initial={{ width: 0 }}
                  animate={{ width: done ? '100%' : active ? '50%' : '0%' }}
                  transition={{ duration: 0.6, ease: [0.22, 1, 0.36, 1] }}
                />
              </div>
            )}
          </div>
        )
      })}
    </div>
  )
}
