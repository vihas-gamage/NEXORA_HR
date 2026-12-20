import * as React from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Shield, Plus, Check } from 'lucide-react';
import { apiFetch, ApiError } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';
import { useToastStore } from '@/components/ui/Toast';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';

interface PermissionItem {
  id: string;
  code: string;
  module: string;
  description: string;
}

interface RoleItem {
  id: string;
  code: string;
  name: string;
  description: string;
  scopeType: string;
  systemRole: boolean;
  permissions: PermissionItem[];
}

interface UserRoleRow {
  userId: string;
  email: string;
  fullName: string;
  totpEnabled: boolean;
  assignments: { roleId: string; roleCode: string; roleName: string }[];
}

interface RbacMatrix {
  permissions: PermissionItem[];
  roles: RoleItem[];
  users: UserRoleRow[];
}

export function RbacPage() {
  const queryClient = useQueryClient();
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const pushToast = useToastStore((s) => s.push);

  const [roleModal, setRoleModal] = React.useState(false);
  const [roleCode, setRoleCode] = React.useState('');
  const [roleName, setRoleName] = React.useState('');
  const [scopeType, setScopeType] = React.useState('DEPARTMENT');
  const [selectedPerms, setSelectedPerms] = React.useState<string[]>(['org.structure.read', 'employee.profile.read']);

  const { data: matrix } = useQuery({
    queryKey: ['rbac-matrix'],
    queryFn: () => apiFetch<RbacMatrix>('/rbac/matrix'),
  });

  const canManage = hasPermission('rbac.role.manage');

  const togglePermissionOnRole = async (role: RoleItem, permCode: string) => {
    if (!canManage) return;
    const current = new Set(role.permissions.map((p) => p.code));
    if (current.has(permCode)) current.delete(permCode);
    else current.add(permCode);

    try {
      await apiFetch(`/rbac/roles/${role.id}/permissions`, {
        method: 'PUT',
        body: JSON.stringify({ permissionCodes: Array.from(current) }),
      });
      queryClient.invalidateQueries({ queryKey: ['rbac-matrix'] });
      pushToast({ title: `Updated ${role.name}`, description: `Permission ${permCode} updated.` });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Cannot update role', description: err instanceof ApiError ? err.detail : 'Failed' });
    }
  };

  const handleCreateRole = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiFetch('/rbac/roles', {
        method: 'POST',
        body: JSON.stringify({ code: roleCode, name: roleName, scopeType, permissionCodes: selectedPerms }),
      });
      setRoleModal(false);
      setRoleCode('');
      setRoleName('');
      queryClient.invalidateQueries({ queryKey: ['rbac-matrix'] });
      pushToast({ title: 'Custom role created' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Error', description: err instanceof ApiError ? err.detail : 'Failed' });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-ink-primary">Roles & Permission Matrix</h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Granular <code className="font-mono">module.resource.action</code> RBAC + ABAC scope enforcement on server and UI.
          </p>
        </div>
        {canManage && (
          <Button onClick={() => setRoleModal(true)}>
            <Plus className="h-4 w-4" /> Create Custom Role
          </Button>
        )}
      </div>

      {/* Permission Matrix */}
      <Card className="overflow-hidden">
        <CardHeader>
          <div className="flex items-center gap-2">
            <Shield className="h-4 w-4 text-brand-500" />
            <CardTitle>Role-Permission Matrix</CardTitle>
          </div>
          {!canManage && <Badge tone="neutral">Read-Only View</Badge>}
        </CardHeader>
        <div className="overflow-x-auto">
          <table className="w-full border-collapse text-left text-xs">
            <thead className="border-y border-surface-border bg-surface-subtle">
              <tr>
                <th className="px-4 py-3 font-semibold uppercase tracking-wider text-ink-muted">Permission</th>
                {matrix?.roles.map((r) => (
                  <th key={r.id} className="px-3 py-3 text-center font-semibold text-ink-primary">
                    <div>{r.name}</div>
                    <div className="mt-0.5 text-[10px] font-normal text-ink-muted">{r.scopeType}</div>
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-surface-border/70">
              {matrix?.permissions.map((perm) => (
                <tr key={perm.id} className="hover:bg-surface-subtle/60">
                  <td className="px-4 py-3">
                    <p className="font-mono font-semibold text-ink-primary">{perm.code}</p>
                    <p className="text-[11px] text-ink-muted">{perm.description}</p>
                  </td>
                  {matrix.roles.map((role) => {
                    const granted = role.permissions.some((p) => p.code === perm.code);
                    const locked = role.code === 'COMPANY_ADMIN' || role.code === 'SUPER_ADMIN';
                    return (
                      <td key={role.id} className="px-3 py-3 text-center">
                        <button
                          type="button"
                          disabled={!canManage || locked}
                          onClick={() => togglePermissionOnRole(role, perm.code)}
                          aria-label={`${perm.code} for ${role.name}`}
                          className={`inline-flex h-7 w-7 items-center justify-center rounded-lg border transition-colors ${
                            granted
                              ? 'border-brand-500 bg-brand-600 text-white'
                              : 'border-surface-border bg-surface text-transparent hover:border-brand-300'
                          } disabled:cursor-default disabled:opacity-75`}
                        >
                          <Check className="h-3.5 w-3.5" />
                        </button>
                      </td>
                    );
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      {/* Assigned Users */}
      <Card>
        <CardHeader><CardTitle>Active Security Principals ({matrix?.users.length ?? 0})</CardTitle></CardHeader>
        <CardContent>
          <div className="divide-y divide-surface-border/70">
            {matrix?.users.map((u) => (
              <div key={u.userId} className="flex flex-col justify-between gap-2 py-3 sm:flex-row sm:items-center">
                <div>
                  <p className="text-sm font-semibold text-ink-primary">{u.fullName}</p>
                  <p className="text-xs text-ink-muted">{u.email}</p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  {u.totpEnabled && <Badge tone="success">2FA Enabled</Badge>}
                  {u.assignments.map((a) => (
                    <Badge key={a.roleId} tone="brand">{a.roleName}</Badge>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>

      <Modal open={roleModal} onOpenChange={setRoleModal} title="Create Custom Role">
        <form onSubmit={handleCreateRole} className="space-y-4">
          <Input label="Role Code" required placeholder="BRANCH_HR" value={roleCode} onChange={(e) => setRoleCode(e.target.value)} />
          <Input label="Display Name" required placeholder="Branch HR Partner" value={roleName} onChange={(e) => setRoleName(e.target.value)} />
          <div className="space-y-1.5">
            <label className="block text-xs font-medium text-ink-secondary">ABAC Scope</label>
            <select value={scopeType} onChange={(e) => setScopeType(e.target.value)} className="h-[42px] w-full rounded-xl border border-surface-border bg-surface px-3 text-sm">
              <option value="COMPANY">COMPANY (Tenant-wide)</option>
              <option value="BRANCH">BRANCH</option>
              <option value="DEPARTMENT">DEPARTMENT</option>
              <option value="TEAM">TEAM</option>
              <option value="SELF">SELF</option>
            </select>
          </div>
          <div className="space-y-2">
            <p className="text-xs font-medium text-ink-secondary">Permissions</p>
            <div className="max-h-44 space-y-1.5 overflow-y-auto rounded-xl border border-surface-border p-3">
              {matrix?.permissions.map((p) => (
                <label key={p.id} className="flex items-center gap-2 text-xs">
                  <input
                    type="checkbox"
                    checked={selectedPerms.includes(p.code)}
                    onChange={(e) => {
                      setSelectedPerms((prev) =>
                        e.target.checked ? [...prev, p.code] : prev.filter((x) => x !== p.code)
                      );
                    }}
                  />
                  <span className="font-mono">{p.code}</span>
                </label>
              ))}
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="ghost" onClick={() => setRoleModal(false)}>Cancel</Button>
            <Button type="submit">Create Role</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
