import * as React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useAuthStore } from '@/store/authStore';
import { ToastViewport } from '@/components/ui/Toast';
import { AppShell } from '@/components/layout/AppShell';
import { Skeleton } from '@/components/ui/Input';

const LoginPage = React.lazy(() => import('@/pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const DashboardPage = React.lazy(() => import('@/pages/DashboardPage').then((m) => ({ default: m.DashboardPage })));
const EmployeesPage = React.lazy(() => import('@/pages/EmployeesPage').then((m) => ({ default: m.EmployeesPage })));
const EmployeeProfilePage = React.lazy(() => import('@/pages/EmployeeProfilePage').then((m) => ({ default: m.EmployeeProfilePage })));
const OrganizationPage = React.lazy(() => import('@/pages/OrganizationPage').then((m) => ({ default: m.OrganizationPage })));
const RbacPage = React.lazy(() => import('@/pages/RbacPage').then((m) => ({ default: m.RbacPage })));
const AuditLogPage = React.lazy(() => import('@/pages/AuditLogPage').then((m) => ({ default: m.AuditLogPage })));
const SettingsPage = React.lazy(() => import('@/pages/SettingsPage').then((m) => ({ default: m.SettingsPage })));

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 20_000,
      retry: 1,
    },
  },
});

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const accessToken = useAuthStore((s) => s.accessToken);
  if (!accessToken) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
}

function PageFallback() {
  return (
    <div className="space-y-4 p-4">
      <Skeleton className="h-10 w-64" />
      <Skeleton className="h-48 w-full" />
    </div>
  );
}

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <React.Suspense fallback={<PageFallback />}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route
              path="/"
              element={
                <ProtectedRoute>
                  <AppShell />
                </ProtectedRoute>
              }
            >
              <Route index element={<DashboardPage />} />
              <Route path="employees" element={<EmployeesPage />} />
              <Route path="employees/:id" element={<EmployeeProfilePage />} />
              <Route path="organization" element={<OrganizationPage />} />
              <Route path="rbac" element={<RbacPage />} />
              <Route path="audit" element={<AuditLogPage />} />
              <Route path="settings" element={<SettingsPage />} />
            </Route>
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </React.Suspense>
        <ToastViewport />
      </BrowserRouter>
    </QueryClientProvider>
  );
}

export default App;
