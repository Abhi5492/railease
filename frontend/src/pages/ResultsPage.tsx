import { AnimatePresence, motion } from 'motion/react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { startOfToday } from 'date-fns'
import { ArrowRight, TrainTrack } from 'lucide-react'
import { Page } from '../components/Page'
import { DateStrip } from '../components/DateStrip'
import { TrainCard } from '../components/TrainCard'
import { EmptyState, ErrorState, Skeleton } from '../components/States'
import { api } from '../lib/api'
import { isoDate, prettyDate } from '../lib/format'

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
          {results.data?.map((r, i) => <TrainCard key={`${r.tripId}-${date}`} r={r} index={i} />)}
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
