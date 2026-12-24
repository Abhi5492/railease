import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Copy, TrainFront, XCircle } from 'lucide-react'
import { toast } from 'sonner'
import { Page } from '../components/Page'
import { Stepper } from '../components/Stepper'
import { Button } from '../components/Button'
import { ErrorState, Skeleton } from '../components/States'
import { api } from '../lib/api'
import { BERTH_LABEL, CLASS_LABEL, cn, duration, hhmm, prettyDate, rupees } from '../lib/format'

export function TicketPage() {
  const { pnr = '' } = useParams()
  const qc = useQueryClient()
  const ticket = useQuery({ queryKey: ['booking', pnr], queryFn: () => api.booking(pnr) })
  const [confirming, setConfirming] = useState(false)

  const cancel = useMutation({
    mutationFn: () => api.cancelBooking(pnr, ticket.data!.contactEmail),
    onSuccess: (b) => {
      qc.setQueryData(['booking', pnr], b)
      qc.invalidateQueries({ queryKey: ['seatmap'] })
      qc.invalidateQueries({ queryKey: ['my-bookings'] })
      toast.success('Booking cancelled', { description: 'Your seats are free for others again.' })
      setConfirming(false)
    },
    onError: (e: Error) => toast.error(e.message),
  })

  if (ticket.isLoading) return <Page className="pt-10"><Skeleton className="h-[28rem] rounded-3xl" /></Page>
  if (ticket.isError) return <Page className="pt-10"><ErrorState message={(ticket.error as Error).message} /></Page>
  const b = ticket.data!
  const cancelled = b.status === 'CANCELLED'

  const copy = () => {
    navigator.clipboard?.writeText(b.pnr).then(() => toast.success('PNR copied'), () => toast.error('Copy failed'))
  }

  return (
    <Page className="pt-8">
      <div className="glass mb-8 rounded-2xl px-5 py-4"><Stepper current={cancelled ? 1 : 3} /></div>

      <div className="mb-6 flex items-center gap-4">
        <StatusMark cancelled={cancelled} />
        <div>
          <h1 className="font-display text-3xl font-bold tracking-tight">{cancelled ? 'Booking cancelled' : 'You’re booked!'}</h1>
          <p className="text-muted">{cancelled ? 'These seats have been released.' : `Ticket sent to ${b.contactEmail}`}</p>
        </div>
      </div>

      {/* The ticket: main part + tear-off stub, joined by a perforated edge. */}
      <motion.article
        initial={{ opacity: 0, y: 40, rotateX: 12 }}
        animate={{ opacity: 1, y: 0, rotateX: 0 }}
        transition={{ duration: 0.8, ease: [0.22, 1, 0.36, 1] }}
        style={{ transformPerspective: 1200 }}
        className={cn('relative grid overflow-hidden rounded-[28px] border border-line-hi bg-gradient-to-br from-ink-2 to-ink md:grid-cols-[minmax(0,1fr)_15rem]', cancelled && 'opacity-80')}
      >
        <div className="p-6 sm:p-8">
          <div className="flex flex-wrap items-center gap-3">
            <span className="grid h-9 w-9 place-items-center rounded-xl bg-gradient-to-br from-signal to-signal-deep text-ink"><TrainFront size={18} /></span>
            <div>
              <div className="font-display text-lg font-semibold">{b.trainName}</div>
              <div className="font-mono text-xs text-muted">{b.trainNumber} · {CLASS_LABEL[b.passengers[0].classType]}</div>
            </div>
          </div>

          <div className="mt-8 grid grid-cols-[1fr_auto_1fr] items-end gap-4">
            <div>
              <div className="font-display text-5xl font-extrabold tracking-tight">{b.from.code}</div>
              <div className="mt-1 text-sm">{b.from.city}</div>
              <div className="font-mono text-xs text-muted">{hhmm(b.from.time)} · {prettyDate(b.from.date)}</div>
            </div>
            <div className="pb-6 text-center">
              <div className="text-xs text-muted">{duration(b.durationMinutes)}</div>
              <motion.div className="mt-1 h-px w-16 bg-gradient-to-r from-signal to-rail sm:w-28" initial={{ scaleX: 0 }} animate={{ scaleX: 1 }} transition={{ delay: 0.5, duration: 0.8 }} />
            </div>
            <div className="text-right">
              <div className="font-display text-5xl font-extrabold tracking-tight">{b.to.code}</div>
              <div className="mt-1 text-sm">{b.to.city}</div>
              <div className="font-mono text-xs text-muted">{hhmm(b.to.time)} · {prettyDate(b.to.date)}</div>
            </div>
          </div>

          <table className="mt-8 w-full text-sm">
            <thead className="text-left text-[11px] uppercase tracking-wider text-muted">
              <tr><th className="pb-2 font-medium">Passenger</th><th className="pb-2 font-medium">Seat</th><th className="pb-2 text-right font-medium">Fare</th></tr>
            </thead>
            <tbody>
              {b.passengers.map((p, i) => (
                <motion.tr key={i} initial={{ opacity: 0, x: -10 }} animate={{ opacity: 1, x: 0 }} transition={{ delay: 0.6 + i * 0.08 }} className="border-t border-line">
                  <td className="py-2.5">{p.name} <span className="text-xs text-muted">{p.age}, {p.gender[0]}</span></td>
                  <td className="py-2.5 font-mono">{p.coach}-{p.seatNumber} <span className="font-sans text-xs text-muted">{BERTH_LABEL[p.berthType]}</span></td>
                  <td className="py-2.5 text-right tabular-nums">{rupees.format(p.fare)}</td>
                </motion.tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Stub */}
        <div className="relative flex flex-col justify-between border-t border-dashed border-line-hi p-6 md:border-l md:border-t-0">
          <span aria-hidden className="absolute -left-3 -top-3 hidden h-6 w-6 rounded-full bg-ink md:block" />
          <span aria-hidden className="absolute -bottom-3 -left-3 hidden h-6 w-6 rounded-full bg-ink md:block" />
          <div>
            <div className="text-[11px] uppercase tracking-[0.2em] text-muted">PNR</div>
            <button onClick={copy} className="group mt-1 flex items-center gap-2 font-mono text-2xl font-semibold tracking-wider text-signal">
              {b.pnr} <Copy size={14} className="text-dim group-hover:text-fg" />
            </button>
          </div>
          <Barcode value={b.pnr} />
          <div>
            <div className="text-[11px] uppercase tracking-[0.2em] text-muted">Total paid</div>
            <div className="font-display text-2xl font-bold">{rupees.format(b.totalAmount)}</div>
          </div>
        </div>

        <AnimatePresence>
          {cancelled && (
            <motion.div
              initial={{ scale: 2, opacity: 0, rotate: -30 }}
              animate={{ scale: 1, opacity: 1, rotate: -14 }}
              transition={{ type: 'spring', stiffness: 260, damping: 14 }}
              className="pointer-events-none absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 rounded-xl border-4 border-danger px-6 py-2 font-display text-4xl font-extrabold tracking-widest text-danger"
            >
              CANCELLED
            </motion.div>
          )}
        </AnimatePresence>
      </motion.article>

      <div className="mt-6 flex flex-wrap items-center gap-3">
        <Link to="/my-trips"><Button variant="outline">My trips</Button></Link>
        <Link to="/"><Button variant="ghost">Book another</Button></Link>
        {!cancelled && (
          <div className="ml-auto flex items-center gap-2">
            <AnimatePresence mode="wait">
              {confirming ? (
                <motion.div key="confirm" initial={{ opacity: 0, x: 10 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0 }} className="flex items-center gap-2">
                  <span className="text-sm text-muted">Cancel all seats?</span>
                  <Button variant="ghost" onClick={() => setConfirming(false)}>Keep</Button>
                  <Button onClick={() => cancel.mutate()} disabled={cancel.isPending} className="from-danger to-danger text-ink">
                    {cancel.isPending ? 'Cancelling…' : 'Yes, cancel'}
                  </Button>
                </motion.div>
              ) : (
                <motion.div key="ask" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}>
                  <Button variant="ghost" onClick={() => setConfirming(true)} className="text-danger"><XCircle size={16} /> Cancel booking</Button>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        )}
      </div>
    </Page>
  )
}

/** Big animated status: a check that draws itself, or a cross. */
function StatusMark({ cancelled }: { cancelled: boolean }) {
  return (
    <motion.div
      initial={{ scale: 0 }}
      animate={{ scale: 1 }}
      transition={{ type: 'spring', stiffness: 300, damping: 15 }}
      className={cn('grid h-14 w-14 shrink-0 place-items-center rounded-2xl', cancelled ? 'bg-danger/15 text-danger' : 'bg-rail/15 text-rail shadow-[0_0_40px_-8px] shadow-rail')}
    >
      <svg viewBox="0 0 24 24" className="h-8 w-8" fill="none" stroke="currentColor" strokeWidth={2.6} strokeLinecap="round" strokeLinejoin="round">
        {cancelled ? (
          <motion.path d="M6 6l12 12M18 6L6 18" initial={{ pathLength: 0 }} animate={{ pathLength: 1 }} transition={{ delay: 0.2, duration: 0.5 }} />
        ) : (
          <motion.path d="M4 12.5l5 5L20 6.5" initial={{ pathLength: 0 }} animate={{ pathLength: 1 }} transition={{ delay: 0.25, duration: 0.6, ease: 'easeOut' }} />
        )}
      </svg>
    </motion.div>
  )
}

/** Decorative barcode derived from the PNR digits (same PNR → same bars). */
function Barcode({ value }: { value: string }) {
  // Four bars + gaps per digit, widths from the digit and its position.
  const bars = value.split('').flatMap((d, i) => { const n = Number(d); return [1 + (n % 3), 1, 1 + ((n + i) % 2), 1 + ((n * 7 + i) % 3) > 2 ? 2 : 1] })
  return (
    <div aria-hidden className="my-6 flex h-14 items-stretch">
      {bars.map((w, i) => (
        <motion.span
          key={i}
          className={cn('rounded-sm', i % 2 === 0 ? 'bg-fg/85' : 'bg-transparent')}
          style={{ width: w * 1.6 }}
          initial={{ scaleY: 0 }}
          animate={{ scaleY: 1 }}
          transition={{ delay: 0.4 + i * 0.008 }}
        />
      ))}
    </div>
  )
}
