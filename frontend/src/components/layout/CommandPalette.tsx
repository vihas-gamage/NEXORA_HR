import * as React from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, Users, Building2, Shield, FileCheck2, Settings, LayoutDashboard, Moon, Sun } from 'lucide-react';
import { Modal } from '@/components/ui/Modal';
import { useAuthStore } from '@/store/authStore';
import { useThemeStore } from '@/store/themeStore';
import { apiFetch } from '@/lib/api';

interface EmployeeSearchItem {
  id: string;
  employeeCode: string;
  fullName: string;
  designation: string;
  departmentName: string;
}

export function CommandPalette({ open, onOpenChange }: { open: boolean; onOpenChange: (o: boolean) => void }) {
  const navigate = useNavigate();
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const { setMode } = useThemeStore();
  const [query, setQuery] = React.useState('');
  const [employees, setEmployees] = React.useState<EmployeeSearchItem[]>([]);

  React.useEffect(() => {
    const handler = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        onOpenChange(!open);
      }
    };
    window.addEventListener('keydown', handler);
    return () => window.removeEventListener('keydown', handler);
  }, [open, onOpenChange]);

  React.useEffect(() => {
    if (!open || query.trim().length < 2) {
      setEmployees([]);
      return;
    }
    const timer = setTimeout(() => {
      apiFetch<{ content: EmployeeSearchItem[] }>(`/employees?query=${encodeURIComponent(query)}&size=5`)
        .then((res) => setEmployees(res.content || []))
        .catch(() => setEmployees([]));
    }, 180);
    return () => clearTimeout(timer);
  }, [open, query]);

  const actions = [
    { label: 'Executive Overview', icon: LayoutDashboard, path: '/', visible: true },
    { label: 'People Directory', icon: Users, path: '/employees', visible: hasPermission('employee.profile.read') },
    { label: 'Organization & Org Chart', icon: Building2, path: '/organization', visible: hasPermission('org.structure.read') },
    { label: 'Roles & Permissions Matrix', icon: Shield, path: '/rbac', visible: hasPermission('rbac.role.read') },
    { label: 'Immutable Audit Log', icon: FileCheck2, path: '/audit', visible: hasPermission('audit.log.read') },
    { label: 'Settings & Security (2FA / Branding)', icon: Settings, path: '/settings', visible: true },
  ].filter((a) => a.visible && (!query || a.label.toLowerCase().includes(query.toLowerCase())));

  const go = (path: string) => {
    onOpenChange(false);
    setQuery('');
    navigate(path);
  };

  return (
    <Modal open={open} onOpenChange={onOpenChange} title="Quick Command & Search" className="max-w-lg p-4">
      <div className="relative">
        <Search className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-ink-muted" />
        <input
          autoFocus
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Jump to module or search employee by name / code..."
          className="w-full rounded-xl border border-surface-border bg-surface-subtle py-2.5 pl-10 pr-4 text-sm text-ink-primary placeholder:text-ink-muted focus:border-brand-500 focus:outline-none"
        />
      </div>

      <div className="mt-4 max-h-72 space-y-3 overflow-y-auto">
        {employees.length > 0 && (
          <div>
            <p className="px-2 pb-1 text-[11px] font-semibold uppercase tracking-wider text-ink-muted">People</p>
            <div className="space-y-1">
              {employees.map((emp) => (
                <button
                  key={emp.id}
                  type="button"
                  onClick={() => go(`/employees/${emp.id}`)}
                  className="flex w-full items-center justify-between rounded-xl px-3 py-2 text-left text-sm hover:bg-surface-muted"
                >
                  <div>
                    <span className="font-medium text-ink-primary">{emp.fullName}</span>
                    <span className="ml-2 text-xs text-ink-muted">{emp.designation}</span>
                  </div>
                  <span className="rounded-md bg-surface-muted px-2 py-0.5 text-xs font-mono text-ink-secondary">
                    {emp.employeeCode}
                  </span>
                </button>
              ))}
            </div>
          </div>
        )}

        <div>
          <p className="px-2 pb-1 text-[11px] font-semibold uppercase tracking-wider text-ink-muted">Navigation</p>
          <div className="space-y-1">
            {actions.map((a) => (
              <button
                key={a.path}
                type="button"
                onClick={() => go(a.path)}
                className="flex w-full items-center gap-3 rounded-xl px-3 py-2 text-left text-sm text-ink-primary hover:bg-surface-muted"
              >
                <a.icon className="h-4 w-4 text-brand-500" />
                <span>{a.label}</span>
              </button>
            ))}
          </div>
        </div>

        <div>
          <p className="px-2 pb-1 text-[11px] font-semibold uppercase tracking-wider text-ink-muted">Appearance</p>
          <div className="flex gap-2 px-2">
            <button
              type="button"
              onClick={() => {
                setMode('light');
                onOpenChange(false);
              }}
              className="flex items-center gap-1.5 rounded-lg border border-surface-border px-3 py-1.5 text-xs text-ink-secondary hover:bg-surface-muted"
            >
              <Sun className="h-3.5 w-3.5" /> Light Theme
            </button>
            <button
              type="button"
              onClick={() => {
                setMode('dark');
                onOpenChange(false);
              }}
              className="flex items-center gap-1.5 rounded-lg border border-surface-border px-3 py-1.5 text-xs text-ink-secondary hover:bg-surface-muted"
            >
              <Moon className="h-3.5 w-3.5" /> Dark Theme
            </button>
          </div>
        </div>
      </div>
    </Modal>
  );
}
