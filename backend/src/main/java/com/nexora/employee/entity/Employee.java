package com.nexora.employee.entity;

import com.nexora.platform.tenant.TenantScopedEntity;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employees")
public class Employee extends TenantScopedEntity {

    @Id
    private UUID id;

    @Column(name = "country_entity_id", nullable = false)
    private UUID countryEntityId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "team_id")
    private UUID teamId;

    @Column(name = "manager_id")
    private UUID managerId;

    @Column(name = "employee_code", nullable = false, length = 32)
    private String employeeCode;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(name = "full_name", nullable = false, length = 165)
    private String fullName;

    @Column(name = "work_email", nullable = false, length = 180)
    private String workEmail;

    @Column(name = "personal_email", length = 180)
    private String personalEmail;

    @Column(length = 40)
    private String phone;

    @Column(name = "emergency_contact_name", length = 140)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 40)
    private String emergencyContactPhone;

    @Column(name = "national_id_encrypted", columnDefinition = "TEXT")
    private String nationalIdEncrypted;

    @Column(name = "national_id_last4", length = 8)
    private String nationalIdLast4;

    @Column(nullable = false, length = 140)
    private String designation;

    @Column(name = "employment_type", nullable = false, length = 24)
    private String employmentType = "FULL_TIME";

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE";

    @Column(name = "join_date", nullable = false)
    private LocalDate joinDate;

    @Column(name = "probation_end_date")
    private LocalDate probationEndDate;

    @Column(name = "exit_date")
    private LocalDate exitDate;

    @Column(name = "base_salary_minor", nullable = false)
    private long baseSalaryMinor = 0L;

    @Column(name = "salary_currency", nullable = false, length = 3)
    private String salaryCurrency = "LKR";

    @Column(name = "pay_frequency", nullable = false, length = 24)
    private String payFrequency = "MONTHLY";

    @Column(name = "bank_name", length = 120)
    private String bankName;

    @Column(name = "bank_branch", length = 120)
    private String bankBranch;

    @Column(name = "bank_account_encrypted", columnDefinition = "TEXT")
    private String bankAccountEncrypted;

    @Column(name = "bank_account_last4", length = 8)
    private String bankAccountLast4;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "work_location_mode", nullable = false, length = 24)
    private String workLocationMode = "ONSITE";

    @Column(name = "skills_json", nullable = false, columnDefinition = "TEXT")
    private String skillsJson = "[]";

    @Column(name = "qualifications_json", nullable = false, columnDefinition = "TEXT")
    private String qualificationsJson = "[]";

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCountryEntityId() { return countryEntityId; }
    public void setCountryEntityId(UUID countryEntityId) { this.countryEntityId = countryEntityId; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID departmentId) { this.departmentId = departmentId; }
    public UUID getTeamId() { return teamId; }
    public void setTeamId(UUID teamId) { this.teamId = teamId; }
    public UUID getManagerId() { return managerId; }
    public void setManagerId(UUID managerId) { this.managerId = managerId; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getWorkEmail() { return workEmail; }
    public void setWorkEmail(String workEmail) { this.workEmail = workEmail; }
    public String getPersonalEmail() { return personalEmail; }
    public void setPersonalEmail(String personalEmail) { this.personalEmail = personalEmail; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName; }
    public String getEmergencyContactPhone() { return emergencyContactPhone; }
    public void setEmergencyContactPhone(String emergencyContactPhone) { this.emergencyContactPhone = emergencyContactPhone; }
    public String getNationalIdEncrypted() { return nationalIdEncrypted; }
    public void setNationalIdEncrypted(String nationalIdEncrypted) { this.nationalIdEncrypted = nationalIdEncrypted; }
    public String getNationalIdLast4() { return nationalIdLast4; }
    public void setNationalIdLast4(String nationalIdLast4) { this.nationalIdLast4 = nationalIdLast4; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getJoinDate() { return joinDate; }
    public void setJoinDate(LocalDate joinDate) { this.joinDate = joinDate; }
    public LocalDate getProbationEndDate() { return probationEndDate; }
    public void setProbationEndDate(LocalDate probationEndDate) { this.probationEndDate = probationEndDate; }
    public LocalDate getExitDate() { return exitDate; }
    public void setExitDate(LocalDate exitDate) { this.exitDate = exitDate; }
    public long getBaseSalaryMinor() { return baseSalaryMinor; }
    public void setBaseSalaryMinor(long baseSalaryMinor) { this.baseSalaryMinor = baseSalaryMinor; }
    public String getSalaryCurrency() { return salaryCurrency; }
    public void setSalaryCurrency(String salaryCurrency) { this.salaryCurrency = salaryCurrency; }
    public String getPayFrequency() { return payFrequency; }
    public void setPayFrequency(String payFrequency) { this.payFrequency = payFrequency; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getBankBranch() { return bankBranch; }
    public void setBankBranch(String bankBranch) { this.bankBranch = bankBranch; }
    public String getBankAccountEncrypted() { return bankAccountEncrypted; }
    public void setBankAccountEncrypted(String bankAccountEncrypted) { this.bankAccountEncrypted = bankAccountEncrypted; }
    public String getBankAccountLast4() { return bankAccountLast4; }
    public void setBankAccountLast4(String bankAccountLast4) { this.bankAccountLast4 = bankAccountLast4; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getWorkLocationMode() { return workLocationMode; }
    public void setWorkLocationMode(String workLocationMode) { this.workLocationMode = workLocationMode; }
    public String getSkillsJson() { return skillsJson; }
    public void setSkillsJson(String skillsJson) { this.skillsJson = skillsJson; }
    public String getQualificationsJson() { return qualificationsJson; }
    public void setQualificationsJson(String qualificationsJson) { this.qualificationsJson = qualificationsJson; }
}
