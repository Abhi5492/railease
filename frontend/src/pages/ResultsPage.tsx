import { AnimatePresence, LayoutGroup, motion } from 'motion/react'
import { useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { startOfToday } from 'date-fns'
import { ArrowRight, TrainTrack } from 'lucide-react'
import { Page } from '../components/Page'
import { DateStrip } from '../components/DateStrip'
import { TrainCard } from '../components/TrainCard'
import { EmptyState, ErrorState, Skeleton } from '../components/States'
import { api, type SearchResult } from '../lib/api'
import { cn, isoDate, prettyDate } from '../lib/format'

type SortKey = 'departure' | 'duration' | 'price'
const SORTS: { key: SortKey; label: string }[] = [
  { key: 'departure', label: 'Departure' },
  { key: 'duration', label: 'Fastest' },
  { key: 'price', label: 'Cheapest' },
]
const cheapest = (r: SearchResult) => Math.min(...r.classes.map((c) => c.fare ?? Infinity))

export function ResultsPage() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const from = params.get('from') ?? ''
  const to = params.get('to') ?? ''
  const date = params.get('date') ?? isoDate(startOfToday())

  const stations = useQuery({ queryKey: ['stations'], queryFn: api.stations, staleTime: Infinity })
  const results = useQuery({
    queryKey: ['search', from, to, date],
    queryFn: () => api.search(from, to, date),
    enabled: Boolean(from && to),
  })
  const name = (code: string) => stations.data?.find((s) => s.code === code)?.city ?? code

  // Results per route are small (tens of trains), so sorting on the client is instant
  // and the cards glide to their new positions (layout animation).
  const [sort, setSort] = useState<SortKey>('departure')
  const sorted = useMemo(() => {
    const list = [...(results.data ?? [])]
    if (sort === 'duration') list.sort((a, b) => a.durationMinutes - b.durationMinutes)
    else if (sort === 'price') list.sort((a, b) => cheapest(a) - cheapest(b))
    else list.sort((a, b) => a.from.time.localeCompare(b.from.time))
    return list
  }, [results.data, sort])

  return (
    <Page className="pt-8">
      <motion.div layout className="glass sticky top-20 z-30 rounded-3xl p-4 sm:p-5">
        <div className="flex flex-wrap items-center gap-3">
          <h1 className="flex items-center gap-3 font-display text-2xl font-bold tracking-tight sm:text-3xl">
            {name(from)} <ArrowRight className="text-signal" /> {name(to)}
          </h1>
          <span className="rounded-full border border-line px-3 py-1 text-xs text-muted">{prettyDate(date)}</span>
          <button onClick={() => navigate('/')} className="ml-auto text-sm text-muted underline-offset-4 hover:text-fg hover:underline">
            Change route
          </button>
        </div>
        <div className="mt-3">
          <DateStrip value={date} onChange={(d) => navigate(`/search?from=${from}&to=${to}&date=${d}`, { replace: true })} />
        </div>
      </motion.div>

      {results.isSuccess && results.data.length > 1 && (
        <LayoutGroup>
          <div className="mt-5 flex items-center gap-2">
            <span className="text-xs uppercase tracking-widest text-muted">Sort</span>
            <div className="glass flex rounded-xl p-1">
              {SORTS.map((s) => (
                <button key={s.key} onClick={() => setSort(s.key)} className="relative rounded-lg px-3.5 py-1.5 text-sm">
                  {sort === s.key && <motion.span layoutId="sort-pill" className="absolute inset-0 rounded-lg bg-panel-hi ring-1 ring-line-hi" />}
                  <span className={cn('relative', sort === s.key ? 'text-fg' : 'text-muted')}>{s.label}</span>
                </button>
              ))}
            </div>
          </div>
        </LayoutGroup>
      )}

      <div className="mt-6 space-y-4">
        {results.isLoading &&
          Array.from({ length: 3 }, (_, i) => (
            <div key={i} className="glass rounded-3xl p-6">
              <Skeleton className="h-5 w-48" />
              <div className="mt-6 flex justify-between"><Skeleton className="h-10 w-24" /><Skeleton className="h-10 w-24" /></div>
              <div className="mt-6 grid grid-cols-3 gap-2"><Skeleton className="h-20" /><Skeleton className="h-20" /><Skeleton className="h-20" /></div>
            </div>
          ))}

        {results.isError && <ErrorState message={(results.error as Error).message} onRetry={() => results.refetch()} />}

        {results.isSuccess && results.data.length === 0 && (
          <EmptyState icon={<TrainTrack size={28} />} title="No trains on this day">
            Nothing runs from {name(from)} to {name(to)} on {prettyDate(date)}. Try another date above.
          </EmptyState>
        )}

        <AnimatePresence mode="popLayout">
          {sorted.map((r, i) => <TrainCard key={`${r.tripId}-${date}`} r={r} index={i} />)}
        </AnimatePresence>

        {results.isSuccess && results.data.length > 0 && (
          <p className="pt-2 text-center text-xs text-dim">
            {results.data.length} train{results.data.length > 1 ? 's' : ''} · prices per passenger
          </p>
        )}
      </div>
    </Page>
  )
}
