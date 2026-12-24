import { motion } from 'motion/react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowRight, Mail, Ticket } from 'lucide-react'
import { Page } from '../components/Page'
import { Button } from '../components/Button'
import { EmptyState, ErrorState, Skeleton } from '../components/States'
import { api } from '../lib/api'
import { recallEmail, rememberEmail } from '../lib/draft'
import { cn, hhmm, prettyDate, rupees } from '../lib/format'

/** Bookings for an email. Login (M5) will replace the email box with "your account". */
export function MyTripsPage() {
  const [input, setInput] = useState(recallEmail)
  const [email, setEmail] = useState(recallEmail)
  const trips = useQuery({ queryKey: ['my-bookings', email], queryFn: () => api.myBookings(email), enabled: Boolean(email) })

  return (
    <Page className="pt-8">
      <h1 className="font-display text-4xl font-bold tracking-tight">My trips</h1>
      <form
        onSubmit={(e) => { e.preventDefault(); setEmail(input.trim()); rememberEmail(input.trim()) }}
        className="glass mt-6 flex flex-wrap items-center gap-3 rounded-2xl p-2 pl-4"
      >
        <Mail size={16} className="text-muted" />
        <input id="trips-email" type="email" value={input} onChange={(e) => setInput(e.target.value)} placeholder="Email used when booking" className="min-w-0 flex-1 bg-transparent py-2 text-sm outline-none" />
        <Button type="submit" className="py-2.5">Show trips</Button>
      </form>

      <div className="mt-6 space-y-3">
        {trips.isLoading && [0, 1].map((i) => <Skeleton key={i} className="h-28 rounded-3xl" />)}
        {trips.isError && <ErrorState message={(trips.error as Error).message} />}
        {trips.isSuccess && trips.data.length === 0 && (
          <EmptyState icon={<Ticket size={28} />} title="No trips yet">No bookings found for {email}.</EmptyState>
        )}
        {trips.data?.map((b, i) => (
          <motion.div key={b.pnr} initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.06 }} whileHover={{ x: 4 }}>
            <Link to={`/tickets/${b.pnr}`} className={cn('glass group flex flex-wrap items-center gap-x-6 gap-y-2 rounded-3xl p-5 transition-colors hover:border-signal/40', b.status === 'CANCELLED' && 'opacity-60')}>
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2 text-xs text-muted">
                  <span className="font-mono text-signal">{b.pnr}</span>
                  <span className={cn('rounded-full px-2 py-0.5 font-semibold', b.status === 'CONFIRMED' ? 'bg-rail/15 text-rail' : 'bg-danger/15 text-danger')}>{b.status}</span>
                </div>
                <div className="mt-1 font-display text-xl font-semibold">{b.from.city} <ArrowRight size={16} className="inline text-signal" /> {b.to.city}</div>
                <div className="text-sm text-muted">{b.trainName} · {prettyDate(b.from.date)} · {hhmm(b.from.time)}</div>
              </div>
              <div className="text-right">
                <div className="font-display text-xl font-bold">{rupees.format(b.totalAmount)}</div>
                <div className="text-xs text-muted">{b.passengers.length} passenger{b.passengers.length > 1 ? 's' : ''}</div>
              </div>
              <ArrowRight size={18} className="text-dim transition-transform group-hover:translate-x-1 group-hover:text-signal" />
            </Link>
          </motion.div>
        ))}
      </div>
    </Page>
  )
}
