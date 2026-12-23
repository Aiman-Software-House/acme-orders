import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import { OrdersPage } from '../pages/OrdersPage';

afterEach(() => {
  vi.restoreAllMocks();
});

describe('OrdersPage', () => {
  it('renders orders with MYT formatted timestamps', async () => {
    vi.spyOn(api, 'listOrders').mockResolvedValueOnce([
      {
        id: 101,
        customerId: 1,
        customerName: 'Aiman Hakim',
        status: 'PAID',
        subtotal: 100.0,
        tax: 8.0,
        total: 108.0,
        itemCount: 3,
        createdAt: '2026-10-31T16:15:00Z',
        updatedAt: '2026-10-31T16:30:00Z',
      },
    ]);

    render(
      <MemoryRouter>
        <OrdersPage />
      </MemoryRouter>,
    );

    expect(screen.getByText('Loading orders...')).toBeInTheDocument();
    const orderLink = await screen.findByText('#101');
    const row = orderLink.closest('tr')!;
    expect(within(row).getByText('Aiman Hakim')).toBeInTheDocument();
    expect(within(row).getByText('PAID')).toBeInTheDocument();
    // 2026-10-31T16:15:00Z is 2026-11-01 00:15 MYT
    expect(within(row).getByText(/01 Nov 2026.*00:15 MYT/)).toBeInTheDocument();
  });

  it('refetches orders when filtering by status', async () => {
    const listSpy = vi
      .spyOn(api, 'listOrders')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        {
          id: 42,
          customerId: 2,
          customerName: 'Nurul Aisyah',
          status: 'PLACED',
          subtotal: 50.0,
          tax: 4.0,
          total: 54.0,
          itemCount: 2,
          createdAt: '2026-11-05T03:00:00Z',
          updatedAt: '2026-11-05T03:05:00Z',
        },
      ]);

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <OrdersPage />
      </MemoryRouter>,
    );

    await screen.findByText('No orders match the current filters.');
    await user.selectOptions(screen.getByLabelText('Filter by status'), 'PLACED');

    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({
        status: 'PLACED',
        from: undefined,
        to: undefined,
      });
    });
    expect(await screen.findByText('#42')).toBeInTheDocument();
  });

  it('shows error banner when loading orders fails', async () => {
    vi.spyOn(api, 'listOrders').mockRejectedValueOnce(new Error('Network unavailable'));

    render(
      <MemoryRouter>
        <OrdersPage />
      </MemoryRouter>,
    );

    expect(await screen.findByRole('alert')).toHaveTextContent('Network unavailable');
  });
});
