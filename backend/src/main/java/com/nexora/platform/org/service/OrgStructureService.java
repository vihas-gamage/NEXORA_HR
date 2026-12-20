package com.nexora.platform.org.service;

import com.nexora.compliance.service.AuditService;
import com.nexora.platform.exception.ApiException;
import com.nexora.platform.org.entity.*;
import com.nexora.platform.org.repository.*;
import com.nexora.platform.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OrgStructureService {

    private final CompanyRepository companyRepo;
    private final CountryEntityRepository countryRepo;
    private final BranchRepository branchRepo;
    private final DepartmentRepository departmentRepo;
    private final TeamRepository teamRepo;
    private final AuditService auditService;

    public OrgStructureService(CompanyRepository companyRepo,
                               CountryEntityRepository countryRepo,
                               BranchRepository branchRepo,
                               DepartmentRepository departmentRepo,
                               TeamRepository teamRepo,
                               AuditService auditService) {
        this.companyRepo = companyRepo;
        this.countryRepo = countryRepo;
        this.branchRepo = branchRepo;
        this.departmentRepo = departmentRepo;
        this.teamRepo = teamRepo;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public OrgOverviewResponse getOverview(UUID companyId) {
        Company company = companyRepo.findById(companyId)
                .orElseThrow(() -> ApiException.notFound("Company", companyId));
        return new OrgOverviewResponse(
                company,
                countryRepo.findAllByCompanyIdOrderByNameAsc(companyId),
                branchRepo.findAllByCompanyIdOrderByHeadquartersDescNameAsc(companyId),
                departmentRepo.findAllByCompanyIdOrderByNameAsc(companyId),
                teamRepo.findAllByCompanyIdOrderByNameAsc(companyId)
        );
    }

    @Transactional
    public CountryEntity createCountryEntity(AuthenticatedUser actor, CreateCountryRequest req) {
        UUID companyId = actor.companyId();
        String code = req.countryCode().trim().toUpperCase();
        if (countryRepo.existsByCompanyIdAndCountryCode(companyId, code)) {
            throw ApiException.conflict("COUNTRY_EXISTS", "Country entity already exists for code " + code);
        }
        CountryEntity entity = new CountryEntity();
        entity.setId(UUID.randomUUID());
        entity.setCompanyId(companyId);
        entity.setCountryCode(code);
        entity.setName(req.name().trim());
        entity.setRegistrationNumber(req.registrationNumber());
        entity.setCurrencyCode(req.currencyCode().trim().toUpperCase());
        entity.setTimezone(req.timezone().trim());
        entity.setDefaultLanguage(req.defaultLanguage() != null ? req.defaultLanguage() : "en");
        CountryEntity saved = countryRepo.save(entity);
        auditService.record("ORG_COUNTRY_CREATED", "COUNTRY_ENTITY", saved.getId().toString(),
                "Added country entity " + saved.getName() + " (" + saved.getCountryCode() + ")", null, saved);
        return saved;
    }

    @Transactional
    public Branch createBranch(AuthenticatedUser actor, CreateBranchRequest req) {
        UUID companyId = actor.companyId();
        if (branchRepo.existsByCompanyIdAndCode(companyId, req.code().trim().toUpperCase())) {
            throw ApiException.conflict("BRANCH_CODE_EXISTS", "Branch code already exists");
        }
        CountryEntity country = countryRepo.findByIdAndCompanyId(req.countryEntityId(), companyId)
                .orElseThrow(() -> ApiException.notFound("CountryEntity", req.countryEntityId()));

        Branch branch = new Branch();
        branch.setId(UUID.randomUUID());
        branch.setCompanyId(companyId);
        branch.setCountryEntityId(country.getId());
        branch.setCode(req.code().trim().toUpperCase());
        branch.setName(req.name().trim());
        branch.setCity(req.city().trim());
        branch.setAddress(req.address());
        branch.setTimezone(req.timezone() != null && !req.timezone().isBlank() ? req.timezone() : country.getTimezone());
        branch.setHeadquarters(req.headquarters());
        Branch saved = branchRepo.save(branch);
        auditService.record("ORG_BRANCH_CREATED", "BRANCH", saved.getId().toString(),
                "Created branch " + saved.getName() + " (" + saved.getCode() + ")", null, saved);
        return saved;
    }

    @Transactional
    public Department createDepartment(AuthenticatedUser actor, CreateDepartmentRequest req) {
        UUID companyId = actor.companyId();
        String code = req.code().trim().toUpperCase();
        if (departmentRepo.existsByCompanyIdAndCode(companyId, code)) {
            throw ApiException.conflict("DEPARTMENT_CODE_EXISTS", "Department code already exists");
        }
        if (req.branchId() != null) {
            branchRepo.findByIdAndCompanyId(req.branchId(), companyId)
                    .orElseThrow(() -> ApiException.notFound("Branch", req.branchId()));
        }
        Department dept = new Department();
        dept.setId(UUID.randomUUID());
        dept.setCompanyId(companyId);
        dept.setBranchId(req.branchId());
        dept.setCode(code);
        dept.setName(req.name().trim());
        dept.setCostCenter(req.costCenter());
        Department saved = departmentRepo.save(dept);
        auditService.record("ORG_DEPARTMENT_CREATED", "DEPARTMENT", saved.getId().toString(),
                "Created department " + saved.getName(), null, saved);
        return saved;
    }

    @Transactional
    public Team createTeam(AuthenticatedUser actor, CreateTeamRequest req) {
        UUID companyId = actor.companyId();
        departmentRepo.findByIdAndCompanyId(req.departmentId(), companyId)
                .orElseThrow(() -> ApiException.notFound("Department", req.departmentId()));

        Team team = new Team();
        team.setId(UUID.randomUUID());
        team.setCompanyId(companyId);
        team.setDepartmentId(req.departmentId());
        team.setCode(req.code().trim().toUpperCase());
        team.setName(req.name().trim());
        Team saved = teamRepo.save(team);
        auditService.record("ORG_TEAM_CREATED", "TEAM", saved.getId().toString(),
                "Created team " + saved.getName(), null, saved);
        return saved;
    }

    @Transactional
    public Company updateCompanySettings(AuthenticatedUser actor, UpdateCompanySettingsRequest req) {
        Company company = companyRepo.findById(actor.companyId())
                .orElseThrow(() -> ApiException.notFound("Company", actor.companyId()));
        String beforeColor = company.getPrimaryColor();
        String beforeName = company.getName();

        if (req.name() != null && !req.name().isBlank()) company.setName(req.name().trim());
        if (req.legalName() != null && !req.legalName().isBlank()) company.setLegalName(req.legalName().trim());
        if (req.primaryColor() != null && !req.primaryColor().isBlank()) company.setPrimaryColor(req.primaryColor().trim());
        if (req.accentColor() != null && !req.accentColor().isBlank()) company.setAccentColor(req.accentColor().trim());
        if (req.defaultLocale() != null && !req.defaultLocale().isBlank()) company.setDefaultLocale(req.defaultLocale().trim());
        if (req.defaultCurrency() != null && !req.defaultCurrency().isBlank()) company.setDefaultCurrency(req.defaultCurrency().trim().toUpperCase());
        if (req.logoUrl() != null) company.setLogoUrl(req.logoUrl());

        Company saved = companyRepo.save(company);
        auditService.record("COMPANY_SETTINGS_UPDATED", "COMPANY", saved.getId().toString(),
                "Updated company branding & configuration",
                beforeName + " (" + beforeColor + ")", saved.getName() + " (" + saved.getPrimaryColor() + ")");
        return saved;
    }

    public record OrgOverviewResponse(
            Company company,
            List<CountryEntity> countryEntities,
            List<Branch> branches,
            List<Department> departments,
            List<Team> teams
    ) {}

    public record CreateCountryRequest(String countryCode, String name, String registrationNumber, String currencyCode, String timezone, String defaultLanguage) {}
    public record CreateBranchRequest(UUID countryEntityId, String code, String name, String city, String address, String timezone, boolean headquarters) {}
    public record CreateDepartmentRequest(UUID branchId, String code, String name, String costCenter) {}
    public record CreateTeamRequest(UUID departmentId, String code, String name) {}
    public record UpdateCompanySettingsRequest(String name, String legalName, String primaryColor, String accentColor, String defaultLocale, String defaultCurrency, String logoUrl) {}
}
