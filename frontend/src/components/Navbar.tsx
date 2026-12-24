import { motion } from 'motion/react'
import { NavLink, useLocation } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { TrainFront } from 'lucide-react'
import { api } from '../lib/api'
import { cn } from '../lib/format'

const LINKS = [
  { to: '/', label: 'Book' },
  { to: '/my-trips', label: 'My trips' },
  { to: '/admin', label: 'Console' },
]

/** Sticky glass navbar. The active pill slides between links (shared layoutId). */
export function Navbar() {
  const { pathname } = useLocation()
  const health = useQuery({ queryKey: ['health'], queryFn: api.health, refetchInterval: 15_000, retry: false })
  const up = health.isSuccess

  return (
    <header className="sticky top-0 z-40 pt-[env(safe-area-inset-top)]">
      <div className="mx-auto mt-3 flex max-w-6xl items-center justify-between rounded-2xl px-3 py-2 sm:px-4 glass mx-3 sm:mx-auto">
        <NavLink to="/" className="group flex items-center gap-2.5">
          <motion.span
            whileHover={{ rotate: -8, scale: 1.08 }}
            className="grid h-9 w-9 place-items-center rounded-xl bg-gradient-to-br from-signal to-signal-deep text-ink shadow-[0_0_24px_-4px] shadow-signal/60"
          >
            <TrainFront size={18} strokeWidth={2.4} />
          </motion.span>
          <span className="font-display text-lg font-bold tracking-tight">RailEase</span>
        </NavLink>

        <nav className="flex items-center gap-1">
          {LINKS.map((l) => {
            const active = l.to === '/' ? !pathname.startsWith('/admin') && !pathname.startsWith('/my-trips') && !pathname.startsWith('/tickets') : l.to === '/my-trips' ? pathname.startsWith('/my-trips') || pathname.startsWith('/tickets') : pathname.startsWith(l.to)
            return (
              <NavLink key={l.to} to={l.to} className="relative rounded-xl px-3.5 py-2 text-sm font-medium">
                {active && (
                  <motion.span
                    layoutId="nav-pill"
                    className="absolute inset-0 rounded-xl bg-panel-hi ring-1 ring-line-hi"
                    transition={{ type: 'spring', stiffness: 420, damping: 34 }}
                  />
                )}
                <span className={cn('relative', active ? 'text-fg' : 'text-muted hover:text-fg')}>{l.label}</span>
              </NavLink>
            )
          })}
          <span
            title={up ? 'Backend online' : 'Backend offline'}
            className="ml-2 flex items-center gap-1.5 rounded-full border border-line px-2.5 py-1 text-xs text-muted"
          >
            <span className={cn('h-2 w-2 rounded-full', up ? 'bg-rail animate-pulse-dot' : 'bg-danger')} />
            <span className="hidden sm:inline">{up ? 'Live' : 'Offline'}</span>
          </span>
        </nav>
      </div>
    </header>
  )
}
