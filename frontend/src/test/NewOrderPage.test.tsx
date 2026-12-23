import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import { NewOrderPage } from '../pages/NewOrderPage';

afterEach(() => {
  vi.restoreAllMocks();
});

describe('NewOrderPage', () => {
  it('submits a new draft order and navigates to its detail route', async () => {
    vi.spyOn(api, 'listCustomers').mockResolvedValueOnce([
      {
        id: 5,
        name: 'Siti Sarah',
        email: 'siti@example.my',
        phone: '+60123456704',
        createdAt: '2026-09-04T05:00:00Z',
      },
    ]);
    vi.spyOn(api, 'listProducts').mockResolvedValueOnce([
      {
        id: 1,
        sku: 'KOP-001',
        name: 'Kopi O',
        priceMyr: 19.99,
        stockQty: 50,
        active: true,
      },
      {
        id: 2,
        sku: 'OLD-030',
        name: 'Inactive Tin',
        priceMyr: 58.0,
        stockQty: 0,
        active: false,
      },
    ]);
    const createSpy = vi.spyOn(api, 'createOrder').mockResolvedValueOnce({
      id: 88,
      customerId: 5,
      customerName: 'Siti Sarah',
      customerEmail: 'siti@example.my',
      customerPhone: '+60123456704',
      status: 'DRAFT',
      subtotal: 59.97,
      tax: 4.8,
      total: 64.77,
      createdAt: '2026-11-12T03:00:00Z',
      updatedAt: '2026-11-12T03:00:00Z',
      items: [],
      payments: [],
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/orders/new']}>
        <Routes>
          <Route path="/orders/new" element={<NewOrderPage />} />
          <Route path="/orders/:id" element={<div>Created Order View</div>} />
        </Routes>
      </MemoryRouter>,
    );

    const qtyInput = await screen.findByLabelText('Quantity line 1');
    expect(screen.queryByText(/Inactive Tin/)).not.toBeInTheDocument();

    await user.clear(qtyInput);
    await user.type(qtyInput, '3');
    await user.click(screen.getByRole('button', { name: 'Create Draft Order' }));

    await waitFor(() =>
      expect(createSpy).toHaveBeenCalledWith({
        customerId: 5,
        items: [{ productId: 1, quantity: 3 }],
      }),
    );
    expect(await screen.findByText('Created Order View')).toBeInTheDocument();
  });
});
