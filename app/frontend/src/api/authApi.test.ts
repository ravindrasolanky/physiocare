import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { authApi } from './authApi';
import { apiClient } from '@/stores/authStore';

// Mock the apiClient
vi.mock('@/stores/authStore', () => ({
  apiClient: {
    post: vi.fn(),
    get: vi.fn(),
  },
}));

const mockedApiClient = vi.mocked(apiClient);

describe('authApi', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  afterEach(() => {
    vi.resetAllMocks();
  });

  describe('login', () => {
    it('calls login endpoint with credentials', async () => {
      const mockResponse = {
        accessToken: 'access-token',
        refreshToken: 'refresh-token',
        expiresIn: 3600,
        tokenType: 'Bearer',
        user: {
          id: 1,
          username: 'testuser',
          clinicId: 1,
          permissions: ['PATIENT_READ'],
        },
      };

      mockedApiClient.post.mockResolvedValue(mockResponse);

      const result = await authApi.login('testuser', 'password123');

      expect(mockedApiClient.post).toHaveBeenCalledWith('/auth/login', {
        username: 'testuser',
        password: 'password123',
      });
      expect(result).toEqual(mockResponse);
    });

    it('throws error on invalid credentials', async () => {
      const error = new Error('Unauthorized');
      (error as any).response = { status: 401, data: { message: 'Invalid credentials' } };
      mockedApiClient.post.mockRejectedValue(error);

      await expect(authApi.login('testuser', 'wrong')).rejects.toThrow('Unauthorized');
    });
  });

  describe('refresh', () => {
    it('calls refresh endpoint with refresh token', async () => {
      const mockResponse = {
        accessToken: 'new-access-token',
        refreshToken: 'new-refresh-token',
        expiresIn: 3600,
        tokenType: 'Bearer',
        user: {
          id: 1,
          username: 'testuser',
          clinicId: 1,
          permissions: ['PATIENT_READ'],
        },
      };

      mockedApiClient.post.mockResolvedValue(mockResponse);

      const result = await authApi.refresh('old-refresh-token');

      expect(mockedApiClient.post).toHaveBeenCalledWith('/auth/refresh', {
        refreshToken: 'old-refresh-token',
      });
      expect(result).toEqual(mockResponse);
    });
  });

  describe('logout', () => {
    it('calls logout endpoint with refresh token', async () => {
      mockedApiClient.post.mockResolvedValue(undefined);

      await authApi.logout('refresh-token');

      expect(mockedApiClient.post).toHaveBeenCalledWith('/auth/logout', {
        refreshToken: 'refresh-token',
      });
    });
  });

  describe('me', () => {
    it('calls me endpoint', async () => {
      const mockResponse = {
        id: 1,
        username: 'testuser',
        clinicId: 1,
        permissions: ['PATIENT_READ'],
      };

      mockedApiClient.get.mockResolvedValue(mockResponse);

      const result = await authApi.me();

      expect(mockedApiClient.get).toHaveBeenCalledWith('/auth/me', {});
      expect(result).toEqual(mockResponse);
    });

    it('calls me endpoint with access token', async () => {
      const mockResponse = {
        id: 1,
        username: 'testuser',
        clinicId: 1,
        permissions: ['PATIENT_READ'],
      };

      mockedApiClient.get.mockResolvedValue(mockResponse);

      const result = await authApi.me('access-token');

      expect(mockedApiClient.get).toHaveBeenCalledWith('/auth/me', {
        headers: { Authorization: 'Bearer access-token' },
      });
      expect(result).toEqual(mockResponse);
    });
  });
});