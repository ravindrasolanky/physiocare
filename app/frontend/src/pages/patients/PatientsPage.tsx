import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuthStore } from '@/stores/authStore'
import { patientApi, type PatientListItem, type PatientFilterParams, type PatientPage } from '@/api/patientApi'

export function PatientsPage() {
  const queryClient = useQueryClient()
  const { user } = useAuthStore()

  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<string>('')
  const [gender, setGender] = useState<string>('')
  const [page, setPage] = useState(0)
  const [size] = useState(20)

  const fetchPatients = async (): Promise<PatientPage> => {
    const params: PatientFilterParams = {
      page,
      size,
      sort: 'createdAt,desc',
    }
    if (search) params.search = search
    if (status) params.status = status
    if (gender) params.gender = gender

    const response = await patientApi.list(params)
    return response.data
  }

  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['patients', search, status, gender, page, size],
    queryFn: fetchPatients,
    staleTime: 30000,
  })

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    setPage(0)
  }

  const handlePageChange = (newPage: number) => {
    setPage(newPage)
  }

  const handleDelete = async (id: number) => {
    if (!window.confirm('Are you sure you want to delete this patient?')) return

    try {
      await patientApi.delete(id)
      queryClient.invalidateQueries({ queryKey: ['patients'] })
    } catch (err: any) {
      alert(err.response?.data?.detail || 'Failed to delete patient')
    }
  }

  const getStatusBadge = (status: PatientListItem['status']) => {
    switch (status) {
      case 'ACTIVE':
        return <span className="badge-success">Active</span>
      case 'DISCHARGED':
        return <span className="badge-warning">Discharged</span>
      case 'INACTIVE':
        return <span className="badge-error">Inactive</span>
      default:
        return <span className="badge-gray">{status}</span>
    }
  }

  const getGenderBadge = (gender: PatientListItem['gender']) => {
    switch (gender) {
      case 'MALE':
        return <span className="badge-info">Male</span>
      case 'FEMALE':
        return <span className="badge-primary">Female</span>
      case 'OTHER':
        return <span className="badge-gray">Other</span>
      default:
        return <span className="badge-gray">{gender}</span>
    }
  }

  if (isLoading) {
    return (
      <div className="space-y-6">
        <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="page-title">Patients</h1>
            <p className="page-subtitle">Manage patient records and medical history</p>
          </div>
        </div>
        <div className="card">
          <div className="card-body">
            <div className="text-center py-12">
              <svg className="animate-spin mx-auto h-8 w-8 text-primary" fill="none" viewBox="0 0 24 24">
                <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
              </svg>
              <p className="mt-2 text-gray-500">Loading patients...</p>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="space-y-6">
        <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="page-title">Patients</h1>
            <p className="page-subtitle">Manage patient records and medical history</p>
          </div>
        </div>
        <div className="card">
          <div className="card-body">
            <div className="p-4 rounded-lg bg-red-50 border border-red-200 text-red-700">
              <p>Failed to load patients: {error instanceof Error ? error.message : 'Unknown error'}</p>
              <button
                onClick={() => refetch()}
                className="mt-2 btn-primary btn-sm"
              >
                Retry
              </button>
            </div>
          </div>
        </div>
      </div>
    )
  }

  const patients = data?.content || []
  const totalPages = data?.page?.totalPages || 0
  const totalElements = data?.page?.totalElements || 0

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">Patients</h1>
          <p className="page-subtitle">Manage patient records and medical history</p>
        </div>
        {user?.permissions.includes('PATIENT_CREATE') && (
          <Link to="/patients/new" className="btn-primary">
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
            </svg>
            New Patient
          </Link>
        )}
      </div>

      <div className="card">
        <div className="card-body space-y-4">
          <form onSubmit={handleSearch} className="flex flex-col sm:flex-row gap-4">
            <div className="flex-1">
              <label htmlFor="search" className="sr-only">Search patients</label>
              <input
                id="search"
                type="search"
                placeholder="Search by name, UID, phone..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="input"
              />
            </div>
            <div className="flex gap-2">
              <select
                value={status}
                onChange={(e) => { setStatus(e.target.value); setPage(0); }}
                className="input w-auto"
              >
                <option value="">All Status</option>
                <option value="ACTIVE">Active</option>
                <option value="DISCHARGED">Discharged</option>
                <option value="INACTIVE">Inactive</option>
              </select>
              <select
                value={gender}
                onChange={(e) => { setGender(e.target.value); setPage(0); }}
                className="input w-auto"
              >
                <option value="">All Gender</option>
                <option value="MALE">Male</option>
                <option value="FEMALE">Female</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
          </form>

          {patients.length === 0 ? (
            <div className="text-center py-12 text-gray-500">
              <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z" />
              </svg>
              <p className="mt-2 text-lg">No patients found</p>
              <p className="mt-1">{search || status || gender ? 'Try adjusting your filters' : 'Get started by adding your first patient'}</p>
              {user?.permissions.includes('PATIENT_CREATE') && (
                <Link to="/patients/new" className="mt-4 inline-flex items-center gap-2 text-primary hover:underline font-medium">
                  <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
                  </svg>
                  Add Patient
                </Link>
              )}
            </div>
          ) : (
            <>
              <div className="table-container">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Patient UID</th>
                      <th>Name</th>
                      <th>Gender</th>
                      <th>Age</th>
                      <th>Phone</th>
                      <th>Status</th>
                      <th>Created</th>
                      <th className="text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {patients.map((patient) => (
                      <tr key={patient.id}>
                        <td className="font-mono text-sm">{patient.patientUid}</td>
                        <td className="font-medium">{patient.fullName}</td>
                        <td>{getGenderBadge(patient.gender)}</td>
                        <td>{patient.age}</td>
                        <td>{patient.phone}</td>
                        <td>{getStatusBadge(patient.status)}</td>
                        <td className="text-gray-500 whitespace-nowrap">
                          {new Date(patient.createdAt).toLocaleDateString()}
                        </td>
                        <td className="text-right">
                          <div className="flex items-center justify-end gap-2">
                            <Link
                              to={`/patients/${patient.id}`}
                              className="btn-ghost btn-sm"
                              title="View"
                            >
                              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z" />
                              </svg>
                            </Link>
                            {user?.permissions.includes('PATIENT_UPDATE') && (
                              <Link
                                to={`/patients/${patient.id}/edit`}
                                className="btn-ghost btn-sm"
                                title="Edit"
                              >
                                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M11 5H6a2 2 0 00-2 2v11a2 2 0 002 2h11a2 2 0 002-2v-5m-1.414-9.414a2 2 0 112.828 2.828L11.828 15H9v-2.828l8.586-8.586z" />
                                </svg>
                              </Link>
                            )}
                            {user?.permissions.includes('PATIENT_DELETE') && (
                              <button
                                onClick={() => handleDelete(patient.id)}
                                className="btn-ghost btn-sm text-error hover:text-error"
                                title="Delete"
                              >
                                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                                </svg>
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {totalPages > 1 && (
                <div className="flex items-center justify-between">
                  <p className="text-sm text-gray-500">
                    Showing {page * size + 1} to {Math.min((page + 1) * size, totalElements)} of {totalElements} patients
                  </p>
                  <div className="flex gap-2">
                    <button
                      onClick={() => handlePageChange(page - 1)}
                      disabled={page === 0}
                      className="btn-secondary btn-sm"
                    >
                      Previous
                    </button>
                    <button
                      onClick={() => handlePageChange(page + 1)}
                      disabled={page >= totalPages - 1}
                      className="btn-secondary btn-sm"
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  )
}