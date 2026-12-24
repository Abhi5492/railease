import type { BerthType, ClassType } from './api'

/**
 * The seats picked on the seat map, carried to the passenger page.
 * Kept in sessionStorage so a refresh on the passenger page doesn't lose them.
 */
export type DraftSeat = { seatId: number; coach: string; seatNumber: string; berthType: BerthType }
export type BookingDraft = {
  tripId: number
  trainNumber: string
  trainName: string
  travelDate: string
  from: string
  to: string
  fromSequence: number
  toSequence: number
  classType: ClassType
  fare: number
  seats: DraftSeat[]
}

const KEY = 'railease-draft'

export function saveDraft(d: BookingDraft) {
  try { sessionStorage.setItem(KEY, JSON.stringify(d)) } catch { /* storage may be unavailable */ }
}
export function loadDraft(): BookingDraft | null {
  try { return JSON.parse(sessionStorage.getItem(KEY) ?? 'null') } catch { return null }
}
export function clearDraft() {
  try { sessionStorage.removeItem(KEY) } catch { /* ignore */ }
}

const EMAIL_KEY = 'railease-email'
export const rememberEmail = (e: string) => { try { localStorage.setItem(EMAIL_KEY, e) } catch { /* ignore */ } }
export const recallEmail = () => { try { return localStorage.getItem(EMAIL_KEY) ?? '' } catch { return '' } }
