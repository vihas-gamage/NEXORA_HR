package com.nexora.employee.repository;

import com.nexora.employee.entity.EmploymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmploymentRecordRepository extends JpaRepository<EmploymentRecord, UUID> {
    List<EmploymentRecord> findAllByCompanyIdAndEmployeeIdOrderByEffectiveDateDescCreatedAtDesc(UUID companyId, UUID employeeId);
}
