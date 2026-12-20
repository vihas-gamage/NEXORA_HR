import * as React from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  LayoutDashboard,
  Users,
  Building2,
  Shield,
  FileCheck2,
  Settings,
  LogOut,
  Search,
  Sun,
  Moon,
  Monitor,
  PanelLeftClose,
  PanelLeftOpen,
  Globe,
  Sparkles,
  Menu,
} from 'lucide-react';
import { useAuthStore } from '@/store/authStore';
import { useThemeStore, type ThemeMode } from '@/store/themeStore';
import { cn, getInitials } from '@/lib/utils';
import { apiFetch } from '@/lib/api';
import { CommandPalette } from './CommandPalette';

export function AppShell() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const { user, company, clearSession, hasPermission } = useAuthStore();
  const { mode, setMode } = useThemeStore();

  const [collapsed, setCollapsed] = React.useState(false);
  const [mobileOpen, setMobileOpen] = React.useState(false);
  const [cmdOpen, setCmdOpen] = React.useState(false);

  const navItems = [
    { to: '/', label: t('nav.overview'), icon: LayoutDashboard, visible: true, end: true },
    { to: '/employees', label: t('nav.employees'), icon: Users, visible: hasPermission('employee.profile.read') },
    { to: '/organization', label: t('nav.organization'), icon: Building2, visible: hasPermission('org.structure.read') },
    { to: '/rbac', label: t('nav.rbac'), icon: Shield, visible: hasPermission('rbac.role.read') },
    { to: '/audit', label: t('nav.audit'), icon: FileCheck2, visible: hasPermission('audit.log.read') },
    { to: '/settings', label: t('nav.settings'), icon: Settings, visible: true },
  ].filter((item) => item.visible);

  const handleLogout = async () => {
    try {
      await apiFetch('/auth/logout', { method: 'POST' });
    } catch {
      // Ignore logout network error and clear local state
    }
    clearSession();
    navigate('/login');
  };

  const changeLocale = (lng: string) => {
    i18n.changeLanguage(lng);
    localStorage.setItem('nexora_locale', lng);
  };

  const nextTheme = () => {
    const order: ThemeMode[] = ['light', 'dark', 'system'];
    const idx = order.indexOf(mode);
    setMode(order[(idx + 1) % order.length]);
  };

  const ThemeIcon = mode === 'dark' ? Moon : mode === 'light' ? Sun : Monitor;

  return (
    <div className="flex min-h-screen bg-surface-subtle text-ink-primary">
      {/* Desktop & Mobile Sidebar */}
      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-40 flex flex-col border-r border-surface-border bg-surface transition-all duration-200 lg:static',
          collapsed ? 'w-[76px]' : 'w-64',
          mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        )}
      >
        <div className="flex h-16 items-center justify-between border-b border-surface-border px-4">
          <div className="flex items-center gap-2.5 overflow-hidden">
            <div
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-white shadow-soft"
              style={{ background: company?.primaryColor || '#5B4BFF' }}
            >
              <Sparkles className="h-4 w-4" />
            </div>
            {!collapsed && (
              <div className="min-w-0">
                <p className="truncate font-display text-sm font-bold tracking-tight text-ink-primary">
                  NEXORA HR
                </p>
                <p className="truncate text-[11px] font-medium text-ink-muted">
                  {company?.name || 'Enterprise OS'}
                </p>
              </div>
            )}
          </div>
          <button
            type="button"
            onClick={() => setCollapsed((c) => !c)}
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            className="hidden h-8 w-8 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-muted hover:text-ink-primary lg:flex"
          >
            {collapsed ? <PanelLeftOpen className="h-4 w-4" /> : <PanelLeftClose className="h-4 w-4" />}
          </button>
        </div>

        <nav className="flex-1 space-y-1 p-3" aria-label="Primary Navigation">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) =>
                cn(
                  'flex min-h-[42px] items-center gap-3 rounded-xl px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-brand-50 text-brand-700 dark:bg-brand-950/70 dark:text-brand-300'
                    : 'text-ink-secondary hover:bg-surface-muted hover:text-ink-primary'
                )
              }
            >
              <item.icon className="h-4 w-4 shrink-0" />
              {!collapsed && <span className="truncate">{item.label}</span>}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-surface-border p-3">
          <div className={cn('flex items-center gap-3 rounded-xl bg-surface-subtle p-2.5', collapsed && 'justify-center')}>
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-brand-600 text-xs font-bold text-white">
              {getInitials(user?.fullName || 'NX')}
            </div>
            {!collapsed && (
              <div className="min-w-0 flex-1">
                <p className="truncate text-xs font-semibold text-ink-primary">{user?.fullName}</p>
                <p className="truncate text-[11px] text-ink-muted">{user?.roles?.[0]?.replace('_', ' ')}</p>
              </div>
            )}
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className={cn(
              'mt-2 flex w-full min-h-[38px] items-center gap-3 rounded-xl px-3 py-2 text-xs font-medium text-ink-secondary hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40',
              collapsed && 'justify-center'
            )}
          >
            <LogOut className="h-4 w-4 shrink-0" />
            {!collapsed && <span>{t('nav.signOut')}</span>}
          </button>
        </div>
      </aside>

      {mobileOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-950/40 lg:hidden"
          onClick={() => setMobileOpen(false)}
          aria-hidden="true"
        />
      )}

      {/* Main Content Area */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between gap-4 border-b border-surface-border bg-surface/90 px-4 backdrop-blur md:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation menu"
              className="flex h-10 w-10 items-center justify-center rounded-xl border border-surface-border lg:hidden"
            >
              <Menu className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={() => setCmdOpen(true)}
              className="flex h-10 w-56 items-center justify-between gap-2 rounded-xl border border-surface-border bg-surface-subtle px-3 text-xs text-ink-muted transition-colors hover:border-brand-300 md:w-80"
            >
              <span className="flex items-center gap-2 truncate">
                <Search className="h-3.5 w-3.5 shrink-0" />
                <span className="truncate">{t('app.searchPlaceholder')}</span>
              </span>
              <kbd className="hidden rounded border border-surface-border bg-surface px-1.5 py-0.5 text-[10px] font-semibold text-ink-secondary sm:inline">
                Ctrl K
              </kbd>
            </button>
          </div>

          <div className="flex items-center gap-2">
            <span className="hidden items-center gap-1.5 rounded-full border border-surface-border bg-surface-subtle px-3 py-1 text-xs font-medium text-ink-secondary sm:inline-flex">
              <span className="h-2 w-2 rounded-full bg-emerald-500" />
              {company?.code} · {user?.effectiveScope}
            </span>

            <div className="flex items-center gap-1 rounded-xl border border-surface-border bg-surface-subtle px-2 py-1">
              <Globe className="h-3.5 w-3.5 text-ink-muted" />
              <select
                aria-label="Language selector"
                value={i18n.language}
                onChange={(e) => changeLocale(e.target.value)}
                className="bg-transparent text-xs font-medium text-ink-primary focus:outline-none"
              >
                <option value="en">EN</option>
                <option value="si">සිං</option>
                <option value="ta">தமிழ்</option>
              </select>
            </div>

            <button
              type="button"
              onClick={nextTheme}
              title={`Theme: ${mode}`}
              aria-label={`Switch theme (current: ${mode})`}
              className="flex h-10 w-10 items-center justify-center rounded-xl border border-surface-border bg-surface hover:bg-surface-muted"
            >
              <ThemeIcon className="h-4 w-4 text-ink-secondary" />
            </button>
          </div>
        </header>

        <main className="mx-auto w-full max-w-[1440px] flex-1 p-4 md:p-8">
          <Outlet />
        </main>
      </div>

      <CommandPalette open={cmdOpen} onOpenChange={setCmdOpen} />
    </div>
  );
}
