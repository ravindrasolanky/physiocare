import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ProtectedRoute } from './ProtectedRoute';

// Mock the auth store hook
const createMockAuthStore = (overrides = {}) => ({
  isAuthenticated: true,
  isLoading: false,
  user: {
    id: 1,
    username: 'testuser',
    clinicId: 1,
    permissions: ['PATIENT_READ'],
  },
  hasPermission: vi.fn().mockReturnValue(true),
  hasRole: vi.fn().mockReturnValue(false),
  accessToken: 'token',
  refreshToken: 'refresh',
  setTokens: vi.fn(),
  setUser: vi.fn(),
  login: vi.fn(),
  logout: vi.fn(),
  refreshAccessToken: vi.fn(),
  initializeAuth: vi.fn(),
  clearError: vi.fn(),
  error: null,
  ...overrides,
});

vi.mock('@/stores/authStore', () => ({
  useAuthStore: vi.fn(),
}));

import { useAuthStore } from '@/stores/authStore';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: false,
    },
  },
});

// Test content components
const TestContent = () => <div data-testid="child">Protected Content</div>;

const LoginPage = () => <div data-testid="login-page">Login Page</div>;

const DashboardPage = () => <div data-testid="dashboard">Dashboard</div>;

const LoadingIndicator = () => <div role="status" data-testid="loading">Loading...</div>;

// Test wrapper that properly nests ProtectedRoute with children via Outlet
const TestRoutes = ({
  children,
  initialPath = '/protected',
  authOverrides = {}
}: {
  children: React.ReactNode;
  initialPath?: string;
  authOverrides?: Record<string, unknown>;
}) => {
  (useAuthStore as vi.Mock).mockImplementation(() =>
    createMockAuthStore(authOverrides)
  );

  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter initialEntries={[initialPath]}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/loading" element={<LoadingIndicator />} />
          <Route
            path="/protected/*"
            element={
              <ProtectedRoute
                requiredPermissions={[]}
                requiredRoles={[]}
              >
                <Outlet />
              </ProtectedRoute>
            }
          >
            <Route index element={children} />
          </Route>
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
};

// Test wrapper for permission-specific routes
const TestProtectedRoute = ({
  requiredPermissions = [],
  requiredRoles = [],
  children,
  initialPath = '/protected',
  authOverrides = {}
}: {
  requiredPermissions?: string[];
  requiredRoles?: string[];
  children: React.ReactNode;
  initialPath?: string;
  authOverrides?: Record<string, unknown>;
}) => {
  (useAuthStore as vi.Mock).mockImplementation(() =>
    createMockAuthStore(authOverrides)
  );

  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter initialEntries={[initialPath]}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/loading" element={<LoadingIndicator />} />
          <Route
            path="/protected/*"
            element={
              <ProtectedRoute
                requiredPermissions={requiredPermissions}
                requiredRoles={requiredRoles}
              >
                <Outlet />
              </ProtectedRoute>
            }
          >
            <Route index element={children} />
          </Route>
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
};

describe('ProtectedRoute', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders children when authenticated with required permission', () => {
    render(
      TestProtectedRoute({
        requiredPermissions: ['PATIENT_READ'],
        children: <TestContent />,
        authOverrides: {
          user: {
            id: 1,
            username: 'testuser',
            clinicId: 1,
            permissions: ['PATIENT_READ'],
          },
          hasPermission: vi.fn().mockReturnValue(true),
        },
      })
    );

    expect(screen.getByTestId('child')).toBeInTheDocument();
  });

  it('redirects to login when not authenticated', () => {
    render(
      TestProtectedRoute({
        requiredPermissions: ['PATIENT_READ'],
        children: <TestContent />,
        authOverrides: {
          isAuthenticated: false,
          user: null,
          accessToken: null,
          refreshToken: null,
          hasPermission: vi.fn().mockReturnValue(false),
        },
      })
    );

    expect(screen.queryByTestId('child')).not.toBeInTheDocument();
    expect(screen.getByTestId('login-page')).toBeInTheDocument();
  });

  it('redirects to dashboard when missing permission', () => {
    render(
      TestProtectedRoute({
        requiredPermissions: ['PATIENT_READ'],
        children: <TestContent />,
        authOverrides: {
          isAuthenticated: true,
          user: {
            id: 1,
            username: 'testuser',
            clinicId: 1,
            permissions: ['APPOINTMENT_READ'],
          },
          hasPermission: vi.fn().mockReturnValue(false),
        },
      })
    );

    expect(screen.queryByTestId('child')).not.toBeInTheDocument();
    expect(screen.getByTestId('dashboard')).toBeInTheDocument();
  });

  it('allows access when user has any of the required permissions (OR logic)', () => {
    render(
      TestProtectedRoute({
        requiredPermissions: ['PATIENT_READ', 'APPOINTMENT_READ'],
        children: <TestContent />,
        authOverrides: {
          isAuthenticated: true,
          user: {
            id: 1,
            username: 'testuser',
            clinicId: 1,
            permissions: ['APPOINTMENT_READ'],
          },
          hasPermission: vi.fn().mockImplementation((perm: string) => perm === 'APPOINTMENT_READ'),
        },
      })
    );

    expect(screen.getByTestId('child')).toBeInTheDocument();
  });

  it('allows access when no permissions specified', () => {
    render(
      TestProtectedRoute({
        requiredPermissions: [],
        children: <TestContent />,
        authOverrides: {
          isAuthenticated: true,
          user: {
            id: 1,
            username: 'testuser',
            clinicId: 1,
            permissions: [],
          },
          hasPermission: vi.fn().mockReturnValue(false),
        },
      })
    );

    expect(screen.getByTestId('child')).toBeInTheDocument();
  });

  it('shows loading state while authenticating', () => {
    render(
      TestProtectedRoute({
        requiredPermissions: ['PATIENT_READ'],
        children: <TestContent />,
        authOverrides: {
          isLoading: true,
          isAuthenticated: false,
        },
      })
    );

    expect(screen.queryByTestId('child')).not.toBeInTheDocument();
    expect(screen.getByTestId('loading')).toBeInTheDocument();
  });

  it('checks role-based access', () => {
    render(
      TestProtectedRoute({
        requiredRoles: ['ADMIN'],
        children: <TestContent />,
        authOverrides: {
          isAuthenticated: true,
          user: {
            id: 1,
            username: 'testuser',
            clinicId: 1,
            permissions: ['ROLE_ADMIN', 'PATIENT_READ'],
          },
          hasPermission: vi.fn().mockReturnValue(true),
        },
      })
    );

    expect(screen.getByTestId('child')).toBeInTheDocument();
  });

  it('redirects when role check fails', async () => {
    render(
      TestProtectedRoute({
        requiredRoles: ['ADMIN'],
        children: <TestContent />,
        authOverrides: {
          isAuthenticated: true,
          user: {
            id: 1,
            username: 'testuser',
            clinicId: 1,
            permissions: ['PATIENT_READ'],
          },
        },
      })
    );

    expect(screen.queryByTestId('child')).not.toBeInTheDocument();
    await waitFor(() => {
      expect(screen.getByTestId('dashboard')).toBeInTheDocument();
    });
  });
});