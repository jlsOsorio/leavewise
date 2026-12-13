package org.altechego.leavewise.user.repository;

import java.util.Optional;

import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.user.entity.LwUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LwUserRepository extends JpaRepository<LwUser, Long>, JpaSpecificationExecutor<LwUser> {

    Optional<LwUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByNif(String nif);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByNifAndIdNot(String nif, Long id);

    long countByRoleAndActiveTrue(Role role);

    boolean existsByCompanyId(Long companyId);

    boolean existsByCompanyLocationId(Long companyLocationId);

    @EntityGraph(attributePaths = {"company", "companyLocation"})
    Optional<LwUser> findWithCompanyAndLocationById(Long id);

    @Override
    @EntityGraph(attributePaths = {"company", "companyLocation"})
    Page<LwUser> findAll(Specification<LwUser> specification, Pageable pageable);
}
