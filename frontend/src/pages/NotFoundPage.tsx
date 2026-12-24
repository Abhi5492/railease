import { Link } from 'react-router-dom'
import { TrainTrack } from 'lucide-react'
import { Page } from '../components/Page'
import { EmptyState } from '../components/States'

export function NotFoundPage() {
  return (
    <Page className="pt-20">
      <EmptyState icon={<TrainTrack size={28} />} title="This platform doesn’t exist">
        The page you’re looking for isn’t on our route. <Link to="/" className="text-signal underline underline-offset-4">Back to booking</Link>
      </EmptyState>
    </Page>
  )
}
