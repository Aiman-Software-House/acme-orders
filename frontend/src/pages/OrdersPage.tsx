import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { DailySummary, OrderStatus, OrderSummaryItem } from '../api/types';
import { StatusBadge } from '../components/StatusBadge';
import {
  formatMyr,
  formatMytDateTime,
  mytDateEndToUtcIso,
  mytDateStartToUtcIso,
} from '../utils/format';

const ORDER_STATUSES: OrderStatus[] = [
  'DRAFT',
  'PLACED',
  'PAID',
  'SHIPPED',
  'DELIVERED',
  'CANCELLED',
];

export function OrdersPage() {
  const [statusFilter, setStatusFilter] = useState<OrderStatus | ''>('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [orders, setOrders] = useState<OrderSummaryItem[]>([]);
  const [summary, setSummary] = useState<DailySummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      setError(null);
      try {
        const result = await api.listOrders({
          status: statusFilter,
          from: fromDate ? mytDateStartToUtcIso(fromDate) : undefined,
          to: toDate ? mytDateEndToUtcIso(toDate) : undefined,
        });
        if (!active) return;
        setOrders(result);

        if (fromDate && (!toDate || fromDate === toDate)) {
          const daily = await api.getDailySummary(fromDate);
          if (active) setSummary(daily);
        } else if (active) {
          setSummary(null);
        }
      } catch (err) {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Failed to load orders');
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [statusFilter, fromDate, toDate]);

  function handleReset() {
    setStatusFilter('');
    setFromDate('');
    setToDate('');
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Orders</h1>
          <p className="page-subtitle">All timestamps displayed in Asia/Kuala_Lumpur (MYT)</p>
        </div>
        <Link className="btn btn-primary" to="/orders/new">
          New Order
        </Link>
      </div>

      <div className="card">
        <div className="filters-bar">
          <label className="field">
            Status
            <select
              aria-label="Filter by status"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as OrderStatus | '')}
            >
              <option value="">All statuses</option>
              {ORDER_STATUSES.map((status) => (
                <option key={status} value={status}>
                  {status}
                </option>
              ))}
            </select>
          </label>

          <label className="field">
            From date (MYT)
            <input
              aria-label="From date"
              type="date"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
            />
          </label>

          <label className="field">
            To date (MYT)
            <input
              aria-label="To date"
              type="date"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
            />
          </label>

          <button type="button" className="btn" onClick={handleReset}>
            Clear filters
          </button>
        </div>
      </div>

      {summary && (
        <div className="card">
          <div className="summary-strip">
            <span className="summary-metric">
              Daily summary ({summary.date}): <strong>{summary.orderCount} orders</strong>
            </span>
            <span className="summary-metric">
              Total: <strong>{formatMyr(summary.totalAmount)}</strong>
            </span>
            <span className="page-subtitle">Timezone: {summary.timezone}</span>
          </div>
        </div>
      )}

      {error && (
        <div className="banner banner-error" role="alert">
          {error}
        </div>
      )}

      <div className="card">
        {loading ? (
          <p className="state-text">Loading orders...</p>
        ) : orders.length === 0 ? (
          <p className="state-text">No orders match the current filters.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order</th>
                  <th>Customer</th>
                  <th>Status</th>
                  <th className="num">Items</th>
                  <th className="num">Subtotal</th>
                  <th className="num">Tax</th>
                  <th className="num">Total</th>
                  <th>Created (MYT)</th>
                </tr>
              </thead>
              <tbody>
                {orders.map((order) => (
                  <tr key={order.id}>
                    <td>
                      <Link to={`/orders/${order.id}`}>#{order.id}</Link>
                    </td>
                    <td>{order.customerName}</td>
                    <td>
                      <StatusBadge status={order.status} />
                    </td>
                    <td className="num">{order.itemCount}</td>
                    <td className="num">{formatMyr(order.subtotal)}</td>
                    <td className="num">{formatMyr(order.tax)}</td>
                    <td className="num">{formatMyr(order.total)}</td>
                    <td>{formatMytDateTime(order.createdAt)}</td>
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
