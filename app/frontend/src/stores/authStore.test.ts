import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { useAuthStore } from './authStore';

// Mock authApi
vi.mock('@/api/authApi', () => ({
  authApi: {
    login: vi.fn(),
    refresh: vi.fn(),
    logout: vi.fn(),
    me: vi.fn(),
  },
}));

import { authApi } from '@/api/authApi';

describe('authStore', () => {
  const mockLoginResponse = {
    data: {
      accessToken: 'access-token',
      refreshToken: 'refresh-token',
      expiresIn: 900, // 15 minutes
      user: {
        id: 1,
        username: 'testuser',
        clinicId: 1,
        permissions: ['PATIENT_READ', 'PATIENT_CREATE'],
      },
    },
  };

  const mockRefreshResponse = {
    data: {
      accessToken: 'new-access-token',
      refreshToken: 'new-refresh-token',
      expiresIn: 900,
      user: {
        id: 1,
        username: 'testuser',
        clinicId: 1,
        permissions: ['PATIENT_READ', 'PATIENT_CREATE'],
      },
    },
  };

  const mockMeResponse = {
    data: {
      id: 1,
      username: 'testuser',
      clinicId: 1,
      permissions: ['PATIENT_READ', 'PATIENT_CREATE'],
    },
  };

  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
    // Reset store state
    useAuthStore.setState({
      user: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,
      isLoading: false,
      error: null,
    });
  });

  afterEach(() => {
    // vi.resetAllMocks() removed - it was stripping localStorage mock implementations from setup.ts
    // vi.clearAllMocks() in beforeEach is sufficient
  });

  it('initializes with empty state', () => {
    const { result } = renderHook(() => useAuthStore());
    expect(result.current.user).toBeNull();
    expect(result.current.accessToken).toBeNull();
    expect(result.current.refreshToken).toBeNull();
    expect(result.current.isAuthenticated).toBe(false);
    expect(result.current.isLoading).toBe(false);
    expect(result.current.error).toBeNull();
  });

  it('sets authenticated state on login', async () => {
    (authApi.login as vi.Mock).mockResolvedValue(mockLoginResponse);

    const { result } = renderHook(() => useAuthStore());

    await act(async () => {
      await result.current.login('testuser', 'password123');
    });

    expect(result.current.isAuthenticated).toBe(true);
    expect(result.current.accessToken).toBe('access-token');
    expect(result.current.refreshToken).toBe('refresh-token');
    expect(result.current.user).toEqual(mockLoginResponse.data.user);
    expect(result.current.error).toBeNull();
    expect(authApi.login).toHaveBeenCalledWith('testuser', 'password123');
  });

  it('clears state on logout', async () => {
    (authApi.logout as vi.Mock).mockResolvedValue({});

    const { result } = renderHook(() => useAuthStore());

    // First login
    (authApi.login as vi.Mock).mockResolvedValue(mockLoginResponse);
    await act(async () => {
      await result.current.login('testuser', 'password123');
    });

    expect(result.current.isAuthenticated).toBe(true);

    // Then logout
    await act(async () => {
      await result.current.logout();
    });

    expect(result.current.isAuthenticated).toBe(false);
    expect(result.current.user).toBeNull();
    expect(result.current.accessToken).toBeNull();
    expect(result.current.refreshToken).toBeNull();
    expect(authApi.logout).toHaveBeenCalledWith('refresh-token');
  });

  it('handles login error', async () => {
    const errorResponse = {
      response: { data: { detail: 'Invalid credentials' } },
    };
    (authApi.login as vi.Mock).mockRejectedValue(errorResponse);

    const { result } = renderHook(() => useAuthStore());

    await act(async () => {
      try {
        await result.current.login('testuser', 'wrongpassword');
      } catch (e) {
        // Expected to throw - catch inside act so state flushes
      }
    });

    expect(result.current.isAuthenticated).toBe(false);
    expect(result.current.error).toBe('Invalid credentials');
  });

  it('refreshes token on expiry', async () => {
    (authApi.login as vi.Mock).mockResolvedValue(mockLoginResponse);
    (authApi.refresh as vi.Mock).mockResolvedValue(mockRefreshResponse);

    const { result } = renderHook(() => useAuthStore());

    // Login first
    await act(async () => {
      await result.current.login('testuser', 'password123');
    });

    expect(result.current.accessToken).toBe('access-token');

    // Refresh token
    let refreshResult: boolean = false;
    await act(async () => {
      refreshResult = await result.current.refreshAccessToken();
    });

    expect(refreshResult).toBe(true);
    expect(result.current.accessToken).toBe('new-access-token');
    expect(result.current.refreshToken).toBe('new-refresh-token');
    expect(authApi.refresh).toHaveBeenCalledWith('refresh-token');
  });

  it('returns false when refresh token is missing', async () => {
    const { result } = renderHook(() => useAuthStore());

    let refreshResult: boolean = true;
    await act(async () => {
      refreshResult = await result.current.refreshAccessToken();
    });

    expect(refreshResult).toBe(false);
  });

  it('initializes auth from localStorage', async () => {
    localStorage.setItem('access_token', 'stored-access-token');
    localStorage.setItem('refresh_token', 'stored-refresh-token');
    localStorage.setItem('token_expires_at', String(Date.now() + 3600000));

    (authApi.me as vi.Mock).mockResolvedValue(mockMeResponse);

    const { result } = renderHook(() => useAuthStore());

    await act(async () => {
      await result.current.initializeAuth();
    });

    expect(result.current.isAuthenticated).toBe(true);
    expect(result.current.accessToken).toBe('stored-access-token');
    expect(result.current.refreshToken).toBe('stored-refresh-token');
    expect(result.current.user).toEqual(mockMeResponse.data);
    expect(authApi.me).toHaveBeenCalled();
  });

  it('tries to refresh when token is expired', async () => {
    localStorage.setItem('access_token', 'expired-token');
    localStorage.setItem('refresh_token', 'stored-refresh-token');
    localStorage.setItem('token_expires_at', String(Date.now() - 1000)); // Expired

    (authApi.refresh as vi.Mock).mockResolvedValue(mockRefreshResponse);

    const { result } = renderHook(() => useAuthStore());

    await act(async () => {
      await result.current.initializeAuth();
    });

    expect(authApi.refresh).toHaveBeenCalledWith('stored-refresh-token');
    expect(result.current.accessToken).toBe('new-access-token');
    expect(result.current.isAuthenticated).toBe(true);
  });

  it('clears auth when both me and refresh fail', async () => {
    localStorage.setItem('access_token', 'expired-token');
    localStorage.setItem('refresh_token', 'stored-refresh-token');
    localStorage.setItem('token_expires_at', String(Date.now() - 1000));

    (authApi.me as vi.Mock).mockRejectedValue(new Error('Unauthorized'));
    (authApi.refresh as vi.Mock).mockRejectedValue(new Error('Invalid refresh token'));

    const { result } = renderHook(() => useAuthStore());

    await act(async () => {
      await result.current.initializeAuth();
    });

    expect(result.current.isAuthenticated).toBe(false);
    expect(result.current.user).toBeNull();
  });

  it('provides setTokens and setUser methods', () => {
    const { result } = renderHook(() => useAuthStore());

    act(() => {
      result.current.setTokens('new-access', 'new-refresh');
    });

    expect(result.current.accessToken).toBe('new-access');
    expect(result.current.refreshToken).toBe('new-refresh');
    expect(result.current.isAuthenticated).toBe(true);

    act(() => {
      result.current.setUser({ id: 2, username: 'user2', clinicId: 1, permissions: ['PATIENT_READ'] });
    });

    expect(result.current.user).toEqual({ id: 2, username: 'user2', clinicId: 1, permissions: ['PATIENT_READ'] });
    expect(result.current.isAuthenticated).toBe(true);
  });

  it('clears error', () => {
    const { result } = renderHook(() => useAuthStore());

    act(() => {
      result.current.setTokens('token', 'refresh');
      // Manually set error for test
      useAuthStore.setState({ error: 'Some error' });
    });

    expect(result.current.error).toBe('Some error');

    act(() => {
      result.current.clearError();
    });

    expect(result.current.error).toBeNull();
  });
});