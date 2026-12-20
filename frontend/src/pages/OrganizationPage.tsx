import * as React from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import * as Tabs from '@radix-ui/react-tabs';
import { Globe, MapPin, Layers, GitFork, Plus, ChevronDown, ChevronRight } from 'lucide-react';
import { apiFetch, ApiError } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';
import { useToastStore } from '@/components/ui/Toast';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';

interface OrgOverview {
  company: { id: string; code: string; name: string; legalName: string; defaultCurrency: string };
  countryEntities: { id: string; countryCode: string; name: string; currencyCode: string; timezone: string; registrationNumber: string }[];
  branches: { id: string; countryEntityId: string; code: string; name: string; city: string; timezone: string; headquarters: boolean }[];
  departments: { id: string; branchId: string | null; code: string; name: string; costCenter: string }[];
  teams: { id: string; departmentId: string; code: string; name: string }[];
}

interface OrgNode {
  id: string;
  managerId: string | null;
  employeeCode: string;
  fullName: string;
  designation: string;
  departmentName: string;
  branchName: string;
  status: string;
}

function OrgTreeBranch({ node, byManager, depth = 0 }: { node: OrgNode; byManager: Map<string, OrgNode[]>; depth?: number }) {
  const children = byManager.get(node.id) || [];
  const [expanded, setExpanded] = React.useState(depth < 2);

  return (
    <div className="space-y-2">
      <div className="flex items-center gap-2 rounded-xl border border-surface-border bg-surface p-3 shadow-soft">
        {children.length > 0 ? (
          <button
            type="button"
            onClick={() => setExpanded((e) => !e)}
            aria-label="Toggle direct reports"
            className="flex h-7 w-7 items-center justify-center rounded-lg hover:bg-surface-muted"
          >
            {expanded ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />}
          </button>
        ) : (
          <span className="w-7" />
        )}

        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <Link to={`/employees/${node.id}`} className="font-semibold text-ink-primary hover:text-brand-600">
              {node.fullName}
            </Link>
            <span className="font-mono text-xs text-ink-muted">{node.employeeCode}</span>
            {children.length > 0 && <Badge tone="brand">{children.length} reports</Badge>}
          </div>
          <p className="text-xs text-ink-secondary">
            {node.designation} · {node.departmentName} · {node.branchName}
          </p>
        </div>
      </div>

      {expanded && children.length > 0 && (
        <div className="ml-6 space-y-2 border-l-2 border-brand-200 pl-4 dark:border-brand-900">
          {children.slice(0, 12).map((child) => (
            <OrgTreeBranch key={child.id} node={child} byManager={byManager} depth={depth + 1} />
          ))}
          {children.length > 12 && (
            <p className="pl-2 text-xs text-ink-muted">+ {children.length - 12} more direct reports in directory</p>
          )}
        </div>
      )}
    </div>
  );
}

