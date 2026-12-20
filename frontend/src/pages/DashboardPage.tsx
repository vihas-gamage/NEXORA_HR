import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Users, Building2, UserCheck, ClipboardList, ShieldCheck, ArrowUpRight, Globe } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';
import { apiFetch } from '@/lib/api';
import { formatUtcToLocal } from '@/lib/utils';
import { useAuthStore } from '@/store/authStore';
import { StatCard } from '@/components/ui/StatCard';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';

interface DashboardSummary {
  totalEmployees: number;
  activeEmployees: number;
  probationEmployees: number;
  countryCount: number;
  branchCount: number;
  departmentCount: number;
  pendingOnboardingTasks: number;
  headcountByCountry: { label: string; value: number }[];
  headcountByBranch: { label: string; value: number }[];
  headcountByDepartment: { label: string; value: number }[];
  headcountByWorkMode: { label: string; value: number }[];
  recentAuditEvents: {
    id: string;
    sequenceNo: number;
    actorEmail: string;
    action: string;
    summary: string;
    occurredAt: string;
  }[];
}

const CHART_COLORS = ['#5B4BFF', '#06B6D4', '#10B981', '#F59E0B', '#8B5CF6', '#EC4899'];

export function DashboardPage() {
  const { t } = useTranslation();
  const { user, company, hasPermission } = useAuthStore();

  const { data, isLoading } = useQuery({
    queryKey: ['dashboard-summary', company?.id],
    queryFn: () => apiFetch<DashboardSummary>('/dashboard/summary'),
  });

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2 }}
      className="space-y-6"
    >
      {/* Header */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <div className="flex items-center gap-2">
            <Badge tone="brand">{company?.planTier || 'ENTERPRISE'}</Badge>
            <span className="text-xs text-ink-muted">
              Signed in as <strong className="text-ink-primary">{user?.roles?.[0]}</strong> · Scope:{' '}
              <strong className="text-ink-primary">{user?.effectiveScope}</strong>
            </span>
          </div>
          <h1 className="mt-2 font-display text-2xl font-bold tracking-tight text-ink-primary md:text-3xl">
            {t('dashboard.title')}
          </h1>
          <p className="mt-1 text-sm text-ink-secondary">{t('dashboard.subtitle')}</p>
        </div>

        <div className="flex flex-wrap gap-2">
          {hasPermission('employee.profile.read') && (
            <Link
              to="/employees"
              className="inline-flex h-10 items-center gap-2 rounded-xl bg-brand-600 px-4 text-sm font-medium text-white shadow-soft hover:bg-brand-700"
            >
              View People Directory <ArrowUpRight className="h-4 w-4" />
            </Link>
          )}
        </div>
      </div>

      {/* KPI Row */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          loading={isLoading}
          label={t('dashboard.totalHeadcount')}
          value={data?.totalEmployees ?? 0}
          hint={`${data?.countryCount ?? 0} countries · ${data?.departmentCount ?? 0} departments`}
          icon={<Users className="h-5 w-5" />}
          accent="brand"
        />
        <StatCard
          loading={isLoading}
          label={t('dashboard.activeStaff')}
          value={data?.activeEmployees ?? 0}
          hint={`${data?.probationEmployees ?? 0} in probation`}
          icon={<UserCheck className="h-5 w-5" />}
          accent="emerald"
        />
        <StatCard
          loading={isLoading}
          label={t('dashboard.countriesAndBranches')}
          value={data?.branchCount ?? 0}
          hint={data?.headcountByCountry?.map((c) => `${c.label}: ${c.value}`).join(' · ')}
          icon={<Building2 className="h-5 w-5" />}
          accent="cyan"
        />
        <StatCard
          loading={isLoading}
          label={t('dashboard.pendingOnboarding')}
          value={data?.pendingOnboardingTasks ?? 0}
          hint="Active compliance & IT tasks"
          icon={<ClipboardList className="h-5 w-5" />}
          accent="amber"
        />
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Headcount by Branch</CardTitle>
            <Badge tone="cyan">Multi-Location</Badge>
          </CardHeader>
          <CardContent className="h-72">
            {data && (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.headcountByBranch} layout="vertical" margin={{ left: 20, right: 20 }}>
                  <XAxis type="number" stroke="#94a3b8" fontSize={12} />
                  <YAxis type="category" dataKey="label" width={145} stroke="#94a3b8" fontSize={12} />
                  <Tooltip
                    contentStyle={{
                      borderRadius: 12,
                      border: '1px solid rgba(148,163,184,0.25)',
                      background: 'rgb(var(--surface-0))',
                      color: 'rgb(var(--ink-primary))',
                    }}
                  />
                  <Bar dataKey="value" radius={[0, 8, 8, 0]}>
                    {data.headcountByBranch.map((_, idx) => (
                      <Cell key={idx} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Headcount by Department</CardTitle>
            <Badge tone="brand">Org Structure</Badge>
          </CardHeader>
          <CardContent className="h-72">
            {data && (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.headcountByDepartment} margin={{ left: 0, right: 16 }}>
                  <XAxis dataKey="label" stroke="#94a3b8" fontSize={11} interval={0} angle={-12} textAnchor="end" height={54} />
                  <YAxis stroke="#94a3b8" fontSize={12} />
                  <Tooltip
                    contentStyle={{
                      borderRadius: 12,
                      border: '1px solid rgba(148,163,184,0.25)',
                      background: 'rgb(var(--surface-0))',
                      color: 'rgb(var(--ink-primary))',
                    }}
                  />
                  <Bar dataKey="value" radius={[8, 8, 0, 0]} fill="#5B4BFF" />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Bottom Row: Global Footprint & Audit Stream */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <Card>
          <CardHeader>
            <CardTitle>Workforce Distribution</CardTitle>
            <Globe className="h-4 w-4 text-ink-muted" />
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <p className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Country Entities</p>
              <div className="space-y-2">
                {data?.headcountByCountry.map((c) => (
                  <div key={c.label} className="flex items-center justify-between rounded-xl bg-surface-subtle px-3.5 py-2.5 text-sm">
                    <span className="font-medium text-ink-primary">{c.label}</span>
                    <span className="font-semibold tabular-nums text-brand-600">{c.value} staff</span>
                  </div>
                ))}
              </div>
            </div>

            <div>
              <p className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Work Mode</p>
              <div className="flex flex-wrap gap-2">
                {data?.headcountByWorkMode.map((m) => (
                  <Badge key={m.label} tone="neutral">
                    {m.label}: <strong className="tabular-nums">{m.value}</strong>
                  </Badge>
                ))}
              </div>
            </div>
          </CardContent>
        </Card>

        <Card className="lg:col-span-2">
          <CardHeader>
            <div className="flex items-center gap-2">
              <ShieldCheck className="h-4 w-4 text-emerald-500" />
              <CardTitle>Recent Immutable Audit Activity</CardTitle>
            </div>
            {hasPermission('audit.log.read') && (
              <Link to="/audit" className="text-xs font-semibold text-brand-600 hover:underline">
                Verify hash chain →
              </Link>
            )}
          </CardHeader>
          <CardContent>
            {data?.recentAuditEvents && data.recentAuditEvents.length > 0 ? (
              <div className="divide-y divide-surface-border/70">
                {data.recentAuditEvents.map((ev) => (
                  <div key={ev.id} className="flex flex-col justify-between gap-1 py-3 sm:flex-row sm:items-center">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-xs text-ink-muted">#{ev.sequenceNo}</span>
                        <Badge tone="brand">{ev.action}</Badge>
                        <span className="text-xs text-ink-secondary">{ev.actorEmail}</span>
                      </div>
                      <p className="mt-1 text-sm text-ink-primary">{ev.summary}</p>
                    </div>
                    <span className="shrink-0 text-xs text-ink-muted tabular-nums">
                      {formatUtcToLocal(ev.occurredAt)}
                    </span>
                  </div>
                ))}
              </div>
            ) : (
              <p className="py-6 text-sm text-ink-muted">
                Audit trail visibility requires <code className="font-mono">audit.log.read</code> permission.
              </p>
            )}
          </CardContent>
        </Card>
      </div>
    </motion.div>
  );
}
