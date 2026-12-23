import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/client';
import type { Customer, Product } from '../api/types';
import { formatMyr } from '../utils/format';

interface OrderLineDraft {
  key: number;
  productId: string;
  quantity: string;
}

const ESTIMATED_TAX_RATE = 0.08;

export function NewOrderPage() {
  const navigate = useNavigate();
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [customerId, setCustomerId] = useState('');
  const [lines, setLines] = useState<OrderLineDraft[]>([{ key: 1, productId: '', quantity: '1' }]);
  const [nextKey, setNextKey] = useState(2);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      setError(null);
      try {
        const [customerList, productList] = await Promise.all([
          api.listCustomers(),
          api.listProducts(),
        ]);
        if (!active) return;
        setCustomers(customerList);
        const activeProducts = productList.filter((p) => p.active);
        setProducts(activeProducts);
        if (customerList.length > 0) {
          setCustomerId(String(customerList[0].id));
        }
        if (activeProducts.length > 0) {
          setLines([{ key: 1, productId: String(activeProducts[0].id), quantity: '1' }]);
        }
      } catch (err) {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Failed to load form data');
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, []);

  function addLine() {
    const defaultProductId = products[0] ? String(products[0].id) : '';
    setLines((prev) => [...prev, { key: nextKey, productId: defaultProductId, quantity: '1' }]);
    setNextKey((prev) => prev + 1);
  }

  function removeLine(key: number) {
    setLines((prev) => prev.filter((line) => line.key !== key));
  }

  function updateLine(key: number, field: 'productId' | 'quantity', value: string) {
    setLines((prev) => prev.map((line) => (line.key === key ? { ...line, [field]: value } : line)));
  }

  const productById = new Map(products.map((p) => [String(p.id), p]));
  const estimatedSubtotal = lines.reduce((sum, line) => {
    const product = productById.get(line.productId);
    const qty = Number(line.quantity);
    if (!product || !Number.isFinite(qty) || qty <= 0) return sum;
    return sum + product.priceMyr * qty;
  }, 0);
  const estimatedTax = estimatedSubtotal * ESTIMATED_TAX_RATE;
  const estimatedTotal = estimatedSubtotal + estimatedTax;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);

    if (!customerId) {
      setError('Please select a customer.');
      return;
    }

    const items = lines.map((line) => ({
      productId: Number(line.productId),
      quantity: Number(line.quantity),
    }));

    if (items.length === 0) {
      setError('Add at least one order line.');
      return;
    }

    if (
      items.some((item) => !item.productId || !Number.isInteger(item.quantity) || item.quantity < 1)
    ) {
      setError('Each line must have a valid product and positive whole quantity.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await api.createOrder({
        customerId: Number(customerId),
        items,
      });
      navigate(`/orders/${created.id}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create order');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>New Order</h1>
          <p className="page-subtitle">Creates a DRAFT order with server-calculated totals</p>
        </div>
        <Link className="btn" to="/orders">
          Cancel
        </Link>
      </div>

      {error && (
        <div className="banner banner-error" role="alert">
          {error}
        </div>
      )}

      <div className="card">
        {loading ? (
          <p className="state-text">Loading customers and products...</p>
        ) : (
          <form onSubmit={handleSubmit}>
            <label className="field" style={{ maxWidth: 420, marginBottom: 18 }}>
              Customer
              <select
                aria-label="Customer"
                value={customerId}
                onChange={(e) => setCustomerId(e.target.value)}
              >
                {customers.map((customer) => (
                  <option key={customer.id} value={customer.id}>
                    {customer.name} ({customer.email})
                  </option>
                ))}
              </select>
            </label>

            <h2>Order Lines</h2>
            {lines.map((line, index) => (
              <div className="line-row" key={line.key}>
                <label className="field">
                  Product {index + 1}
                  <select
                    aria-label={`Product line ${index + 1}`}
                    value={line.productId}
                    onChange={(e) => updateLine(line.key, 'productId', e.target.value)}
                  >
                    {products.map((product) => (
                      <option key={product.id} value={product.id}>
                        {product.sku} — {product.name} ({formatMyr(product.priceMyr)}, stock:{' '}
                        {product.stockQty})
                      </option>
                    ))}
                  </select>
                </label>

                <label className="field">
                  Qty
                  <input
                    aria-label={`Quantity line ${index + 1}`}
                    type="number"
                    min="1"
                    step="1"
                    value={line.quantity}
                    onChange={(e) => updateLine(line.key, 'quantity', e.target.value)}
                  />
                </label>

                <button
                  type="button"
                  className="btn"
                  disabled={lines.length === 1}
                  onClick={() => removeLine(line.key)}
                >
                  Remove
                </button>
              </div>
            ))}

            <button type="button" className="btn" onClick={addLine}>
              + Add Line
            </button>

            <div className="totals-box">
              <div className="totals-row">
                <span>Est. Subtotal</span>
                <span>{formatMyr(estimatedSubtotal)}</span>
              </div>
              <div className="totals-row">
                <span>Est. Tax (8%)</span>
                <span>{formatMyr(estimatedTax)}</span>
              </div>
              <div className="totals-row grand">
                <span>Est. Total</span>
                <span>{formatMyr(estimatedTotal)}</span>
              </div>
            </div>

            <div className="actions-row" style={{ marginTop: 18 }}>
              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting ? 'Creating...' : 'Create Draft Order'}
              </button>
            </div>
          </form>
        )}
      </div>
    </section>
  );
}
