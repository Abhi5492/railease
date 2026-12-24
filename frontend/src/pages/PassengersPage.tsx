import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import NumberFlow from '@number-flow/react'
import { ArrowLeft, Armchair, Mail, ShieldCheck } from 'lucide-react'
import { toast } from 'sonner'
import confetti from 'canvas-confetti'
import { Page } from '../components/Page'
import { Stepper } from '../components/Stepper'
import { Button } from '../components/Button'
import { api, ApiRequestError, type Gender } from '../lib/api'
import { clearDraft, loadDraft, recallEmail, rememberEmail } from '../lib/draft'
import { BERTH_LABEL, CLASS_LABEL, cn, prettyDate } from '../lib/format'

type Form = { name: string; age: string; gender: Gender | null }
const GENDERS: { v: Gender; label: string }[] = [
  { v: 'FEMALE', label: 'Female' },
  { v: 'MALE', label: 'Male' },
  { v: 'OTHER', label: 'Other' },
]

export function PassengersPage() {
  // Read once: clearing the draft after booking must not re-render this page into a redirect.
  const [draft] = useState(loadDraft)
  const navigate = useNavigate()
  const qc = useQueryClient()
  const [forms, setForms] = useState<Form[]>(() => draft?.seats.map(() => ({ name: '', age: '', gender: null })) ?? [])
  const [email, setEmail] = useState(recallEmail)
  const [errors, setErrors] = useState<Record<string, string>>({})

  const book = useMutation({
    mutationFn: () =>
      api.createBooking({
        tripId: draft!.tripId,
        fromSequence: draft!.fromSequence,
        toSequence: draft!.toSequence,
        contactEmail: email.trim(),
        passengers: draft!.seats.map((s, i) => ({ seatId: s.seatId, name: forms[i].name.trim(), age: Number(forms[i].age), gender: forms[i].gender! })),
      }),
    onSuccess: (b) => {
      rememberEmail(email.trim())
      clearDraft()
      qc.invalidateQueries({ queryKey: ['seatmap'] })
      qc.invalidateQueries({ queryKey: ['search'] })
      confetti({ particleCount: 140, spread: 80, origin: { y: 0.7 }, colors: ['#ffb547', '#45e3c8', '#e9edf5', '#8b7bff'] })
      navigate(`/tickets/${b.pnr}`, { replace: true })
    },
    onError: (e) => {
      if (e instanceof ApiRequestError && e.code === 'SEAT_UNAVAILABLE') {
        toast.error('Someone just booked one of your seats', { description: 'Pick another seat. The seat map now shows it as booked.' })
        qc.invalidateQueries({ queryKey: ['seatmap'] })
        navigate(-1)
      } else if (e instanceof ApiRequestError && e.fields) {
        setErrors(e.fields)
      } else toast.error('Booking failed', { description: e.message })
    },
  })

  if (!draft) return <Navigate to="/" replace />

  // Client-side checks for instant feedback; the server validates again (never trust the client).
  const validate = () => {
    const errs: Record<string, string> = {}
    forms.forEach((f, i) => {
      if (!f.name.trim()) errs[`p${i}.name`] = 'Enter a name'
      const age = Number(f.age)
      if (!f.age || !Number.isInteger(age) || age < 1 || age > 120) errs[`p${i}.age`] = '1–120'
      if (!f.gender) errs[`p${i}.gender`] = 'Choose one'
    })
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) errs.contactEmail = 'Enter a valid email for your ticket'
    setErrors(errs)
    return Object.keys(errs).length === 0
  }

  const set = (i: number, patch: Partial<Form>) => setForms((fs) => fs.map((f, j) => (j === i ? { ...f, ...patch } : f)))
  const total = draft.fare * draft.seats.length

  return (
    <Page className="pt-8">
      <button onClick={() => navigate(-1)} className="mb-5 inline-flex items-center gap-1.5 text-sm text-muted hover:text-fg">
        <ArrowLeft size={16} /> Back to seats
      </button>
      <div className="glass mb-8 rounded-2xl px-5 py-4"><Stepper current={1} /></div>

      <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_22rem]">
        <form
          id="passengers"
          onSubmit={(e) => { e.preventDefault(); if (validate()) book.mutate() }}
          className="flex flex-col gap-4"
        >
          <h1 className="font-display text-3xl font-bold tracking-tight">Who’s travelling?</h1>
          {draft.seats.map((s, i) => (
            <motion.fieldset
              key={s.seatId}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: i * 0.08 }}
              className="glass rounded-3xl p-5"
            >
              <legend className="sr-only">Passenger {i + 1}</legend>
              <div className="mb-4 flex items-center gap-3">
                <span className="grid h-10 w-10 place-items-center rounded-xl bg-signal/15 text-signal ring-1 ring-signal/30"><Armchair size={18} /></span>
                <div>
                  <div className="font-display text-lg font-semibold">Passenger {i + 1}</div>
                  <div className="text-xs text-muted">Seat {s.coach}-{s.seatNumber} · {BERTH_LABEL[s.berthType]}</div>
                </div>
              </div>
              <div className="flex flex-col gap-3">
              <div className="grid gap-3 sm:grid-cols-[minmax(0,1fr)_6rem]">
                <Field label="Full name" error={errors[`p${i}.name`] ?? errors[`passengers[${i}].name`]}>
                  <input id={`p${i}-name`} value={forms[i].name} onChange={(e) => set(i, { name: e.target.value })} autoComplete="name" placeholder="As on your ID" className={input(errors[`p${i}.name`])} />
                </Field>
                <Field label="Age" error={errors[`p${i}.age`] ?? errors[`passengers[${i}].age`]}>
                  <input id={`p${i}-age`} inputMode="numeric" value={forms[i].age} onChange={(e) => set(i, { age: e.target.value.replace(/\D/g, '').slice(0, 3) })} placeholder="30" className={input(errors[`p${i}.age`])} />
                </Field>
              </div>
              <Field label="Gender" error={errors[`p${i}.gender`]}>
                <div className="flex gap-1 rounded-xl bg-panel p-1 ring-1 ring-line" role="radiogroup">
                  {GENDERS.map((g) => (
                    <button
                      type="button"
                      key={g.v}
                      role="radio"
                      aria-checked={forms[i].gender === g.v}
                      onClick={() => set(i, { gender: g.v })}
                      className="relative flex-1 rounded-lg py-2 text-sm font-medium"
                    >
                      {forms[i].gender === g.v && (
                        <motion.span layoutId={`g-${s.seatId}`} className="absolute inset-0 rounded-lg bg-gradient-to-b from-signal to-signal-deep" transition={{ type: 'spring', stiffness: 450, damping: 34 }} />
                      )}
                      <span className={cn('relative', forms[i].gender === g.v ? 'text-ink' : 'text-muted')}>{g.label}</span>
                    </button>
                  ))}
                </div>
              </Field>
              </div>
            </motion.fieldset>
          ))}

          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: draft.seats.length * 0.08 }} className="glass rounded-3xl p-5">
            <Field label="Email for your ticket" error={errors.contactEmail}>
              <div className={cn('flex items-center gap-2 rounded-xl border bg-panel px-3', errors.contactEmail ? 'border-danger' : 'border-line focus-within:border-signal')}>
                <Mail size={16} className="text-muted" />
                <input id="contact-email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" placeholder="you@example.com" className="w-full bg-transparent py-2.5 text-sm outline-none" />
              </div>
            </Field>
            <p className="mt-2 text-xs text-muted">We’ll use this to find your bookings under “My trips”.</p>
          </motion.div>
        </form>

        {/* Summary: sticky on desktop. */}
        <aside className="h-fit lg:sticky lg:top-24">
          <div className="glass rounded-3xl p-6">
            <div className="flex items-center gap-2 text-sm text-muted">
              <span className="font-mono text-signal">{draft.trainNumber}</span>· {prettyDate(draft.travelDate)}
            </div>
            <h2 className="mt-1 font-display text-xl font-bold">{draft.trainName}</h2>
            <p className="mt-1 font-mono text-sm text-muted">{draft.from} → {draft.to} · {CLASS_LABEL[draft.classType]}</p>
            <ul className="mt-5 space-y-2 border-t border-line pt-4 text-sm">
              <AnimatePresence initial={false}>
                {draft.seats.map((s) => (
                  <motion.li key={s.seatId} layout className="flex justify-between">
                    <span className="text-muted">Seat {s.coach}-{s.seatNumber}</span>
                    <span className="tabular-nums">₹{draft.fare.toLocaleString('en-IN')}</span>
                  </motion.li>
                ))}
              </AnimatePresence>
            </ul>
            <div className="mt-4 flex items-baseline justify-between border-t border-line pt-4">
              <span className="text-sm text-muted">Total</span>
              <span className="font-display text-3xl font-bold">
                <NumberFlow value={total} locales="en-IN" format={{ style: 'currency', currency: 'INR', maximumFractionDigits: 0 }} />
              </span>
            </div>
            <Button form="passengers" type="submit" disabled={book.isPending} className="mt-5 h-13 w-full text-base">
              {book.isPending ? (
                <><span className="h-4 w-4 animate-spin rounded-full border-2 border-ink border-t-transparent" /> Confirming…</>
              ) : 'Confirm booking'}
            </Button>
            <p className="mt-3 flex items-start gap-2 text-xs text-muted">
              <ShieldCheck size={14} className="mt-0.5 shrink-0 text-rail" />
              Payment arrives in milestone M7. For now, confirming books the seats directly.
            </p>
          </div>
        </aside>
      </div>
    </Page>
  )
}

function Field({ label, error, children }: { label: string; error?: string; children: React.ReactNode }) {
  return (
    <label className="flex flex-col gap-1.5">
      <span className="text-xs font-medium uppercase tracking-wider text-muted">{label}</span>
      {children}
      <AnimatePresence>
        {error && (
          <motion.span initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }} exit={{ opacity: 0, height: 0 }} className="text-xs text-danger">
            {error}
          </motion.span>
        )}
      </AnimatePresence>
    </label>
  )
}

const input = (err?: string) =>
  cn('w-full rounded-xl border bg-panel px-3 py-2.5 text-sm outline-none transition-colors focus:border-signal', err ? 'border-danger' : 'border-line')
