import { render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import { ProductsPage } from '../pages/ProductsPage';

afterEach(() => {
  vi.restoreAllMocks();
});

describe('ProductsPage', () => {
  it('renders active and inactive products with stock and prices', async () => {
    vi.spyOn(api, 'listProducts').mockResolvedValueOnce([
      {
        id: 1,
        sku: 'KOP-001',
        name: 'Kopi O Kosong',
        priceMyr: 19.99,
        stockQty: 120,
        active: true,
      },
      {
        id: 2,
        sku: 'OLD-030',
        name: 'Seasonal Mooncake Tin',
        priceMyr: 58.0,
        stockQty: 0,
        active: false,
      },
    ]);

    render(<ProductsPage />);

    expect(await screen.findByText('KOP-001')).toBeInTheDocument();
    expect(screen.getByText('Kopi O Kosong')).toBeInTheDocument();
    expect(screen.getByText('ACTIVE')).toBeInTheDocument();
    expect(screen.getByText('Seasonal Mooncake Tin')).toBeInTheDocument();
    expect(screen.getByText('INACTIVE')).toBeInTheDocument();
  });
});
