package org.altechego.leavewise.user.service.impl;

import static org.altechego.leavewise.common.exception.ApiExceptionAssertions.assertErrorCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.altechego.leavewise.common.exception.ErrorCode;
import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.company.dto.CompanyResponse;
import org.altechego.leavewise.company.entity.Company;
import org.altechego.leavewise.company.repository.CompanyRepository;
import org.altechego.leavewise.location.dto.LocationSummaryResponse;
import org.altechego.leavewise.location.entity.CompanyLocation;
import org.altechego.leavewise.location.repository.CompanyLocationRepository;
import org.altechego.leavewise.user.dto.MeResponse;
import org.altechego.leavewise.user.dto.UserCreateRequest;
import org.altechego.leavewise.user.dto.UserFilter;
import org.altechego.leavewise.user.dto.UserRegistrationRequest;
import org.altechego.leavewise.user.dto.UserUpdateRequest;
import org.altechego.leavewise.user.dto.PasswordResetRequest;
import org.altechego.leavewise.user.entity.LwUser;
import org.altechego.leavewise.user.event.UserAccessChangedEvent;
import org.altechego.leavewise.user.mapper.UserMapper;
import org.altechego.leavewise.user.repository.LwUserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final long COMPANY_ID = 3L;
    private static final long LOCATION_ID = 11L;
    private static final long USER_ID = 42L;
    private static final AuthenticatedUser ACTOR = new AuthenticatedUser(1L, "admin@example.pt", Role.ADMIN, COMPANY_ID);

    @Mock
    private LwUserRepository lwUserRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private CompanyLocationRepository locationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Spy
    private UserMapper userMapper = Mappers.getMapper(UserMapper.class);

    @InjectMocks
    private UserServiceImpl userService;


    @Test
    void createAdminIfAbsent_emailNotTaken_shouldSaveActiveAdminWithHashedPasswordAndLowercasedEmail() {
        var company = Company.builder().id(COMPANY_ID).build();
        var location = CompanyLocation.builder().id(LOCATION_ID).build();
        when(lwUserRepository.findByEmail("admin@leavewise.local")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret-password")).thenReturn("{bcrypt}hash");
        when(companyRepository.getReferenceById(COMPANY_ID)).thenReturn(company);
        when(locationRepository.getReferenceById(LOCATION_ID)).thenReturn(location);
        when(lwUserRepository.save(any(LwUser.class))).thenAnswer(call -> call.getArgument(0));

        var created = userService.createAdminIfAbsent(
                " Admin@LeaveWise.local ", "secret-password", "Administrator", COMPANY_ID, LOCATION_ID);

        var saved = ArgumentCaptor.forClass(LwUser.class);
        verify(lwUserRepository).save(saved.capture());
        assertThat(created).isTrue();
        assertThat(saved.getValue())
                .extracting(LwUser::getEmail, LwUser::getPasswordHash, LwUser::getRole, LwUser::isActive, LwUser::getName)
                .containsExactly("admin@leavewise.local", "{bcrypt}hash", Role.ADMIN, true, "Administrator");
        assertThat(saved.getValue().getCompany()).isSameAs(company);
        assertThat(saved.getValue().getCompanyLocation()).isSameAs(location);
    }

    @Test
    void createAdminIfAbsent_adminExists_shouldLeaveItUnchanged() {
        var existing = LwUser.builder().id(1L).email("admin@leavewise.local").role(Role.ADMIN).passwordHash("old").build();
        when(lwUserRepository.findByEmail("admin@leavewise.local")).thenReturn(Optional.of(existing));

        var created = userService.createAdminIfAbsent(
                "admin@leavewise.local", "new-password", "Administrator", COMPANY_ID, LOCATION_ID);

        assertThat(created).isFalse();
        assertThat(existing.getPasswordHash()).isEqualTo("old");
        verify(lwUserRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void createAdminIfAbsent_emailBelongsToRegularUser_shouldNotPromoteIt() {
        var existing = LwUser.builder().id(2L).email("admin@leavewise.local").role(Role.USER).build();
        when(lwUserRepository.findByEmail("admin@leavewise.local")).thenReturn(Optional.of(existing));

        var created = userService.createAdminIfAbsent(
                "admin@leavewise.local", "new-password", "Administrator", COMPANY_ID, LOCATION_ID);

        assertThat(created).isFalse();
        assertThat(existing.getRole()).isEqualTo(Role.USER);
        verify(lwUserRepository, never()).save(any());
    }

    @Test
    void register_validRequest_shouldSaveActiveUserAndReturnIt() {
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.existsByEmail("ana@example.pt")).thenReturn(false);
        when(lwUserRepository.existsByNif("123456789")).thenReturn(false);
        when(passwordEncoder.encode("secret-password")).thenReturn("{bcrypt}hash");
        when(lwUserRepository.saveAndFlush(any(LwUser.class))).thenAnswer(call -> {
            LwUser user = call.getArgument(0);
            user.setId(42L);
            return user;
        });

        var response = userService.register(request(" Ana@Example.PT ", "123456789"));

        var saved = ArgumentCaptor.forClass(LwUser.class);
        verify(lwUserRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue())
                .extracting(LwUser::getEmail, LwUser::getPasswordHash, LwUser::getRole, LwUser::isActive, LwUser::getNif)
                .containsExactly("ana@example.pt", "{bcrypt}hash", Role.USER, true, "123456789");
        assertThat(response)
                .extracting("id", "email", "role", "companyId", "companyLocationId")
                .containsExactly(42L, "ana@example.pt", Role.USER, COMPANY_ID, LOCATION_ID);
    }

    @Test
    void register_blankNifAndContact_shouldStoreNulls() {
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(any(LwUser.class))).thenAnswer(call -> call.getArgument(0));

        userService.register(new UserRegistrationRequest(
                "Ana", "ana@example.pt", "secret-password", " ", "", COMPANY_ID, LOCATION_ID));

        var saved = ArgumentCaptor.forClass(LwUser.class);
        verify(lwUserRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue()).extracting(LwUser::getNif, LwUser::getContact).containsExactly(null, null);
        verify(lwUserRepository, never()).existsByNif(any());
    }

    @Test
    void register_unknownCompany_shouldThrowNotFound() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(false);

        assertErrorCode(() -> userService.register(request("ana@example.pt", null)), ErrorCode.NOT_FOUND);
    }

    @Test
    void register_locationOfAnotherCompany_shouldThrowLocationCompanyMismatch() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(locationRepository.existsByIdAndCompanyId(LOCATION_ID, COMPANY_ID)).thenReturn(false);

        assertErrorCode(() -> userService.register(request("ana@example.pt", null)), ErrorCode.LOCATION_COMPANY_MISMATCH);
    }

    @Test
    void register_emailTakenInAnotherCase_shouldThrowEmailTaken() {
        stubValidCompanyAndLocation();
        when(lwUserRepository.existsByEmail("ana@example.pt")).thenReturn(true);

        assertErrorCode(() -> userService.register(request("ANA@example.pt", null)), ErrorCode.EMAIL_TAKEN);
    }

    @Test
    void register_nifTaken_shouldThrowNifTaken() {
        stubValidCompanyAndLocation();
        when(lwUserRepository.existsByNif("123456789")).thenReturn(true);

        assertErrorCode(() -> userService.register(request("ana@example.pt", "123456789")), ErrorCode.NIF_TAKEN);
    }

    // A concurrent registration passed the exists checks first; the unique constraint rejects this one
    @ParameterizedTest
    @CsvSource({"uk_lw_user_email, EMAIL_TAKEN", "uk_lw_user_nif, NIF_TAKEN"})
    void register_uniqueConstraintViolatedOnSave_shouldThrowMatchingConflict(String constraint, ErrorCode code) {
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(any(LwUser.class))).thenThrow(integrityViolation(constraint));

        assertErrorCode(() -> userService.register(request("ana@example.pt", "123456789")), code);
    }

    // The location was deleted by an admin between the checks and the insert
    @Test
    void register_otherIntegrityViolationOnSave_shouldRethrowIt() {
        stubValidCompanyAndLocation();
        stubReferences();
        var violation = integrityViolation("fk_lw_user_company_location");
        when(lwUserRepository.saveAndFlush(any(LwUser.class))).thenThrow(violation);

        assertThatThrownBy(() -> userService.register(request("ana@example.pt", null))).isSameAs(violation);
    }

    @Test
    void findMe_existingUser_shouldReturnProfileWithCompanyAndLocationNames() {
        var user = LwUser.builder()
                .id(42L)
                .name("Ana")
                .email("ana@example.pt")
                .nif("123456789")
                .role(Role.USER)
                .company(Company.builder().id(COMPANY_ID).name("LeaveWise").build())
                .companyLocation(CompanyLocation.builder().id(LOCATION_ID).name("Sede").build())
                .build();
        when(lwUserRepository.findWithCompanyAndLocationById(42L)).thenReturn(Optional.of(user));

        var me = userService.findMe(42L);

        assertThat(me).isEqualTo(new MeResponse(
                42L, "Ana", "ana@example.pt", "123456789", null, Role.USER,
                new CompanyResponse(COMPANY_ID, "LeaveWise"),
                new LocationSummaryResponse(LOCATION_ID, "Sede")));
    }

    // The access token is still valid, but the user was deleted meanwhile
    @Test
    void findMe_unknownUser_shouldThrowNotFound() {
        when(lwUserRepository.findWithCompanyAndLocationById(42L)).thenReturn(Optional.empty());

        assertErrorCode(() -> userService.findMe(42L), ErrorCode.NOT_FOUND);
    }

    @Test
    void findAll_filter_shouldReturnPageOfDetails() {
        var pageable = PageRequest.of(0, 20);
        var user = LwUser.builder()
                .id(42L)
                .name("Ana")
                .email("ana@example.pt")
                .role(Role.ADMIN)
                .active(false)
                .company(Company.builder().id(COMPANY_ID).name("LeaveWise").build())
                .companyLocation(CompanyLocation.builder().id(LOCATION_ID).name("Sede").build())
                .build();
        when(lwUserRepository.findAll(ArgumentMatchers.<Specification<LwUser>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(user), pageable, 1));

        var page = userService.findAll(new UserFilter("ana", COMPANY_ID, Role.ADMIN, false), pageable);

        assertThat(page.content()).singleElement()
                .extracting("id", "role", "isActive", "company", "companyLocation")
                .containsExactly(
                        42L, Role.ADMIN, false,
                        new CompanyResponse(COMPANY_ID, "LeaveWise"),
                        new LocationSummaryResponse(LOCATION_ID, "Sede"));
    }

    @Test
    void findById_unknownUser_shouldThrowNotFound() {
        when(lwUserRepository.findWithCompanyAndLocationById(42L)).thenReturn(Optional.empty());

        assertErrorCode(() -> userService.findById(42L), ErrorCode.NOT_FOUND);
    }


    @Test
    void create_validRequest_shouldSaveActiveUserWithTheGivenRole() {
        stubValidCompanyAndLocation();
        stubReferences();
        when(passwordEncoder.encode("secret-password")).thenReturn("{bcrypt}hash");
        when(lwUserRepository.saveAndFlush(any(LwUser.class))).thenAnswer(call -> call.getArgument(0));

        userService.create(new UserCreateRequest(
                " Ana ", "Ana@Example.PT", "secret-password", null, null, Role.ADMIN, COMPANY_ID, LOCATION_ID));

        var saved = ArgumentCaptor.forClass(LwUser.class);
        verify(lwUserRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue())
                .extracting(LwUser::getName, LwUser::getEmail, LwUser::getPasswordHash, LwUser::getRole, LwUser::isActive)
                .containsExactly("Ana", "ana@example.pt", "{bcrypt}hash", Role.ADMIN, true);
    }

    @Test
    void create_emailTaken_shouldThrowEmailTaken() {
        stubValidCompanyAndLocation();
        when(lwUserRepository.existsByEmail("ana@example.pt")).thenReturn(true);

        assertErrorCode(
                () -> userService.create(new UserCreateRequest(
                        "Ana", "ana@example.pt", "secret-password", null, null, Role.USER, COMPANY_ID, LOCATION_ID)),
                ErrorCode.EMAIL_TAKEN);
    }

    @Test
    void update_validRequest_shouldApplyEveryField() {
        var user = existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        var response = userService.update(ACTOR, USER_ID, updateRequest(Role.ADMIN, false));

        assertThat(user)
                .extracting(LwUser::getName, LwUser::getEmail, LwUser::getNif, LwUser::getRole, LwUser::isActive)
                .containsExactly("Ana Silva", "ana.silva@example.pt", "123456789", Role.ADMIN, false);
        assertThat(response.isActive()).isFalse();
    }

    @Test
    void update_keepingOwnEmailAndNif_shouldOnlyCheckOtherUsers() {
        var user = existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true));

        verify(lwUserRepository).existsByEmailAndIdNot("ana.silva@example.pt", USER_ID);
        verify(lwUserRepository).existsByNifAndIdNot("123456789", USER_ID);
        verify(lwUserRepository, never()).existsByEmail(any());
    }

    @Test
    void update_emailOfAnotherUser_shouldThrowEmailTaken() {
        existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        when(lwUserRepository.existsByEmailAndIdNot("ana.silva@example.pt", USER_ID)).thenReturn(true);

        assertErrorCode(() -> userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true)), ErrorCode.EMAIL_TAKEN);
    }

    @Test
    void update_nifOfAnotherUser_shouldThrowNifTaken() {
        existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        when(lwUserRepository.existsByNifAndIdNot("123456789", USER_ID)).thenReturn(true);

        assertErrorCode(() -> userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true)), ErrorCode.NIF_TAKEN);
    }

    @Test
    void update_locationOfAnotherCompany_shouldThrowLocationCompanyMismatch() {
        existingUser(Role.USER, true);
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(locationRepository.existsByIdAndCompanyId(LOCATION_ID, COMPANY_ID)).thenReturn(false);

        assertErrorCode(
                () -> userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true)),
                ErrorCode.LOCATION_COMPANY_MISMATCH);
    }

    @Test
    void update_unknownUser_shouldThrowNotFound() {
        when(lwUserRepository.findWithCompanyAndLocationById(USER_ID)).thenReturn(Optional.empty());

        assertErrorCode(() -> userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true)), ErrorCode.NOT_FOUND);
    }

    @Test
    void update_deactivatingThemselves_shouldThrowSelfLockout() {
        existingUser(Role.ADMIN, true);
        stubValidCompanyAndLocation();
        var self = new AuthenticatedUser(USER_ID, "ana@example.pt", Role.ADMIN, COMPANY_ID);

        assertErrorCode(() -> userService.update(self, USER_ID, updateRequest(Role.ADMIN, false)), ErrorCode.SELF_LOCKOUT);
    }

    @ParameterizedTest
    @CsvSource({"USER, true", "ADMIN, false"})
    void update_demotingOrDeactivatingLastActiveAdmin_shouldThrowLastAdmin(Role role, boolean active) {
        existingUser(Role.ADMIN, true);
        stubValidCompanyAndLocation();
        when(lwUserRepository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        assertErrorCode(() -> userService.update(ACTOR, USER_ID, updateRequest(role, active)), ErrorCode.LAST_ADMIN);
    }

    @Test
    void update_demotingThemselvesWithOtherAdmins_shouldBeAllowed() {
        var user = existingUser(Role.ADMIN, true);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(2L);
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);
        var self = new AuthenticatedUser(USER_ID, "ana@example.pt", Role.ADMIN, COMPANY_ID);

        userService.update(self, USER_ID, updateRequest(Role.USER, true));

        assertThat(user.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void update_demotingInactiveAdmin_shouldNotCountAdmins() {
        var user = existingUser(Role.ADMIN, false);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        userService.update(ACTOR, USER_ID, updateRequest(Role.USER, false));

        verify(lwUserRepository, never()).countByRoleAndActiveTrue(any());
    }

    @Test
    void delete_regularUser_shouldDeleteIt() {
        var user = LwUser.builder().id(USER_ID).role(Role.USER).build();
        when(lwUserRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        userService.delete(ACTOR, USER_ID);

        verify(lwUserRepository).delete(user);
        verify(lwUserRepository, never()).countByRoleAndActiveTrue(any());
    }

    @Test
    void delete_themselves_shouldThrowSelfLockout() {
        when(lwUserRepository.findById(ACTOR.id()))
                .thenReturn(Optional.of(LwUser.builder().id(ACTOR.id()).role(Role.ADMIN).build()));

        assertErrorCode(() -> userService.delete(ACTOR, ACTOR.id()), ErrorCode.SELF_LOCKOUT);
        verify(lwUserRepository, never()).delete(any(LwUser.class));
    }

    @Test
    void delete_lastActiveAdmin_shouldThrowLastAdmin() {
        when(lwUserRepository.findById(USER_ID))
                .thenReturn(Optional.of(LwUser.builder().id(USER_ID).role(Role.ADMIN).build()));
        when(lwUserRepository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        assertErrorCode(() -> userService.delete(ACTOR, USER_ID), ErrorCode.LAST_ADMIN);
    }

    @Test
    void delete_adminWithOtherActiveAdmins_shouldDeleteIt() {
        var admin = LwUser.builder().id(USER_ID).role(Role.ADMIN).build();
        when(lwUserRepository.findById(USER_ID)).thenReturn(Optional.of(admin));
        when(lwUserRepository.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(2L);

        userService.delete(ACTOR, USER_ID);

        verify(lwUserRepository).delete(admin);
    }

    @Test
    void update_onlyProfileFieldsChanged_shouldNotPublishAccessChanged() {
        var user = existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true));

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void update_roleChanged_shouldPublishAccessChanged() {
        var user = existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        userService.update(ACTOR, USER_ID, updateRequest(Role.ADMIN, true));

        verify(eventPublisher).publishEvent(new UserAccessChangedEvent(USER_ID));
    }

    @Test
    void update_deactivated_shouldPublishAccessChanged() {
        var user = existingUser(Role.USER, true);
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        userService.update(ACTOR, USER_ID, updateRequest(Role.USER, false));

        verify(eventPublisher).publishEvent(new UserAccessChangedEvent(USER_ID));
    }

    @Test
    void update_locationChanged_shouldPublishAccessChanged() {
        var user = existingUser(Role.USER, true);
        user.setCompanyLocation(CompanyLocation.builder().id(LOCATION_ID + 1).build());
        stubValidCompanyAndLocation();
        stubReferences();
        when(lwUserRepository.saveAndFlush(user)).thenReturn(user);

        userService.update(ACTOR, USER_ID, updateRequest(Role.USER, true));

        verify(eventPublisher).publishEvent(new UserAccessChangedEvent(USER_ID));
    }

    @Test
    void resetPassword_existingUser_shouldStoreNewHashAndPublishAccessChanged() {
        var user = LwUser.builder().id(USER_ID).passwordHash("{bcrypt}old").build();
        when(lwUserRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-secret-password")).thenReturn("{bcrypt}new");

        userService.resetPassword(USER_ID, new PasswordResetRequest("new-secret-password"));

        assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}new");
        verify(eventPublisher).publishEvent(new UserAccessChangedEvent(USER_ID));
    }

    @Test
    void resetPassword_unknownUser_shouldThrowNotFound() {
        when(lwUserRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertErrorCode(
                () -> userService.resetPassword(USER_ID, new PasswordResetRequest("new-secret-password")),
                ErrorCode.NOT_FOUND);
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void delete_unknownUser_shouldThrowNotFound() {
        when(lwUserRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertErrorCode(() -> userService.delete(ACTOR, USER_ID), ErrorCode.NOT_FOUND);
    }


    private void stubValidCompanyAndLocation() {
        when(companyRepository.existsById(COMPANY_ID)).thenReturn(true);
        when(locationRepository.existsByIdAndCompanyId(LOCATION_ID, COMPANY_ID)).thenReturn(true);
    }

    private void stubReferences() {
        when(companyRepository.getReferenceById(COMPANY_ID)).thenReturn(Company.builder().id(COMPANY_ID).build());
        when(locationRepository.getReferenceById(LOCATION_ID)).thenReturn(CompanyLocation.builder().id(LOCATION_ID).build());
    }

    private LwUser existingUser(Role role, boolean active) {
        var user = LwUser.builder()
                .id(USER_ID)
                .name("Ana")
                .email("ana@example.pt")
                .role(role)
                .active(active)
                .company(Company.builder().id(COMPANY_ID).name("LeaveWise").build())
                .companyLocation(CompanyLocation.builder().id(LOCATION_ID).name("Sede").build())
                .build();
        when(lwUserRepository.findWithCompanyAndLocationById(USER_ID)).thenReturn(Optional.of(user));
        return user;
    }

    private static UserUpdateRequest updateRequest(Role role, boolean active) {
        return new UserUpdateRequest(
                " Ana Silva ", "Ana.Silva@example.pt", "123456789", null, role, COMPANY_ID, LOCATION_ID, active);
    }

    private static UserRegistrationRequest request(String email, String nif) {
        return new UserRegistrationRequest("Ana", email, "secret-password", nif, null, COMPANY_ID, LOCATION_ID);
    }

    private static DataIntegrityViolationException integrityViolation(String constraint) {
        var message = "violates constraint " + constraint;
        var cause = new ConstraintViolationException(message, new SQLException(message), constraint);
        return new DataIntegrityViolationException(message, cause);
    }
}
