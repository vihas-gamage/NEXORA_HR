import * as React from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Sparkles, ShieldCheck, Lock, ArrowRight, KeyRound } from 'lucide-react';
import { apiFetch, ApiError } from '@/lib/api';
import { useAuthStore, type AuthUser, type CompanyInfo } from '@/store/authStore';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';

const loginSchema = z.object({
  email: z.string().email('Enter a valid work email'),
  password: z.string().min(6, 'Password is required'),
});

type LoginForm = z.infer<typeof loginSchema>;

interface LoginResponse {
  twoFactorRequired: boolean;
  tempToken?: string;
  accessToken?: string;
  refreshToken?: string;
  user?: AuthUser;
  company?: CompanyInfo;
  totpEnabled: boolean;
}

const DEMO_ACCOUNTS = [
  { label: 'Company Admin (CEO)', email: 'admin@lankaprime.lk', scope: 'Lanka Prime · Full Access' },
  { label: 'HR Manager', email: 'hr@lankaprime.lk', scope: 'Lanka Prime · People & PII' },
  { label: 'Finance Manager', email: 'finance@lankaprime.lk', scope: 'Lanka Prime · Salary & Bank' },
  { label: 'Dept Manager (Eng)', email: 'eng.lead@lankaprime.lk', scope: 'Dept Scope · Masked Salary' },
  { label: 'Employee (Self)', email: 'employee@lankaprime.lk', scope: 'Self Scope Only' },
  { label: 'Compliance Auditor', email: 'auditor@lankaprime.lk', scope: 'Read-Only + Audit Chain' },
  { label: 'Tenant 2 Admin (Apex)', email: 'admin@apexlogistics.lk', scope: 'Isolated Tenant Demo' },
];

