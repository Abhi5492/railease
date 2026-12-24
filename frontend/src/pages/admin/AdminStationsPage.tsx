import { AnimatePresence, motion } from 'motion/react'
import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Search } from 'lucide-react'
import { toast } from 'sonner'
import { api, ApiRequestError } from '../../lib/api'
import { Button } from '../../components/Button'
import { ErrorState, Skeleton } from '../../components/States'
import { cn } from '../../lib/format'

export function AdminStationsPage() {
  const qc = useQueryClient()
  const stations = useQuery({ queryKey: ['stations'], queryFn: api.stations })
  const [form, setForm] = useState({ code: '', name: '', city: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [filter, setFilter] = useState('')

  const create = useMutation({
    mutationFn: () => api.createStation(form),
    onSuccess: (s) => {
      toast.success(`${s.name} (${s.code}) added`)
      setForm({ code: '', name: '', city: '' })
      setErrors({})
      qc.invalidateQueries({ queryKey: ['stations'] })
    },
    onError: (e) => {
      // Field errors from the backend's VALIDATION_FAILED response land next to each input.
      if (e instanceof ApiRequestError && e.fields) setErrors(e.fields)
      else toast.error(e.message)
    },
  })

  const shown = useMemo(() => {
    const q = filter.toLowerCase()
    return (stations.data ?? []).filter((s) => !q || [s.code, s.name, s.city].some((v) => v.toLowerCase().includes(q)))
  }, [stations.data, filter])

  return (
    <div className="grid gap-6 lg:grid-cols-[minmax(0,22rem)_minmax(0,1fr)]">
      <form
        onSubmit={(e) => { e.preventDefault(); create.mutate() }}
        className="glass h-fit rounded-3xl p-6"
      >
        <h3 className="font-display text-lg font-semibold">Add a station</h3>
        <div className="mt-4 flex flex-col gap-3">
          {(['code', 'name', 'city'] as const).map((f) => (
            <label key={f} className="flex flex-col gap-1">
              <span className="text-xs font-medium uppercase tracking-wider text-muted">{f}</span>
              <input
                id={`station-${f}`}
                value={form[f]}
                onChange={(e) => setForm({ ...form, [f]: f === 'code' ? e.target.value.toUpperCase() : e.target.value })}
                placeholder={{ code: 'NDLS', name: 'New Delhi', city: 'Delhi' }[f]}
                className={cn('rounded-xl border bg-panel px-3 py-2.5 text-sm outline-none transition-colors focus:border-signal', errors[f] ? 'border-danger' : 'border-line')}
              />
              <AnimatePresence>
                {errors[f] && (
                  <motion.span initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }} exit={{ opacity: 0, height: 0 }} className="text-xs text-danger">
                    {errors[f]}
                  </motion.span>
                )}
              </AnimatePresence>
            </label>
          ))}
          <Button type="submit" disabled={create.isPending} className="mt-2">
            <Plus size={16} /> {create.isPending ? 'Adding…' : 'Add station'}
          </Button>
        </div>
      </form>

      <section className="glass rounded-3xl p-6">
        <div className="flex items-center gap-2 rounded-xl border border-line bg-panel px-3">
          <Search size={16} className="text-muted" />
          <input id="station-filter" value={filter} onChange={(e) => setFilter(e.target.value)} placeholder="Filter stations" className="w-full bg-transparent py-2.5 text-sm outline-none" />
          <span className="text-xs text-muted">{shown.length}</span>
        </div>
        {stations.isLoading && <Skeleton className="mt-4 h-64" />}
        {stations.isError && <div className="mt-4"><ErrorState message={(stations.error as Error).message} /></div>}
        <motion.ul layout className="mt-4 grid gap-2 sm:grid-cols-2">
          <AnimatePresence initial={false}>
            {shown.map((s) => (
              <motion.li
                layout
                key={s.code}
                initial={{ opacity: 0, scale: 0.9 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.9 }}
                className="flex items-center gap-3 rounded-2xl border border-line bg-panel px-4 py-3"
              >
                <span className="w-12 shrink-0 font-mono text-sm font-semibold text-signal">{s.code}</span>
                <span className="min-w-0">
                  <span className="block truncate text-sm font-medium">{s.name}</span>
                  <span className="block text-xs text-muted">{s.city}</span>
                </span>
              </motion.li>
            ))}
          </AnimatePresence>
        </motion.ul>
      </section>
    </div>
  )
}
