import { useParams } from 'react-router-dom'

export function PatientDetailPage() {
  const { id } = useParams()

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">Patient Details</h1>
          <p className="page-subtitle">Patient ID: {id}</p>
        </div>
        <div className="flex gap-2">
          <a href={`/patients/${id}/edit`} className="btn-secondary">
            Edit Patient
          </a>
        </div>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="text-center py-12 text-gray-500">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
            </svg>
            <p className="mt-2 text-lg">Patient details will be displayed here</p>
            <p className="mt-1">Implement patient EMR view with medical history, appointments, and billing</p>
          </div>
        </div>
      </div>
    </div>
  )
}