export function LoginPage() {
  const navigate = useNavigate();
  const setSession = useAuthStore((s) => s.setSession);
  const [errorMsg, setErrorMsg] = React.useState<string | null>(null);
  const [twoFaToken, setTwoFaToken] = React.useState<string | null>(null);
  const [totpCode, setTotpCode] = React.useState('');
  const [verifying2fa, setVerifying2fa] = React.useState(false);

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: 'admin@lankaprime.lk', password: 'Nexora@2026!' },
  });

  const completeLogin = (res: LoginResponse) => {
    if (res.twoFactorRequired && res.tempToken) {
      setTwoFaToken(res.tempToken);
      return;
    }
    if (res.accessToken && res.refreshToken && res.user && res.company) {
      setSession({
        accessToken: res.accessToken,
        refreshToken: res.refreshToken,
        user: res.user,
        company: res.company,
        totpEnabled: res.totpEnabled,
      });
      navigate('/');
    }
  };

  const onSubmit = async (data: LoginForm) => {
    setErrorMsg(null);
    try {
      const res = await apiFetch<LoginResponse>('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ ...data, deviceName: navigator.userAgent.slice(0, 80) }),
      });
      completeLogin(res);
    } catch (err) {
      setErrorMsg(err instanceof ApiError ? err.detail : 'Unable to sign in. Check API connectivity.');
    }
  };

  const onVerify2fa = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!twoFaToken) return;
    setErrorMsg(null);
    setVerifying2fa(true);
    try {
      const res = await apiFetch<LoginResponse>('/auth/2fa/verify', {
        method: 'POST',
        body: JSON.stringify({ tempToken: twoFaToken, code: totpCode.trim(), deviceName: 'Web Browser (2FA)' }),
      });
      completeLogin(res);
    } catch (err) {
      setErrorMsg(err instanceof ApiError ? err.detail : 'Invalid verification code.');
    } finally {
      setVerifying2fa(false);
    }
  };

  return (
    <div className="flex min-h-screen bg-surface-subtle">
      {/* Left Brand Showcase */}
      <div className="relative hidden w-1/2 flex-col justify-between overflow-hidden bg-slate-950 p-12 text-white lg:flex">
        <div
          className="pointer-events-none absolute -left-24 -top-24 h-96 w-96 rounded-full opacity-30 blur-3xl"
          style={{ background: 'radial-gradient(circle, #5B4BFF 0%, transparent 70%)' }}
        />
        <div
          className="pointer-events-none absolute -bottom-24 right-0 h-96 w-96 rounded-full opacity-25 blur-3xl"
          style={{ background: 'radial-gradient(circle, #06B6D4 0%, transparent 70%)' }}
        />

        <div className="relative flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 shadow-lg">
            <Sparkles className="h-5 w-5" />
          </div>
          <div>
            <p className="font-display text-lg font-bold tracking-tight">NEXORA HR</p>
            <p className="text-xs text-slate-400">Intelligent Workforce Operating System</p>
          </div>
        </div>

        <div className="relative max-w-lg space-y-6">
          <h1 className="font-display text-4xl font-bold leading-tight tracking-tight">
            Your People. Your Intelligence. Your Growth.
          </h1>
          <p className="text-base leading-relaxed text-slate-300">
            Enterprise multi-tenant workforce foundation with PostgreSQL row-level isolation, AES-256-GCM field encryption, granular RBAC + ABAC, and a tamper-evident SHA-256 audit chain.
          </p>
          <div className="grid grid-cols-2 gap-4 pt-2">
            <div className="rounded-2xl border border-white/10 bg-white/5 p-4 backdrop-blur">
              <ShieldCheck className="h-5 w-5 text-cyan-400" />
              <p className="mt-2 text-sm font-semibold">Zero Cross-Tenant Leaks</p>
              <p className="mt-0.5 text-xs text-slate-400">Hibernate filters + Postgres RLS</p>
            </div>
            <div className="rounded-2xl border border-white/10 bg-white/5 p-4 backdrop-blur">
              <Lock className="h-5 w-5 text-brand-400" />
              <p className="mt-2 text-sm font-semibold">Privacy by Design</p>
              <p className="mt-0.5 text-xs text-slate-400">Field masking & audited reveal</p>
            </div>
          </div>
        </div>

        <p className="relative text-xs text-slate-500">
          Sri Lanka First (LKR · Colombo / Kandy / Galle) · Global Multi-Entity (UK · AU)
        </p>
      </div>

      {/* Right Sign-in Panel */}
      <div className="flex flex-1 flex-col items-center justify-center p-6 sm:p-12">
        <div className="w-full max-w-md space-y-6">
          <div className="flex items-center gap-2.5 lg:hidden">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white">
              <Sparkles className="h-4 w-4" />
            </div>
            <span className="font-display text-lg font-bold">NEXORA HR</span>
          </div>

          <div>
            <h2 className="font-display text-2xl font-bold tracking-tight text-ink-primary">
              {twoFaToken ? 'Two-Factor Verification' : 'Sign in to your workspace'}
            </h2>
            <p className="mt-1 text-sm text-ink-secondary">
              {twoFaToken
                ? 'Enter the 6-digit code from your authenticator app.'
                : 'Authenticate with your enterprise credentials.'}
            </p>
          </div>

          {errorMsg && (
            <div
              role="alert"
              className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700 dark:border-rose-900 dark:bg-rose-950/50 dark:text-rose-300"
            >
              {errorMsg}
            </div>
          )}

          {twoFaToken ? (
            <form onSubmit={onVerify2fa} className="space-y-4">
              <Input
                label="6-Digit Authenticator Code"
                value={totpCode}
                onChange={(e) => setTotpCode(e.target.value)}
                placeholder="123456"
                maxLength={6}
                autoFocus
              />
              <Button type="submit" loading={verifying2fa} className="w-full">
                <KeyRound className="h-4 w-4" /> Verify & Continue
              </Button>
              <Button
                type="button"
                variant="ghost"
                className="w-full"
                onClick={() => {
                  setTwoFaToken(null);
                  setTotpCode('');
                }}
              >
                Back to sign in
              </Button>
            </form>
          ) : (
            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
              <Input
                label="Work Email"
                type="email"
                placeholder="name@lankaprime.lk"
                error={errors.email?.message}
                {...register('email')}
              />
              <Input
                label="Password"
                type="password"
                placeholder="••••••••••••"
                error={errors.password?.message}
                {...register('password')}
              />
              <Button type="submit" loading={isSubmitting} className="w-full">
                Sign in <ArrowRight className="h-4 w-4" />
              </Button>
            </form>
          )}

          {!twoFaToken && (
            <div className="rounded-2xl border border-surface-border bg-surface p-4 shadow-soft">
              <p className="text-xs font-semibold uppercase tracking-wider text-ink-muted">
                Quick Demo Personas (Password: <code className="font-mono text-ink-primary">Nexora@2026!</code>)
              </p>
              <div className="mt-3 grid grid-cols-1 gap-1.5 sm:grid-cols-2">
                {DEMO_ACCOUNTS.map((acc) => (
                  <button
                    key={acc.email}
                    type="button"
                    onClick={() => {
                      setValue('email', acc.email);
                      setValue('password', 'Nexora@2026!');
                    }}
                    className="rounded-xl border border-surface-border bg-surface-subtle px-3 py-2 text-left transition-colors hover:border-brand-400 hover:bg-brand-50/40 dark:hover:bg-brand-950/40"
                  >
                    <p className="truncate text-xs font-semibold text-ink-primary">{acc.label}</p>
                    <p className="truncate text-[11px] text-ink-muted">{acc.scope}</p>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
