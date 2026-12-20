import * as React from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Search, Plus, Upload, Download, Users, CheckCircle2, AlertCircle, ChevronLeft, ChevronRight } from 'lucide-react';
import { apiFetch, ApiError } from '@/lib/api';
import { formatMoneyMinor, getInitials } from '@/lib/utils';
import { useAuthStore } from '@/store/authStore';
import { useToastStore } from '@/components/ui/Toast';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Badge, statusTone } from '@/components/ui/Badge';
import { DataTable, type ColumnDef } from '@/components/ui/DataTable';
import { Modal } from '@/components/ui/Modal';
import { EmptyState } from '@/components/ui/StatCard';

interface EmployeeRow {
  id: string;
  employeeCode: string;
  fullName: string;
  workEmail: string;
  designation: string;
  status: string;
  workLocationMode: string;
  joinDate: string;
  countryCode: string;
  branchName: string;
  departmentName: string;
  baseSalaryMinor: number | null;
  salaryCurrency: string | null;
}

interface OrgOverview {
  countryEntities: { id: string; countryCode: string; name: string; currencyCode: string }[];
  branches: { id: string; countryEntityId: string; code: string; name: string }[];
  departments: { id: string; code: string; name: string }[];
}

interface CsvPreviewResult {
  totalRows: number;
  validRows: number;
  invalidRows: number;
  rows: {
    rowNumber: number;
    employeeCode: string;
    firstName: string;
    lastName: string;
    workEmail: string;
    designation: string;
    branchCode: string;
    departmentCode: string;
    valid: boolean;
    errors: string[];
  }[];
}

const createEmployeeSchema = z.object({
  employeeCode: z.string().min(3, 'Code required'),
  firstName: z.string().min(1, 'First name required'),
  lastName: z.string().min(1, 'Last name required'),
  workEmail: z.string().email('Valid email required'),
  designation: z.string().min(2, 'Designation required'),
  countryEntityId: z.string().uuid('Select country'),
  branchId: z.string().uuid('Select branch'),
  departmentId: z.string().uuid('Select department'),
  baseSalaryMajor: z.string().optional(),
  workLocationMode: z.enum(['ONSITE', 'HYBRID', 'REMOTE']),
  bankName: z.string().optional(),
  bankAccountNumber: z.string().optional(),
  nationalId: z.string().optional(),
});

type CreateEmployeeForm = z.infer<typeof createEmployeeSchema>;

const SAMPLE_CSV = `employee_code,first_name,last_name,work_email,designation,branch_code,department_code,base_salary_major
LPH-0901,Kasuni,Perera,kasuni.perera@lankaprime.lk,Product Designer,CMB-HQ,ENG,340000
LPH-0902,Suresh,Nanayakkara,suresh.n@lankaprime.lk,Finance Analyst,CMB-HQ,FIN,295000`;

