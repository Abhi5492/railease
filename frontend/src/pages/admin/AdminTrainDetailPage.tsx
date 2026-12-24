import { motion } from 'motion/react'
import { useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addDays, format, parseISO, startOfToday } from 'date-fns'
import { ArrowLeft, CalendarPlus } from 'lucide-react'
import { toast } from 'sonner'
import { api, type ClassType } from '../../lib/api'
import { CLASS_LABEL, cn, hhmm, isoDate, rupees } from '../../lib/format'
import { Button } from '../../components/Button'
import { ErrorState, Skeleton } from '../../components/States'

export function AdminTrainDetailPage() {
  const id = Number(useParams().id)
  const qc = useQueryClient()
  const today = startOfToday()
  const windowEnd = isoDate(addDays(today, 59))

  const train = useQuery({ queryKey: ['train', id], queryFn: () => api.train(id) })
  const fares = useQuery({ queryKey: ['fares', id], queryFn: () => api.fares(id) })
  const trips = useQuery({ queryKey: ['trips', id], queryFn: () => api.trips(id, isoDate(today), windowEnd) })

  const [fromDate, setFromDate] = useState(isoDate(today))
  const [toDate, setToDate] = useState(isoDate(addDays(today, 29)))
  const schedule = useMutation({
    mutationFn: () => api.scheduleTrips(id, { fromDate, toDate }),
    onSuccess: (r) => {
      toast.success(`${r.created} trip${r.created === 1 ? '' : 's'} scheduled`, { description: r.skipped ? `${r.skipped} day(s) already had a trip.` : undefined })
      qc.invalidateQueries({ queryKey: ['trips', id] })
    },
    onError: (e: Error) => toast.error('Couldn’t schedule trips', { description: e.message }),
  })

  const classes = useMemo(() => [...new Set(fares.data?.map((f) => f.classType))] as ClassType[], [fares.data])
  const [cls, setCls] = useState<ClassType | null>(null)
  const activeCls = cls ?? classes[0]

  if (train.isLoading) return <Skeleton className="h-[32rem] rounded-3xl" />
  if (train.isError) return <ErrorState message={(train.error as Error).message} />
  const t = train.data!
  const scheduled = new Set(trips.data?.map((x) => x.travelDate))

  return (
    <div>
      <Link to="/admin" className="mb-4 inline-flex items-center gap-1.5 text-sm text-muted hover:text-fg">
        <ArrowLeft size={16} /> All trains
      </Link>
      <div className="flex flex-wrap items-baseline gap-3">
        <span className="rounded-lg bg-panel-hi px-2 py-0.5 font-mono text-sm text-signal ring-1 ring-line">{t.number}</span>
        <h2 className="font-display text-3xl font-bold tracking-tight">{t.name}</h2>
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.4fr)]">
        {/* Route timeline: the line grows down, stops pop in one by one. */}
        <section className="glass h-fit rounded-3xl p-6">
          <h3 className="text-xs font-semibold uppercase tracking-[0.18em] text-muted">Route</h3>
          <ol className="relative mt-5">
            <motion.span
              className="absolute left-[7px] top-2 w-0.5 origin-top bg-gradient-to-b from-signal via-signal/60 to-rail"
              style={{ bottom: 8 }}
              initial={{ scaleY: 0 }}
              animate={{ scaleY: 1 }}
              transition={{ duration: 1.1, ease: [0.65, 0, 0.35, 1] }}
            />
            {t.route.map((s, i) => (
              <motion.li
                key={s.sequence}
                initial={{ opacity: 0, x: -10 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: 0.15 + i * (1 / t.route.length) }}
                className="relative flex gap-4 pb-6 last:pb-0"
              >
                <span className={cn('relative z-10 mt-1 h-4 w-4 shrink-0 rounded-full border-2 bg-ink', i === 0 ? 'border-signal' : i === t.route.length - 1 ? 'border-rail' : 'border-fg/70')} />
                <div className="min-w-0 flex-1">
                  <div className="flex items-baseline justify-between gap-2">
                    <span className="truncate font-medium">{s.stationName}</span>
                    <span className="font-mono text-xs text-signal">{s.stationCode}</span>
                  </div>
                  <div className="mt-0.5 flex gap-4 font-mono text-xs text-muted">
                    <span>arr {hhmm(s.arrivalTime)}</span>
                    <span>dep {hhmm(s.departureTime)}</span>
                    <span className="ml-auto">{s.distanceKm} km</span>
                  </div>
                </div>
              </motion.li>
            ))}
          </ol>
        </section>

        <div className="flex flex-col gap-6">
          {/* Coaches as little train cars. */}
          <section className="glass rounded-3xl p-6">
            <h3 className="text-xs font-semibold uppercase tracking-[0.18em] text-muted">Rake · {t.coaches.length} coaches</h3>
            <div className="no-scrollbar mt-4 flex items-end gap-1.5 overflow-x-auto pb-1">
              <div className="h-12 w-10 shrink-0 rounded-l-[18px] rounded-r-md bg-gradient-to-br from-signal to-signal-deep" title="Engine" />
              {t.coaches.map((c, i) => (
                <motion.div
                  key={c.id}
                  initial={{ opacity: 0, x: 30 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: 0.2 + i * 0.06, type: 'spring', stiffness: 260, damping: 22 }}
                  className="flex h-12 min-w-20 shrink-0 flex-col justify-center rounded-md border border-line-hi bg-panel-hi px-3"
                >
                  <span className="font-display text-sm font-bold">{c.code}</span>
                  <span className="text-[10px] text-muted">{c.classType} · {c.seats.length}</span>
                </motion.div>
              ))}
            </div>
          </section>

          {/* Fares by class. */}
          <section className="glass rounded-3xl p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h3 className="text-xs font-semibold uppercase tracking-[0.18em] text-muted">Fares</h3>
              <div className="flex gap-1 rounded-xl bg-panel p-1">
                {classes.map((c) => (
                  <button key={c} onClick={() => setCls(c)} className="relative rounded-lg px-3 py-1 text-xs font-medium">
                    {c === activeCls && <motion.span layoutId="fare-cls" className="absolute inset-0 rounded-lg bg-panel-hi ring-1 ring-line-hi" />}
                    <span className={cn('relative', c === activeCls ? 'text-fg' : 'text-muted')}>{CLASS_LABEL[c]}</span>
                  </button>
                ))}
              </div>
            </div>
            <div className="mt-4 max-h-64 overflow-auto rounded-2xl border border-line">
              <table className="w-full text-sm">
                <thead className="sticky top-0 bg-ink-2 text-left text-[11px] uppercase tracking-wider text-muted">
                  <tr><th className="px-4 py-2 font-medium">From</th><th className="px-4 py-2 font-medium">To</th><th className="px-4 py-2 text-right font-medium">Fare</th></tr>
                </thead>
                <tbody>
                  {fares.data?.filter((f) => f.classType === activeCls).map((f) => (
                    <tr key={f.id} className="border-t border-line hover:bg-panel">
                      <td className="px-4 py-2 font-mono">{f.fromStation}</td>
                      <td className="px-4 py-2 font-mono">{f.toStation}</td>
                      <td className="px-4 py-2 text-right tabular-nums">{rupees.format(f.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          {/* Schedule trips + the next 60 days as a heat strip. */}
          <section className="glass rounded-3xl p-6">
            <h3 className="text-xs font-semibold uppercase tracking-[0.18em] text-muted">Schedule</h3>
            <form
              onSubmit={(e) => { e.preventDefault(); schedule.mutate() }}
              className="mt-4 flex flex-wrap items-end gap-3"
            >
              <label className="flex flex-col gap-1 text-xs text-muted">From
                <input id="sched-from" type="date" value={fromDate} min={isoDate(today)} onChange={(e) => setFromDate(e.target.value)} className="rounded-xl border border-line bg-panel px-3 py-2 text-sm text-fg" />
              </label>
              <label className="flex flex-col gap-1 text-xs text-muted">To
                <input id="sched-to" type="date" value={toDate} min={fromDate} onChange={(e) => setToDate(e.target.value)} className="rounded-xl border border-line bg-panel px-3 py-2 text-sm text-fg" />
              </label>
              <Button type="submit" disabled={schedule.isPending} className="py-2.5">
                <CalendarPlus size={16} /> {schedule.isPending ? 'Scheduling…' : 'Schedule trips'}
              </Button>
            </form>
            <div className="mt-5 grid grid-cols-[repeat(20,minmax(0,1fr))] gap-1">
              {Array.from({ length: 60 }, (_, i) => addDays(today, i)).map((d, i) => {
                const on = scheduled.has(isoDate(d))
                return (
                  <motion.div
                    key={i}
                    title={`${format(d, 'EEE d MMM')}: ${on ? 'scheduled' : 'no trip'}`}
                    initial={{ opacity: 0, scale: 0.4 }}
                    animate={{ opacity: 1, scale: 1 }}
                    transition={{ delay: i * 0.008 }}
                    className={cn('aspect-square rounded-[4px]', on ? 'bg-rail/70 shadow-[0_0_10px_-2px] shadow-rail/60' : 'bg-panel-hi')}
                  />
                )
              })}
            </div>
            <p className="mt-2 text-xs text-muted">
              {trips.data?.length ?? 0} of the next 60 days scheduled · through {format(parseISO(windowEnd), 'd MMM')}
            </p>
          </section>
        </div>
      </div>
    </div>
  )
}
