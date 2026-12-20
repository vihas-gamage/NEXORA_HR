import * as React from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { KeyRound, MonitorSmartphone, Palette, ShieldCheck, Trash2 } from 'lucide-react';
import { apiFetch, ApiError } from '@/lib/api';
import { formatUtcToLocal } from '@/lib/utils';
import { useAuthStore, type CompanyInfo } from '@/store/authStore';
import { useToastStore } from '@/components/ui/Toast';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Badge } from '@/components/ui/Badge';

interface UserSessionItem {
  id: string;
  sessionId: string;
  deviceName: string;
  ipAddress: string | null;
  lastSeenAt: string;
}

export function SettingsPage() {
  const queryClient = useQueryClient();
  const { user, company, totpEnabled, setCompany, setTotpEnabled, hasPermission } = useAuthStore();
  const pushToast = useToastStore((s) => s.push);

  const [companyName, setCompanyName] = React.useState(company?.name || '');
  const [primaryColor, setPrimaryColor] = React.useState(company?.primaryColor || '#5B4BFF');
  const [savingBrand, setSavingBrand] = React.useState(false);

  const [totpSetup, setTotpSetup] = React.useState<{ secret: string; otpAuthUri: string } | null>(null);
  const [totpCode, setTotpCode] = React.useState('');

  const { data: sessions } = useQuery({
    queryKey: ['auth-sessions'],
    queryFn: () => apiFetch<UserSessionItem[]>('/auth/sessions'),
  });

  const handleSaveBranding = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingBrand(true);
    try {
      const updated = await apiFetch<CompanyInfo>('/org/company-settings', {
        method: 'PATCH',
        body: JSON.stringify({ name: companyName, primaryColor }),
      });
      setCompany(updated);
      pushToast({ title: 'Branding saved', description: 'White-label company profile updated.' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Update failed', description: err instanceof ApiError ? err.detail : 'Error' });
    } finally {
      setSavingBrand(false);
    }
  };

  const handleStart2fa = async () => {
    try {
      const res = await apiFetch<{ secret: string; otpAuthUri: string }>('/auth/2fa/setup', { method: 'POST' });
      setTotpSetup(res);
    } catch (err) {
      pushToast({ tone: 'error', title: '2FA setup failed', description: err instanceof ApiError ? err.detail : 'Error' });
    }
  };

  const handleEnable2fa = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await apiFetch('/auth/2fa/enable', { method: 'POST', body: JSON.stringify({ code: totpCode.trim() }) });
      setTotpEnabled(true);
      setTotpSetup(null);
      setTotpCode('');
      pushToast({ title: 'Two-factor authentication enabled' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Invalid code', description: err instanceof ApiError ? err.detail : 'Error' });
    }
  };

  const handleDisable2fa = async () => {
    try {
      await apiFetch('/auth/2fa/disable', { method: 'POST' });
      setTotpEnabled(false);
      pushToast({ title: 'Two-factor authentication disabled', tone: 'info' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Error', description: err instanceof ApiError ? err.detail : 'Error' });
    }
  };

  const handleRevokeSession = async (sessionId: string) => {
    try {
      await apiFetch(`/auth/sessions/${sessionId}`, { method: 'DELETE' });
      queryClient.invalidateQueries({ queryKey: ['auth-sessions'] });
      pushToast({ title: 'Session revoked' });
    } catch (err) {
      pushToast({ tone: 'error', title: 'Error', description: err instanceof ApiError ? err.detail : 'Error' });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-2xl font-bold tracking-tight text-ink-primary">Settings & Security</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Manage two-factor authentication, active device sessions, and tenant white-label branding.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* 2FA Card */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <KeyRound className="h-4 w-4 text-brand-500" />
              <CardTitle>Two-Factor Authentication (TOTP)</CardTitle>
            </div>
            <Badge tone={totpEnabled ? 'success' : 'warning'}>{totpEnabled ? 'Enabled' : 'Optional'}</Badge>
          </CardHeader>
          <CardContent className="space-y-4">
            <p className="text-sm text-ink-secondary">
              Protect your account with RFC 6238 time-based one-time passcodes via Google Authenticator, Authy, or Microsoft Authenticator.
            </p>

            {totpEnabled ? (
              <div className="flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 p-4 dark:border-emerald-900 dark:bg-emerald-950/40">
                <div className="flex items-center gap-2 text-sm font-medium text-emerald-800 dark:text-emerald-300">
                  <ShieldCheck className="h-5 w-5" /> 2FA is active on {user?.email}
                </div>
                <Button size="sm" variant="danger" onClick={handleDisable2fa}>Disable</Button>
              </div>
            ) : totpSetup ? (
              <form onSubmit={handleEnable2fa} className="space-y-3 rounded-xl border border-surface-border bg-surface-subtle p-4">
                <p className="text-xs font-semibold text-ink-primary">Add this secret key to your authenticator app:</p>
                <p className="rounded-lg bg-surface px-3 py-2 font-mono text-xs select-all">{totpSetup.secret}</p>
                <p className="break-all text-[11px] text-ink-muted">{totpSetup.otpAuthUri}</p>
                <Input label="Enter 6-digit verification code" value={totpCode} onChange={(e) => setTotpCode(e.target.value)} maxLength={6} required />
                <div className="flex gap-2">
                  <Button type="submit" size="sm">Verify & Enable</Button>
                  <Button type="button" size="sm" variant="ghost" onClick={() => setTotpSetup(null)}>Cancel</Button>
                </div>
              </form>
            ) : (
              <Button onClick={handleStart2fa}>Set up 2FA Authenticator</Button>
            )}
          </CardContent>
        </Card>

        {/* White-label Branding */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <Palette className="h-4 w-4 text-cyan-500" />
              <CardTitle>Company White-Label Branding</CardTitle>
            </div>
            <Badge tone="brand">{company?.code}</Badge>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSaveBranding} className="space-y-4">
              <Input
                label="Display Name"
                value={companyName}
                onChange={(e) => setCompanyName(e.target.value)}
                disabled={!hasPermission('company.settings.write')}
              />
              <div className="space-y-1.5">
                <label className="block text-xs font-medium text-ink-secondary">Brand Primary Color</label>
                <div className="flex items-center gap-3">
                  <input
                    type="color"
                    value={primaryColor}
                    onChange={(e) => setPrimaryColor(e.target.value)}
                    disabled={!hasPermission('company.settings.write')}
                    className="h-10 w-14 cursor-pointer rounded-lg border border-surface-border bg-surface"
                  />
                  <span className="font-mono text-sm text-ink-primary">{primaryColor}</span>
                </div>
              </div>
              {hasPermission('company.settings.write') && (
                <Button type="submit" loading={savingBrand}>Save Company Branding</Button>
              )}
            </form>
          </CardContent>
        </Card>
      </div>

      {/* Active Sessions */}
      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <MonitorSmartphone className="h-4 w-4 text-brand-500" />
            <CardTitle>Active Device Sessions ({sessions?.length ?? 0})</CardTitle>
          </div>
        </CardHeader>
        <CardContent>
          <div className="divide-y divide-surface-border/70">
            {sessions?.map((s) => (
              <div key={s.id} className="flex flex-col justify-between gap-2 py-3 sm:flex-row sm:items-center">
                <div>
                  <div className="flex items-center gap-2">
                    <p className="text-sm font-semibold text-ink-primary">{s.deviceName}</p>
                    {s.sessionId === user?.sessionId && <Badge tone="success">Current Session</Badge>}
                  </div>
                  <p className="text-xs text-ink-muted">
                    IP: <span className="font-mono">{s.ipAddress || 'unknown'}</span> · Last active {formatUtcToLocal(s.lastSeenAt)}
                  </p>
                </div>
                <Button size="sm" variant="ghost" onClick={() => handleRevokeSession(s.sessionId)}>
                  <Trash2 className="h-4 w-4 text-rose-500" /> Revoke
                </Button>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
