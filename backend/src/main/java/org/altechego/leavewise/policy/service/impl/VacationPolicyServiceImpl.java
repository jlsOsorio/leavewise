package org.altechego.leavewise.policy.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.altechego.leavewise.common.exception.ConstraintViolations;
import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.company.exception.CompanyNotFoundException;
import org.altechego.leavewise.company.repository.CompanyRepository;
import org.altechego.leavewise.policy.constants.VacationPolicyConstants;
import org.altechego.leavewise.policy.dto.VacationPolicyRequest;
import org.altechego.leavewise.policy.dto.VacationPolicyResponse;
import org.altechego.leavewise.policy.entity.VacationPolicy;
import org.altechego.leavewise.policy.exception.DuplicateVacationPolicyException;
import org.altechego.leavewise.policy.exception.VacationPolicyNotFoundException;
import org.altechego.leavewise.policy.mapper.VacationPolicyMapper;
import org.altechego.leavewise.policy.repository.VacationPolicyRepository;
import org.altechego.leavewise.policy.service.VacationPolicyService;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VacationPolicyServiceImpl implements VacationPolicyService {

    private final VacationPolicyRepository policyRepository;
    private final CompanyRepository companyRepository;
    private final VacationPolicyMapper policyMapper;


    @Override
    public PageResponse<VacationPolicyResponse> findByCompany(
            AuthenticatedUser actor,
            Long companyId,
            @Nullable Short year,
            Pageable pageable) {

        if (!canSeeCompany(actor, companyId)) {
            throw new CompanyNotFoundException(companyId);
        }
        requireCompany(companyId);

        var policies = year == null
                ? policyRepository.findByCompanyId(companyId, pageable)
                : policyRepository.findByCompanyIdAndYear(companyId, year, pageable);
        return PageResponse.from(policies.map(policyMapper::toResponse));
    }

    @Override
    public VacationPolicyResponse findById(AuthenticatedUser actor, Long id) {
        var policy = getPolicy(id);
        if (!canSeeCompany(actor, policy.getCompany().getId())) {
            throw new VacationPolicyNotFoundException(id);
        }
        return policyMapper.toResponse(policy);
    }

    @Override
    @Transactional
    public VacationPolicyResponse create(Long companyId, VacationPolicyRequest request) {
        requireCompany(companyId);
        var policy = policyMapper.toEntity(request);
        policy.setCompany(companyRepository.getReferenceById(companyId));

        var created = saveUnique(policy);
        log.info("Created vacation policy {} for company {}", created.getId(), companyId);
        return policyMapper.toResponse(created);
    }

    @Override
    @Transactional
    public VacationPolicyResponse update(Long id, VacationPolicyRequest request) {
        var policy = getPolicy(id);
        policyMapper.update(request, policy);

        var updated = saveUnique(policy);
        log.info("Updated vacation policy {}", id);
        return policyMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        policyRepository.delete(getPolicy(id));
        log.info("Deleted vacation policy {}", id);
    }

    private void requireCompany(Long companyId) {
        if (!companyRepository.existsById(companyId)) {
            throw new CompanyNotFoundException(companyId);
        }
    }

    private VacationPolicy getPolicy(Long id) {
        return policyRepository.findById(id).orElseThrow(() -> new VacationPolicyNotFoundException(id));
    }

    private VacationPolicy saveUnique(VacationPolicy policy) {
        try {
            return policyRepository.saveAndFlush(policy);
        } catch (DataIntegrityViolationException ex) {
            if (VacationPolicyConstants.UNIQUE_CONSTRAINT.equals(ConstraintViolations.nameOf(ex))) {
                throw new DuplicateVacationPolicyException();
            }
            throw ex;
        }
    }

    private static boolean canSeeCompany(AuthenticatedUser actor, Long companyId) {
        return actor.role() == Role.ADMIN || companyId.equals(actor.companyId());
    }
}
