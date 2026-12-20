package com.nexora.employee.repository;

import com.nexora.employee.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    Optional<Employee> findByIdAndCompanyId(UUID id, UUID companyId);

    List<Employee> findAllByCompanyIdOrderByEmployeeCodeAsc(UUID companyId);

    boolean existsByCompanyIdAndEmployeeCode(UUID companyId, String employeeCode);

    boolean existsByCompanyIdAndWorkEmailIgnoreCase(UUID companyId, String workEmail);

    long countByCompanyId(UUID companyId);

    long countByCompanyIdAndStatus(UUID companyId, String status);

    @Query("""
            SELECT e FROM Employee e
            WHERE e.companyId = :companyId
              AND (:branchId IS NULL OR e.branchId = :branchId)
              AND (:departmentId IS NULL OR e.departmentId = :departmentId)
              AND (:countryEntityId IS NULL OR e.countryEntityId = :countryEntityId)
              AND (:status IS NULL OR e.status = :status)
              AND (:selfEmployeeId IS NULL OR e.id = :selfEmployeeId OR e.managerId = :selfEmployeeId)
              AND (:query IS NULL OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.workEmail) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.designation) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Employee> searchScoped(
            @Param("companyId") UUID companyId,
            @Param("branchId") UUID branchId,
            @Param("departmentId") UUID departmentId,
            @Param("countryEntityId") UUID countryEntityId,
            @Param("status") String status,
            @Param("selfEmployeeId") UUID selfEmployeeId,
            @Param("query") String query,
            Pageable pageable
    );
}
