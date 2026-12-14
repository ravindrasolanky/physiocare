import { useParams, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { patientApi } from '@/api/patientApi'

export function PatientDetailPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const patientId = Number(id)

  const { data: patient, isLoading, error } = useQuery({
    queryKey: ['patient', patientId],
    queryFn: () => patientApi.getById(patientId),
    enabled: !isNaN(patientId),
  })

  if (isLoading) {
    return (
      <div className="space-y-6">
        <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="page-title">Patient Details</h1>
            <p className="page-subtitle">Loading patient...</p>
          </div>
        </div>
        <div className="card">
          <div className="card-body">
            <div className="text-center py-12">
              <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary mx-auto"></div>
              <p className="mt-2 text-gray-500">Loading patient details...</p>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (error || !patient) {
    return (
      <div className="space-y-6">
        <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="page-title">Patient Details</h1>
            <p className="page-subtitle">Patient not found</p>
          </div>
        </div>
        <div className="card">
          <div className="card-body text-center py-12">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
            </svg>
            <p className="mt-2 text-lg text-gray-900">Patient Not Found</p>
            <p className="mt-1 text-gray-500">The patient you're looking for doesn't exist or has been removed.</p>
            <button
              onClick={() => navigate('/patients')}
              className="mt-4 btn-primary"
            >
              Back to Patients
            </button>
          </div>
        </div>
      </div>
    )
  }

  const formatDate = (dateStr: string | undefined) => {
    if (!dateStr) return '—'
    try {
      return new Date(dateStr).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
    } catch {
      return dateStr
    }
  }

  const formatDateTime = (dateStr: string | undefined) => {
    if (!dateStr) return '—'
    try {
      return new Date(dateStr).toLocaleString('en-US', { month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit', hour12: true })
    } catch {
      return dateStr
    }
  }

  const getStatusBadge = (status: string) => {
    switch (status) {
      case 'ACTIVE':
        return 'badge-success'
      case 'DISCHARGED':
        return 'badge-warning'
      case 'INACTIVE':
        return 'badge-secondary'
      default:
        return 'badge-secondary'
    }
  }

  const getGenderLabel = (gender: string) => {
    switch (gender) {
      case 'MALE':
        return 'Male'
      case 'FEMALE':
        return 'Female'
      case 'OTHER':
        return 'Other'
      default:
        return gender
    }
  }

  const renderField = (label: string, value: string | number | React.ReactNode | undefined | null, colSpan = 1) => {
    if (value === undefined || value === null || value === '') {
      return (
        <div className={colSpan === 2 ? 'md:col-span-2' : ''}>
          <p className="text-sm font-medium text-gray-500">{label}</p>
          <p className="mt-1 text-gray-400">—</p>
        </div>
      )
    }
    return (
      <div className={colSpan === 2 ? 'md:col-span-2' : ''}>
        <p className="text-sm font-medium text-gray-500">{label}</p>
        <p className="mt-1 text-gray-900">{String(value)}</p>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">{patient.fullName}</h1>
          <p className="page-subtitle">UID: {patient.patientUid} • ID: {patient.id}</p>
        </div>
        <div className="flex gap-2">
          <a href={`/patients/${patient.id}/edit`} className="btn-secondary">
            <svg className="w-4 h-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M11 5H6a2 2 0 00-2 2v11a2 2 0 002 2h11a2 2 0 002-2v-5m-1.414-9.414a2 2 0 112.828 2.828L11.828 15H9v-2.828l8.586-8.586z" />
            </svg>
            Edit Patient
          </a>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-6">
          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Personal Information</h2>
            </div>
            <div className="card-body">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                {renderField('Patient UID', patient.patientUid)}
                {renderField('Full Name', patient.fullName)}
                {renderField('First Name', patient.firstName)}
                {renderField('Last Name', patient.lastName)}
                {renderField('Gender', getGenderLabel(patient.gender))}
                {renderField('Date of Birth', formatDate(patient.dateOfBirth))}
                {renderField('Age', patient.age ? `${patient.age} years` : undefined)}
                {renderField('Blood Group', patient.bloodGroup)}
                {renderField('Status', (
                  <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${getStatusBadge(patient.status)}`}>
                    {patient.status}
                  </span>
                ), 2)}
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Contact Information</h2>
            </div>
            <div className="card-body">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                {renderField('Phone', patient.phone)}
                {renderField('Email', patient.email)}
                {renderField('Address', patient.address, 2)}
                {patient.latitude && patient.longitude && (
                  <div className="md:col-span-2">
                    <p className="text-sm font-medium text-gray-500">GPS Coordinates</p>
                    <p className="mt-1 text-gray-900">
                      {patient.latitude.toString()}, {patient.longitude.toString()}
                    </p>
                  </div>
                )}
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Emergency Contact</h2>
            </div>
            <div className="card-body">
              <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                {renderField('Contact Name', patient.emergencyContactName)}
                {renderField('Contact Phone', patient.emergencyContactPhone)}
                {renderField('Relation', patient.emergencyContactRelation)}
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Medical History</h2>
            </div>
            <div className="card-body">
              <div className="grid grid-cols-1 gap-6">
                {renderField('Medical History', patient.medicalHistory, 2)}
                {renderField('Surgical History', patient.surgicalHistory, 2)}
                {renderField('Allergies', patient.allergies, 2)}
              </div>
            </div>
          </div>
        </div>

        <div className="space-y-6">
          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Clinic Information</h2>
            </div>
            <div className="card-body">
              <div className="grid grid-cols-1 gap-4">
                {renderField('Clinic ID', patient.clinicId)}
                {renderField('Created At', formatDateTime(patient.createdAt))}
                {renderField('Updated At', formatDateTime(patient.updatedAt))}
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Quick Actions</h2>
            </div>
            <div className="card-body space-y-3">
              <a href={`/patients/${patient.id}/edit`} className="btn-secondary w-full justify-center">
                <svg className="w-4 h-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M11 5H6a2 2 0 00-2 2v11a2 2 0 002 2h11a2 2 0 002-2v-5m-1.414-9.414a2 2 0 112.828 2.828L11.828 15H9v-2.828l8.586-8.586z" />
                </svg>
                Edit Patient
              </a>
              <button className="btn-outline w-full justify-center">
                <svg className="w-4 h-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 7h12m0 0l-4-4m4 4l-4 4m0 6H4m0 0l4 4m-4-4l4-4" />
                </svg>
                New Appointment
              </button>
              <button className="btn-outline w-full justify-center">
                <svg className="w-4 h-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-4.997M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
                </svg>
                New Treatment Session
              </button>
              <button className="btn-outline w-full justify-center">
                <svg className="w-4 h-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
                </svg>
                View Billing
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}