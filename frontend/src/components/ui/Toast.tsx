import { create } from 'zustand';
import { X, CheckCircle2, AlertTriangle, Info } from 'lucide-react';
import { cn } from '@/lib/utils';

export interface ToastItem {
  id: string;
  title: string;
  description?: string;
  tone?: 'success' | 'error' | 'info';
  undoLabel?: string;
  onUndo?: () => void;
}

interface ToastState {
  toasts: ToastItem[];
  push: (toast: Omit<ToastItem, 'id'>) => void;
  dismiss: (id: string) => void;
}

export const useToastStore = create<ToastState>((set) => ({
  toasts: [],
  push: (toast) => {
    const id = Math.random().toString(36).slice(2);
    set((s) => ({ toasts: [...s.toasts, { ...toast, id }] }));
    setTimeout(() => {
      set((s) => ({ toasts: s.toasts.filter((t) => t.id !== id) }));
    }, 4500);
  },
  dismiss: (id) => set((s) => ({ toasts: s.toasts.filter((t) => t.id !== id) })),
}));

export function ToastViewport() {
  const { toasts, dismiss } = useToastStore();
  if (toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      className="fixed bottom-5 right-5 z-[60] flex w-full max-w-sm flex-col gap-2.5 px-4 sm:px-0"
    >
      {toasts.map((t) => {
        const Icon = t.tone === 'error' ? AlertTriangle : t.tone === 'info' ? Info : CheckCircle2;
        const iconTone =
          t.tone === 'error'
            ? 'text-rose-500'
            : t.tone === 'info'
            ? 'text-brand-500'
            : 'text-emerald-500';
        return (
          <div
            key={t.id}
            className={cn(
              'flex items-start gap-3 rounded-2xl border border-surface-border bg-surface p-4 shadow-elevated'
            )}
          >
            <Icon className={cn('mt-0.5 h-5 w-5 shrink-0', iconTone)} />
            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold text-ink-primary">{t.title}</p>
              {t.description && <p className="mt-0.5 text-xs text-ink-secondary">{t.description}</p>}
              {t.onUndo && (
                <button
                  type="button"
                  onClick={() => {
                    t.onUndo?.();
                    dismiss(t.id);
                  }}
                  className="mt-2 text-xs font-semibold text-brand-600 hover:underline"
                >
                  {t.undoLabel || 'Undo'}
                </button>
              )}
            </div>
            <button
              type="button"
              onClick={() => dismiss(t.id)}
              aria-label="Dismiss notification"
              className="rounded-lg p-1 text-ink-muted hover:bg-surface-muted hover:text-ink-primary"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
