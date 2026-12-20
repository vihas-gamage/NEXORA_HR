import * as React from 'react';
import { useParams, Link } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import * as Tabs from '@radix-ui/react-tabs';
import { ArrowLeft, Eye, EyeOff, ShieldAlert, CheckSquare, Square, MapPin, Mail, Phone, Briefcase, Calendar } from 'lucide-react';
import { apiFetch, ApiError } from '@/lib/api';
import { formatMoneyMinor, getInitials } from '@/lib/utils';
import { useAuthStore } from '@/store/authStore';
import { useToastStore } from '@/components/ui/Toast';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Badge, statusTone } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Skeleton, Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';

interface EmployeeDetail {
  id: string;
  employeeCode: string;
  firstName: string;
  lastName: string;
  fullName: string;
  workEmail: string;
  personalEmail: string | null;
  phone: string | null;
  emergencyContactName: string | null;
  emergencyContactPhone: string | null;
  nationalIdDisplay: string;
  designation: string;
  employmentType: string;
  status: string;
  joinDate: string;
  baseSalaryMinor: number | null;
  salaryCurrency: string | null;
  salaryMasked: boolean;
  payFrequency: string;
  bankName: string | null;
  bankBranch: string | null;
  bankAccountDisplay: string;
  sensitiveMasked: boolean;
  workLocationMode: string;
  skillsJson: string;
  qualificationsJson: string;
  countryEntity: { id: string; code: string; name: string } | null;
  branch: { id: string; code: string; name: string } | null;
  department: { id: string; code: string; name: string } | null;
  team: { id: string; code: string; name: string } | null;
  manager: { id: string; code: string; name: string } | null;
  timeline: {
    id: string;
    eventType: string;
    effectiveDate: string;
    title: string;
    description: string | null;
    previousValue: string | null;
    newValue: string | null;
  }[];
  onboardingTasks: {
    id: string;
    title: string;
    category: string;
    assignedRole: string;
    dueDate: string | null;
    completed: boolean;
  }[];
}

