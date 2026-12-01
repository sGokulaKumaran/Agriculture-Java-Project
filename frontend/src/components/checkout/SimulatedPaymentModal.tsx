import { Loader2, ShieldCheck } from 'lucide-react'
import { formatINR } from '../../utils/formatters'

interface SimulatedPaymentModalProps {
  open: boolean
  submitting: boolean
  methodSummary: string
  amount: number
  onCancel: () => void
  onConfirm: () => void
}

export function SimulatedPaymentModal({
  open,
  submitting,
  methodSummary,
  amount,
  onCancel,
  onConfirm,
}: SimulatedPaymentModalProps) {
  if (!open) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-100 text-brand-800">
            <ShieldCheck className="h-6 w-6" />
          </div>
          <div>
            <h3 className="text-lg font-bold text-stone-900">Simulated Payment Gateway</h3>
            <p className="text-xs text-stone-500">VayalHub Sandbox Checkout</p>
          </div>
        </div>

        <div className="mt-4 rounded-xl bg-stone-50 p-4 text-sm">
          <div className="flex justify-between text-stone-600">
            <span>Method</span>
            <span className="font-semibold text-stone-900">{methodSummary}</span>
          </div>
          <div className="mt-2 flex justify-between text-stone-600">
            <span>Amount</span>
            <span className="text-base font-bold text-brand-800">{formatINR(amount)}</span>
          </div>
        </div>

        <div className="mt-6 flex gap-3">
          <button
            type="button"
            disabled={submitting}
            onClick={onCancel}
            className="flex-1 rounded-xl border border-stone-200 px-4 py-2.5 text-sm font-medium text-stone-700 hover:bg-stone-50"
          >
            Cancel
          </button>
          <button type="button" disabled={submitting} onClick={onConfirm} className="vh-btn-primary flex-1">
            {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
            Confirm &amp; Pay
          </button>
        </div>
      </div>
    </div>
  )
}
