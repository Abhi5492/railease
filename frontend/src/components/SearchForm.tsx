import { motion } from 'motion/react'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowLeftRight, Search } from 'lucide-react'
import { toast } from 'sonner'
import { api, type Station } from '../lib/api'
import { isoDate } from '../lib/format'
import { startOfToday } from 'date-fns'
import { StationPicker } from './StationPicker'
import { DateStrip } from './DateStrip'
import { Button } from './Button'

type Props = { initialFrom?: string; initialTo?: string; initialDate?: string; compact?: boolean }

/** From ⇄ To + date strip + search. Used on the home page and atop the results. */
export function SearchForm({ initialFrom, initialTo, initialDate }: Props) {
  const navigate = useNavigate()
  const { data: stations = [] } = useQuery({ queryKey: ['stations'], queryFn: api.stations, staleTime: Infinity })
  const byCode = (c?: string) => stations.find((s) => s.code === c) ?? null

  const [from, setFrom] = useState<Station | null>(null)
  const [to, setTo] = useState<Station | null>(null)
  const [date, setDate] = useState(initialDate ?? isoDate(startOfToday()))
  const [spin, setSpin] = useState(0)

  // Fall back to the URL's codes until the user picks something.
  const fromValue = from ?? byCode(initialFrom)
  const toValue = to ?? byCode(initialTo)

  const swap = () => {
    setSpin((s) => s + 180)
    setFrom(toValue)
    setTo(fromValue)
  }

  const submit = (e: React.FormEvent) => {
    e.preventDefault()
    if (!fromValue || !toValue) {
      toast.error('Pick both stations', { description: 'Choose where you start and where you’re going.' })
      return
    }
    navigate(`/search?from=${fromValue.code}&to=${toValue.code}&date=${date}`)
  }

  return (
    <form onSubmit={submit} className="glass rounded-[28px] p-2 shadow-2xl shadow-black/40 sm:p-3">
      <div className="relative flex flex-col gap-1 sm:flex-row sm:items-stretch">
        <StationPicker label="From" value={fromValue} onChange={setFrom} exclude={toValue?.code} />
        <div className="relative z-10 h-px bg-line sm:h-auto sm:w-14 sm:bg-transparent">
          <motion.button
            type="button"
            onClick={swap}
            aria-label="Swap stations"
            animate={{ rotate: spin }}
            whileHover={{ scale: 1.1 }}
            whileTap={{ scale: 0.9 }}
            transition={{ type: 'spring', stiffness: 300, damping: 18 }}
            className="absolute right-4 top-1/2 grid h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-line-hi bg-ink-2 text-signal shadow-lg sm:left-1/2 sm:right-auto sm:-translate-x-1/2"
          >
            <ArrowLeftRight size={18} className="rotate-90 sm:rotate-0" />
          </motion.button>
        </div>
        <StationPicker label="To" value={toValue} onChange={setTo} exclude={fromValue?.code} />
      </div>
      <div className="mt-2 flex flex-col gap-3 border-t border-line px-2 pt-3 lg:flex-row lg:items-center">
        <div className="min-w-0 flex-1">
          <DateStrip value={date} onChange={setDate} />
        </div>
        <Button type="submit" className="h-14 shrink-0 px-8 text-base lg:w-auto">
          <Search size={18} strokeWidth={2.5} /> Search trains
        </Button>
      </div>
    </form>
  )
}
