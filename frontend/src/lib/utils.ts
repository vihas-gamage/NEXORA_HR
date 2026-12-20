import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatMoneyMinor(minorUnits: number | null | undefined, currency = 'LKR'): string {
  if (minorUnits === null || minorUnits === undefined) return '••••••';
  const major = minorUnits / 100;
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(major);
}

export function formatUtcToLocal(isoString: string | null | undefined, timeZone?: string): string {
  if (!isoString) return '—';
  const d = new Date(isoString);
  return new Intl.DateTimeFormat('en-GB', {
    dateStyle: 'medium',
    timeStyle: 'short',
    timeZone: timeZone || Intl.DateTimeFormat().resolvedOptions().timeZone,
  }).format(d);
}

export function getInitials(name: string): string {
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() ?? '')
    .join('');
}
