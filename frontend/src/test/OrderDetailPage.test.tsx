import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import type { OrderDetail } from '../api/types';
import { OrderDetailPage } from '../pages/OrderDetailPage';

afterEach(() => {
  vi.restoreAllMocks();
});

const baseOrder: OrderDetail = {
  id: 7,
  customerId: 1,
  customerName: 'Haziq Danial',
  customerEmail: 'haziq@example.my',
  customerPhone: null,
  status: 'DRAFT',
  subtotal: 39.98,
  tax: 3.2,
  total: 43.18,
  createdAt: '2026-11-10T04:00:00Z',
  updatedAt: '2026-11-10T04:00:00Z',
  items: [
    {
      id: 1,
      productId: 1,
      productSku: 'KOP-001',
      productName: 'Kopi O Kosong Pack',
      quantity: 2,
      unitPrice: 19.99,
      lineTotal: 39.98,
    },
  ],
  payments: [],
};

describe('OrderDetailPage', () => {
  it('places a draft order and updates its status', async () => {
    vi.spyOn(api, 'getOrder').mockResolvedValueOnce(baseOrder);
    const placeSpy = vi.spyOn(api, 'placeOrder').mockResolvedValueOnce({
      ...baseOrder,
      status: 'PLACED',
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/orders/7']}>
        <Routes>
          <Route path="/orders/:id" element={<OrderDetailPage />} />
        </Routes>
      </MemoryRouter>,
    );

    expect(await screen.findByText('Kopi O Kosong Pack')).toBeInTheDocument();
    expect(screen.getByText('-')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Place Order' }));

    await waitFor(() => expect(placeSpy).toHaveBeenCalledWith(7));
    expect(await screen.findByRole('status')).toHaveTextContent('placed and stock reserved');
    expect(screen.getByText('PLACED')).toBeInTheDocument();
  });

  it('shows notice when a payment attempt is declined', async () => {
    const placedOrder: OrderDetail = { ...baseOrder, status: 'PLACED' };
    vi.spyOn(api, 'getOrder').mockResolvedValueOnce(placedOrder);
    vi.spyOn(api, 'payOrder').mockResolvedValueOnce({
      ...placedOrder,
      payments: [
        {
          id: 99,
          amount: 43.13,
          method: 'FPX',
          status: 'FAILED',
          providerRef: 'FAKE-DECL-FP-7-0001',
          createdAt: '2026-11-10T04:10:00Z',
        },
      ],
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/orders/7']}>
        <Routes>
          <Route path="/orders/:id" element={<OrderDetailPage />} />
        </Routes>
      </MemoryRouter>,
    );

    await screen.findByRole('button', { name: 'Pay Order' });
    await user.click(screen.getByRole('button', { name: 'Pay Order' }));

    expect(await screen.findByRole('status')).toHaveTextContent('Payment declined by gateway');
    expect(screen.getByText('FAILED')).toBeInTheDocument();
  });
});
