import { motion } from 'motion/react'
import { Check } from 'lucide-react'
import type { BerthType, CoachMap, SeatState } from '../lib/api'
import { BERTH_LABEL, BERTH_SHORT, cn } from '../lib/format'

type Props = { coach: CoachMap; selected: Set<number>; onToggle: (seat: SeatState) => void }

/**
 * Draws a coach the way it looks inside, not as a table:
 *  - sleeper / AC3: bays of 8 (L M U facing L M U, plus side lower/upper)
 *  - AC2: bays of 6 (no middle berth)
 *  - chair car: rows of seats with an aisle
 * The coach scrolls sideways like walking down the corridor.
 */
export function SeatGrid({ coach, selected, onToggle }: Props) {
  const seats = [...coach.seats].sort((a, b) => Number(a.seatNumber) - Number(b.seatNumber))
  const types = new Set<BerthType>(seats.map((s) => s.berthType))
  const chair = types.size === 1 && types.has('LOWER')
  const bay = types.has('MIDDLE') ? 8 : 6

  return (
    <div className="no-scrollbar overflow-x-auto pb-2">
      <div className="relative inline-flex min-w-full items-stretch gap-3 rounded-[28px] border border-line bg-ink-2/60 p-4 sm:p-5">
        <CoachEnd label="Door" />
        {chair ? <ChairRows seats={seats} selected={selected} onToggle={onToggle} /> : chunk(seats, bay).map((group, i) => (
          <motion.div
            key={i}
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: Math.min(i * 0.04, 0.4) }}
            className="flex flex-col justify-between gap-6 rounded-2xl border border-line/60 bg-panel/40 p-2"
          >
            <div className="flex gap-1.5">
              <Column seats={group.slice(0, bay === 8 ? 3 : 2)} selected={selected} onToggle={onToggle} />
              <Column seats={group.slice(bay === 8 ? 3 : 2, bay === 8 ? 6 : 4)} selected={selected} onToggle={onToggle} />
            </div>
            <div className="text-center text-[9px] uppercase tracking-[0.2em] text-dim">aisle</div>
            <div className="flex justify-center gap-1.5">
              {group.slice(bay === 8 ? 6 : 4).map((s) => (
                <SeatButton key={s.seatId} seat={s} selected={selected.has(s.seatId)} onToggle={onToggle} />
              ))}
            </div>
          </motion.div>
        ))}
        <CoachEnd label="Exit" />
      </div>
    </div>
  )
}

function Column({ seats, selected, onToggle }: { seats: SeatState[]; selected: Set<number>; onToggle: (s: SeatState) => void }) {
  // Upper berth drawn on top, like looking at the bay from the aisle.
  return (
    <div className="flex flex-col-reverse gap-1.5">
      {seats.map((s) => (
        <SeatButton key={s.seatId} seat={s} selected={selected.has(s.seatId)} onToggle={onToggle} />
      ))}
    </div>
  )
}

function ChairRows({ seats, selected, onToggle }: { seats: SeatState[]; selected: Set<number>; onToggle: (s: SeatState) => void }) {
  const perRow = seats.length > 60 ? 5 : 4
  const left = perRow === 5 ? 3 : 2
  return (
    <>
      {chunk(seats, perRow).map((row, i) => (
        <motion.div
          key={i}
          initial={{ opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: Math.min(i * 0.02, 0.4) }}
          className="flex flex-col gap-1.5"
        >
          {row.slice(0, left).map((s) => <SeatButton key={s.seatId} seat={s} selected={selected.has(s.seatId)} onToggle={onToggle} chair />)}
          <div className="h-5" />
          {row.slice(left).map((s) => <SeatButton key={s.seatId} seat={s} selected={selected.has(s.seatId)} onToggle={onToggle} chair />)}
        </motion.div>
      ))}
    </>
  )
}

function SeatButton({ seat, selected, onToggle, chair }: { seat: SeatState; selected: boolean; onToggle: (s: SeatState) => void; chair?: boolean }) {
  const taken = seat.status !== 'AVAILABLE'
  return (
    <motion.button
      type="button"
      disabled={taken}
      onClick={() => onToggle(seat)}
      aria-pressed={selected}
      aria-label={`Seat ${seat.seatNumber}, ${BERTH_LABEL[seat.berthType]}, ${taken ? seat.status.toLowerCase() : selected ? 'selected' : 'available'}`}
      title={`${seat.seatNumber} · ${BERTH_LABEL[seat.berthType]}`}
      whileHover={taken ? undefined : { scale: 1.12, y: -2 }}
      whileTap={taken ? undefined : { scale: 0.88 }}
      animate={selected ? { scale: [1, 1.18, 1] } : { scale: 1 }}
      transition={{ type: 'spring', stiffness: 500, damping: 22 }}
      className={cn(
        'relative grid place-items-center rounded-xl border text-xs font-semibold transition-colors',
        chair ? 'h-11 w-11' : 'h-11 w-14',
        taken && 'cursor-not-allowed border-line bg-[repeating-linear-gradient(135deg,rgba(255,255,255,0.05)_0_6px,transparent_6px_12px)] text-dim',
        !taken && !selected && 'border-rail/35 bg-rail/[0.06] text-fg hover:border-rail hover:shadow-[0_0_18px_-4px] hover:shadow-rail/60',
        selected && 'border-signal bg-gradient-to-b from-signal to-signal-deep text-ink shadow-[0_0_24px_-4px] shadow-signal/80',
      )}
    >
      {selected ? (
        <motion.span initial={{ scale: 0, rotate: -45 }} animate={{ scale: 1, rotate: 0 }} className="flex items-center gap-0.5">
          <Check size={13} strokeWidth={3} />
          {seat.seatNumber}
        </motion.span>
      ) : (
        <span className="leading-none">
          {seat.seatNumber}
          {!chair && <span className="ml-0.5 text-[9px] font-medium text-muted">{BERTH_SHORT[seat.berthType]}</span>}
        </span>
      )}
    </motion.button>
  )
}

function CoachEnd({ label }: { label: string }) {
  return (
    <div className="flex w-8 shrink-0 items-center justify-center rounded-2xl border border-dashed border-line text-[10px] uppercase tracking-[0.25em] text-dim [writing-mode:vertical-rl]">
      {label}
    </div>
  )
}

function chunk<T>(arr: T[], size: number): T[][] {
  const out: T[][] = []
  for (let i = 0; i < arr.length; i += size) out.push(arr.slice(i, i + size))
  return out
}
