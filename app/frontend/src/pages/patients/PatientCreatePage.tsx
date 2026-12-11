import { useNavigate } from 'react-router-dom'

export function PatientCreatePage() {
  const navigate = useNavigate()

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">New Patient</h1>
          <p className="page-subtitle">Register a new patient in the system</p>
        </div>
        <button
          onClick={() => navigate(-1)}
          className="btn-secondary"
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 19l-7-7m0 0l7-7m-7 7h18" />
          </svg>
          Back to Patients
        </button>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="text-center py-12 text-gray-500">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M18 9v3m0 0v3m0-3h3m-3 0h-3m-2-5a4 4 0 11-8 0 4 4 0 018 0zM3 20a6 6 0 0112 0v1H3v-1zm6-6h6" />
            </svg>
            <p className="mt-2 text-lg">Patient registration form</p>
            <p className="mt-1">Implement multi-step patient creation form with validation</p>
          </div>
        </div>
      </div>
    </div>
  )
}