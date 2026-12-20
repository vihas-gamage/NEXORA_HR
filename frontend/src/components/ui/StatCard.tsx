import * as React from 'react';
import { cn } from '@/lib/utils';
import { Skeleton } from './Input';

export function StatCard({
  label,
  value,
  hint,
  icon,
  accent,
  loading,
}: {
  label: string;
  value: string | number;
  hint?: string;
  icon?: React.ReactNode;
  accent?: 'brand' | 'cyan' | 'emerald' | 'amber';
  loading?: boolean;
}) {
  const accentStyles = {
    brand: 'bg-brand-50 text-brand-600 dark:bg-brand-950/60 dark:text-brand-300',
    cyan: 'bg-cyan-50 text-cyan-600 dark:bg-cyan-950/50 dark:text-cyan-300',
    emerald: 'bg-emerald-50 text-emerald-600 dark:bg-emerald-950/50 dark:text-emerald-300',
    amber: 'bg-amber-50 text-amber-600 dark:bg-amber-950/50 dark:text-amber-300',
  }[accent || 'brand'];

  if (loading) {
    return (
      <div className="rounded-card border border-surface-border bg-surface p-5 shadow-soft">
        <Skeleton className="h-4 w-24" />
        <Skeleton className="mt-3 h-8 w-20" />
        <Skeleton className="mt-2 h-3 w-32" />
      </div>
    );
  }

  return (
    <div className="rounded-card border border-surface-border bg-surface p-5 shadow-soft transition-all hover:border-brand-300/60">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-medium uppercase tracking-wider text-ink-muted">{label}</p>
          <p className="mt-2 font-display text-2xl font-bold tracking-tight text-ink-primary tabular-nums">
            {value}
          </p>
          {hint && <p className="mt-1 text-xs text-ink-secondary">{hint}</p>}
        </div>
        {icon && <div className={cn('flex h-10 w-10 items-center justify-center rounded-xl', accentStyles)}>{icon}</div>}
      </div>
    </div>
  );
}

export function EmptyState({
  icon,
  title,
  description,
  action,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-card border border-dashed border-surface-border bg-surface/60 px-6 py-14 text-center">
      <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-brand-50 text-brand-600 dark:bg-brand-950/50 dark:text-brand-300">
        {icon}
      </div>
      <h3 className="mt-4 font-display text-base font-semibold text-ink-primary">{title}</h3>
      <p className="mt-1 max-w-sm text-sm text-ink-secondary">{description}</p>
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}
