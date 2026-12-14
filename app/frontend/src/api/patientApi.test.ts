import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { patientApi } from './patientApi';
import { apiClient, useAuthStore } from '@/stores/authStore';

// Mock the authStore
vi.mock('@/stores/authStore', () => {
  return {
    useAuthStore: {
      getState: vi.fn(() => ({ user: { clinicId: 1 } })),
    },
    apiClient: {
      get: vi.fn(),
      post: vi.fn(),
      put: vi.fn(),
      delete: vi.fn(),
    },
  };
});

const mockedApiClient = vi.mocked(apiClient);
const mockedUseAuthStore = vi.mocked(useAuthStore);

describe('patientApi', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    // Reset the useAuthStore mock to return the user with clinicId
    mockedUseAuthStore.getState.mockReturnValue({ user: { clinicId: 1 } });
  });

  afterEach(() => {
    vi.resetAllMocks();
  });

  describe('list', () => {
    it('calls list endpoint with default params', async () => {
      const mockResponse = {
        content: [
          {
            id: 1,
            patientUid: 'PHY-2026-0001',
            fullName: 'John Doe',
            gender: 'MALE',
            age: 30,
            phone: '9876543210',
            status: 'ACTIVE',
            createdAt: '2026-01-15T10:00:00',
          },
        ],
        page: {
          size: 20,
          number: 0,
          totalElements: 1,
          totalPages: 1,
        },
      };

      mockedApiClient.get.mockResolvedValue({ data: mockResponse });

      const result = await patientApi.list({});

      expect(mockedApiClient.get).toHaveBeenCalledWith('/patients?clinicId=1');
      expect(result).toEqual(mockResponse);
    });

    it('calls list endpoint with search and pagination params', async () => {
      const mockResponse = {
        content: [],
        page: {
          size: 10,
          number: 1,
          totalElements: 0,
          totalPages: 0,
        },
      };

      mockedApiClient.get.mockResolvedValue({ data: mockResponse });

      const result = await patientApi.list({ search: 'john', page: 1, size: 10, status: 'ACTIVE' });

      expect(mockedApiClient.get).toHaveBeenCalledWith('/patients?clinicId=1&search=john&status=ACTIVE&page=1&size=10');
      expect(result).toEqual(mockResponse);
    });
  });

  describe('getById', () => {
    it('calls getById endpoint', async () => {
      const mockResponse = {
        id: 1,
        patientUid: 'PHY-2026-0001',
        firstName: 'John',
        lastName: 'Doe',
        fullName: 'John Doe',
        gender: 'MALE',
        dateOfBirth: '1994-05-15',
        age: 30,
        bloodGroup: 'O+',
        phone: '9876543210',
        email: 'john@example.com',
        address: '123 Main St',
        latitude: 12.34,
        longitude: 56.78,
        emergencyContactName: 'Jane Doe',
        emergencyContactPhone: '9876543211',
        emergencyContactRelation: 'Spouse',
        medicalHistory: 'None',
        surgicalHistory: 'None',
        allergies: 'None',
        status: 'ACTIVE',
        clinicId: 1,
        createdAt: '2026-01-15T10:00:00',
        updatedAt: '2026-01-15T10:00:00',
      };

      mockedApiClient.get.mockResolvedValue({ data: mockResponse });

      const result = await patientApi.getById(1);

      expect(mockedApiClient.get).toHaveBeenCalledWith('/patients/1');
      expect(result).toEqual(mockResponse);
    });
  });

  describe('getByUid', () => {
    it('calls getByUid endpoint', async () => {
      const mockResponse = {
        id: 1,
        patientUid: 'PHY-2026-0001',
        firstName: 'John',
        lastName: 'Doe',
        fullName: 'John Doe',
        gender: 'MALE',
        dateOfBirth: '1994-05-15',
        age: 30,
        bloodGroup: 'O+',
        phone: '9876543210',
        email: 'john@example.com',
        address: '123 Main St',
        latitude: 12.34,
        longitude: 56.78,
        emergencyContactName: 'Jane Doe',
        emergencyContactPhone: '9876543211',
        emergencyContactRelation: 'Spouse',
        medicalHistory: 'None',
        surgicalHistory: 'None',
        allergies: 'None',
        status: 'ACTIVE',
        clinicId: 1,
        createdAt: '2026-01-15T10:00:00',
        updatedAt: '2026-01-15T10:00:00',
      };

      mockedApiClient.get.mockResolvedValue({ data: mockResponse });

      const result = await patientApi.getByUid('PHY-2026-0001');

      expect(mockedApiClient.get).toHaveBeenCalledWith('/patients/uid/PHY-2026-0001');
      expect(result).toEqual(mockResponse);
    });
  });

  describe('create', () => {
    it('calls create endpoint with patient data', async () => {
      const createData = {
        firstName: 'John',
        lastName: 'Doe',
        gender: 'MALE',
        dateOfBirth: '1994-05-15',
        bloodGroup: 'O+',
        phone: '9876543210',
        email: 'john@example.com',
        address: '123 Main St',
        latitude: 12.34,
        longitude: 56.78,
        emergencyContactName: 'Jane Doe',
        emergencyContactPhone: '9876543211',
        emergencyContactRelation: 'Spouse',
        medicalHistory: 'None',
        surgicalHistory: 'None',
        allergies: 'None',
        clinicId: 1,
      };

      const mockResponse = {
        id: 1,
        patientUid: 'PHY-2026-0001',
        firstName: 'John',
        lastName: 'Doe',
        fullName: 'John Doe',
        gender: 'MALE',
        dateOfBirth: '1994-05-15',
        age: 30,
        bloodGroup: 'O+',
        phone: '9876543210',
        email: 'john@example.com',
        address: '123 Main St',
        latitude: 12.34,
        longitude: 56.78,
        emergencyContactName: 'Jane Doe',
        emergencyContactPhone: '9876543211',
        emergencyContactRelation: 'Spouse',
        medicalHistory: 'None',
        surgicalHistory: 'None',
        allergies: 'None',
        status: 'ACTIVE',
        clinicId: 1,
        createdAt: '2026-01-15T10:00:00',
        updatedAt: '2026-01-15T10:00:00',
      };

      mockedApiClient.post.mockResolvedValue({ data: mockResponse });

      const result = await patientApi.create(createData);

      expect(mockedApiClient.post).toHaveBeenCalledWith('/patients', createData);
      expect(result).toEqual(mockResponse);
    });
  });

  describe('update', () => {
    it('calls update endpoint with patient data', async () => {
      const updateData = {
        firstName: 'Jane',
        phone: '9876543212',
      };

      const mockResponse = {
        id: 1,
        patientUid: 'PHY-2026-0001',
        firstName: 'Jane',
        lastName: 'Doe',
        fullName: 'Jane Doe',
        gender: 'MALE',
        dateOfBirth: '1994-05-15',
        age: 30,
        bloodGroup: 'O+',
        phone: '9876543212',
        email: 'john@example.com',
        address: '123 Main St',
        latitude: 12.34,
        longitude: 56.78,
        emergencyContactName: 'Jane Doe',
        emergencyContactPhone: '9876543211',
        emergencyContactRelation: 'Spouse',
        medicalHistory: 'None',
        surgicalHistory: 'None',
        allergies: 'None',
        status: 'ACTIVE',
        clinicId: 1,
        createdAt: '2026-01-15T10:00:00',
        updatedAt: '2026-01-15T11:00:00',
      };

      mockedApiClient.put.mockResolvedValue({ data: mockResponse });

      const result = await patientApi.update(1, updateData);

      expect(mockedApiClient.put).toHaveBeenCalledWith('/patients/1', updateData);
      expect(result).toEqual(mockResponse);
    });
  });

  describe('delete', () => {
    it('calls delete endpoint', async () => {
      mockedApiClient.delete.mockResolvedValue({ data: undefined });

      await patientApi.delete(1);

      expect(mockedApiClient.delete).toHaveBeenCalledWith('/patients/1');
    });
  });

  describe('count', () => {
    it('calls count endpoint', async () => {
      mockedApiClient.get.mockResolvedValue({ data: 5 });

      const result = await patientApi.count(1);

      expect(mockedApiClient.get).toHaveBeenCalledWith('/patients/count?clinicId=1');
      expect(result).toBe(5);
    });
  });

  describe('countByStatus', () => {
    it('calls countByStatus endpoint', async () => {
      mockedApiClient.get.mockResolvedValue({ data: 3 });

      const result = await patientApi.countByStatus('ACTIVE', 1);

      expect(mockedApiClient.get).toHaveBeenCalledWith('/patients/count/status/ACTIVE?clinicId=1');
      expect(result).toBe(3);
    });
  });
});