import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import type { OrderDetail, PaymentMethod } from '../api/types';
import { StatusBadge } from '../components/StatusBadge';
import { formatMyr, formatMytDateTime } from '../utils/format';

const PAYMENT_METHODS: PaymentMethod[] = ['CARD', 'FPX', 'EWALLET'];

export function OrderDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [order, setOrder] = useState<OrderDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<{ kind: 'info' | 'success'; text: string } | null>(null);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('FPX');
  const [paymentAmount, setPaymentAmount] = useState('');
  const [receipt, setReceipt] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    let active = true;
    async function load() {
      setLoading(true);
      setError(null);
      try {
        const detail = await api.getOrder(id!);
        if (!active) return;
        setOrder(detail);
        setPaymentAmount(detail.total.toFixed(2));
      } catch (err) {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Failed to load order');
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [id]);

  async function handlePlace() {
    if (!order) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await api.placeOrder(order.id);
      setOrder(updated);
      setPaymentAmount(updated.total.toFixed(2));
      setNotice({ kind: 'success', text: `Order #${updated.id} placed and stock reserved.` });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to place order');
    } finally {
      setBusy(false);
    }
  }

  async function handlePay() {
    if (!order) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const parsedAmount = paymentAmount.trim() ? Number(paymentAmount) : undefined;
      const updated = await api.payOrder(order.id, {
        method: paymentMethod,
        ...(parsedAmount !== undefined && Number.isFinite(parsedAmount)
          ? { amount: parsedAmount }
          : {}),
      });
      setOrder(updated);
      const latest = updated.payments[updated.payments.length - 1];
      if (latest?.status === 'SUCCEEDED') {
        setNotice({
          kind: 'success',
          text: `Payment succeeded (${latest.providerRef ?? 'confirmed'}).`,
        });
      } else {
        setNotice({
          kind: 'info',
          text: `Payment declined by gateway (${latest?.providerRef ?? 'FAILED'}). Order remains PLACED.`,
        });
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to process payment');
    } finally {
      setBusy(false);
    }
  }

  async function handleCancel() {
    if (!order) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await api.cancelOrder(order.id);
      setOrder(updated);
      setNotice({ kind: 'success', text: `Order #${updated.id} cancelled.` });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to cancel order');
    } finally {
      setBusy(false);
    }
  }

  async function handleToggleReceipt() {
    if (!order) return;
    if (receipt !== null) {
      setReceipt(null);
      return;
    }
    setError(null);
    try {
      const text = await api.getOrderReceipt(order.id);
      setReceipt(text);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load receipt');
    }
  }

  if (loading) {
    return <p className="state-text">Loading order...</p>;
  }

  if (error && !order) {
    return (
      <section>
        <div className="banner banner-error" role="alert">
          {error}
        </div>
        <Link className="btn" to="/orders">
          Back to Orders
        </Link>
      </section>
    );
  }

  if (!order) {
    return <p className="state-text">Order not found.</p>;
  }

  const canPlace = order.status === 'DRAFT';
  const canPay = order.status === 'PLACED';
  const canCancel = order.status === 'DRAFT' || order.status === 'PLACED';

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>
            Order #{order.id} <StatusBadge status={order.status} />
          </h1>
          <p className="page-subtitle">Created {formatMytDateTime(order.createdAt)}</p>
        </div>
        <div className="actions-row">
          <button type="button" className="btn" onClick={handleToggleReceipt}>
            {receipt !== null ? 'Hide Receipt' : 'View Receipt'}
          </button>
          <Link className="btn" to="/orders">
            Back to Orders
          </Link>
        </div>
      </div>

      {error && (
        <div className="banner banner-error" role="alert">
          {error}
        </div>
      )}

      {notice && (
        <div className={`banner banner-${notice.kind}`} role="status">
          {notice.text}
        </div>
      )}

      <div className="card">
        <h2>Customer &amp; Details</h2>
        <div className="detail-grid">
          <div>
            <div className="meta-label">Customer</div>
            <div className="meta-value">{order.customerName}</div>
          </div>
          <div>
            <div className="meta-label">Email</div>
            <div className="meta-value">{order.customerEmail}</div>
          </div>
          <div>
            <div className="meta-label">Phone</div>
            <div className="meta-value">{order.customerPhone ?? '-'}</div>
          </div>
          <div>
            <div className="meta-label">Last Updated</div>
            <div className="meta-value">{formatMytDateTime(order.updatedAt)}</div>
          </div>
        </div>
        {receipt !== null && <pre className="receipt-pre">{receipt}</pre>}
      </div>

      {(canPlace || canPay || canCancel) && (
        <div className="card">
          <h2>Actions</h2>
          <div className="actions-row">
            {canPlace && (
              <button
                type="button"
                className="btn btn-primary"
                disabled={busy}
                onClick={handlePlace}
              >
                Place Order
              </button>
            )}

            {canPay && (
              <>
                <label className="field">
                  Payment Method
                  <select
                    aria-label="Payment method"
                    value={paymentMethod}
                    onChange={(e) => setPaymentMethod(e.target.value as PaymentMethod)}
                  >
                    {PAYMENT_METHODS.map((method) => (
                      <option key={method} value={method}>
                        {method}
                      </option>
                    ))}
                  </select>
                </label>

                <label className="field">
                  Amount (MYR)
                  <input
                    aria-label="Payment amount"
                    type="number"
                    step="0.01"
                    min="0.01"
                    value={paymentAmount}
                    onChange={(e) => setPaymentAmount(e.target.value)}
                  />
                </label>

                <button
                  type="button"
                  className="btn btn-primary"
                  disabled={busy}
                  onClick={handlePay}
                >
                  Pay Order
                </button>
              </>
            )}

            {canCancel && (
              <button
                type="button"
                className="btn btn-danger"
                disabled={busy}
                onClick={handleCancel}
              >
                Cancel Order
              </button>
            )}
          </div>
        </div>
      )}

      <div className="card">
        <h2>Items</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Product</th>
                <th className="num">Qty</th>
                <th className="num">Unit Price</th>
                <th className="num">Line Total</th>
              </tr>
            </thead>
            <tbody>
              {order.items.map((item) => (
                <tr key={item.id}>
                  <td>{item.productSku}</td>
                  <td>{item.productName}</td>
                  <td className="num">{item.quantity}</td>
                  <td className="num">{formatMyr(item.unitPrice)}</td>
                  <td className="num">{formatMyr(item.lineTotal)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="totals-box">
          <div className="totals-row">
            <span>Subtotal</span>
            <span>{formatMyr(order.subtotal)}</span>
          </div>
          <div className="totals-row">
            <span>Tax</span>
            <span>{formatMyr(order.tax)}</span>
          </div>
          <div className="totals-row grand">
            <span>Total</span>
            <span>{formatMyr(order.total)}</span>
          </div>
        </div>
      </div>

      <div className="card">
        <h2>Payments</h2>
        {order.payments.length === 0 ? (
          <p className="state-text">No payment attempts yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Method</th>
                  <th>Status</th>
                  <th className="num">Amount</th>
                  <th>Reference</th>
                  <th>Created (MYT)</th>
                </tr>
              </thead>
              <tbody>
                {order.payments.map((payment) => (
                  <tr key={payment.id}>
                    <td>#{payment.id}</td>
                    <td>{payment.method}</td>
                    <td>
                      <StatusBadge status={payment.status} />
                    </td>
                    <td className="num">{formatMyr(payment.amount)}</td>
                    <td>{payment.providerRef ?? '-'}</td>
                    <td>{formatMytDateTime(payment.createdAt)}</td>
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