export function EmployeeProfilePage() {
  const { id } = useParams<{ id: string }>();
  const queryClient = useQueryClient();
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const pushToast = useToastStore((s) => s.push);

  const [revealSensitive, setRevealSensitive] = React.useState(false);
  const [editOpen, setEditOpen] = React.useState(false);
  const [editDesignation, setEditDesignation] = React.useState('');
  const [editPhone, setEditPhone] = React.useState('');
  const [saving, setSaving] = React.useState(false);

  const { data: emp, isLoading, error } = useQuery({
    queryKey: ['employee', id, revealSensitive],
    queryFn: () => apiFetch<EmployeeDetail>(`/employees/${id}?revealSensitive=${revealSensitive}`),
    enabled: Boolean(id),
  });

  React.useEffect(() => {
    if (emp) {
      setEditDesignation(emp.designation);
      setEditPhone(emp.phone || '');
    }
  }, [emp]);

  const toggleTask = async (taskId: string, completed: boolean) => {
    try {
      await apiFetch(`/employees/onboarding-tasks/${taskId}`, {
        method: 'PATCH',
        body: JSON.stringify({ completed }),
      });
      queryClient.invalidateQueries({ queryKey: ['employee', id] });
      pushToast({ title: completed ? 'Task completed' : 'Task reopened' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Update failed', description: err instanceof ApiError ? err.detail : 'Error' });
    }
  };

  const handleSaveEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await apiFetch(`/employees/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ designation: editDesignation, phone: editPhone }),
      });
      setEditOpen(false);
      queryClient.invalidateQueries({ queryKey: ['employee', id] });
      pushToast({ title: 'Profile updated', description: 'Changes recorded in Digital Timeline & Audit Log.' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Update failed', description: err instanceof ApiError ? err.detail : 'Error' });
    } finally {
      setSaving(false);
    }
  };

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-40 w-full" />
        <Skeleton className="h-80 w-full" />
      </div>
    );
  }

  if (error || !emp) {
    return (
      <Card className="p-8 text-center">
        <p className="font-semibold text-rose-600">
          {error instanceof ApiError ? error.detail : 'Employee profile unavailable or outside your scope.'}
        </p>
        <Link to="/employees" className="mt-4 inline-flex items-center gap-2 text-sm text-brand-600 hover:underline">
          <ArrowLeft className="h-4 w-4" /> Back to People Directory
        </Link>
      </Card>
    );
  }

  const skills: string[] = (() => {
    try { return JSON.parse(emp.skillsJson); } catch { return []; }
  })();
  const qualifications: string[] = (() => {
    try { return JSON.parse(emp.qualificationsJson); } catch { return []; }
  })();

  return (
    <div className="space-y-6">
      <Link to="/employees" className="inline-flex items-center gap-1.5 text-xs font-semibold text-ink-secondary hover:text-brand-600">
        <ArrowLeft className="h-3.5 w-3.5" /> Back to People Directory
      </Link>

      {/* Hero Profile Card */}
      <Card className="p-6">
        <div className="flex flex-col justify-between gap-6 md:flex-row md:items-center">
          <div className="flex items-start gap-4">
            <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-2xl bg-brand-600 font-display text-xl font-bold text-white shadow-soft">
              {getInitials(emp.fullName)}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="font-display text-2xl font-bold text-ink-primary">{emp.fullName}</h1>
                <Badge tone={statusTone(emp.status)}>{emp.status.replace('_', ' ')}</Badge>
                <span className="rounded-md bg-surface-muted px-2 py-0.5 font-mono text-xs text-ink-secondary">
                  {emp.employeeCode}
                </span>
              </div>
              <p className="mt-1 text-sm font-medium text-ink-secondary">
                {emp.designation} · {emp.department?.name}
              </p>
              <div className="mt-3 flex flex-wrap gap-4 text-xs text-ink-muted">
                <span className="flex items-center gap-1.5"><MapPin className="h-3.5 w-3.5" /> {emp.branch?.name} ({emp.countryEntity?.code})</span>
                <span className="flex items-center gap-1.5"><Mail className="h-3.5 w-3.5" /> {emp.workEmail}</span>
                <span className="flex items-center gap-1.5"><Calendar className="h-3.5 w-3.5" /> Joined {emp.joinDate}</span>
                {emp.manager && (
                  <Link to={`/employees/${emp.manager.id}`} className="flex items-center gap-1.5 text-brand-600 hover:underline">
                    <Briefcase className="h-3.5 w-3.5" /> Reports to {emp.manager.name}
                  </Link>
                )}
              </div>
            </div>
          </div>

          {hasPermission('employee.profile.write') && (
            <Button variant="secondary" onClick={() => setEditOpen(true)}>
              Edit Profile
            </Button>
          )}
        </div>
      </Card>

      {/* Tabs */}
      <Tabs.Root defaultValue="overview" className="space-y-4">
        <Tabs.List className="flex flex-wrap gap-2 border-b border-surface-border pb-2">
          {[
            { value: 'overview', label: 'Overview & Skills' },
            { value: 'timeline', label: `Digital Timeline (${emp.timeline.length})` },
            { value: 'compensation', label: 'Compensation & Bank' },
            { value: 'onboarding', label: `Onboarding (${emp.onboardingTasks.length})` },
          ].map((tab) => (
            <Tabs.Trigger
              key={tab.value}
              value={tab.value}
              className="rounded-xl px-4 py-2 text-sm font-medium text-ink-secondary transition-colors data-[state=active]:bg-brand-600 data-[state=active]:text-white"
            >
              {tab.label}
            </Tabs.Trigger>
          ))}
        </Tabs.List>

        <Tabs.Content value="overview" className="grid grid-cols-1 gap-6 md:grid-cols-2">
          <Card>
            <CardHeader><CardTitle>Contact & Emergency Details</CardTitle></CardHeader>
            <CardContent className="space-y-3 text-sm">
              <div className="flex justify-between border-b border-surface-border/60 pb-2">
                <span className="text-ink-muted">Phone</span>
                <span className="flex items-center gap-1.5 font-medium"><Phone className="h-3.5 w-3.5" /> {emp.phone || '—'}</span>
              </div>
              <div className="flex justify-between border-b border-surface-border/60 pb-2">
                <span className="text-ink-muted">Work Mode</span>
                <Badge tone="cyan">{emp.workLocationMode}</Badge>
              </div>
              <div className="flex justify-between border-b border-surface-border/60 pb-2">
                <span className="text-ink-muted">Emergency Contact</span>
                <span className="font-medium">{emp.emergencyContactName || '—'} ({emp.emergencyContactPhone || '—'})</span>
              </div>
              <div className="flex justify-between">
                <span className="text-ink-muted">National ID (Masked)</span>
                <span className="font-mono text-xs">{emp.nationalIdDisplay}</span>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader><CardTitle>Skills & Qualifications</CardTitle></CardHeader>
            <CardContent className="space-y-4">
              <div>
                <p className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Verified Skills</p>
                <div className="flex flex-wrap gap-2">
                  {skills.map((s) => <Badge key={s} tone="brand">{s}</Badge>)}
                </div>
              </div>
              <div>
                <p className="mb-2 text-xs font-semibold uppercase tracking-wider text-ink-muted">Qualifications</p>
                <ul className="list-disc space-y-1 pl-4 text-sm text-ink-secondary">
                  {qualifications.map((q) => <li key={q}>{q}</li>)}
                </ul>
              </div>
            </CardContent>
          </Card>
        </Tabs.Content>

        <Tabs.Content value="timeline">
          <Card>
            <CardHeader><CardTitle>Digital Employee Timeline</CardTitle></CardHeader>
            <CardContent>
              <div className="relative space-y-6 border-l-2 border-brand-200 pl-6 dark:border-brand-900">
                {emp.timeline.map((item) => (
                  <div key={item.id} className="relative">
                    <span className="absolute -left-[31px] top-1 h-3.5 w-3.5 rounded-full border-2 border-surface bg-brand-600" />
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge tone="brand">{item.eventType}</Badge>
                      <span className="text-xs font-medium text-ink-muted tabular-nums">{item.effectiveDate}</span>
                    </div>
                    <p className="mt-1 font-semibold text-ink-primary">{item.title}</p>
                    {item.description && <p className="text-sm text-ink-secondary">{item.description}</p>}
                    {(item.previousValue || item.newValue) && (
                      <p className="mt-1 text-xs text-ink-muted">
                        {item.previousValue || '—'} → <strong className="text-ink-primary">{item.newValue}</strong>
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        </Tabs.Content>

        <Tabs.Content value="compensation">
          <Card>
            <CardHeader>
              <CardTitle>Compensation & Encrypted Banking</CardTitle>
              {hasPermission('employee.bank.read') && (
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() => setRevealSensitive((v) => !v)}
                >
                  {revealSensitive ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  {revealSensitive ? 'Mask Sensitive Fields' : 'Reveal Sensitive Data (Audited)'}
                </Button>
              )}
            </CardHeader>
            <CardContent className="space-y-4">
              {emp.salaryMasked ? (
                <div className="flex items-center gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800 dark:border-amber-900 dark:bg-amber-950/40 dark:text-amber-300">
                  <ShieldAlert className="h-5 w-5 shrink-0" />
                  Compensation fields are masked for your role. Permission <code className="font-mono">employee.salary.read</code> is required.
                </div>
              ) : (
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                  <div className="rounded-xl bg-surface-subtle p-4">
                    <p className="text-xs text-ink-muted">Monthly Base Salary</p>
                    <p className="mt-1 font-display text-xl font-bold tabular-nums">
                      {formatMoneyMinor(emp.baseSalaryMinor, emp.salaryCurrency || 'LKR')}
                    </p>
                  </div>
                  <div className="rounded-xl bg-surface-subtle p-4">
                    <p className="text-xs text-ink-muted">Bank & Branch</p>
                    <p className="mt-1 text-sm font-semibold">{emp.bankName || '—'} · {emp.bankBranch || '—'}</p>
                  </div>
                  <div className="rounded-xl bg-surface-subtle p-4">
                    <p className="text-xs text-ink-muted">Account Number (AES-256-GCM)</p>
                    <p className="mt-1 font-mono text-sm font-semibold">{emp.bankAccountDisplay}</p>
                  </div>
                </div>
              )}
            </CardContent>
          </Card>
        </Tabs.Content>

        <Tabs.Content value="onboarding">
          <Card>
            <CardHeader><CardTitle>Onboarding Checklist</CardTitle></CardHeader>
            <CardContent>
              {emp.onboardingTasks.length === 0 ? (
                <p className="text-sm text-ink-muted">No pending onboarding tasks for this employee.</p>
              ) : (
                <div className="space-y-2">
                  {emp.onboardingTasks.map((task) => (
                    <button
                      key={task.id}
                      type="button"
                      disabled={!hasPermission('employee.profile.write')}
                      onClick={() => toggleTask(task.id, !task.completed)}
                      className="flex w-full items-center justify-between rounded-xl border border-surface-border bg-surface-subtle px-4 py-3 text-left transition-colors hover:border-brand-400"
                    >
                      <div className="flex items-center gap-3">
                        {task.completed ? (
                          <CheckSquare className="h-5 w-5 text-emerald-500" />
                        ) : (
                          <Square className="h-5 w-5 text-ink-muted" />
                        )}
                        <div>
                          <p className={`text-sm font-medium ${task.completed ? 'line-through text-ink-muted' : 'text-ink-primary'}`}>
                            {task.title}
                          </p>
                          <p className="text-xs text-ink-muted">{task.category} · Owner: {task.assignedRole}</p>
                        </div>
                      </div>
                      {task.dueDate && <span className="text-xs text-ink-muted tabular-nums">Due {task.dueDate}</span>}
                    </button>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        </Tabs.Content>
      </Tabs.Root>

      <Modal open={editOpen} onOpenChange={setEditOpen} title="Update Employee Profile">
        <form onSubmit={handleSaveEdit} className="space-y-4">
          <Input label="Designation" value={editDesignation} onChange={(e) => setEditDesignation(e.target.value)} />
          <Input label="Phone" value={editPhone} onChange={(e) => setEditPhone(e.target.value)} />
          <div className="flex justify-end gap-2">
            <Button type="button" variant="ghost" onClick={() => setEditOpen(false)}>Cancel</Button>
            <Button type="submit" loading={saving}>Save Changes</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
