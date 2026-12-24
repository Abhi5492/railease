import { AnimatePresence } from 'motion/react'
import { Route, Routes, useLocation } from 'react-router-dom'
import { Aurora } from './components/Aurora'
import { Navbar } from './components/Navbar'
import { HomePage } from './pages/HomePage'
import { ResultsPage } from './pages/ResultsPage'
import { SeatMapPage } from './pages/SeatMapPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { PassengersPage } from './pages/PassengersPage'
import { TicketPage } from './pages/TicketPage'
import { MyTripsPage } from './pages/MyTripsPage'
import { AdminLayout } from './pages/admin/AdminLayout'
import { AdminTrainsPage } from './pages/admin/AdminTrainsPage'
import { AdminTrainDetailPage } from './pages/admin/AdminTrainDetailPage'
import { AdminStationsPage } from './pages/admin/AdminStationsPage'

/**
 * Routes are keyed by their top-level section, so moving between pages animates
 * (exit → enter), while changing only the query string (e.g. a new date on the
 * results page) updates in place without a full page transition.
 */
export default function App() {
  const location = useLocation()
  const section = location.pathname.startsWith('/admin') ? '/admin' : location.pathname

  return (
    <>
      <Aurora />
      <Navbar />
      <AnimatePresence mode="wait">
        <Routes location={location} key={section}>
          <Route path="/" element={<HomePage />} />
          <Route path="/search" element={<ResultsPage />} />
          <Route path="/trips/:tripId" element={<SeatMapPage />} />
          <Route path="/book" element={<PassengersPage />} />
          <Route path="/tickets/:pnr" element={<TicketPage />} />
          <Route path="/my-trips" element={<MyTripsPage />} />
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<AdminTrainsPage />} />
            <Route path="trains/:id" element={<AdminTrainDetailPage />} />
            <Route path="stations" element={<AdminStationsPage />} />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </AnimatePresence>
    </>
  )
}
