export type UserRole = 'CUSTOMER' | 'FARMER' | 'ADMIN'

export type OrderStatus = 'PLACED' | 'CONFIRMED' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED'

export type PaymentMethod = 'COD' | 'ONLINE_SIMULATED'

export type PaymentStatus = 'PENDING' | 'PAID' | 'FAILED'

export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
  fieldErrors?: Record<string, string>
  timestamp: string
}

export interface User {
  id: number
  name: string
  email: string
  role: UserRole
  phone?: string | null
  address?: string | null
  farmName?: string | null
  active: boolean
  createdAt: string
}

export interface JwtResponse {
  token: string
  tokenType: string
  user: User
}

export interface RegisterPayload {
  name: string
  email: string
  password: string
  role: 'CUSTOMER' | 'FARMER'
  phone?: string
  address?: string
  farmName?: string
}

export interface LoginPayload {
  email: string
  password: string
}

export interface UpdateProfilePayload {
  name: string
  phone?: string
  address?: string
  farmName?: string
}

export interface Category {
  id: number
  name: string
  description?: string | null
}

export interface Product {
  id: number
  farmerId: number
  farmerName: string
  farmName?: string | null
  categoryId: number
  categoryName: string
  name: string
  price: number
  unit: string
  availableQuantity: number
  description?: string | null
  originLocation?: string | null
  harvestDetails?: string | null
  imageUrl?: string | null
  available: boolean
  createdAt: string
  updatedAt: string
}

export interface ProductPayload {
  name: string
  categoryId: number
  price: number
  unit: string
  availableQuantity: number
  description?: string
  originLocation?: string
  harvestDetails?: string
  imageUrl?: string
  available?: boolean
}

export interface CartItem {
  itemId: number
  productId: number
  productName: string
  farmerId: number
  farmerName: string
  farmName?: string | null
  unit: string
  unitPrice: number
  quantity: number
  availableQuantity: number
  available: boolean
  imageUrl?: string | null
  subtotal: number
}

export interface Cart {
  cartId?: number | null
  items: CartItem[]
  totalItems: number
  totalAmount: number
}

export interface OrderItem {
  id: number
  productId: number
  productName: string
  unit: string
  quantity: number
  unitPrice: number
  lineTotal: number
}

export interface Order {
  id: number
  orderNumber: string
  checkoutBatchId: string
  customerId: number
  customerName: string
  farmerId: number
  farmerName: string
  farmName?: string | null
  totalAmount: number
  status: OrderStatus
  paymentMethod: PaymentMethod
  paymentStatus: PaymentStatus
  shippingAddress: string
  contactPhone: string
  createdAt: string
  updatedAt: string
  items: OrderItem[]
}

export interface CheckoutPayload {
  paymentMethod: PaymentMethod
  shippingAddress: string
  contactPhone: string
}

export interface AdminStats {
  totalUsers: number
  totalFarmers: number
  totalCustomers: number
  totalProducts: number
  totalOrders: number
  totalSales: number
  ordersByStatus: Record<OrderStatus, number>
}
