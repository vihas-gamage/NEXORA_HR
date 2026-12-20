package com.nexora.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexora.compliance.service.AuditService;
import com.nexora.platform.org.service.DemoDataSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantIsolationAndRbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditService auditService;

    private JsonNode login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginPayload(email, password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void tenantCannotReadAnotherTenantsEmployees() throws Exception {
        String lankaToken = login("admin@lankaprime.lk", "Nexora@2026!").get("accessToken").asText();
        String apexToken = login("admin@apexlogistics.lk", "Nexora@2026!").get("accessToken").asText();

        // Lanka Prime sees 120 employees
        MvcResult lankaList = mockMvc.perform(get("/api/v1/employees?size=10")
                        .header("Authorization", "Bearer " + lankaToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode lankaPage = objectMapper.readTree(lankaList.getResponse().getContentAsString());
        assertThat(lankaPage.get("totalElements").asLong()).isEqualTo(120L);

        // Apex sees only its own 1 employee
        MvcResult apexList = mockMvc.perform(get("/api/v1/employees?size=10")
                        .header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode apexPage = objectMapper.readTree(apexList.getResponse().getContentAsString());
        assertThat(apexPage.get("totalElements").asLong()).isEqualTo(1L);
        assertThat(apexPage.get("content").get(0).get("employeeCode").asText()).isEqualTo("APX-0001");

        // Cross-tenant direct ID access MUST fail with 404
        String lankaCeoId = "11111111-6666-7777-8888-000000000001";
        mockMvc.perform(get("/api/v1/employees/" + lankaCeoId)
                        .header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void permissionMatrixAndFieldLevelMaskingEnforced() throws Exception {
        // Employee role: self-scoped, no audit log access, cannot read other employees
        String empToken = login("employee@lankaprime.lk", "Nexora@2026!").get("accessToken").asText();

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/employees/11111111-6666-7777-8888-000000000001")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        // Self profile IS allowed
        mockMvc.perform(get("/api/v1/employees/11111111-6666-7777-8888-000000000006")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeCode").value("LPH-0006"));

        // Department manager without salary permission gets salaryMasked=true
        String deptMgrToken = login("eng.lead@lankaprime.lk", "Nexora@2026!").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/employees/11111111-6666-7777-8888-000000000005")
                        .header("Authorization", "Bearer " + deptMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaryMasked").value(true))
                .andExpect(jsonPath("$.baseSalaryMinor").doesNotExist());

        // HR manager can reveal sensitive bank details and audit log records it
        String hrToken = login("hr@lankaprime.lk", "Nexora@2026!").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/employees/11111111-6666-7777-8888-000000000001?revealSensitive=true")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sensitiveMasked").value(false))
                .andExpect(jsonPath("$.bankAccountDisplay").value("00112233448812"));
    }

    @Test
    void refreshTokenRotationAndReuseDetection() throws Exception {
        JsonNode initial = login("finance@lankaprime.lk", "Nexora@2026!");
        String refresh1 = initial.get("refreshToken").asText();

        // First rotation succeeds
        MvcResult r1 = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshPayload(refresh1))))
                .andExpect(status().isOk())
                .andReturn();
        String refresh2 = objectMapper.readTree(r1.getResponse().getContentAsString()).get("refreshToken").asText();
        assertThat(refresh2).isNotEqualTo(refresh1);

        // Reusing refresh1 triggers token family revocation (401)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshPayload(refresh1))))
                .andExpect(status().isUnauthorized());

        // Subsequent use of refresh2 also fails because family was revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshPayload(refresh2))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void auditHashChainRemainsValid() throws Exception {
        String adminToken = login("admin@lankaprime.lk", "Nexora@2026!").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/audit-logs/verify-chain")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        var result = auditService.verifyChain(DemoDataSeeder.LANKA_COMPANY_ID);
        assertThat(result.valid()).isTrue();
        assertThat(result.totalEntries()).isGreaterThanOrEqualTo(1L);
    }

    @Test
    void bruteForceLockoutEnforcedAfterFiveFailedAttempts() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new LoginPayload("team.lead@lankaprime.lk", "WrongPass!"))))
                    .andExpect(status().isUnauthorized());
        }

        // Even with the right password, account is now locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload("team.lead@lankaprime.lk", "Nexora@2026!"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("ACCOUNT_LOCKED"));
    }

    @Test
    void csvPreviewValidatesAndRejectsUnknownBranchOrDuplicateCode() throws Exception {
        String hrToken = login("hr@lankaprime.lk", "Nexora@2026!").get("accessToken").asText();
        String csv = """
                employee_code,first_name,last_name,work_email,designation,branch_code,department_code,base_salary_major
                LPH-0999,Amara,Jayasinghe,amara.j@lankaprime.lk,People Partner,CMB-HQ,PPL,320000
                LPH-0001,Dup,User,dup@lankaprime.lk,CEO,BAD-BR,PPL,100000
                """;
        mockMvc.perform(post("/api/v1/employees/import/preview")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CsvPayload(csv))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(2))
                .andExpect(jsonPath("$.validRows").value(1))
                .andExpect(jsonPath("$.invalidRows").value(1));
    }

    private record LoginPayload(String email, String password) {}
    private record RefreshPayload(String refreshToken) {}
    private record CsvPayload(String csvContent) {}
}
