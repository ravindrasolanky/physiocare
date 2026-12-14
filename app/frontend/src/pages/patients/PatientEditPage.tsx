import { useState, useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { patientApi, type PatientDetail, type PatientUpdateRequest } from '@/api/patientApi'

const patientUpdateSchema = z.object({
  firstName: z.string().min(1, 'First name is required').max(100, 'First name must be 100 characters or less'),
  lastName: z.string().min(1, 'Last name is required').max(100, 'Last name must be 100 characters or less'),
  gender: z.enum(['MALE', 'FEMALE', 'OTHER'], { required_error: 'Gender is required' }),
  dateOfBirth: z.string().min(1, 'Date of birth is required').refine((val) => {
    const date = new Date(val)
    const today = new Date()
    return date < today
  }, 'Date of birth must be in the past'),
  bloodGroup: z.string().max(10, 'Blood group must be 10 characters or less').optional(),
  phone: z.string().min(1, 'Phone is required').regex(/^[0-9]{10}$/, 'Phone must be 10 digits'),
  email: z.string().email('Invalid email address').max(255, 'Email must be 255 characters or less').optional().or(z.literal('')),
  address: z.string().max(500, 'Address must be 500 characters or less').optional(),
  emergencyContactName: z.string().max(100, 'Emergency contact name must be 100 characters or less').optional(),
  emergencyContactPhone: z.string().max(20, 'Emergency contact phone must be 20 characters or less').optional(),
  emergencyContactRelation: z.string().max(50, 'Emergency contact relation must be 50 characters or less').optional(),
  medicalHistory: z.string().max(2000, 'Medical history must be 2000 characters or less').optional(),
  surgicalHistory: z.string().max(2000, 'Surgical history must be 2000 characters or less').optional(),
  allergies: z.string().max(2000, 'Allergies must be 2000 characters or less').optional(),
  status: z.enum(['ACTIVE', 'DISCHARGED', 'INACTIVE'], { required_error: 'Status is required' }),
})

type PatientUpdateFormData = z.infer<typeof patientUpdateSchema>

function mapPatientToFormData(patient: PatientDetail): PatientUpdateFormData {
  return {
    firstName: patient.firstName,
    lastName: patient.lastName,
    gender: patient.gender,
    dateOfBirth: patient.dateOfBirth ? patient.dateOfBirth.split('T')[0] : '',
    bloodGroup: patient.bloodGroup || '',
    phone: patient.phone,
    email: patient.email || '',
    address: patient.address || '',
    emergencyContactName: patient.emergencyContactName || '',
    emergencyContactPhone: patient.emergencyContactPhone || '',
    emergencyContactRelation: patient.emergencyContactRelation || '',
    medicalHistory: patient.medicalHistory || '',
    surgicalHistory: patient.surgicalHistory || '',
    allergies: patient.allergies || '',
    status: patient.status,
  }
}

export function PatientEditPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const patientId = Number(id)

  const { data: patient, isLoading, error: fetchError } = useQuery({
    queryKey: ['patient', patientId],
    queryFn: () => patientApi.getById(patientId),
    enabled: !isNaN(patientId),
  })

  const [localError, setLocalError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    setError,
    reset,
  } = useForm<PatientUpdateFormData>({
    resolver: zodResolver(patientUpdateSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      gender: 'MALE',
      dateOfBirth: '',
      bloodGroup: '',
      phone: '',
      email: '',
      address: '',
      emergencyContactName: '',
      emergencyContactPhone: '',
      emergencyContactRelation: '',
      medicalHistory: '',
      surgicalHistory: '',
      allergies: '',
      status: 'ACTIVE',
    },
  })

  // Reset form when patient data loads
  useEffect(() => {
    if (patient) {
      reset(mapPatientToFormData(patient))
    }
  }, [patient, reset])

  const updateMutation = useMutation({
    mutationFn: (data: PatientUpdateRequest) => patientApi.update(patientId, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['patients'] })
      queryClient.invalidateQueries({ queryKey: ['patient', patientId] })
      navigate(`/patients/${patientId}`)
    },
    onError: (err: any) => {
      const detail = err.response?.data?.detail
      if (detail) {
        setLocalError(detail)
      } else if (err.response?.data?.errors) {
        const fieldErrors = err.response.data.errors
        Object.entries(fieldErrors).forEach(([field, message]) => {
          setError(field as keyof PatientUpdateFormData, { type: 'server', message: message as string })
        })
      } else {
        setLocalError(err.message || 'Failed to update patient')
      }
    },
  })

  const onSubmit = (formData: PatientUpdateFormData) => {
    setLocalError(null)

    const submitData: PatientUpdateRequest = {
      firstName: formData.firstName,
      lastName: formData.lastName,
      gender: formData.gender,
      dateOfBirth: formData.dateOfBirth,
      bloodGroup: formData.bloodGroup || undefined,
      phone: formData.phone,
      email: formData.email || undefined,
      address: formData.address || undefined,
      emergencyContactName: formData.emergencyContactName || undefined,
      emergencyContactPhone: formData.emergencyContactPhone || undefined,
      emergencyContactRelation: formData.emergencyContactRelation || undefined,
      medicalHistory: formData.medicalHistory || undefined,
      surgicalHistory: formData.surgicalHistory || undefined,
      allergies: formData.allergies || undefined,
      status: formData.status,
    }

    updateMutation.mutate(submitData)
  }

  const genderOptions = [
    { value: 'MALE', label: 'Male' },
    { value: 'FEMALE', label: 'Female' },
    { value: 'OTHER', label: 'Other' },
  ]

  const statusOptions = [
    { value: 'ACTIVE', label: 'Active' },
    { value: 'DISCHARGED', label: 'Discharged' },
    { value: 'INACTIVE', label: 'Inactive' },
  ]

  if (isLoading) {
    return (
      <div className="space-y-6">
        <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="page-title">Edit Patient</h1>
            <p className="page-subtitle">Loading patient data...</p>
          </div>
        </div>
        <div className="card">
          <div className="card-body">
            <div className="text-center py-12">
              <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary mx-auto"></div>
              <p className="mt-2 text-gray-500">Loading patient data...</p>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (fetchError || !patient) {
    return (
      <div className="space-y-6">
        <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="page-title">Edit Patient</h1>
            <p className="page-subtitle">Patient not found</p>
          </div>
        </div>
        <div className="card">
          <div className="card-body text-center py-12">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
            </svg>
            <p className="mt-2 text-lg text-gray-900">Patient Not Found</p>
            <p className="mt-1 text-gray-500">The patient you're trying to edit doesn't exist or has been removed.</p>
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

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">Edit Patient</h1>
          <p className="page-subtitle">{patient.patientUid} • {patient.fullName}</p>
        </div>
        <button
          onClick={() => navigate(`/patients/${patientId}`)}
          className="btn-secondary"
          disabled={isSubmitting}
        >
          <svg className="w-4 h-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 19l-7-7m0 0l7-7m-7 7h18" />
          </svg>
          Back to Patient
        </button>
      </div>

      <div className="card">
        <form onSubmit={handleSubmit(onSubmit)} className="card-body space-y-6" noValidate>
          {localError && (
            <div className="p-4 rounded-lg bg-red-50 border border-red-200 text-red-700 text-sm" role="alert">
              {localError}
            </div>
          )}

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="md:col-span-2">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Personal Information</h3>
            </div>

            <div>
              <label htmlFor="firstName" className="label">First Name *</label>
              <input
                id="firstName"
                type="text"
                {...register('firstName')}
                className={`input ${errors.firstName ? 'input-error' : ''}`}
                placeholder="Enter first name"
                disabled={isSubmitting}
              />
              {errors.firstName && (
                <p className="mt-1 text-sm text-error">{errors.firstName.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="lastName" className="label">Last Name *</label>
              <input
                id="lastName"
                type="text"
                {...register('lastName')}
                className={`input ${errors.lastName ? 'input-error' : ''}`}
                placeholder="Enter last name"
                disabled={isSubmitting}
              />
              {errors.lastName && (
                <p className="mt-1 text-sm text-error">{errors.lastName.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="gender" className="label">Gender *</label>
              <select
                id="gender"
                {...register('gender')}
                className={`input ${errors.gender ? 'input-error' : ''}`}
                disabled={isSubmitting}
              >
                <option value="">Select gender</option>
                {genderOptions.map((opt) => (
                  <option key={opt.value} value={opt.value}>{opt.label}</option>
                ))}
              </select>
              {errors.gender && (
                <p className="mt-1 text-sm text-error">{errors.gender.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="dateOfBirth" className="label">Date of Birth *</label>
              <input
                id="dateOfBirth"
                type="date"
                {...register('dateOfBirth')}
                className={`input ${errors.dateOfBirth ? 'input-error' : ''}`}
                max={new Date().toISOString().split('T')[0]}
                disabled={isSubmitting}
              />
              {errors.dateOfBirth && (
                <p className="mt-1 text-sm text-error">{errors.dateOfBirth.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="bloodGroup" className="label">Blood Group</label>
              <input
                id="bloodGroup"
                type="text"
                {...register('bloodGroup')}
                className="input"
                placeholder="e.g., O+, A-, B+"
                maxLength={10}
                disabled={isSubmitting}
              />
            </div>

            <div>
              <label htmlFor="status" className="label">Status *</label>
              <select
                id="status"
                {...register('status')}
                className={`input ${errors.status ? 'input-error' : ''}`}
                disabled={isSubmitting}
              >
                {statusOptions.map((opt) => (
                  <option key={opt.value} value={opt.value}>{opt.label}</option>
                ))}
              </select>
              {errors.status && (
                <p className="mt-1 text-sm text-error">{errors.status.message}</p>
              )}
            </div>

            <div className="md:col-span-2">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Contact Information</h3>
            </div>

            <div>
              <label htmlFor="phone" className="label">Phone *</label>
              <input
                id="phone"
                type="tel"
                {...register('phone')}
                className={`input ${errors.phone ? 'input-error' : ''}`}
                placeholder="10 digit phone number"
                maxLength={10}
                disabled={isSubmitting}
              />
              {errors.phone && (
                <p className="mt-1 text-sm text-error">{errors.phone.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="email" className="label">Email</label>
              <input
                id="email"
                type="email"
                {...register('email')}
                className={`input ${errors.email ? 'input-error' : ''}`}
                placeholder="patient@example.com"
                maxLength={255}
                disabled={isSubmitting}
              />
              {errors.email && (
                <p className="mt-1 text-sm text-error">{errors.email.message}</p>
              )}
            </div>

            <div className="md:col-span-2">
              <label htmlFor="address" className="label">Address</label>
              <textarea
                id="address"
                {...register('address')}
                className="input"
                placeholder="Full address"
                maxLength={500}
                rows={3}
                disabled={isSubmitting}
              />
            </div>

            <div className="md:col-span-2">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Emergency Contact</h3>
            </div>

            <div>
              <label htmlFor="emergencyContactName" className="label">Contact Name</label>
              <input
                id="emergencyContactName"
                type="text"
                {...register('emergencyContactName')}
                className="input"
                placeholder="Emergency contact name"
                maxLength={100}
                disabled={isSubmitting}
              />
            </div>

            <div>
              <label htmlFor="emergencyContactPhone" className="label">Contact Phone</label>
              <input
                id="emergencyContactPhone"
                type="tel"
                {...register('emergencyContactPhone')}
                className="input"
                placeholder="Emergency contact phone"
                maxLength={20}
                disabled={isSubmitting}
              />
            </div>

            <div>
              <label htmlFor="emergencyContactRelation" className="label">Relation</label>
              <input
                id="emergencyContactRelation"
                type="text"
                {...register('emergencyContactRelation')}
                className="input"
                placeholder="e.g., Spouse, Parent, Child"
                maxLength={50}
                disabled={isSubmitting}
              />
            </div>

            <div className="md:col-span-2">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Medical History</h3>
            </div>

            <div className="md:col-span-2">
              <label htmlFor="medicalHistory" className="label">Medical History</label>
              <textarea
                id="medicalHistory"
                {...register('medicalHistory')}
                className="input"
                placeholder="Relevant medical history"
                maxLength={2000}
                rows={3}
                disabled={isSubmitting}
              />
            </div>

            <div className="md:col-span-2">
              <label htmlFor="surgicalHistory" className="label">Surgical History</label>
              <textarea
                id="surgicalHistory"
                {...register('surgicalHistory')}
                className="input"
                placeholder="Previous surgeries"
                maxLength={2000}
                rows={3}
                disabled={isSubmitting}
              />
            </div>

            <div className="md:col-span-2">
              <label htmlFor="allergies" className="label">Allergies</label>
              <textarea
                id="allergies"
                {...register('allergies')}
                className="input"
                placeholder="Known allergies"
                maxLength={2000}
                rows={3}
                disabled={isSubmitting}
              />
            </div>
          </div>

          <div className="card-footer flex justify-end gap-3">
            <button
              type="button"
              onClick={() => navigate(`/patients/${patientId}`)}
              className="btn-secondary"
              disabled={isSubmitting}
            >
              Cancel
            </button>
            <button
              type="submit"
              className="btn-primary"
              disabled={isSubmitting}
            >
              {isSubmitting ? (
                <>
                  <svg className="animate-spin -ml-1 mr-2 h-4 w-4 text-white" fill="none" viewBox="0 0 24 24">
                    <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                    <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
                  </svg>
                  Saving...
                </>
              ) : (
                'Save Changes'
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}