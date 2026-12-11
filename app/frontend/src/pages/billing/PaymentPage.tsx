import { useNavigate } from 'react-router-dom'

export function PaymentPage() {
  const navigate = useNavigate()

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">Record Payment</h1>
          <p className="page-subtitle">Record a new payment against an invoice</p>
        </div>
        <button
          onClick={() => navigate(-1)}
          className="btn-secondary"
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 19l-7-7m0 0l7-7m-7 7h18" />
          </svg>
          Back to Billing
        </button>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="text-center py-12 text-gray-500">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 10h18M7 15h1m4 0h1m-7 4h12a3 3 0 003-3V8a3 3 0 00-3-3H6a3 3 0 00-3 3v8a3 3 0 003 3z" />
            </svg>
            <p className="mt-2 text-lg">Payment recording form</p>
            <p className="mt-1">Implement payment form with multiple payment methods</p>
          </div>
        </div>
      </div>
    </div>
  )
}