package org.altechego.leavewise.policy.service.impl;

import static org.altechego.leavewise.common.exception.ApiExceptionAssertions.assertErrorCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.altechego.leavewise.common.exception.ErrorCode;
import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.company.entity.Company;
import org.altechego.leavewise.company.repository.CompanyRepository;
import org.altechego.leavewise.policy.constants.VacationPolicyConstants;
import org.altechego.leavewise.policy.dto.VacationPolicyRequest;
import org.altechego.leavewise.policy.dto.VacationPolicyResponse;
import org.altechego.leavewise.policy.entity.VacationPolicy;
import org.altechego.leavewise.policy.mapper.VacationPolicyMapper;
import org.altechego.leavewise.policy.repository.VacationPolicyRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class VacationPolicyServiceImplTest {

    private static final long COMPANY_ID = 3L;
    private static final long OTHER_COMPANY_ID = 4L;
    private static final long POLICY_ID = 21L;
    private static final short YEAR = 2027;
    private static final String UNIQUE_VIOLATION = "23505";
    private static final Pageable FIRST_PAGE = PageRequest.of(0, 20);
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "admin@x.pt", Role.ADMIN, null);
    private static final AuthenticatedUser USER = new AuthenticatedUser(2L, "user@x.pt", Role.USER, COMPANY_ID);
    private static final VacationPolicyRequest REQUEST =
            new VacationPolicyRequest(YEAR, 22, true, LocalDate.of(2028, 4, 30));

    @Mock
    private VacationPolicyRepository policyRepository;

    @Mock
    private CompanyRepository companyRepository;

    private VacationPolicyServiceImpl policyService;


    @BeforeEach
    void setUp() {
        policyService = new VacationPolicyServiceImpl(
                policyRepository, companyRepository, Mappers.getMapper(VacationPolicyMapper.class));
    }

    @Test
    void findByCompany_withoutYear_shouldReturnAllCompanyPolicies() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(policyRepository.findByCompanyId(COMPANY_ID, FIRST_PAGE))
                .thenReturn(new PageImpl<>(List.of(policy(COMPANY_ID)), FIRST_PAGE, 1));

        var page = policyService.findByCompany(ADMIN, COMPANY_ID, null, FIRST_PAGE);

        assertThat(page.content()).extracting(VacationPolicyResponse::id).containsExactly(POLICY_ID);
    }

    @Test
    void findByCompany_withYear_shouldFilterByYear() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(policyRepository.findByCompanyIdAndYear(COMPANY_ID, YEAR, FIRST_PAGE))
                .thenReturn(new PageImpl<>(List.of(policy(COMPANY_ID)), FIRST_PAGE, 1));

        var page = policyService.findByCompany(USER, COMPANY_ID, YEAR, FIRST_PAGE);

        assertThat(page.content()).extracting(VacationPolicyResponse::year).containsExactly(YEAR);
    }

    @Test
    void findByCompany_userOfAnotherCompany_shouldThrowNotFoundWithoutQuerying() {
        assertErrorCode(
                () -> policyService.findByCompany(USER, OTHER_COMPANY_ID, null, FIRST_PAGE), ErrorCode.NOT_FOUND);
        verify(policyRepository, never()).findByCompanyId(any(), any());
    }

    @Test
    void findByCompany_unknownCompany_shouldThrowNotFound() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(false);

        assertErrorCode(() -> policyService.findByCompany(ADMIN, COMPANY_ID, null, FIRST_PAGE), ErrorCode.NOT_FOUND);
    }

    @Test
    void findById_userOfThatCompany_shouldReturnIt() {
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.of(policy(COMPANY_ID)));

        assertThat(policyService.findById(USER, POLICY_ID).companyId()).isEqualTo(COMPANY_ID);
    }

    @Test
    void findById_userOfAnotherCompany_shouldThrowNotFound() {
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.of(policy(OTHER_COMPANY_ID)));

        assertErrorCode(() -> policyService.findById(USER, POLICY_ID), ErrorCode.NOT_FOUND);
    }

    @Test
    void findById_unknownId_shouldThrowNotFound() {
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.empty());

        assertErrorCode(() -> policyService.findById(ADMIN, POLICY_ID), ErrorCode.NOT_FOUND);
    }

    @Test
    void create_validRequest_shouldSaveItInTheCompany() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(companyRepository.getReferenceById(COMPANY_ID)).thenReturn(company(COMPANY_ID));
        when(policyRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = policyService.create(COMPANY_ID, REQUEST);

        assertThat(response).extracting("companyId", "year", "annualDays", "carryOverAllowed", "carryOverExpiryDate")
                .containsExactly(COMPANY_ID, YEAR, 22, true, LocalDate.of(2028, 4, 30));
    }

    @Test
    void create_unknownCompany_shouldThrowNotFoundWithoutSaving() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(false);

        assertErrorCode(() -> policyService.create(COMPANY_ID, REQUEST), ErrorCode.NOT_FOUND);
        verify(policyRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_yearTaken_shouldThrowDuplicate() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(companyRepository.getReferenceById(COMPANY_ID)).thenReturn(company(COMPANY_ID));
        when(policyRepository.saveAndFlush(any()))
                .thenThrow(uniqueViolation(VacationPolicyConstants.UNIQUE_CONSTRAINT));

        assertErrorCode(() -> policyService.create(COMPANY_ID, REQUEST), ErrorCode.DUPLICATE);
    }

    @Test
    void update_existingPolicy_shouldApplyAllFields() {
        var existing = policy(COMPANY_ID);
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.of(existing));
        when(policyRepository.saveAndFlush(existing)).thenReturn(existing);

        var response = policyService.update(POLICY_ID, new VacationPolicyRequest((short) 2028, 25, false, null));

        assertThat(response).extracting("year", "annualDays", "carryOverAllowed", "carryOverExpiryDate")
                .containsExactly((short) 2028, 25, false, null);
    }

    @Test
    void update_otherConstraintViolation_shouldRethrowIt() {
        var existing = policy(COMPANY_ID);
        var violation = uniqueViolation("some_other_constraint");
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.of(existing));
        when(policyRepository.saveAndFlush(existing)).thenThrow(violation);

        assertThatThrownBy(() -> policyService.update(POLICY_ID, REQUEST)).isSameAs(violation);
    }

    @Test
    void delete_existingPolicy_shouldDeleteIt() {
        var existing = policy(COMPANY_ID);
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.of(existing));

        policyService.delete(POLICY_ID);

        verify(policyRepository).delete(existing);
    }

    @Test
    void delete_unknownId_shouldThrowNotFound() {
        when(policyRepository.findById(POLICY_ID)).thenReturn(Optional.empty());

        assertErrorCode(() -> policyService.delete(POLICY_ID), ErrorCode.NOT_FOUND);
    }


    private static Company company(long id) {
        return Company.builder().id(id).name("Company " + id).build();
    }

    private static VacationPolicy policy(long companyId) {
        return VacationPolicy.builder()
                .id(POLICY_ID)
                .company(company(companyId))
                .year(YEAR)
                .annualDays(22)
                .build();
    }

    private static DataIntegrityViolationException uniqueViolation(String constraintName) {
        var cause = new ConstraintViolationException(
                "duplicate", new SQLException("duplicate", UNIQUE_VIOLATION), constraintName);
        return new DataIntegrityViolationException("duplicate", cause);
    }
}
