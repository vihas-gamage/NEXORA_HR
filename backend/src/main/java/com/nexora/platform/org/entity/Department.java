package com.nexora.platform.org.entity;

import com.nexora.platform.tenant.TenantScopedEntity;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "departments")
public class Department extends TenantScopedEntity {

    @Id
    private UUID id;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "cost_center", length = 64)
    private String costCenter;

    @Column(name = "head_employee_id")
    private UUID headEmployeeId;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCostCenter() { return costCenter; }
    public void setCostCenter(String costCenter) { this.costCenter = costCenter; }
    public UUID getHeadEmployeeId() { return headEmployeeId; }
    public void setHeadEmployeeId(UUID headEmployeeId) { this.headEmployeeId = headEmployeeId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
