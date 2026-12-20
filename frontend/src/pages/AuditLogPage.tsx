import * as React from 'react';
import { useQuery } from '@tanstack/react-query';
import { ShieldCheck, ShieldAlert, Search, Eye } from 'lucide-react';
import { apiFetch } from '@/lib/api';
import { formatUtcToLocal } from '@/lib/utils';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { DataTable, type ColumnDef } from '@/components/ui/DataTable';
import { Modal } from '@/components/ui/Modal';

interface AuditRow {
  id: string;
  sequenceNo: number;
  actorEmail: string;
  actorRole: string;
  action: string;
  resourceType: string;
  resourceId: string | null;
  summary: string;
  ipAddress: string | null;
  beforeState: string | null;
  afterState: string | null;
  prevHash: string;
  entryHash: string;
  occurredAt: string;
}

interface ChainResult {
  valid: boolean;
  totalEntries: number;
  brokenSequenceNo: number | null;
  message: string;
}

export function AuditLogPage() {
  const [query, setQuery] = React.useState('');
  const [resourceType, setResourceType] = React.useState('');
  const [selected, setSelected] = React.useState<AuditRow | null>(null);
  const [verifyResult, setVerifyResult] = React.useState<ChainResult | null>(null);
  const [verifying, setVerifying] = React.useState(false);

  const { data, isLoading } = useQuery({
    queryKey: ['audit-logs', query, resourceType],
    queryFn: () => {
      const p = new URLSearchParams({ size: '40' });
      if (query.trim()) p.set('query', query.trim());
      if (resourceType) p.set('resourceType', resourceType);
      return apiFetch<{ content: AuditRow[]; totalElements: number }>(`/audit-logs?${p.toString()}`);
    },
  });

  const handleVerify = async () => {
    setVerifying(true);
    try {
      const res = await apiFetch<ChainResult>('/audit-logs/verify-chain');
      setVerifyResult(res);
    } finally {
      setVerifying(false);
    }
  };

  const columns: ColumnDef<AuditRow>[] = [
    {
      key: 'seq',
      header: 'Seq',
      className: 'font-mono text-xs tabular-nums',
      render: (r) => `#${r.sequenceNo}`,
    },
    {
      key: 'action',
      header: 'Event',
      render: (r) => (
        <div>
          <Badge tone="brand">{r.action}</Badge>
          <p className="mt-1 text-xs text-ink-primary">{r.summary}</p>
        </div>
      ),
    },
    {
      key: 'actor',
      header: 'Actor',
      render: (r) => (
        <div>
          <p className="text-xs font-semibold text-ink-primary">{r.actorEmail}</p>
          <p className="text-[11px] text-ink-muted">{r.actorRole}</p>
        </div>
      ),
    },
    {
      key: 'hash',
      header: 'SHA-256 Hash',
      render: (r) => (
        <span className="font-mono text-[11px] text-ink-muted" title={r.entryHash}>
          {r.entryHash.slice(0, 14)}…
        </span>
      ),
    },
    {
      key: 'time',
      header: 'Occurred (Local)',
      className: 'tabular-nums text-xs text-ink-muted',
      render: (r) => formatUtcToLocal(r.occurredAt),
    },
    {
      key: 'inspect',
      header: '',
      render: (r) => (
        <Button size="sm" variant="ghost" onClick={() => setSelected(r)}>
          <Eye className="h-3.5 w-3.5" /> Inspect
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-ink-primary">Immutable Audit Trail</h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Tamper-evident per-tenant SHA-256 hash chain recording every sensitive access, RBAC change, and data mutation.
          </p>
        </div>
        <Button onClick={handleVerify} loading={verifying}>
          <ShieldCheck className="h-4 w-4" /> Verify Hash Chain
        </Button>
      </div>

      {verifyResult && (
        <div
          className={`flex items-center gap-3 rounded-2xl border p-4 text-sm ${
            verifyResult.valid
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800 dark:border-emerald-900 dark:bg-emerald-950/40 dark:text-emerald-300'
              : 'border-rose-200 bg-rose-50 text-rose-800 dark:border-rose-900 dark:bg-rose-950/40 dark:text-rose-300'
          }`}
        >
          {verifyResult.valid ? <ShieldCheck className="h-5 w-5 shrink-0" /> : <ShieldAlert className="h-5 w-5 shrink-0" />}
          <div>
            <p className="font-semibold">{verifyResult.valid ? 'Cryptographic Chain Verified' : 'Chain Integrity Alert'}</p>
            <p className="text-xs">{verifyResult.message}</p>
          </div>
        </div>
      )}

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div className="relative sm:col-span-2">
            <Search className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-ink-muted" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search by actor email or event summary..."
              className="h-10 w-full rounded-xl border border-surface-border bg-surface-subtle pl-10 pr-3 text-sm focus:border-brand-500 focus:outline-none"
            />
          </div>
          <select
            aria-label="Filter by resource type"
            value={resourceType}
            onChange={(e) => setResourceType(e.target.value)}
            className="h-10 rounded-xl border border-surface-border bg-surface-subtle px-3 text-sm"
          >
            <option value="">All Resource Types</option>
            <option value="EMPLOYEE">Employee</option>
            <option value="USER">User / Auth</option>
            <option value="ROLE">Role / RBAC</option>
            <option value="COMPANY">Company</option>
            <option value="BRANCH">Branch</option>
          </select>
        </div>
      </Card>

      <Card className="overflow-hidden">
        <DataTable columns={columns} data={data?.content ?? []} rowKey={(r) => r.id} loading={isLoading} />
      </Card>

      <Modal open={Boolean(selected)} onOpenChange={(o) => !o && setSelected(null)} title={`Audit Event #${selected?.sequenceNo}`} className="max-w-2xl">
        {selected && (
          <div className="space-y-4 text-xs">
            <div className="grid grid-cols-2 gap-3 rounded-xl bg-surface-subtle p-3">
              <div><span className="text-ink-muted">Action:</span> <strong>{selected.action}</strong></div>
              <div><span className="text-ink-muted">Resource:</span> <strong>{selected.resourceType}</strong></div>
              <div><span className="text-ink-muted">Actor:</span> <strong>{selected.actorEmail}</strong></div>
              <div><span className="text-ink-muted">IP:</span> <span className="font-mono">{selected.ipAddress || '—'}</span></div>
            </div>
            <div>
              <p className="mb-1 font-semibold text-ink-secondary">Hash Link</p>
              <div className="space-y-1 rounded-xl border border-surface-border bg-surface-subtle p-3 font-mono text-[11px] break-all">
                <p><span className="text-ink-muted">prev_hash: </span>{selected.prevHash}</p>
                <p><span className="text-ink-muted">entry_hash: </span>{selected.entryHash}</p>
              </div>
            </div>
            {(selected.beforeState || selected.afterState) && (
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <p className="mb-1 font-semibold text-ink-secondary">Before State</p>
                  <pre className="max-h-40 overflow-auto rounded-xl border border-surface-border bg-surface-subtle p-3 font-mono text-[11px]">
                    {selected.beforeState || 'null'}
                  </pre>
                </div>
                <div>
                  <p className="mb-1 font-semibold text-ink-secondary">After State</p>
                  <pre className="max-h-40 overflow-auto rounded-xl border border-surface-border bg-surface-subtle p-3 font-mono text-[11px]">
                    {selected.afterState || 'null'}
                  </pre>
                </div>
              </div>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
