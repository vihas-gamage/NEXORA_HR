import { describe, it, expect, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import '@/lib/i18n';
import { LoginPage } from '@/pages/LoginPage';
import { useAuthStore } from '@/store/authStore';
import { formatMoneyMinor } from '@/lib/utils';

describe('NEXORA HR Phase 1 UI', () => {
  beforeEach(() => {
    useAuthStore.getState().clearSession();
  });

  it('renders login screen with demo personas and switches email on click', () => {
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    );

    expect(screen.getByText(/Sign in to your workspace/i)).toBeInTheDocument();
    const hrButton = screen.getByRole('button', { name: /HR Manager/i });
    fireEvent.click(hrButton);

    const emailInput = screen.getByLabelText(/Work Email/i) as HTMLInputElement;
    expect(emailInput.value).toBe('hr@lankaprime.lk');
  });

  it('formats minor currency units accurately without floating point drift', () => {
    expect(formatMoneyMinor(185000000, 'LKR')).toContain('1,850,000.00');
    expect(formatMoneyMinor(null, 'LKR')).toBe('••••••');
  });
});
