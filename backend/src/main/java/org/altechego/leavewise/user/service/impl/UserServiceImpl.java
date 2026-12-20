package org.altechego.leavewise.user.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.altechego.leavewise.common.exception.ConstraintViolations;
import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.company.exception.CompanyNotFoundException;
import org.altechego.leavewise.company.repository.CompanyRepository;
import org.altechego.leavewise.location.repository.CompanyLocationRepository;
import org.altechego.leavewise.user.constants.UserConstants;
import org.altechego.leavewise.user.dto.MeResponse;
import org.altechego.leavewise.user.dto.PasswordResetRequest;
import org.altechego.leavewise.user.dto.UserCreateRequest;
import org.altechego.leavewise.user.dto.UserDetailsResponse;
import org.altechego.leavewise.user.dto.UserFilter;
import org.altechego.leavewise.user.dto.UserRegistrationRequest;
import org.altechego.leavewise.user.dto.UserResponse;
import org.altechego.leavewise.user.dto.UserUpdateRequest;
import org.altechego.leavewise.user.entity.LwUser;
import org.altechego.leavewise.user.event.UserAccessChangedEvent;
import org.altechego.leavewise.user.exception.EmailTakenException;
import org.altechego.leavewise.user.exception.LastAdminException;
import org.altechego.leavewise.user.exception.LocationCompanyMismatchException;
import org.altechego.leavewise.user.exception.NifTakenException;
import org.altechego.leavewise.user.exception.SelfLockoutException;
import org.altechego.leavewise.user.exception.UserNotFoundException;
import org.altechego.leavewise.user.mapper.UserMapper;
import org.altechego.leavewise.user.repository.LwUserRepository;
import org.altechego.leavewise.user.repository.UserSpecifications;
import org.altechego.leavewise.user.service.UserService;
import org.altechego.leavewise.user.util.EmailNormalizer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final LwUserRepository lwUserRepository;
    private final CompanyRepository companyRepository;
    private final CompanyLocationRepository locationRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;


    @Override
    @Transactional
    public boolean createAdminIfAbsent(String email, String rawPassword, String name, Long companyId, Long locationId) {
        var normalizedEmail = EmailNormalizer.normalize(email);

        var existing = lwUserRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            logExistingUser(existing.get());
            return false;
        }

        var admin = lwUserRepository.save(LwUser.builder()
                .name(name)
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(Role.ADMIN)
                .company(companyRepository.getReferenceById(companyId))
                .companyLocation(locationRepository.getReferenceById(locationId))
                .build());
        log.info("Created admin user {}", admin.getId());
        return true;
    }

    @Override
    @Transactional
    public UserResponse register(UserRegistrationRequest request) {
        var user = createUser(new UserCreateRequest(
                request.name(),
                request.email(),
                request.password(),
                request.nif(),
                request.contact(),
                Role.USER,
                request.companyId(),
                request.companyLocationId()));
        log.info("Registered user {}", user.getId());
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserDetailsResponse create(UserCreateRequest request) {
        var user = createUser(request);
        log.info("Created user {} with role {}", user.getId(), user.getRole());
        return userMapper.toDetailsResponse(user);
    }

    @Override
    @Transactional
    public UserDetailsResponse update(AuthenticatedUser actor, Long id, UserUpdateRequest request) {
        var user = lwUserRepository.findWithCompanyAndLocationById(id).orElseThrow(() -> new UserNotFoundException(id));
        var email = EmailNormalizer.normalize(request.email());
        var nif = blankToNull(request.nif());

        requireLocationInCompany(request.companyId(), request.companyLocationId());
        requireEmailAndNifFree(email, nif, id);

        if (!request.isActive() && isSelf(actor, user)) {
            throw new SelfLockoutException();
        }

        if (isActiveAdmin(user) && (request.role() != Role.ADMIN || !request.isActive())) {
            requireAnotherActiveAdmin();
        }

        var accessChanged = changesAccess(user, request);

        user.setName(request.name().trim());
        user.setEmail(email);
        user.setNif(nif);
        user.setContact(blankToNull(request.contact()));
        user.setRole(request.role());
        user.setActive(request.isActive());
        user.setCompany(companyRepository.getReferenceById(request.companyId()));
        user.setCompanyLocation(locationRepository.getReferenceById(request.companyLocationId()));
        var response = userMapper.toDetailsResponse(saveUser(user));
        log.info("Updated user {}", id);

        if (accessChanged) {
            eventPublisher.publishEvent(new UserAccessChangedEvent(id));
        }
        return response;
    }

    @Override
    @Transactional
    public void resetPassword(Long id, PasswordResetRequest request) {
        var user = lwUserRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        lwUserRepository.saveAndFlush(user);
        log.info("Reset password of user {}", id);

        eventPublisher.publishEvent(new UserAccessChangedEvent(id));
    }

    @Override
    @Transactional
    public void delete(AuthenticatedUser actor, Long id) {
        var user = lwUserRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));

        if (isSelf(actor, user)) {
            throw new SelfLockoutException();
        }
        if (isActiveAdmin(user)) {
            requireAnotherActiveAdmin();
        }

        lwUserRepository.delete(user);
        log.info("Deleted user {}", id);
    }

    // Access tokens outlive a deleted user by up to their TTL, so the id may no longer exist
    @Override
    public MeResponse findMe(Long userId) {
        return lwUserRepository.findWithCompanyAndLocationById(userId)
                .map(userMapper::toMeResponse)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    public PageResponse<UserDetailsResponse> findAll(UserFilter filter, Pageable pageable) {
        var users = lwUserRepository.findAll(UserSpecifications.matching(filter), pageable);
        return PageResponse.from(users.map(userMapper::toDetailsResponse));
    }

    @Override
    public UserDetailsResponse findById(Long id) {
        return lwUserRepository.findWithCompanyAndLocationById(id)
                .map(userMapper::toDetailsResponse)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private LwUser createUser(UserCreateRequest request) {
        var email = EmailNormalizer.normalize(request.email());
        var nif = blankToNull(request.nif());

        requireLocationInCompany(request.companyId(), request.companyLocationId());
        requireEmailAndNifFree(email, nif, null);

        return saveUser(LwUser.builder()
                .name(request.name().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .nif(nif)
                .contact(blankToNull(request.contact()))
                .role(request.role())
                .active(true)
                .company(companyRepository.getReferenceById(request.companyId()))
                .companyLocation(locationRepository.getReferenceById(request.companyLocationId()))
                .build());
    }

    private void requireLocationInCompany(Long companyId, Long locationId) {
        if (!companyRepository.existsById(companyId)) {
            throw new CompanyNotFoundException(companyId);
        }

        if (!locationRepository.existsByIdAndCompanyId(locationId, companyId)) {
            throw new LocationCompanyMismatchException();
        }
    }

    private void requireEmailAndNifFree(String email, String nif, Long ownUserId) {
        var emailTaken = ownUserId == null
                ? lwUserRepository.existsByEmail(email)
                : lwUserRepository.existsByEmailAndIdNot(email, ownUserId);
        if (emailTaken) {
            throw new EmailTakenException();
        }

        if (nif == null) {
            return;
        }

        var nifTaken = ownUserId == null
                ? lwUserRepository.existsByNif(nif)
                : lwUserRepository.existsByNifAndIdNot(nif, ownUserId);
        if (nifTaken) {
            throw new NifTakenException();
        }
    }

    private void requireAnotherActiveAdmin() {
        if (lwUserRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new LastAdminException();
        }
    }

    private static boolean isSelf(AuthenticatedUser actor, LwUser user) {
        return user.getId().equals(actor.id());
    }

    private static boolean changesAccess(LwUser user, UserUpdateRequest request) {
        return user.getRole() != request.role()
                || user.isActive() != request.isActive()
                || !user.getCompany().getId().equals(request.companyId())
                || !user.getCompanyLocation().getId().equals(request.companyLocationId());
    }

    private static boolean isActiveAdmin(LwUser user) {
        return user.getRole() == Role.ADMIN && user.isActive();
    }

    // A concurrent request can pass the exists checks; the unique constraints still reject it
    private LwUser saveUser(LwUser user) {
        try {
            return lwUserRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw duplicateUserException(ex);
        }
    }

    private static RuntimeException duplicateUserException(DataIntegrityViolationException ex) {
        return switch (ConstraintViolations.nameOf(ex)) {
            case UserConstants.EMAIL_UNIQUE_CONSTRAINT -> new EmailTakenException();
            case UserConstants.NIF_UNIQUE_CONSTRAINT -> new NifTakenException();
            case null, default -> ex;
        };
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void logExistingUser(LwUser user) {
        if (user.getRole() == Role.ADMIN) {
            log.info("Admin user {} already exists; left unchanged", user.getId());
        } else {
            log.warn("Seed admin email belongs to non-admin user {}; left unchanged", user.getId());
        }
    }
}
