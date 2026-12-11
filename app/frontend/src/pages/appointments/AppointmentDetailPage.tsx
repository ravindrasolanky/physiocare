import { useParams } from 'react-router-dom'

export function AppointmentDetailPage() {
  const { id } = useParams()

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">Appointment Details</h1>
          <p className="page-subtitle">Appointment ID: {id}</p>
        </div>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="text-center py-12 text-gray-500">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
            </svg>
            <p className="mt-2 text-lg">Appointment details will be displayed here</p>
            <p className="mt-1">Implement appointment detail view with status management</p>
          </div>
        </div>
      </div>
    </div>
  )
}