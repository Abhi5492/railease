import { motion } from 'motion/react'
import { addDays, format, isSameDay, parseISO, startOfToday } from 'date-fns'
import { useId } from 'react'
import { cn, isoDate } from '../lib/format'

/**
 * Horizontal strip of the next N days. The highlight glides to the chosen day
 * with a shared-layout animation instead of jumping.
 */
export function DateStrip({ value, onChange, days = 14 }: { value: string; onChange: (iso: string) => void; days?: number }) {
  const id = useId()
  const today = startOfToday()
  const selected = parseISO(value)

  return (
    <div className="no-scrollbar -mx-1 flex gap-1.5 overflow-x-auto px-1 py-1" role="radiogroup" aria-label="Travel date">
      {Array.from({ length: days }, (_, i) => addDays(today, i)).map((d) => {
        const active = isSameDay(d, selected)
        return (
          <button
            key={d.toISOString()}
            type="button"
            role="radio"
            aria-checked={active}
            onClick={() => onChange(isoDate(d))}
            className="relative flex w-14 shrink-0 flex-col items-center rounded-2xl py-2.5 transition-colors hover:bg-panel"
          >
            {active && (
              <motion.span
                layoutId={`${id}-day`}
                className="absolute inset-0 rounded-2xl bg-gradient-to-b from-signal to-signal-deep shadow-[0_8px_30px_-8px] shadow-signal/70"
                transition={{ type: 'spring', stiffness: 450, damping: 34 }}
              />
            )}
            <span className={cn('relative text-[10px] font-semibold uppercase tracking-widest', active ? 'text-ink/70' : 'text-muted')}>
              {isSameDay(d, today) ? 'Today' : format(d, 'EEE')}
            </span>
            <span className={cn('relative font-display text-xl font-bold leading-tight', active ? 'text-ink' : 'text-fg')}>
              {format(d, 'd')}
            </span>
            <span className={cn('relative text-[10px]', active ? 'text-ink/70' : 'text-dim')}>{format(d, 'MMM')}</span>
          </button>
        )
      })}
    </div>
  )
}
