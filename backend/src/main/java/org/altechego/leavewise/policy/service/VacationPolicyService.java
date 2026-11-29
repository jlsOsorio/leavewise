package org.altechego.leavewise.policy.service;

import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.policy.dto.VacationPolicyRequest;
import org.altechego.leavewise.policy.dto.VacationPolicyResponse;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;

public interface VacationPolicyService {

    PageResponse<VacationPolicyResponse> findByCompany(
            AuthenticatedUser actor,
            Long companyId,
            @Nullable Short year,
            Pageable pageable);

    VacationPolicyResponse findById(AuthenticatedUser actor, Long id);

    VacationPolicyResponse create(Long companyId, VacationPolicyRequest request);

    VacationPolicyResponse update(Long id, VacationPolicyRequest request);

    void delete(Long id);
}
