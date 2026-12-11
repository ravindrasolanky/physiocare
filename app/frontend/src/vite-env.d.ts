/// <reference types="vite/client" />
/// <reference types="@tanstack/react-query" />

declare module '@/api/*' {
  export * from '@/api/authApi'
}

declare module '@/stores/*' {
  export * from '@/stores/authStore'
}

declare module '@/components/*' {
  export * from '@/components/layout/Layout'
  export * from '@/components/layout/Sidebar'
  export * from '@/components/layout/Header'
  export * from '@/components/auth/ProtectedRoute'
}

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}