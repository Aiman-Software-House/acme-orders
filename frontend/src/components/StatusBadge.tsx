import type { OrderStatus, PaymentStatus } from '../api/types';

interface StatusBadgeProps {
  status: OrderStatus | PaymentStatus | 'ACTIVE' | 'INACTIVE';
}

export function StatusBadge({ status }: StatusBadgeProps) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{status}</span>;
}
