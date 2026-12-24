import { motion } from 'motion/react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { Page } from '../../components/Page'
import { cn } from '../../lib/format'

const TABS = [
  { to: '/admin', label: 'Trains', end: true },
  { to: '/admin/stations', label: 'Stations', end: false },
]

export function AdminLayout() {
  const { pathname } = useLocation()
  return (
    <Page className="pt-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-[0.18em] text-signal">Operations console</p>
          <h1 className="mt-1 font-display text-4xl font-bold tracking-tight">Network</h1>
        </div>
        <div className="glass flex rounded-2xl p-1">
          {TABS.map((t) => {
            const active = t.end ? pathname === t.to || pathname.startsWith('/admin/trains') : pathname.startsWith(t.to)
            return (
              <NavLink key={t.to} to={t.to} end={t.end} className="relative rounded-xl px-4 py-2 text-sm font-medium">
                {active && <motion.span layoutId="admin-tab" className="absolute inset-0 rounded-xl bg-panel-hi ring-1 ring-line-hi" />}
                <span className={cn('relative', active ? 'text-fg' : 'text-muted')}>{t.label}</span>
              </NavLink>
            )
          })}
        </div>
      </div>
      <div className="mt-8">
        <Outlet />
      </div>
    </Page>
  )
}
