package com.nexora.employee.repository;

import com.nexora.employee.entity.OnboardingTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OnboardingTaskRepository extends JpaRepository<OnboardingTask, UUID> {
    List<OnboardingTask> findAllByCompanyIdAndEmployeeIdOrderByDueDateAscCreatedAtAsc(UUID companyId, UUID employeeId);
    Optional<OnboardingTask> findByIdAndCompanyId(UUID id, UUID companyId);
    long countByCompanyIdAndCompletedFalse(UUID companyId);
}
