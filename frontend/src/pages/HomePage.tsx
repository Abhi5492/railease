import { motion } from 'motion/react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../lib/api'
import { addDays, startOfToday } from 'date-fns'
import { ArrowRight, Gauge, ShieldCheck, Timer } from 'lucide-react'
import { Page } from '../components/Page'
import { SearchForm } from '../components/SearchForm'
import { RideLine } from '../components/RideLine'
import { isoDate } from '../lib/format'

const HEADLINE = ['Your', 'berth,', 'booked', 'before', 'the', 'chai', 'cools.']

const POPULAR = [
  { from: 'NDLS', to: 'BCT', label: 'Delhi → Mumbai', note: 'Rajdhani · 15h 40m' },
  { from: 'NDLS', to: 'BPL', label: 'Delhi → Bhopal', note: 'Shatabdi · 8h 25m' },
  { from: 'NDLS', to: 'HWH', label: 'Delhi → Kolkata', note: 'Rajdhani · 17h 05m' },
  { from: 'AGC', to: 'JHS', label: 'Agra → Jhansi', note: 'Shatabdi · 2h 50m' },
]

const PROMISES = [
  { icon: ShieldCheck, title: 'Never double-booked', text: 'Every seat is guarded by a database constraint, not just app logic.' },
  { icon: Timer, title: 'Seats held while you pay', text: 'Pick a berth and it’s yours for 5 minutes, with a live countdown.' },
  { icon: Gauge, title: 'Fast by design', text: 'Search and seat maps tuned with indexes, batching and caching.' },
]

export function HomePage() {
  const tomorrow = isoDate(addDays(startOfToday(), 1))
  const stats = useQuery({ queryKey: ['stats'], queryFn: api.stats })
  return (
    <Page className="pt-10 sm:pt-16">
      <section className="relative">
        <motion.div
          initial={{ opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          className="mb-6 inline-flex items-center gap-2 rounded-full border border-line bg-panel px-3 py-1.5 text-xs text-muted"
        >
          <span className="h-1.5 w-1.5 rounded-full bg-rail animate-pulse-dot" />
          {stats.data ? `Live seat maps · ${stats.data.trains} trains · ${stats.data.stations} stations` : 'Live seat maps'}
        </motion.div>

        <h1 className="max-w-4xl font-display text-[clamp(2.6rem,7vw,5.6rem)] font-extrabold leading-[0.95] tracking-[-0.03em]">
          {HEADLINE.map((w, i) => (
            <motion.span
              key={i}
              className={'mr-[0.22em] inline-block ' + (w === 'chai' ? 'bg-gradient-to-r from-signal to-rail bg-clip-text text-transparent' : '')}
              initial={{ opacity: 0, y: 40, filter: 'blur(12px)', rotate: 4 }}
              animate={{ opacity: 1, y: 0, filter: 'blur(0px)', rotate: 0 }}
              transition={{ delay: 0.08 * i, duration: 0.7, ease: [0.22, 1, 0.36, 1] }}
            >
              {w}
            </motion.span>
          ))}
        </h1>
        <motion.p
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ delay: 0.7 }}
          className="mt-5 max-w-xl text-lg text-muted"
        >
          Search Indian trains, see every berth as it really sits in the coach, and book in a few taps. No clutter, no
          surprises.
        </motion.p>
      </section>

      <motion.section
        initial={{ opacity: 0, y: 30, scale: 0.98 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ delay: 0.5, duration: 0.7, ease: [0.22, 1, 0.36, 1] }}
        className="relative z-20 mt-10"
      >
        <SearchForm />
      </motion.section>

      <RideLine />

      <section>
        <h2 className="text-xs font-semibold uppercase tracking-[0.18em] text-muted">Popular tomorrow</h2>
        <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          {POPULAR.map((p, i) => (
            <motion.div key={p.label} initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.9 + i * 0.08 }}>
              <Link
                to={`/search?from=${p.from}&to=${p.to}&date=${tomorrow}`}
                className="glass group flex items-center justify-between rounded-2xl px-5 py-4 transition-colors hover:border-signal/50"
              >
                <span>
                  <span className="block font-display text-base font-semibold">{p.label}</span>
                  <span className="text-xs text-muted">{p.note}</span>
                </span>
                <ArrowRight size={18} className="text-dim transition-all group-hover:translate-x-1 group-hover:text-signal" />
              </Link>
            </motion.div>
          ))}
        </div>
      </section>

      <section className="mt-16 grid gap-4 md:grid-cols-3">
        {PROMISES.map((p, i) => (
          <motion.div
            key={p.title}
            initial={{ opacity: 0, y: 30 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true, margin: '-60px' }}
            transition={{ delay: i * 0.1, duration: 0.6 }}
            className="rounded-3xl border border-line bg-panel p-6"
          >
            <p.icon className="text-signal" size={22} />
            <h3 className="mt-4 font-display text-lg font-semibold">{p.title}</h3>
            <p className="mt-1.5 text-sm text-muted">{p.text}</p>
          </motion.div>
        ))}
      </section>
    </Page>
  )
}
