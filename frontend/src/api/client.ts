import type {
  CreateOrderInput,
  Customer,
  DailySummary,
  OrderDetail,
  OrderListFilters,
  OrderSummaryItem,
  PayOrderInput,
  ProblemDetail,
  Product,
} from './types';

export const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL?.trim() || 'http://localhost:8080/api'
).replace(/\/+$/, '');

export class ApiError extends Error {
  readonly status: number;
  readonly problem?: ProblemDetail;

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.problem = problem;
  }
}

async function parseError(response: Response): Promise<ApiError> {
  const fallback = `Request failed (${response.status} ${response.statusText})`;
  const contentType = response.headers.get('content-type') ?? '';
  if (contentType.includes('json')) {
    try {
      const problem = (await response.json()) as ProblemDetail;
      const fieldErrors = problem.errors
        ? Object.entries(problem.errors)
            .map(([field, msg]) => `${field}: ${msg}`)
            .join('; ')
        : '';
      const message = fieldErrors || problem.detail || problem.title || fallback;
      return new ApiError(message, response.status, problem);
    } catch {
      return new ApiError(fallback, response.status);
    }
  }
  const text = await response.text().catch(() => '');
  return new ApiError(text || fallback, response.status);
}

async function requestJson<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      Accept: 'application/json',
      ...(init?.body ? { 'Content-Type': 'application/json' } : {}),
      ...init?.headers,
    },
  });
  if (!response.ok) {
    throw await parseError(response);
  }
  return (await response.json()) as T;
}

async function requestText(path: string): Promise<string> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: { Accept: 'text/plain' },
  });
  if (!response.ok) {
    throw await parseError(response);
  }
  return response.text();
}

export const api = {
  listCustomers(): Promise<Customer[]> {
    return requestJson<Customer[]>('/customers');
  },

  listProducts(): Promise<Product[]> {
    return requestJson<Product[]>('/products');
  },

  listOrders(filters: OrderListFilters = {}): Promise<OrderSummaryItem[]> {
    const params = new URLSearchParams();
    if (filters.status) params.set('status', filters.status);
    if (filters.customerId !== undefined) params.set('customerId', String(filters.customerId));
    if (filters.from) params.set('from', filters.from);
    if (filters.to) params.set('to', filters.to);
    const qs = params.toString();
    return requestJson<OrderSummaryItem[]>(`/orders${qs ? `?${qs}` : ''}`);
  },

  getOrder(id: number | string): Promise<OrderDetail> {
    return requestJson<OrderDetail>(`/orders/${id}`);
  },

  getOrderReceipt(id: number | string): Promise<string> {
    return requestText(`/orders/${id}/receipt`);
  },

  getDailySummary(date: string): Promise<DailySummary> {
    const params = new URLSearchParams({ date });
    return requestJson<DailySummary>(`/orders/summary?${params.toString()}`);
  },

  createOrder(input: CreateOrderInput): Promise<OrderDetail> {
    return requestJson<OrderDetail>('/orders', {
      method: 'POST',
      body: JSON.stringify(input),
    });
  },

  placeOrder(id: number | string): Promise<OrderDetail> {
    return requestJson<OrderDetail>(`/orders/${id}/place`, { method: 'POST' });
  },

  payOrder(id: number | string, input: PayOrderInput): Promise<OrderDetail> {
    return requestJson<OrderDetail>(`/orders/${id}/pay`, {
      method: 'POST',
      body: JSON.stringify(input),
    });
  },

  cancelOrder(id: number | string): Promise<OrderDetail> {
    return requestJson<OrderDetail>(`/orders/${id}/cancel`, { method: 'POST' });
  },
};
