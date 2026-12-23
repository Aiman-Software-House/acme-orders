export const BUSINESS_TIMEZONE = 'Asia/Kuala_Lumpur';

const myrFormatter = new Intl.NumberFormat('en-MY', {
  style: 'currency',
  currency: 'MYR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const mytDateTimeFormatter = new Intl.DateTimeFormat('en-MY', {
  timeZone: BUSINESS_TIMEZONE,
  year: 'numeric',
  month: 'short',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hour12: false,
});

export function formatMyr(amount: number): string {
  return myrFormatter.format(amount);
}

export function formatMytDateTime(isoUtc: string): string {
  const date = new Date(isoUtc);
  if (Number.isNaN(date.getTime())) {
    return isoUtc;
  }
  return `${mytDateTimeFormatter.format(date)} MYT`;
}

export function mytDateStartToUtcIso(dateStr: string): string {
  return new Date(`${dateStr}T00:00:00+08:00`).toISOString();
}

export function mytDateEndToUtcIso(dateStr: string): string {
  return new Date(`${dateStr}T23:59:59.999+08:00`).toISOString();
}
