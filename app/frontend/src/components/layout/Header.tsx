interface HeaderProps {
  user: {
    id: number
    username: string
    clinicId: number
    permissions: string[]
  } | null
  onLogout: () => Promise<void>
  roleDisplay: string
}

export function Header({ user, onLogout, roleDisplay }: HeaderProps) {
  const handleLogout = async () => {
    await onLogout()
  }

  return (
    <header className="sticky top-0 z-40 bg-white border-b border-gray-200 shadow-sm">
      <div className="flex items-center justify-between h-16 px-4 sm:px-6 lg:px-8">
        {/* Left side - Page title / Breadcrumbs */}
        <div className="flex items-center gap-4">
          <h1 className="text-lg font-semibold text-gray-900 hidden sm:block">
            {/* Page title will be set by individual pages via context or we can use a different approach */}
          </h1>
        </div>

        {/* Right side - User menu */}
        <div className="flex items-center gap-4">
          {/* Role badge */}
          {roleDisplay && (
            <span className="hidden md:inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium bg-primary-light text-primary">
              {roleDisplay}
            </span>
          )}

          {/* User dropdown */}
          <div className="relative" id="user-menu">
            <button
              type="button"
              className="flex items-center gap-2 p-1.5 rounded-lg text-gray-600 hover:bg-gray-100 focus:outline-none focus:ring-2 focus:ring-primary focus:ring-offset-2"
              aria-expanded="false"
              aria-haspopup="true"
              onClick={() => {
                const menu = document.getElementById('user-dropdown')
                if (menu) menu.classList.toggle('hidden')
              }}
            >
              <div className="w-8 h-8 rounded-full bg-primary-light flex items-center justify-center">
                <span className="text-sm font-medium text-primary">
                  {user?.username?.charAt(0).toUpperCase() || 'U'}
                </span>
              </div>
              <span className="hidden md:block text-sm font-medium text-gray-700">
                {user?.username || 'User'}
              </span>
              <svg className="w-4 h-4 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 9l-7 7-7-7" />
              </svg>
            </button>

            {/* Dropdown menu */}
            <div
              id="user-dropdown"
              className="hidden absolute right-0 mt-2 w-48 origin-top-right rounded-lg bg-white shadow-lg ring-1 ring-gray-200 focus:outline-none z-50"
              role="menu"
              aria-orientation="vertical"
              aria-label="User menu"
            >
              <div className="py-1">
                <div className="px-4 py-2 border-b border-gray-100">
                  <p className="text-sm font-medium text-gray-900">{user?.username}</p>
                  <p className="text-xs text-gray-500">Clinic ID: {user?.clinicId}</p>
                </div>
                <button
                  onClick={handleLogout}
                  className="w-full flex items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50"
                  role="menuitem"
                >
                  <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
                  </svg>
                  Sign out
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </header>
  )
}