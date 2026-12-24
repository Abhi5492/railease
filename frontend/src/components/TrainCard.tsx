import { motion } from 'motion/react'
import { useNavigate } from 'react-router-dom'
import NumberFlow from '@number-flow/react'
import { ArrowRight } from 'lucide-react'
import type { SearchResult } from '../lib/api'
import { CLASS_LABEL, CLASS_SHORT, cn, duration, hhmm, prettyDate } from '../lib/format'

/** One train in the results. Times are the hero; classes are big tap targets. */
export function TrainCard({ r, index }: { r: SearchResult; index: number }) {
  const navigate = useNavigate()
  const open = (cls: string) =>
    navigate(`/trips/${r.tripId}?class=${cls}&from=${r.from.code}&to=${r.to.code}&fromSeq=${r.from.sequence}&toSeq=${r.to.sequence}`)

  return (
    <motion.article
      layout
      initial={{ opacity: 0, y: 24 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: index * 0.07, duration: 0.5, ease: [0.22, 1, 0.36, 1] }}
      whileHover={{ y: -3 }}
      className="glass group rounded-3xl p-5 transition-shadow hover:shadow-[0_20px_60px_-20px] hover:shadow-signal/25 sm:p-6"
    >
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
        <span className="rounded-lg bg-panel-hi px-2 py-0.5 font-mono text-xs text-signal ring-1 ring-line">{r.trainNumber}</span>
        <h3 className="font-display text-lg font-semibold tracking-tight">{r.trainName}</h3>
        <span className="ml-auto text-xs text-muted">{r.distanceKm} km</span>
      </div>

      <div className="mt-5 grid grid-cols-[1fr_auto_1fr] items-center gap-4">
        <div>
          <div className="font-display text-3xl font-bold tabular-nums sm:text-4xl">{hhmm(r.from.time)}</div>
          <div className="mt-1 text-sm text-fg">{r.from.city} <span className="font-mono text-xs text-muted">{r.from.code}</span></div>
          <div className="text-xs text-muted">{prettyDate(r.from.date)}</div>
        </div>
        <div className="flex min-w-24 flex-col items-center sm:min-w-40">
          <span className="text-xs font-medium text-muted">{duration(r.durationMinutes)}</span>
          <div className="relative mt-2 h-px w-full bg-line-hi">
            <span className="absolute -left-1 -top-1 h-2 w-2 rounded-full bg-signal" />
            <span className="absolute -right-1 -top-1 h-2 w-2 rounded-full bg-rail" />
            <motion.span
              className="absolute -top-[3px] h-[7px] w-6 rounded-full bg-gradient-to-r from-transparent to-signal"
              animate={{ left: ['0%', '85%'] }}
              transition={{ duration: 2.4, repeat: Infinity, ease: 'easeInOut', delay: index * 0.2 }}
            />
          </div>
        </div>
        <div className="text-right">
          <div className="font-display text-3xl font-bold tabular-nums sm:text-4xl">{hhmm(r.to.time)}</div>
          <div className="mt-1 text-sm text-fg"><span className="font-mono text-xs text-muted">{r.to.code}</span> {r.to.city}</div>
          <div className="text-xs text-muted">{prettyDate(r.to.date)}</div>
        </div>
      </div>

      <div className="mt-6 grid grid-cols-2 gap-2 sm:grid-cols-4">
        {r.classes.map((c) => {
          const few = c.availableSeats > 0 && c.availableSeats < 20
          return (
            <motion.button
              key={c.classType}
              onClick={() => open(c.classType)}
              disabled={c.fare == null || c.availableSeats === 0}
              whileHover={{ scale: 1.03 }}
              whileTap={{ scale: 0.97 }}
              className="group/c flex flex-col items-start rounded-2xl border border-line bg-panel px-4 py-3 text-left transition-colors hover:border-signal/60 hover:bg-panel-hi disabled:opacity-40"
            >
              <span className="flex w-full items-center justify-between">
                <span className="text-xs font-semibold text-muted">{CLASS_SHORT[c.classType]} · {CLASS_LABEL[c.classType]}</span>
                <ArrowRight size={14} className="text-dim transition-transform group-hover/c:translate-x-0.5 group-hover/c:text-signal" />
              </span>
              <span className="mt-1 font-display text-xl font-bold">
                {c.fare != null ? (
                  <NumberFlow value={c.fare} locales="en-IN" format={{ style: 'currency', currency: 'INR', maximumFractionDigits: 0 }} />
                ) : (
                  '—'
                )}
              </span>
              <span className={cn('mt-0.5 text-xs font-medium', c.availableSeats === 0 ? 'text-danger' : few ? 'text-signal' : 'text-rail')}>
                {c.availableSeats === 0 ? 'Sold out' : few ? `Only ${c.availableSeats} left` : `${c.availableSeats} available`}
              </span>
            </motion.button>
          )
        })}
      </div>
    </motion.article>
  )
}
