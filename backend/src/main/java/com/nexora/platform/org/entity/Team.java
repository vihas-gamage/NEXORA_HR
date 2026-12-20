package com.nexora.platform.org.entity;

import com.nexora.platform.tenant.TenantScopedEntity;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "teams")
public class Team extends TenantScopedEntity {

    @Id
    private UUID id;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "lead_employee_id")
    private UUID leadEmployeeId;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID departmentId) { this.departmentId = departmentId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public UUID getLeadEmployeeId() { return leadEmployeeId; }
    public void setLeadEmployeeId(UUID leadEmployeeId) { this.leadEmployeeId = leadEmployeeId; }
}
