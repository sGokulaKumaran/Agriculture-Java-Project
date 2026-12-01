import type { OrderItem } from '../types'
import { formatINR } from '../utils/formatters'

interface OrderItemsListProps {
  items: OrderItem[]
  textSizeClass?: string
}

/** Renders the product line items for an order card in dashboards. */
export function OrderItemsList({ items, textSizeClass = 'text-sm' }: OrderItemsListProps) {
  if (items.length === 0) return null

  return (
    <ul className="mt-3 divide-y divide-stone-100 rounded-xl bg-stone-50 px-4">
      {items.map((item) => (
        <li key={item.id} className={`flex justify-between py-2 ${textSizeClass}`}>
          <span className="text-stone-800">
            {item.productName} ({item.quantity} {item.unit})
          </span>
          <span className="font-semibold text-stone-900">{formatINR(item.lineTotal)}</span>
        </li>
      ))}
    </ul>
  )
}
