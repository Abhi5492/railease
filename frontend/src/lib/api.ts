// All calls to the backend live here, so components never hardcode URLs.
// Every error from the backend has the same ApiError shape (see ApiExceptionHandler),
// so we turn it into one typed exception the UI can show.

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

// ---------- types mirroring the backend DTOs ----------

export type ClassType = 'SLEEPER' | 'AC3' | 'AC2' | 'AC1'
export type BerthType = 'LOWER' | 'MIDDLE' | 'UPPER' | 'SIDE_LOWER' | 'SIDE_UPPER'

export type Station = { id: number; code: string; name: string; city: string }

export type SearchStop = { code: string; name: string; city: string; date: string; time: string; sequence: number }
export type ClassAvailability = { classType: ClassType; totalSeats: number; availableSeats: number; fare: number | null }
export type SearchResult = {
  tripId: number
  trainNumber: string
  trainName: string
  from: SearchStop
  to: SearchStop
  durationMinutes: number
  distanceKm: number
  classes: ClassAvailability[]
}

export type SeatStatus = 'AVAILABLE' | 'HELD' | 'BOOKED'
export type SeatState = { seatId: number; seatNumber: string; berthType: BerthType; status: SeatStatus }
export type CoachMap = { code: string; classType: ClassType; seats: SeatState[] }
export type SeatMap = { tripId: number; trainNumber: string; trainName: string; travelDate: string; coaches: CoachMap[] }

export type TrainSummary = {
  id: number; number: string; name: string
  coachCount: number; seatCount: number
  origin: string | null; destination: string | null; stopCount: number
}
export type RouteStop = {
  sequence: number; stationCode: string; stationName: string; city: string
  distanceKm: number; arrivalTime: string | null; departureTime: string | null
}
export type Coach = { id: number; code: string; classType: ClassType; seats: { id: number; seatNumber: string; berthType: BerthType }[] }
export type TrainDetail = { id: number; number: string; name: string; route: RouteStop[]; coaches: Coach[] }
export type Fare = {
  id: number; classType: ClassType; fromSequence: number; toSequence: number
  fromStation: string; toStation: string; amount: number
}
export type Gender = 'MALE' | 'FEMALE' | 'OTHER'
export type BookingStop = { code: string; name: string; city: string; date: string; time: string }
export type Passenger = {
  name: string; age: number; gender: Gender; coach: string; seatNumber: string
  berthType: BerthType; classType: ClassType; fare: number
}
export type Booking = {
  pnr: string; status: 'CONFIRMED' | 'CANCELLED'
  trainNumber: string; trainName: string
  from: BookingStop; to: BookingStop; durationMinutes: number
  contactEmail: string; totalAmount: number; createdAt: string
  passengers: Passenger[]
}
export type CreateBooking = {
  tripId: number; fromSequence: number; toSequence: number; contactEmail: string
  passengers: { seatId: number; name: string; age: number; gender: Gender }[]
}

export type PageResponse<T> = { items: T[]; page: number; size: number; totalItems: number; totalPages: number }
export type NetworkStats = { trains: number; coaches: number; stations: number; upcomingTrips: number }

export type Trip = { id: number; travelDate: string; status: 'SCHEDULED' | 'CANCELLED' }

// ---------- error handling ----------

export class ApiRequestError extends Error {
  readonly status: number
  readonly code: string
  readonly fields?: Record<string, string>

  constructor(status: number, code: string, message: string, fields?: Record<string, string>) {
    super(message)
    this.status = status
    this.code = code
    this.fields = fields
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let res: Response
  try {
    res = await fetch(`${API_BASE_URL}${path}`, {
      ...init,
      headers: { 'Content-Type': 'application/json', ...init?.headers },
    })
  } catch {
    throw new ApiRequestError(0, 'NETWORK', 'Can’t reach the RailEase server. Is the backend running on port 8080?')
  }
  if (!res.ok) {
    const body = await res.json().catch(() => null)
    throw new ApiRequestError(res.status, body?.code ?? 'HTTP_' + res.status, body?.message ?? `Request failed (${res.status})`, body?.fields)
  }
  return res.status === 204 ? (undefined as T) : res.json()
}

const json = (body: unknown) => JSON.stringify(body)

// ---------- endpoints ----------

export const api = {
  health: () => request<{ status: string; service: string }>('/api/health'),

  stations: () => request<Station[]>('/api/stations'),
  createStation: (body: { code: string; name: string; city: string }) =>
    request<Station>('/api/admin/stations', { method: 'POST', body: json(body) }),

  search: (from: string, to: string, date: string) =>
    request<SearchResult[]>(`/api/trains/search?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}&date=${date}`),
  seatMap: (tripId: number, classType?: ClassType) =>
    request<SeatMap>(`/api/trips/${tripId}/seatmap${classType ? `?classType=${classType}` : ''}`),

  createBooking: (body: CreateBooking) => request<Booking>('/api/bookings', { method: 'POST', body: json(body) }),
  booking: (pnr: string) => request<Booking>(`/api/bookings/${pnr}`),
  myBookings: (email: string) => request<Booking[]>(`/api/bookings?email=${encodeURIComponent(email)}`),
  cancelBooking: (pnr: string, contactEmail: string) =>
    request<Booking>(`/api/bookings/${pnr}/cancel`, { method: 'POST', body: json({ contactEmail }) }),

  stats: () => request<NetworkStats>('/api/admin/stats'),
  trains: (q: string, page: number, size = 24) =>
    request<PageResponse<TrainSummary>>(`/api/admin/trains?q=${encodeURIComponent(q)}&page=${page}&size=${size}`),
  train: (id: number) => request<TrainDetail>(`/api/admin/trains/${id}`),
  fares: (id: number) => request<Fare[]>(`/api/admin/trains/${id}/fares`),
  trips: (id: number, from: string, to: string) => request<Trip[]>(`/api/admin/trains/${id}/trips?from=${from}&to=${to}`),
  scheduleTrips: (id: number, body: { fromDate: string; toDate: string }) =>
    request<{ created: number; skipped: number }>(`/api/admin/trains/${id}/trips`, { method: 'POST', body: json(body) }),
}
