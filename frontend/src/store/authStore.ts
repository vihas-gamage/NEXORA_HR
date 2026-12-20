import { create } from 'zustand';

export interface AuthUser {
  userId: string;
  companyId: string;
  employeeId: string | null;
  sessionId: string | null;
  email: string;
  fullName: string;
  roles: string[];
  permissions: string[];
  effectiveScope: string;
}

export interface CompanyInfo {
  id: string;
  code: string;
  name: string;
  legalName: string;
  planTier: string;
  primaryColor: string;
  accentColor: string;
  defaultLocale: string;
  defaultCurrency: string;
}

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: AuthUser | null;
  company: CompanyInfo | null;
  totpEnabled: boolean;
  setSession: (payload: {
    accessToken: string;
    refreshToken: string;
    user: AuthUser;
    company: CompanyInfo;
    totpEnabled: boolean;
  }) => void;
  setCompany: (company: CompanyInfo) => void;
  setTotpEnabled: (enabled: boolean) => void;
  clearSession: () => void;
  hasPermission: (perm: string) => boolean;
}

const STORAGE_KEY = 'nexora_auth_v1';

function loadInitial(): Partial<AuthState> {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return {};
    return JSON.parse(raw);
  } catch {
    return {};
  }
}

const initial = loadInitial();

export const useAuthStore = create<AuthState>((set, get) => ({
  accessToken: initial.accessToken ?? null,
  refreshToken: initial.refreshToken ?? null,
  user: initial.user ?? null,
  company: initial.company ?? null,
  totpEnabled: initial.totpEnabled ?? false,

  setSession: (payload) => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(payload));
    set(payload);
  },

  setCompany: (company) => {
    const current = get();
    const updated = {
      accessToken: current.accessToken,
      refreshToken: current.refreshToken,
      user: current.user,
      company,
      totpEnabled: current.totpEnabled,
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));
    set({ company });
  },

  setTotpEnabled: (totpEnabled) => {
    const current = get();
    const updated = {
      accessToken: current.accessToken,
      refreshToken: current.refreshToken,
      user: current.user,
      company: current.company,
      totpEnabled,
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));
    set({ totpEnabled });
  },

  clearSession: () => {
    localStorage.removeItem(STORAGE_KEY);
    set({ accessToken: null, refreshToken: null, user: null, company: null, totpEnabled: false });
  },

  hasPermission: (perm) => {
    const u = get().user;
    return Boolean(u?.permissions?.includes(perm));
  },
}));