export function OrganizationPage() {
  const queryClient = useQueryClient();
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const pushToast = useToastStore((s) => s.push);

  const [branchModal, setBranchModal] = React.useState(false);
  const [branchForm, setBranchForm] = React.useState({ countryEntityId: '', code: '', name: '', city: '', address: '' });

  const { data: org } = useQuery({
    queryKey: ['org-overview'],
    queryFn: () => apiFetch<OrgOverview>('/org/overview'),
  });

  const { data: nodes } = useQuery({
    queryKey: ['org-chart'],
    queryFn: () => apiFetch<OrgNode[]>('/employees/org-chart'),
  });

  const { roots, byManager } = React.useMemo(() => {
    const map = new Map<string, OrgNode[]>();
    const r: OrgNode[] = [];
    (nodes || []).forEach((n) => {
      if (!n.managerId) r.push(n);
      else {
        const list = map.get(n.managerId) || [];
        list.push(n);
        map.set(n.managerId, list);
      }
    });
    return { roots: r, byManager: map };
  }, [nodes]);

  const handleCreateBranch = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiFetch('/org/branches', { method: 'POST', body: JSON.stringify(branchForm) });
      setBranchModal(false);
      setBranchForm({ countryEntityId: '', code: '', name: '', city: '', address: '' });
      queryClient.invalidateQueries({ queryKey: ['org-overview'] });
      pushToast({ title: 'Branch created' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Error', description: err instanceof ApiError ? err.detail : 'Failed' });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-ink-primary">Organization & Interactive Chart</h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Platform → {org?.company.name} → Country Entities → Branches → Departments → Teams
          </p>
        </div>
        {hasPermission('org.structure.write') && (
          <Button onClick={() => setBranchModal(true)}>
            <Plus className="h-4 w-4" /> Add Branch
          </Button>
        )}
      </div>

      <Tabs.Root defaultValue="hierarchy" className="space-y-4">
        <Tabs.List className="flex gap-2 border-b border-surface-border pb-2">
          <Tabs.Trigger
            value="hierarchy"
            className="rounded-xl px-4 py-2 text-sm font-medium text-ink-secondary data-[state=active]:bg-brand-600 data-[state=active]:text-white"
          >
            Entities, Branches & Depts
          </Tabs.Trigger>
          <Tabs.Trigger
            value="chart"
            className="flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium text-ink-secondary data-[state=active]:bg-brand-600 data-[state=active]:text-white"
          >
            <GitFork className="h-4 w-4" /> Interactive Org Chart
          </Tabs.Trigger>
        </Tabs.List>

        <Tabs.Content value="hierarchy" className="space-y-6">
          {/* Country Entities */}
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            {org?.countryEntities.map((ce) => (
              <Card key={ce.id}>
                <CardHeader>
                  <div className="flex items-center gap-2">
                    <Globe className="h-4 w-4 text-brand-500" />
                    <CardTitle>{ce.name}</CardTitle>
                  </div>
                  <Badge tone="brand">{ce.countryCode}</Badge>
                </CardHeader>
                <CardContent className="space-y-1 text-xs text-ink-secondary">
                  <p>Currency: <strong className="text-ink-primary">{ce.currencyCode}</strong></p>
                  <p>Timezone: <strong className="text-ink-primary">{ce.timezone}</strong></p>
                  <p>Reg No: <span className="font-mono">{ce.registrationNumber || '—'}</span></p>
                </CardContent>
              </Card>
            ))}
          </div>

          {/* Branches & Departments */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <div className="flex items-center gap-2"><MapPin className="h-4 w-4 text-cyan-500" /><CardTitle>Office Branches ({org?.branches.length ?? 0})</CardTitle></div>
              </CardHeader>
              <CardContent className="space-y-2.5">
                {org?.branches.map((b) => (
                  <div key={b.id} className="flex items-center justify-between rounded-xl bg-surface-subtle px-4 py-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-sm text-ink-primary">{b.name}</span>
                        {b.headquarters && <Badge tone="success">HQ</Badge>}
                      </div>
                      <p className="text-xs text-ink-muted">{b.city} · {b.timezone}</p>
                    </div>
                    <span className="font-mono text-xs text-ink-secondary">{b.code}</span>
                  </div>
                ))}
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <div className="flex items-center gap-2"><Layers className="h-4 w-4 text-brand-500" /><CardTitle>Departments & Teams</CardTitle></div>
              </CardHeader>
              <CardContent className="space-y-2.5">
                {org?.departments.map((d) => {
                  const deptTeams = org.teams.filter((t) => t.departmentId === d.id);
                  return (
                    <div key={d.id} className="rounded-xl bg-surface-subtle px-4 py-3">
                      <div className="flex items-center justify-between">
                        <span className="text-sm font-semibold text-ink-primary">{d.name}</span>
                        <span className="font-mono text-xs text-ink-muted">{d.code} · {d.costCenter}</span>
                      </div>
                      {deptTeams.length > 0 && (
                        <div className="mt-2 flex flex-wrap gap-1.5">
                          {deptTeams.map((tm) => (
                            <Badge key={tm.id} tone="neutral">{tm.name}</Badge>
                          ))}
                        </div>
                      )}
                    </div>
                  );
                })}
              </CardContent>
            </Card>
          </div>
        </Tabs.Content>

        <Tabs.Content value="chart" className="space-y-3">
          {roots.map((root) => (
            <OrgTreeBranch key={root.id} node={root} byManager={byManager} />
          ))}
        </Tabs.Content>
      </Tabs.Root>

      <Modal open={branchModal} onOpenChange={setBranchModal} title="Create Office Branch">
        <form onSubmit={handleCreateBranch} className="space-y-4">
          <div className="space-y-1.5">
            <label className="block text-xs font-medium text-ink-secondary">Country Entity</label>
            <select
              required
              value={branchForm.countryEntityId}
              onChange={(e) => setBranchForm({ ...branchForm, countryEntityId: e.target.value })}
              className="h-[42px] w-full rounded-xl border border-surface-border bg-surface px-3 text-sm"
            >
              <option value="">Select country entity...</option>
              {org?.countryEntities.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          <Input label="Branch Code" required placeholder="JFN-HUB" value={branchForm.code} onChange={(e) => setBranchForm({ ...branchForm, code: e.target.value })} />
          <Input label="Branch Name" required placeholder="Jaffna Northern Hub" value={branchForm.name} onChange={(e) => setBranchForm({ ...branchForm, name: e.target.value })} />
          <Input label="City" required placeholder="Jaffna" value={branchForm.city} onChange={(e) => setBranchForm({ ...branchForm, city: e.target.value })} />
          <div className="flex justify-end gap-2">
            <Button type="button" variant="ghost" onClick={() => setBranchModal(false)}>Cancel</Button>
            <Button type="submit">Create Branch</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
