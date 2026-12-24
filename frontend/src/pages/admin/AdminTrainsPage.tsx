import { motion } from 'motion/react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import NumberFlow from '@number-flow/react'
import { ArrowUpRight, TrainFront } from 'lucide-react'
import { api } from '../../lib/api'
import { EmptyState, ErrorState, Skeleton } from '../../components/States'

export function AdminTrainsPage() {
  const trains = useQuery({ queryKey: ['trains'], queryFn: api.trains })

  if (trains.isLoading) return <div className="grid gap-4 md:grid-cols-3">{[0, 1, 2].map((i) => <Skeleton key={i} className="h-52 rounded-3xl" />)}</div>
  if (trains.isError) return <ErrorState message={(trains.error as Error).message} onRetry={() => trains.refetch()} />
  if (!trains.data?.length)
    return (
      <EmptyState icon={<TrainFront size={28} />} title="No trains yet">
        Run <code className="rounded bg-panel-hi px-1.5 py-0.5 font-mono text-xs text-fg">python3 scripts/seed.py</code> to load demo trains.
      </EmptyState>
    )

  const totals = trains.data.reduce((a, t) => ({ seats: a.seats + t.seatCount, coaches: a.coaches + t.coachCount }), { seats: 0, coaches: 0 })

  return (
    <>
      <div className="mb-6 grid grid-cols-3 gap-3">
        {[
          { label: 'Trains', value: trains.data.length },
          { label: 'Coaches', value: totals.coaches },
          { label: 'Seats', value: totals.seats },
        ].map((s) => (
          <div key={s.label} className="rounded-2xl border border-line bg-panel px-5 py-4">
            <div className="text-xs uppercase tracking-widest text-muted">{s.label}</div>
            <div className="mt-1 font-display text-3xl font-bold tabular-nums"><NumberFlow value={s.value} /></div>
          </div>
        ))}
      </div>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {trains.data.map((t, i) => (
          <motion.div key={t.id} initial={{ opacity: 0, y: 24 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.07 }} whileHover={{ y: -4 }}>
            <Link to={`/admin/trains/${t.id}`} className="glass group block rounded-3xl p-6 transition-colors hover:border-signal/40">
              <div className="flex items-start justify-between">
                <span className="rounded-lg bg-panel-hi px-2 py-0.5 font-mono text-xs text-signal ring-1 ring-line">{t.number}</span>
                <ArrowUpRight size={18} className="text-dim transition-all group-hover:-translate-y-0.5 group-hover:translate-x-0.5 group-hover:text-signal" />
              </div>
              <h3 className="mt-4 font-display text-xl font-semibold tracking-tight">{t.name}</h3>
              <p className="mt-1 font-mono text-sm text-muted">
                {t.origin ?? '—'} <span className="text-dim">→</span> {t.destination ?? '—'}
              </p>
              <div className="mt-6 grid grid-cols-3 gap-2 border-t border-line pt-4 text-center">
                {[
                  ['Stops', t.stopCount],
                  ['Coaches', t.coachCount],
                  ['Seats', t.seatCount],
                ].map(([k, v]) => (
                  <div key={k}>
                    <div className="font-display text-lg font-bold">{v}</div>
                    <div className="text-[11px] uppercase tracking-wider text-muted">{k}</div>
                  </div>
                ))}
              </div>
            </Link>
          </motion.div>
        ))}
      </div>
    </>
  )
}
