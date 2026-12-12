import { apiClient } from '@/stores/authStore'

export interface PatientCreateRequest {
  firstName: string
  lastName: string
  gender: 'MALE' | 'FEMALE' | 'OTHER'
  dateOfBirth: string
  bloodGroup?: string
  phone: string
  email?: string
  address?: string
  latitude?: number
  longitude?: number
  emergencyContactName?: string
  emergencyContactPhone?: string
  emergencyContactRelation?: string
  medicalHistory?: string
  surgicalHistory?: string
  allergies?: string
  clinicId: number
}

export interface PatientUpdateRequest {
  firstName?: string
  lastName?: string
  gender?: 'MALE' | 'FEMALE' | 'OTHER'
  dateOfBirth?: string
  bloodGroup?: string
  phone?: string
  email?: string
  address?: string
  latitude?: number
  longitude?: number
  emergencyContactName?: string
  emergencyContactPhone?: string
  emergencyContactRelation?: string
  medicalHistory?: string
  surgicalHistory?: string
  allergies?: string
}

export interface PatientListItem {
  id: number
  patientUid: string
  fullName: string
  gender: 'MALE' | 'FEMALE' | 'OTHER'
  age: number
  phone: string
  status: 'ACTIVE' | 'DISCHARGED' | 'INACTIVE'
  createdAt: string
}

export interface PatientDetail {
  id: number
  patientUid: string
  firstName: string
  lastName: string
  fullName: string
  gender: 'MALE' | 'FEMALE' | 'OTHER'
  dateOfBirth: string
  age: number
  bloodGroup?: string
  phone: string
  email?: string
  address?: string
  latitude?: number
  longitude?: number
  emergencyContactName?: string
  emergencyContactPhone?: string
  emergencyContactRelation?: string
  medicalHistory?: string
  surgicalHistory?: string
  allergies?: string
  status: 'ACTIVE' | 'DISCHARGED' | 'INACTIVE'
  clinicId: number
  createdAt: string
  updatedAt: string
}

export interface PatientPage {
  content: PatientListItem[]
  page: {
    size: number
    number: number
    totalElements: number
    totalPages: number
  }
}

export interface PatientFilterParams {
  search?: string
  status?: string
  gender?: string
  page?: number
  size?: number
  sort?: string
}

export const patientApi = {
  list: async (params: PatientFilterParams = {}) => {
    const searchParams = new URLSearchParams()
    if (params.search) searchParams.set('search', params.search)
    if (params.status) searchParams.set('status', params.status)
    if (params.gender) searchParams.set('gender', params.gender)
    if (params.page !== undefined) searchParams.set('page', String(params.page))
    if (params.size !== undefined) searchParams.set('size', String(params.size))
    if (params.sort) searchParams.set('sort', params.sort)

    const query = searchParams.toString()
    const response = await apiClient.get<PatientPage>(`/patients${query ? `?${query}` : ''}`)
    return response
  },

  getById: async (id: number) => {
    const response = await apiClient.get<PatientDetail>(`/patients/${id}`)
    return response
  },

  getByUid: async (patientUid: string) => {
    const response = await apiClient.get<PatientDetail>(`/patients/uid/${patientUid}`)
    return response
  },

  create: async (data: PatientCreateRequest) => {
    const response = await apiClient.post<PatientDetail>('/patients', data)
    return response
  },

  update: async (id: number, data: PatientUpdateRequest) => {
    const response = await apiClient.put<PatientDetail>(`/patients/${id}`, data)
    return response
  },

  delete: async (id: number) => {
    const response = await apiClient.delete(`/patients/${id}`)
    return response
  },

  count: async (clinicId: number) => {
    const response = await apiClient.get<number>(`/patients/count?clinicId=${clinicId}`)
    return response
  },

  countByStatus: async (status: string, clinicId: number) => {
    const response = await apiClient.get<number>(`/patients/count/status/${status}?clinicId=${clinicId}`)
    return response
  },
}