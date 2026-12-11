import { useParams } from 'react-router-dom'

export function InvoiceDetailPage() {
  const { id } = useParams()

  return (
    <div className="space-y-6">
      <div className="page-header flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="page-title">Invoice Details</h1>
          <p className="page-subtitle">Invoice ID: {id}</p>
        </div>
        <div className="flex gap-2">
          <button className="btn-secondary">Print</button>
          <button className="btn-secondary">Email</button>
        </div>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="text-center py-12 text-gray-500">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
            </svg>
            <p className="mt-2 text-lg">Invoice details will be displayed here</p>
            <p className="mt-1">Implement printable invoice view with line items</p>
          </div>
        </div>
      </div>
    </div>
  )
}