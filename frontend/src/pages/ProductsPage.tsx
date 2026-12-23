import { useEffect, useState } from 'react';
import { api } from '../api/client';
import type { Product } from '../api/types';
import { StatusBadge } from '../components/StatusBadge';
import { formatMyr } from '../utils/format';

export function ProductsPage() {
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      setError(null);
      try {
        const result = await api.listProducts();
        if (active) setProducts(result);
      } catch (err) {
        if (active) {
          setError(err instanceof Error ? err.message : 'Failed to load products');
        }
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, []);

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Products</h1>
          <p className="page-subtitle">Catalogue prices in MYR and available inventory</p>
        </div>
      </div>

      {error && (
        <div className="banner banner-error" role="alert">
          {error}
        </div>
      )}

      <div className="card">
        {loading ? (
          <p className="state-text">Loading products...</p>
        ) : products.length === 0 ? (
          <p className="state-text">No products found.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Name</th>
                  <th className="num">Price (MYR)</th>
                  <th className="num">Stock</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {products.map((product) => (
                  <tr key={product.id}>
                    <td>{product.sku}</td>
                    <td>{product.name}</td>
                    <td className="num">{formatMyr(product.priceMyr)}</td>
                    <td className="num">{product.stockQty}</td>
                    <td>
                      <StatusBadge status={product.active ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}
