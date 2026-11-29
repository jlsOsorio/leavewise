package org.altechego.leavewise.policy.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesRegex;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.altechego.leavewise.TestcontainersConfiguration;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.common.security.TestAccessTokens;
import org.altechego.leavewise.common.web.ApiMediaType;
import org.altechego.leavewise.company.dto.CompanyRequest;
import org.altechego.leavewise.company.service.CompanyService;
import org.altechego.leavewise.policy.dto.VacationPolicyRequest;
import org.altechego.leavewise.policy.dto.VacationPolicyResponse;
import org.altechego.leavewise.policy.repository.VacationPolicyRepository;
import org.altechego.leavewise.policy.service.VacationPolicyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class VacationPolicyControllerIT {

    private static final String VERSIONED_JSON = ApiMediaType.JSON + ";version=1";
    private static final String POLICIES = "/api/vacation-policies";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private CompanyService companyService;

    @Autowired
    private VacationPolicyService policyService;

    @Autowired
    private VacationPolicyRepository policyRepository;

    private String adminBearer;

    private String userBearer;

    private Long companyId;


    @BeforeEach
    void setUp() {
        companyId = newCompany();
        adminBearer = TestAccessTokens.bearer(jwtEncoder, 1L, Role.ADMIN, null);
        userBearer = TestAccessTokens.bearer(jwtEncoder, 2L, Role.USER, companyId);
    }

    @Test
    void findByCompany_admin_shouldReturnNewestYearFirst() throws Exception {
        existingPolicy(companyId, 2026);
        existingPolicy(companyId, 2027);

        perform(get(companyPolicies(companyId)), adminBearer)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(ApiMediaType.VND))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].year").value(2027))
                .andExpect(jsonPath("$.content[1].year").value(2026))
                .andExpect(jsonPath("$.content[0].companyId").value(companyId));
    }

    @Test
    void findByCompany_withYear_shouldReturnOnlyThatYear() throws Exception {
        existingPolicy(companyId, 2026);
        existingPolicy(companyId, 2027);

        perform(get(companyPolicies(companyId)).param("year", "2026"), adminBearer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].year").value(2026));
    }

    @Test
    void findByCompany_yearBefore2021_shouldReturn400() throws Exception {
        perform(get(companyPolicies(companyId)).param("year", "2020"), adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void findByCompany_sortByUnlistedField_shouldReturn400() throws Exception {
        perform(get(companyPolicies(companyId)).param("sort", "annualDays"), adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void findByCompany_userOfThatCompany_shouldReturnPolicies() throws Exception {
        existingPolicy(companyId, 2027);

        perform(get(companyPolicies(companyId)), userBearer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void findByCompany_userOfAnotherCompany_shouldReturn404() throws Exception {
        perform(get(companyPolicies(newCompany())), userBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void findByCompany_unknownCompany_shouldReturn404() throws Exception {
        perform(get(companyPolicies(Long.MAX_VALUE)), adminBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void findByCompany_unauthenticated_shouldReturn401() throws Exception {
        mockMvc.perform(get(companyPolicies(companyId)).accept(VERSIONED_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void create_admin_shouldReturn201WithItemLocation() throws Exception {
        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON)
                        .content(body(2027, 22, true, "2028-04-30")),
                adminBearer)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, matchesRegex(".*" + POLICIES + "/\\d+")))
                .andExpect(jsonPath("$.companyId").value(companyId))
                .andExpect(jsonPath("$.year").value(2027))
                .andExpect(jsonPath("$.annualDays").value(22))
                .andExpect(jsonPath("$.carryOverAllowed").value(true))
                .andExpect(jsonPath("$.carryOverExpiryDate").value("2028-04-30"));
    }

    @Test
    void create_user_shouldReturn403() throws Exception {
        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON).content(body(2027, 22, true, null)),
                userBearer)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void create_unknownCompany_shouldReturn404() throws Exception {
        perform(post(companyPolicies(Long.MAX_VALUE)).contentType(VERSIONED_JSON)
                        .content(body(2027, 22, true, null)),
                adminBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void create_yearTakenInSameCompany_shouldReturn409() throws Exception {
        existingPolicy(companyId, 2027);

        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON).content(body(2027, 25, true, null)),
                adminBearer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));
    }

    @Test
    void create_yearTakenInAnotherCompany_shouldReturn201() throws Exception {
        existingPolicy(newCompany(), 2027);

        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON).content(body(2027, 22, true, null)),
                adminBearer)
                .andExpect(status().isCreated());
    }

    @Test
    void create_invalidFields_shouldReturn400WithFieldErrors() throws Exception {
        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON).content(body(2020, 0, true, null)),
                adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void create_expiryWithoutCarryOver_shouldReturn400OnExpiry() throws Exception {
        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON)
                        .content(body(2027, 22, false, "2028-04-30")),
                adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("carryOverExpiryDate"));
    }

    @Test
    void create_expiryWithinThePolicyYear_shouldReturn400OnExpiry() throws Exception {
        perform(post(companyPolicies(companyId)).contentType(VERSIONED_JSON)
                        .content(body(2027, 22, true, "2027-12-31")),
                adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("carryOverExpiryDate"));
    }

    @Test
    void findById_userOfThatCompany_shouldReturnIt() throws Exception {
        var existing = existingPolicy(companyId, 2027);

        perform(get(POLICIES + "/" + existing.id()), userBearer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2027));
    }

    @Test
    void findById_userOfAnotherCompany_shouldReturn404() throws Exception {
        var existing = existingPolicy(newCompany(), 2027);

        perform(get(POLICIES + "/" + existing.id()), userBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void findById_unknownId_shouldReturn404() throws Exception {
        perform(get(POLICIES + "/" + Long.MAX_VALUE), adminBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void update_admin_shouldReplaceTheFields() throws Exception {
        var existing = existingPolicy(companyId, 2027);

        perform(put(POLICIES + "/" + existing.id()).contentType(VERSIONED_JSON).content(body(2028, 25, false, null)),
                adminBearer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2028))
                .andExpect(jsonPath("$.annualDays").value(25))
                .andExpect(jsonPath("$.carryOverAllowed").value(false))
                .andExpect(jsonPath("$.carryOverExpiryDate").doesNotExist())
                .andExpect(jsonPath("$.companyId").value(companyId));
    }

    @Test
    void update_toAnotherPolicysYear_shouldReturn409() throws Exception {
        existingPolicy(companyId, 2026);
        var existing = existingPolicy(companyId, 2027);

        perform(put(POLICIES + "/" + existing.id()).contentType(VERSIONED_JSON).content(body(2026, 22, true, null)),
                adminBearer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));
    }

    @Test
    void update_user_shouldReturn403() throws Exception {
        var existing = existingPolicy(companyId, 2027);

        perform(put(POLICIES + "/" + existing.id()).contentType(VERSIONED_JSON).content(body(2027, 25, true, null)),
                userBearer)
                .andExpect(status().isForbidden());
    }

    @Test
    void update_unknownId_shouldReturn404() throws Exception {
        perform(put(POLICIES + "/" + Long.MAX_VALUE).contentType(VERSIONED_JSON).content(body(2027, 22, true, null)),
                adminBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void delete_admin_shouldReturn204AndRemoveIt() throws Exception {
        var existing = existingPolicy(companyId, 2027);

        perform(delete(POLICIES + "/" + existing.id()), adminBearer)
                .andExpect(status().isNoContent());
        perform(get(POLICIES + "/" + existing.id()), adminBearer)
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_user_shouldReturn403() throws Exception {
        var existing = existingPolicy(companyId, 2027);

        perform(delete(POLICIES + "/" + existing.id()), userBearer)
                .andExpect(status().isForbidden());
    }

    @Test
    void delete_unknownId_shouldReturn404() throws Exception {
        perform(delete(POLICIES + "/" + Long.MAX_VALUE), adminBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void deleteCompany_withPolicies_shouldDeleteThePolicies() {
        var existing = existingPolicy(companyId, 2027);

        companyService.delete(companyId);

        assertThat(policyRepository.findById(existing.id())).isEmpty();
    }


    private ResultActions perform(MockHttpServletRequestBuilder request, String bearer) throws Exception {
        return mockMvc.perform(request.accept(VERSIONED_JSON).header(HttpHeaders.AUTHORIZATION, bearer));
    }

    private Long newCompany() {
        return companyService.create(new CompanyRequest("Company " + UUID.randomUUID())).id();
    }

    private VacationPolicyResponse existingPolicy(Long ownerCompanyId, int year) {
        return policyService.create(
                ownerCompanyId, new VacationPolicyRequest((short) year, 22, true, LocalDate.of(year + 1, 4, 30)));
    }

    private static String body(int year, int annualDays, boolean carryOverAllowed, String expiryDate) {
        var expiry = expiryDate == null ? "null" : "\"" + expiryDate + "\"";
        return """
                {"year":%d,"annualDays":%d,"carryOverAllowed":%b,"carryOverExpiryDate":%s}"""
                .formatted(year, annualDays, carryOverAllowed, expiry);
    }

    private static String companyPolicies(Long companyId) {
        return "/api/companies/" + companyId + "/vacation-policies";
    }
}
