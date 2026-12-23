export type OrderStatus = 'DRAFT' | 'PLACED' | 'PAID' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED';

export type PaymentMethod = 'CARD' | 'FPX' | 'EWALLET';

export type PaymentStatus = 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'REFUNDED';

export interface Customer {
  id: number;
  name: string;
  email: string;
  phone: string | null;
  createdAt: string;
}

export interface Product {
  id: number;
  sku: string;
  name: string;
  priceMyr: number;
  stockQty: number;
  active: boolean;
}

export interface OrderSummaryItem {
  id: number;
  customerId: number;
  customerName: string;
  status: OrderStatus;
  subtotal: number;
  tax: number;
  total: number;
  itemCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface OrderItem {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface Payment {
  id: number;
  amount: number;
  method: PaymentMethod;
  status: PaymentStatus;
  providerRef: string | null;
  createdAt: string;
}

export interface OrderDetail {
  id: number;
  customerId: number;
  customerName: string;
  customerEmail: string;
  customerPhone: string | null;
  status: OrderStatus;
  subtotal: number;
  tax: number;
  total: number;
  createdAt: string;
  updatedAt: string;
  items: OrderItem[];
  payments: Payment[];
}

export interface DailySummary {
  date: string;
  timezone: string;
  orderCount: number;
  totalAmount: number;
  countsByStatus: Record<OrderStatus, number>;
}

export interface CreateOrderItemInput {
  productId: number;
  quantity: number;
}

export interface CreateOrderInput {
  customerId: number;
  items: CreateOrderItemInput[];
}

export interface PayOrderInput {
  method: PaymentMethod;
  amount?: number;
}

export interface OrderListFilters {
  status?: OrderStatus | '';
  customerId?: number;
  from?: string;
  to?: string;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  errors?: Record<string, string>;
}
