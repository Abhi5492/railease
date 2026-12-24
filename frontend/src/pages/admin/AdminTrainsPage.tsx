import { AnimatePresence, motion } from 'motion/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useInfiniteQuery, useQuery, keepPreviousData } from '@tanstack/react-query'
import NumberFlow from '@number-flow/react'
import { ArrowUpRight, Search, TrainFront } from 'lucide-react'
import { api } from '../../lib/api'
import { Button } from '../../components/Button'
import { EmptyState, ErrorState, Skeleton } from '../../components/States'

/** Wait until typing pauses before hitting the API. */
function useDebounced<T>(value: T, ms = 250) {
  const [v, setV] = useState(value)
  useEffect(() => {
    const id = setTimeout(() => setV(value), ms)
    return () => clearTimeout(id)
  }, [value, ms])
  return v
}

export function AdminTrainsPage() {
  const [query, setQuery] = useState('')
  const q = useDebounced(query)
  const stats = useQuery({ queryKey: ['stats'], queryFn: api.stats })

  // Server-side pagination: each "Load more" fetches the next page from the API.
  const trains = useInfiniteQuery({
    queryKey: ['trains', q],
    queryFn: ({ pageParam }) => api.trains(q, pageParam),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
    placeholderData: keepPreviousData,
  })
  const items = trains.data?.pages.flatMap((p) => p.items) ?? []
  const total = trains.data?.pages[0]?.totalItems ?? 0

  return (
    <>
      <div className="mb-6 grid grid-cols-2 gap-3 md:grid-cols-4">
        {[
          { label: 'Trains', value: stats.data?.trains },
          { label: 'Stations', value: stats.data?.stations },
          { label: 'Coaches', value: stats.data?.coaches },
          { label: 'Upcoming trips', value: stats.data?.upcomingTrips },
        ].map((s) => (
          <div key={s.label} className="rounded-2xl border border-line bg-panel px-5 py-4">
            <div className="text-xs uppercase tracking-widest text-muted">{s.label}</div>
            <div className="mt-1 font-display text-3xl font-bold tabular-nums">
              <NumberFlow value={s.value ?? 0} locales="en-IN" />
            </div>
          </div>
        ))}
      </div>

      <div className="mb-5 flex flex-wrap items-center gap-3">
        <div className="glass flex min-w-0 flex-1 items-center gap-2 rounded-2xl px-4">
          <Search size={16} className="text-muted" />
          <input
            id="train-filter"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by train number or name"
            className="w-full bg-transparent py-3 text-sm outline-none"
          />
          {trains.isFetching && <span className="h-3 w-3 animate-spin rounded-full border-2 border-signal border-t-transparent" />}
        </div>
        <span className="text-sm text-muted">
          Showing <span className="text-fg">{items.length}</span> of <span className="text-fg">{total}</span>
        </span>
      </div>

      {trains.isLoading && <div className="grid gap-4 md:grid-cols-3">{[0, 1, 2].map((i) => <Skeleton key={i} className="h-52 rounded-3xl" />)}</div>}
      {trains.isError && <ErrorState message={(trains.error as Error).message} onRetry={() => trains.refetch()} />}
      {trains.isSuccess && items.length === 0 && (
        <EmptyState icon={<TrainFront size={28} />} title={q ? `No train matches “${q}”` : 'No trains yet'}>
          {q ? 'Try a number like 12951 or a name like Rajdhani.' : (
            <>Run <code className="rounded bg-panel-hi px-1.5 py-0.5 font-mono text-xs text-fg">python3 scripts/seed.py</code> to load demo trains.</>
          )}
        </EmptyState>
      )}

      <motion.div layout className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        <AnimatePresence mode="popLayout">
          {items.map((t, i) => (
            <motion.div
              layout
              key={t.id}
              initial={{ opacity: 0, y: 24, scale: 0.97 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, scale: 0.95 }}
              transition={{ delay: (i % 24) * 0.03 }}
              whileHover={{ y: -4 }}
            >
              <Link to={`/admin/trains/${t.id}`} className="glass group block rounded-3xl p-6 transition-colors hover:border-signal/40">
                <div className="flex items-start justify-between">
                  <span className="rounded-lg bg-panel-hi px-2 py-0.5 font-mono text-xs text-signal ring-1 ring-line">{t.number}</span>
                  <ArrowUpRight size={18} className="text-dim transition-all group-hover:-translate-y-0.5 group-hover:translate-x-0.5 group-hover:text-signal" />
                </div>
                <h3 className="mt-4 truncate font-display text-xl font-semibold tracking-tight">{t.name}</h3>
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
        </AnimatePresence>
      </motion.div>

      {trains.hasNextPage && (
        <div className="mt-8 flex justify-center">
          <Button variant="outline" onClick={() => trains.fetchNextPage()} disabled={trains.isFetchingNextPage}>
            {trains.isFetchingNextPage ? 'Loading…' : `Load more (${total - items.length} left)`}
          </Button>
        </div>
      )}
    </>
  )
}
