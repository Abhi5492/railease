import { AnimatePresence, motion } from 'motion/react'
import { useEffect, useId, useMemo, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { MapPin } from 'lucide-react'
import { api, type Station } from '../lib/api'
import { cn } from '../lib/format'

type Props = {
  label: string
  value: Station | null
  onChange: (s: Station) => void
  exclude?: string
  autoFocus?: boolean
}

/**
 * Accessible combobox: type a code, name or city; arrow keys move, Enter picks,
 * Escape closes. Stations are fetched once and filtered instantly on the client.
 */
export function StationPicker({ label, value, onChange, exclude, autoFocus }: Props) {
  const { data: stations = [] } = useQuery({ queryKey: ['stations'], queryFn: api.stations, staleTime: Infinity })
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)
  const rootRef = useRef<HTMLDivElement>(null)
  const listId = useId()

  const matches = useMemo(() => {
    const q = query.trim().toLowerCase()
    return stations
      .filter((s) => s.code !== exclude)
      .filter((s) => !q || s.code.toLowerCase().startsWith(q) || s.name.toLowerCase().includes(q) || s.city.toLowerCase().includes(q))
      .slice(0, 7)
  }, [stations, query, exclude])

  useEffect(() => setActive(0), [query])

  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      if (!rootRef.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('mousedown', onDown)
    return () => document.removeEventListener('mousedown', onDown)
  }, [])

  const pick = (s: Station) => {
    onChange(s)
    setQuery('')
    setOpen(false)
  }

  const onKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'ArrowDown') { e.preventDefault(); setOpen(true); setActive((a) => Math.min(a + 1, matches.length - 1)) }
    else if (e.key === 'ArrowUp') { e.preventDefault(); setActive((a) => Math.max(a - 1, 0)) }
    else if (e.key === 'Enter' && open && matches[active]) { e.preventDefault(); pick(matches[active]) }
    else if (e.key === 'Escape') setOpen(false)
  }

  return (
    <div ref={rootRef} className="relative min-w-0 flex-1">
      <label className="block rounded-2xl px-4 py-3 transition-colors hover:bg-panel focus-within:bg-panel">
        <span className="text-[11px] font-medium uppercase tracking-[0.14em] text-muted">{label}</span>
        <div className="mt-1 flex items-baseline gap-2">
          <input
            role="combobox"
            aria-expanded={open}
            aria-controls={listId}
            aria-autocomplete="list"
            autoFocus={autoFocus}
            value={open ? query : value ? value.city : ''}
            placeholder={open ? 'Station, city or code' : 'Where?'}
            onFocus={() => { setOpen(true); setQuery('') }}
            onChange={(e) => { setQuery(e.target.value); setOpen(true) }}
            onKeyDown={onKeyDown}
            className="w-full min-w-0 bg-transparent font-display text-2xl font-semibold tracking-tight text-fg placeholder:text-dim outline-none"
          />
          {!open && value && <span className="shrink-0 font-mono text-sm text-signal">{value.code}</span>}
        </div>
        <span className="block truncate text-xs text-muted">{value && !open ? value.name : ' '}</span>
      </label>

      <AnimatePresence>
        {open && (
          <motion.ul
            id={listId}
            role="listbox"
            initial={{ opacity: 0, y: -6, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: -6, scale: 0.98 }}
            transition={{ duration: 0.18 }}
            className="absolute left-0 right-0 top-full z-30 mt-2 origin-top overflow-hidden rounded-2xl border border-line-hi bg-ink-2/95 p-1.5 shadow-2xl shadow-black/60 backdrop-blur-xl"
          >
            {matches.length === 0 && <li className="px-3 py-4 text-sm text-muted">No station matches “{query}”</li>}
            {matches.map((s, i) => (
              <motion.li
                key={s.code}
                role="option"
                aria-selected={i === active}
                initial={{ opacity: 0, x: -6 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: i * 0.025 }}
                onMouseEnter={() => setActive(i)}
                onMouseDown={(e) => { e.preventDefault(); pick(s) }}
                className={cn('relative flex cursor-pointer items-center gap-3 rounded-xl px-3 py-2.5', i === active && 'text-fg')}
              >
                {i === active && (
                  <motion.span layoutId={`${listId}-hl`} className="absolute inset-0 rounded-xl bg-panel-hi" transition={{ type: 'spring', stiffness: 500, damping: 38 }} />
                )}
                <MapPin size={16} className="relative shrink-0 text-muted" />
                <span className="relative min-w-0 flex-1">
                  <span className="block truncate text-sm font-medium">{s.name}</span>
                  <span className="block text-xs text-muted">{s.city}</span>
                </span>
                <span className="relative font-mono text-xs text-signal">{s.code}</span>
              </motion.li>
            ))}
          </motion.ul>
        )}
      </AnimatePresence>
    </div>
  )
}