export function EmployeesPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const pushToast = useToastStore((s) => s.push);

  const [search, setSearch] = React.useState('');
  const [branchId, setBranchId] = React.useState('');
  const [departmentId, setDepartmentId] = React.useState('');
  const [statusFilter, setStatusFilter] = React.useState('');
  const [page, setPage] = React.useState(0);

  const [addOpen, setAddOpen] = React.useState(false);
  const [csvOpen, setCsvOpen] = React.useState(false);
  const [csvText, setCsvText] = React.useState(SAMPLE_CSV);
  const [csvPreview, setCsvPreview] = React.useState<CsvPreviewResult | null>(null);
  const [csvBusy, setCsvBusy] = React.useState(false);

  const { data: org } = useQuery({
    queryKey: ['org-overview'],
    queryFn: () => apiFetch<OrgOverview>('/org/overview'),
  });

  const { data, isLoading } = useQuery({
    queryKey: ['employees', search, branchId, departmentId, statusFilter, page],
    queryFn: () => {
      const params = new URLSearchParams({ page: String(page), size: '15' });
      if (search.trim()) params.set('query', search.trim());
      if (branchId) params.set('branchId', branchId);
      if (departmentId) params.set('departmentId', departmentId);
      if (statusFilter) params.set('status', statusFilter);
      return apiFetch<{ content: EmployeeRow[]; totalElements: number; totalPages: number }>(`/employees?${params.toString()}`);
    },
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CreateEmployeeForm>({
    resolver: zodResolver(createEmployeeSchema),
    defaultValues: { workLocationMode: 'HYBRID' },
  });

  const onCreate = async (values: CreateEmployeeForm) => {
    try {
      const salaryMinor = values.baseSalaryMajor ? Math.round(Number(values.baseSalaryMajor) * 100) : 0;
      await apiFetch('/employees', {
        method: 'POST',
        body: JSON.stringify({ ...values, baseSalaryMinor: salaryMinor, status: 'PROBATION' }),
      });
      pushToast({ title: 'Employee onboarded', description: `${values.firstName} ${values.lastName} (${values.employeeCode}) created with onboarding tasks.` });
      setAddOpen(false);
      reset();
      queryClient.invalidateQueries({ queryKey: ['employees'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Unable to create employee', description: err instanceof ApiError ? err.detail : 'Failed' });
    }
  };

  const handleExport = async () => {
    try {
      const csv = await apiFetch<string>('/employees/export');
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'nexora-employees.csv';
      a.click();
      URL.revokeObjectURL(url);
      pushToast({ title: 'CSV exported', description: 'Employee directory downloaded.' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Export failed', description: err instanceof ApiError ? err.detail : 'Error' });
    }
  };

  const handlePreviewCsv = async () => {
    setCsvBusy(true);
    try {
      const res = await apiFetch<CsvPreviewResult>('/employees/import/preview', {
        method: 'POST',
        body: JSON.stringify({ csvContent: csvText }),
      });
      setCsvPreview(res);
    } catch (err) {
      pushToast({ tone: 'error', title: 'CSV validation failed', description: err instanceof ApiError ? err.detail : 'Error' });
    } finally {
      setCsvBusy(false);
    }
  };

  const handleCommitCsv = async () => {
    setCsvBusy(true);
    try {
      const res = await apiFetch<{ importedCount: number }>('/employees/import/commit', {
        method: 'POST',
        body: JSON.stringify({ csvContent: csvText }),
      });
      pushToast({ title: 'Bulk import complete', description: `${res.importedCount} employees imported cleanly.` });
      setCsvOpen(false);
      setCsvPreview(null);
      queryClient.invalidateQueries({ queryKey: ['employees'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Import failed', description: err instanceof ApiError ? err.detail : 'Error' });
    } finally {
      setCsvBusy(false);
    }
  };

  const columns: ColumnDef<EmployeeRow>[] = [
    {
      key: 'name',
      header: 'Employee',
      render: (row) => (
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-brand-100 text-xs font-bold text-brand-700 dark:bg-brand-950 dark:text-brand-300">
            {getInitials(row.fullName)}
          </div>
          <div>
            <p className="font-semibold text-ink-primary">{row.fullName}</p>
            <p className="text-xs text-ink-muted">
              <span className="font-mono">{row.employeeCode}</span> · {row.workEmail}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'role',
      header: 'Designation & Dept',
      render: (row) => (
        <div>
          <p className="font-medium text-ink-primary">{row.designation}</p>
          <p className="text-xs text-ink-muted">{row.departmentName}</p>
        </div>
      ),
    },
    {
      key: 'location',
      header: 'Location',
      render: (row) => (
        <div>
          <p className="text-ink-primary">
            <span className="mr-1.5 rounded bg-surface-muted px-1.5 py-0.5 text-[10px] font-semibold">
              {row.countryCode}
            </span>
            {row.branchName}
          </p>
          <p className="text-xs text-ink-muted">{row.workLocationMode}</p>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <Badge tone={statusTone(row.status)}>{row.status.replace('_', ' ')}</Badge>,
    },
    {
      key: 'salary',
      header: 'Base Salary',
      className: 'text-right tabular-nums',
      render: (row) =>
        row.baseSalaryMinor !== null ? (
          <span className="font-medium">{formatMoneyMinor(row.baseSalaryMinor, row.salaryCurrency || 'LKR')}</span>
        ) : (
          <span className="text-xs text-ink-muted">Masked</span>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-ink-primary">{t('employees.title')}</h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Scoped directory with field-level compensation privacy · {data?.totalElements ?? 0} visible records
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {hasPermission('employee.bulk.import') && (
            <>
              <Button variant="secondary" onClick={handleExport}>
                <Download className="h-4 w-4" /> {t('employees.exportCsv')}
              </Button>
              <Button variant="secondary" onClick={() => setCsvOpen(true)}>
                <Upload className="h-4 w-4" /> {t('employees.bulkImport')}
              </Button>
            </>
          )}
          {hasPermission('employee.profile.write') && (
            <Button onClick={() => setAddOpen(true)}>
              <Plus className="h-4 w-4" /> {t('employees.addEmployee')}
            </Button>
          )}
        </div>
      </div>

      {/* Filters */}
      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-4">
          <div className="relative md:col-span-2">
            <Search className="pointer-events-none absolute left-3.5 top-3 h-4 w-4 text-ink-muted" />
            <input
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder={t('employees.search')}
              className="h-10 w-full rounded-xl border border-surface-border bg-surface-subtle pl-10 pr-3 text-sm focus:border-brand-500 focus:outline-none"
            />
          </div>

          <select
            aria-label="Filter by branch"
            value={branchId}
            onChange={(e) => {
              setBranchId(e.target.value);
              setPage(0);
            }}
            className="h-10 rounded-xl border border-surface-border bg-surface-subtle px-3 text-sm focus:border-brand-500 focus:outline-none"
          >
            <option value="">All Branches</option>
            {org?.branches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name}
              </option>
            ))}
          </select>

          <div className="flex gap-2">
            <select
              aria-label="Filter by department"
              value={departmentId}
              onChange={(e) => {
                setDepartmentId(e.target.value);
                setPage(0);
              }}
              className="h-10 flex-1 rounded-xl border border-surface-border bg-surface-subtle px-3 text-sm focus:border-brand-500 focus:outline-none"
            >
              <option value="">All Depts</option>
              {org?.departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>

            <select
              aria-label="Filter by status"
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
              className="h-10 rounded-xl border border-surface-border bg-surface-subtle px-3 text-sm focus:border-brand-500 focus:outline-none"
            >
              <option value="">Status</option>
              <option value="ACTIVE">Active</option>
              <option value="PROBATION">Probation</option>
              <option value="ON_LEAVE">On Leave</option>
              <option value="NOTICE_PERIOD">Notice</option>
            </select>
          </div>
        </div>
      </Card>

      {/* Table */}
      <Card className="overflow-hidden">
        <DataTable
          columns={columns}
          data={data?.content ?? []}
          rowKey={(r) => r.id}
          loading={isLoading}
          onRowClick={(row) => navigate(`/employees/${row.id}`)}
          emptyState={
            <EmptyState
              icon={<Users className="h-6 w-6" />}
              title="No employees match your filter"
              description="Try clearing search keywords or switching branch/department filters."
            />
          }
        />

        {data && data.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-surface-border px-4 py-3 text-xs text-ink-secondary">
            <span>
              Page {page + 1} of {data.totalPages} ({data.totalElements} employees)
            </span>
            <div className="flex gap-2">
              <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft className="h-4 w-4" /> Previous
              </Button>
              <Button
                variant="secondary"
                size="sm"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Next <ChevronRight className="h-4 w-4" />
              </Button>
            </div>
          </div>
        )}
      </Card>

      {/* Add Employee Modal */}
      <Modal
        open={addOpen}
        onOpenChange={setAddOpen}
        title="Onboard New Employee"
        description="Creates profile, initial timeline record, encrypted bank/ID fields, and onboarding checklist."
        className="max-w-2xl"
      >
        <form onSubmit={handleSubmit(onCreate)} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input label="Employee Code" placeholder="LPH-0121" error={errors.employeeCode?.message} {...register('employeeCode')} />
          <Input label="Work Email" type="email" placeholder="name@lankaprime.lk" error={errors.workEmail?.message} {...register('workEmail')} />
          <Input label="First Name" error={errors.firstName?.message} {...register('firstName')} />
          <Input label="Last Name" error={errors.lastName?.message} {...register('lastName')} />
          <Input label="Designation" placeholder="Software Engineer" error={errors.designation?.message} {...register('designation')} />

          <div className="space-y-1.5">
            <label className="block text-xs font-medium text-ink-secondary">Work Mode</label>
            <select
              {...register('workLocationMode')}
              className="h-[42px] w-full rounded-xl border border-surface-border bg-surface px-3 text-sm"
            >
              <option value="HYBRID">Hybrid</option>
              <option value="ONSITE">Onsite</option>
              <option value="REMOTE">Remote</option>
            </select>
          </div>

          <div className="space-y-1.5">
            <label className="block text-xs font-medium text-ink-secondary">Country Entity</label>
            <select
              {...register('countryEntityId')}
              className="h-[42px] w-full rounded-xl border border-surface-border bg-surface px-3 text-sm"
            >
              <option value="">Select country...</option>
              {org?.countryEntities.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} ({c.currencyCode})
                </option>
              ))}
            </select>
            {errors.countryEntityId && <p className="text-xs text-rose-600">{errors.countryEntityId.message}</p>}
          </div>

          <div className="space-y-1.5">
            <label className="block text-xs font-medium text-ink-secondary">Branch</label>
            <select
              {...register('branchId')}
              className="h-[42px] w-full rounded-xl border border-surface-border bg-surface px-3 text-sm"
            >
              <option value="">Select branch...</option>
              {org?.branches.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
            {errors.branchId && <p className="text-xs text-rose-600">{errors.branchId.message}</p>}
          </div>

          <div className="space-y-1.5">
            <label className="block text-xs font-medium text-ink-secondary">Department</label>
            <select
              {...register('departmentId')}
              className="h-[42px] w-full rounded-xl border border-surface-border bg-surface px-3 text-sm"
            >
              <option value="">Select department...</option>
              {org?.departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
            {errors.departmentId && <p className="text-xs text-rose-600">{errors.departmentId.message}</p>}
          </div>

          <Input label="Base Salary (Major Units)" type="number" placeholder="350000" {...register('baseSalaryMajor')} />
          <Input label="Bank Name" placeholder="Commercial Bank" {...register('bankName')} />
          <Input label="Bank Account (AES-256 Encrypted)" placeholder="001122334455" {...register('bankAccountNumber')} />
          <Input label="National ID / NIC (AES-256 Encrypted)" placeholder="199812345678" {...register('nationalId')} />

          <div className="flex justify-end gap-2 pt-2 sm:col-span-2">
            <Button type="button" variant="ghost" onClick={() => setAddOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={isSubmitting}>
              Create Employee
            </Button>
          </div>
        </form>
      </Modal>

      {/* Bulk CSV Import Modal */}
      <Modal
        open={csvOpen}
        onOpenChange={setCsvOpen}
        title="Bulk Employee CSV Import"
        description="Validate branch/department codes and duplicate constraints before committing."
        className="max-w-3xl"
      >
        <div className="space-y-4">
          <textarea
            value={csvText}
            onChange={(e) => {
              setCsvText(e.target.value);
              setCsvPreview(null);
            }}
            rows={6}
            className="w-full rounded-xl border border-surface-border bg-surface-subtle p-3 font-mono text-xs text-ink-primary focus:border-brand-500 focus:outline-none"
          />

          <div className="flex flex-wrap items-center justify-between gap-2">
            <Button type="button" variant="secondary" loading={csvBusy} onClick={handlePreviewCsv}>
              Validate CSV Preview
            </Button>
            {csvPreview && csvPreview.validRows > 0 && (
              <Button type="button" loading={csvBusy} onClick={handleCommitCsv}>
                Commit {csvPreview.validRows} Valid Employees
              </Button>
            )}
          </div>

          {csvPreview && (
            <div className="space-y-2 rounded-xl border border-surface-border bg-surface-subtle p-3">
              <div className="flex gap-3 text-xs font-semibold">
                <span>Total: {csvPreview.totalRows}</span>
                <span className="text-emerald-600">Valid: {csvPreview.validRows}</span>
                <span className="text-rose-600">Invalid: {csvPreview.invalidRows}</span>
              </div>
              <div className="max-h-52 space-y-1.5 overflow-y-auto">
                {csvPreview.rows.map((r) => (
                  <div key={r.rowNumber} className="flex items-center justify-between rounded-lg bg-surface px-3 py-2 text-xs">
                    <div className="flex items-center gap-2">
                      {r.valid ? (
                        <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                      ) : (
                        <AlertCircle className="h-4 w-4 text-rose-500" />
                      )}
                      <span className="font-mono font-semibold">{r.employeeCode || '—'}</span>
                      <span>
                        {r.firstName} {r.lastName}
                      </span>
                    </div>
                    <span className={r.valid ? 'text-emerald-600' : 'text-rose-600'}>
                      {r.valid ? `${r.branchCode} / ${r.departmentCode}` : r.errors.join(', ')}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </Modal>
    </div>
  );
}
