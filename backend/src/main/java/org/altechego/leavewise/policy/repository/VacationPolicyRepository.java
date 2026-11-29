package org.altechego.leavewise.policy.repository;

import org.altechego.leavewise.policy.entity.VacationPolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VacationPolicyRepository extends JpaRepository<VacationPolicy, Long> {

    Page<VacationPolicy> findByCompanyId(Long companyId, Pageable pageable);

    Page<VacationPolicy> findByCompanyIdAndYear(Long companyId, Short year, Pageable pageable);
}
