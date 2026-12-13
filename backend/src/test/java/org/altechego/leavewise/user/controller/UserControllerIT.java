package org.altechego.leavewise.user.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.altechego.leavewise.TestcontainersConfiguration;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.common.security.TestAccessTokens;
import org.altechego.leavewise.common.web.ApiMediaType;
import org.altechego.leavewise.company.dto.CompanyRequest;
import org.altechego.leavewise.company.repository.CompanyRepository;
import org.altechego.leavewise.company.service.CompanyService;
import org.altechego.leavewise.location.repository.CompanyLocationRepository;
import org.altechego.leavewise.location.service.LocationService;
import org.altechego.leavewise.municipality.service.MunicipalityService;
import org.altechego.leavewise.user.entity.LwUser;
import org.altechego.leavewise.user.repository.LwUserRepository;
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
class UserControllerIT {

    private static final String VERSIONED_JSON = ApiMediaType.JSON + ";version=1";
    private static final String USERS = "/api/users";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private CompanyService companyService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private MunicipalityService municipalityService;

    @Autowired
    private LocationService locationService;

    @Autowired
    private CompanyLocationRepository locationRepository;

    @Autowired
    private LwUserRepository userRepository;

    private long companyId;

    private long locationId;

    private String adminBearer;


    @BeforeEach
    void createCompany() {
        companyId = companyService.create(new CompanyRequest("Company " + UUID.randomUUID())).id();
        var municipality = municipalityService.findOrCreate("Municipality " + UUID.randomUUID(), "Braga", "Portugal");
        locationId = locationService.findOrCreate(companyId, municipality.id(), "Sede").id();
        adminBearer = TestAccessTokens.bearer(jwtEncoder, 1L, Role.ADMIN, null);
    }

    @Test
    void findAll_byCompany_shouldReturnItsUsersSortedByName() throws Exception {
        saveUser("Bruno Costa", Role.USER, true);
        saveUser("Ana Silva", Role.ADMIN, false);

        perform(get(USERS).param("companyId", String.valueOf(companyId)), adminBearer)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(ApiMediaType.VND))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Ana Silva"))
                .andExpect(jsonPath("$.content[0].role").value("ADMIN"))
                .andExpect(jsonPath("$.content[0].isActive").value(false))
                .andExpect(jsonPath("$.content[0].company.id").value(companyId))
                .andExpect(jsonPath("$.content[0].companyLocation.name").value("Sede"))
                .andExpect(jsonPath("$.content[0].createdAt").value(endsWith("Z")))
                .andExpect(jsonPath("$.content[1].name").value("Bruno Costa"));
    }

    @Test
    void findAll_qMatchingName_shouldIgnoreCase() throws Exception {
        saveUser("Ana Silva", Role.USER, true);
        saveUser("Bruno Costa", Role.USER, true);

        perform(companyUsers().param("q", " sILVA "), adminBearer)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Ana Silva"));
    }

    @Test
    void findAll_qMatchingEmail_shouldReturnThatUser() throws Exception {
        var bruno = saveUser("Bruno Costa", Role.USER, true);
        saveUser("Ana Silva", Role.USER, true);

        perform(companyUsers().param("q", bruno.getEmail().substring(0, 12).toUpperCase()), adminBearer)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value(bruno.getEmail()));
    }

    @Test
    void findAll_qWithWildcard_shouldMatchItLiterally() throws Exception {
        saveUser("Ana Silva", Role.USER, true);

        perform(companyUsers().param("q", "%"), adminBearer)
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void findAll_byRoleAndActive_shouldCombineFilters() throws Exception {
        saveUser("Ana Silva", Role.ADMIN, true);
        saveUser("Bruno Costa", Role.ADMIN, false);
        saveUser("Carla Dias", Role.USER, true);

        perform(companyUsers().param("role", "ADMIN").param("active", "true"), adminBearer)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Ana Silva"));
    }

    @Test
    void findAll_sortedByEmailDescending_shouldReverseTheOrder() throws Exception {
        var first = saveUser("Ana Silva", Role.USER, true);
        var second = saveUser("Bruno Costa", Role.USER, true);
        var expectedFirst = first.getEmail().compareTo(second.getEmail()) > 0 ? first : second;

        perform(companyUsers().param("sort", "email,desc"), adminBearer)
                .andExpect(jsonPath("$.content[0].email").value(expectedFirst.getEmail()));
    }

    @Test
    void findAll_sortedByCreatedAt_shouldBeAllowed() throws Exception {
        perform(companyUsers().param("sort", "createdAt,desc"), adminBearer).andExpect(status().isOk());
    }

    @Test
    void findAll_sortByUnlistedField_shouldReturn400() throws Exception {
        perform(companyUsers().param("sort", "passwordHash"), adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void findAll_unknownRole_shouldReturn400() throws Exception {
        perform(companyUsers().param("role", "OWNER"), adminBearer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void findAll_user_shouldReturn403() throws Exception {
        perform(companyUsers(), userBearer())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void findAll_withoutToken_shouldReturn401() throws Exception {
        mockMvc.perform(companyUsers().accept(VERSIONED_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void findById_admin_shouldReturnTheUserWithContactAndLocation() throws Exception {
        var user = saveUser("Ana Silva", Role.USER, true);

        perform(get(USERS + "/{id}", user.getId()), adminBearer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.contact").value("912345678"))
                .andExpect(jsonPath("$.companyLocation.id").value(locationId))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void findById_unknownId_shouldReturn404() throws Exception {
        perform(get(USERS + "/{id}", Long.MAX_VALUE), adminBearer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void findById_user_shouldReturn403EvenForThemselves() throws Exception {
        var user = saveUser("Ana Silva", Role.USER, true);

        perform(get(USERS + "/{id}", user.getId()), TestAccessTokens.bearer(jwtEncoder, user.getId(), Role.USER, companyId))
                .andExpect(status().isForbidden());
    }


    private LwUser saveUser(String name, Role role, boolean active) {
        return userRepository.save(LwUser.builder()
                .name(name)
                .email("user-" + UUID.randomUUID() + "@example.pt")
                .contact("912345678")
                .passwordHash("{noop}unused")
                .role(role)
                .active(active)
                .company(companyRepository.findById(companyId).orElseThrow())
                .companyLocation(locationRepository.findById(locationId).orElseThrow())
                .build());
    }

    private MockHttpServletRequestBuilder companyUsers() {
        return get(USERS).param("companyId", String.valueOf(companyId));
    }

    private String userBearer() {
        return TestAccessTokens.bearer(jwtEncoder, 2L, Role.USER, companyId);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String bearer) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer).accept(VERSIONED_JSON));
    }
}
