import { AnimatePresence, LayoutGroup, motion } from 'motion/react'
import { useMemo, useState } from 'react'
import { createPortal } from 'react-dom'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import NumberFlow from '@number-flow/react'
import { ArrowLeft, Armchair, X } from 'lucide-react'
import { toast } from 'sonner'
import { Page } from '../components/Page'
import { Stepper } from '../components/Stepper'
import { saveDraft } from '../lib/draft'
import { SeatGrid } from '../components/SeatGrid'
import { Button } from '../components/Button'
import { ErrorState, Skeleton } from '../components/States'
import { api, type ClassType, type SeatState } from '../lib/api'
import { BERTH_LABEL, CLASS_LABEL, cn, prettyDate } from '../lib/format'

const MAX_SEATS = 6

export function SeatMapPage() {
  const { tripId } = useParams()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const classType = (params.get('class') ?? undefined) as ClassType | undefined
  const from = params.get('from') ?? ''
  const to = params.get('to') ?? ''
  const fromSeq = Number(params.get('fromSeq') ?? 1)
  const toSeq = Number(params.get('toSeq') ?? 2)

  // Refetch every 10 s so seats booked by other people turn striped without a reload.
  const map = useQuery({ queryKey: ['seatmap', tripId, classType], queryFn: () => api.seatMap(Number(tripId), classType), refetchInterval: 10_000 })
  const search = useQuery({
    queryKey: ['search', from, to, map.data?.travelDate],
    queryFn: () => api.search(from, to, map.data!.travelDate),
    enabled: Boolean(from && to && map.data),
  })
  const fare = useMemo(
    () => search.data?.find((r) => r.tripId === Number(tripId))?.classes.find((c) => c.classType === classType)?.fare ?? 0,
    [search.data, tripId, classType],
  )

  const [coachIdx, setCoachIdx] = useState(0)
  const [picked, setPicked] = useState<Map<number, SeatState & { coach: string }>>(new Map())
  const coach = map.data?.coaches[coachIdx]

  const toggle = (seat: SeatState) => {
    setPicked((prev) => {
      const next = new Map(prev)
      if (next.has(seat.seatId)) next.delete(seat.seatId)
      else if (next.size >= MAX_SEATS) {
        toast.warning(`Up to ${MAX_SEATS} seats per booking`)
        return prev
      } else next.set(seat.seatId, { ...seat, coach: coach!.code })
      return next
    })
  }

  const proceed = () => {
    const m = map.data!
    saveDraft({
      tripId: m.tripId, trainNumber: m.trainNumber, trainName: m.trainName, travelDate: m.travelDate,
      from, to, fromSequence: fromSeq, toSequence: toSeq, classType: classType ?? m.coaches[0].classType, fare,
      seats: [...picked.values()].map((s) => ({ seatId: s.seatId, coach: s.coach, seatNumber: s.seatNumber, berthType: s.berthType })),
    })
    navigate('/book')
  }

  return (
    <Page className="pt-8">
      <button onClick={() => navigate(-1)} className="mb-4 inline-flex items-center gap-1.5 text-sm text-muted hover:text-fg">
        <ArrowLeft size={16} /> Back to trains
      </button>
      <div className="glass mb-6 rounded-2xl px-5 py-4"><Stepper current={0} /></div>

      {map.isLoading && <Skeleton className="h-96 rounded-3xl" />}
      {map.isError && <ErrorState message={(map.error as Error).message} onRetry={() => map.refetch()} />}

      {map.data && (
        <>
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <div className="flex items-center gap-2 text-sm text-muted">
                <span className="font-mono text-signal">{map.data.trainNumber}</span>
                <span>·</span>
                <span>{prettyDate(map.data.travelDate)}</span>
                {from && <><span>·</span><span>{from} → {to}</span></>}
              </div>
              <h1 className="mt-1 font-display text-3xl font-bold tracking-tight sm:text-4xl">{map.data.trainName}</h1>
              {classType && <p className="mt-1 text-muted">{CLASS_LABEL[classType]}</p>}
            </div>
            <Legend />
          </div>

          <LayoutGroup>
            <div className="no-scrollbar mt-6 flex gap-2 overflow-x-auto pb-1">
              {map.data.coaches.map((c, i) => {
                const count = [...picked.values()].filter((p) => p.coach === c.code).length
                return (
                  <button
                    key={c.code}
                    onClick={() => setCoachIdx(i)}
                    className="relative shrink-0 rounded-2xl px-5 py-3 text-left"
                  >
                    {i === coachIdx && (
                      <motion.span layoutId="coach-tab" className="absolute inset-0 rounded-2xl border border-signal/50 bg-signal/10" transition={{ type: 'spring', stiffness: 420, damping: 34 }} />
                    )}
                    <span className="relative block font-display text-lg font-bold">{c.code}</span>
                    <span className="relative block text-xs text-muted">{c.seats.length} seats</span>
                    <AnimatePresence>
                      {count > 0 && (
                        <motion.span
                          initial={{ scale: 0 }}
                          animate={{ scale: 1 }}
                          exit={{ scale: 0 }}
                          className="absolute -right-1 -top-1 grid h-5 w-5 place-items-center rounded-full bg-signal text-[10px] font-bold text-ink"
                        >
                          {count}
                        </motion.span>
                      )}
                    </AnimatePresence>
                  </button>
                )
              })}
            </div>
          </LayoutGroup>

          <AnimatePresence mode="wait">
            {coach && (
              <motion.div
                key={coach.code}
                initial={{ opacity: 0, x: 40 }}
                animate={{ opacity: 1, x: 0 }}
                exit={{ opacity: 0, x: -40 }}
                transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
                className="mt-4"
              >
                <SeatGrid coach={coach} selected={new Set(picked.keys())} onToggle={toggle} />
              </motion.div>
            )}
          </AnimatePresence>
        </>
      )}

      {/* Portal: the page wrapper animates with a transform, which would turn
          position:fixed into position:absolute. Rendering into <body> avoids that. */}
      {createPortal(
      <AnimatePresence>
        {picked.size > 0 && (
          <motion.div
            initial={{ y: 140, opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: 140, opacity: 0 }}
            transition={{ type: 'spring', stiffness: 260, damping: 28 }}
            className="fixed inset-x-0 bottom-0 z-40 px-3 pb-[calc(env(safe-area-inset-bottom)+12px)]"
          >
            <div className="glass mx-auto flex max-w-4xl flex-col gap-3 rounded-3xl bg-ink-2/80 p-4 shadow-2xl shadow-black/60 sm:flex-row sm:items-center">
              <div className="flex min-w-0 flex-1 flex-wrap gap-1.5">
                <AnimatePresence mode="popLayout">
                  {[...picked.values()].map((s) => (
                    <motion.button
                      layout
                      key={s.seatId}
                      initial={{ scale: 0.5, opacity: 0 }}
                      animate={{ scale: 1, opacity: 1 }}
                      exit={{ scale: 0.5, opacity: 0 }}
                      onClick={() => toggle(s)}
                      className="group inline-flex items-center gap-1.5 rounded-xl border border-signal/40 bg-signal/10 px-2.5 py-1.5 text-xs"
                      title="Remove"
                    >
                      <Armchair size={13} className="text-signal" />
                      <span className="font-semibold">{s.coach}-{s.seatNumber}</span>
                      <span className="text-muted">{BERTH_LABEL[s.berthType]}</span>
                      <X size={12} className="text-dim group-hover:text-fg" />
                    </motion.button>
                  ))}
                </AnimatePresence>
              </div>
              <div className="flex items-center justify-between gap-4 sm:justify-end">
                <div className="text-right">
                  <div className="text-[11px] uppercase tracking-widest text-muted">Total</div>
                  <div className="font-display text-2xl font-bold">
                    <NumberFlow value={fare * picked.size} locales="en-IN" format={{ style: 'currency', currency: 'INR', maximumFractionDigits: 0 }} />
                  </div>
                </div>
                <Button onClick={proceed} className="h-12 px-6">Continue</Button>
              </div>
            </div>
          </motion.div>
        )}
      </AnimatePresence>,
      document.body,
      )}
    </Page>
  )
}

function Legend() {
  const items = [
    { label: 'Available', cls: 'border-rail/40 bg-rail/10' },
    { label: 'Selected', cls: 'border-signal bg-signal' },
    { label: 'Booked', cls: 'border-line bg-[repeating-linear-gradient(135deg,rgba(255,255,255,0.08)_0_4px,transparent_4px_8px)]' },
  ]
  return (
    <div className="flex gap-4 text-xs text-muted">
      {items.map((i) => (
        <span key={i.label} className="flex items-center gap-1.5">
          <span className={cn('h-4 w-4 rounded-md border', i.cls)} />
          {i.label}
        </span>
      ))}
    </div>
  )
}
