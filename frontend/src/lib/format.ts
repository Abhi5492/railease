import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'
import { format, parseISO } from 'date-fns'
import type { BerthType, ClassType } from './api'

/** Merge Tailwind classes, letting later ones win (cn("p-2", cond && "p-4")). */
export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

/** "16:55:00" → "16:55" */
export const hhmm = (time: string | null | undefined) => (time ? time.slice(0, 5) : '—')

/** 935 → "15h 35m" */
export function duration(minutes: number) {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return h === 0 ? `${m}m` : m === 0 ? `${h}h` : `${h}h ${m}m`
}

export const isoDate = (d: Date) => format(d, 'yyyy-MM-dd')
export const prettyDate = (iso: string) => format(parseISO(iso), 'EEE, d MMM')

export const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })

export const CLASS_LABEL: Record<ClassType, string> = {
  SLEEPER: 'Sleeper',
  AC3: 'AC 3 Tier',
  AC2: 'AC 2 Tier',
  AC1: 'AC First',
}
export const CLASS_SHORT: Record<ClassType, string> = { SLEEPER: 'SL', AC3: '3A', AC2: '2A', AC1: '1A' }

export const BERTH_LABEL: Record<BerthType, string> = {
  LOWER: 'Lower', MIDDLE: 'Middle', UPPER: 'Upper', SIDE_LOWER: 'Side lower', SIDE_UPPER: 'Side upper',
}
export const BERTH_SHORT: Record<BerthType, string> = {
  LOWER: 'L', MIDDLE: 'M', UPPER: 'U', SIDE_LOWER: 'SL', SIDE_UPPER: 'SU',
}
