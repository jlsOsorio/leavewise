package org.altechego.leavewise.policy.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.web.ApiMediaType;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.common.web.SortRestriction;
import org.altechego.leavewise.policy.constants.VacationPolicyConstants;
import org.altechego.leavewise.policy.dto.VacationPolicyRequest;
import org.altechego.leavewise.policy.dto.VacationPolicyResponse;
import org.altechego.leavewise.policy.service.VacationPolicyService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
public class VacationPolicyController {

    private final VacationPolicyService policyService;


    @GetMapping(path = VacationPolicyConstants.COMPANY_POLICIES_PATH, version = "1", produces = ApiMediaType.JSON)
    public ResponseEntity<PageResponse<VacationPolicyResponse>> findByCompany(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable Long companyId,
            @RequestParam(required = false) @Min(VacationPolicyConstants.MIN_YEAR) Short year,
            @SortDefault(sort = VacationPolicyConstants.DEFAULT_SORT, direction = Sort.Direction.DESC)
            Pageable pageable) {

        SortRestriction.requireAllowed(pageable, VacationPolicyConstants.SORTABLE_FIELDS);
        return ResponseEntity.ok(policyService.findByCompany(actor, companyId, year, pageable));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            path = VacationPolicyConstants.COMPANY_POLICIES_PATH,
            version = "1",
            consumes = ApiMediaType.JSON,
            produces = ApiMediaType.JSON)
    public ResponseEntity<VacationPolicyResponse> create(
            @PathVariable Long companyId,
            @Valid @RequestBody VacationPolicyRequest request) {

        var created = policyService.create(companyId, request);
        var location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(VacationPolicyConstants.BASE_PATH + "/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping(path = VacationPolicyConstants.BASE_PATH + "/{id}", version = "1", produces = ApiMediaType.JSON)
    public ResponseEntity<VacationPolicyResponse> findById(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable Long id) {

        return ResponseEntity.ok(policyService.findById(actor, id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(
            path = VacationPolicyConstants.BASE_PATH + "/{id}",
            version = "1",
            consumes = ApiMediaType.JSON,
            produces = ApiMediaType.JSON)
    public ResponseEntity<VacationPolicyResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody VacationPolicyRequest request) {

        return ResponseEntity.ok(policyService.update(id, request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping(path = VacationPolicyConstants.BASE_PATH + "/{id}", version = "1")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        policyService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
