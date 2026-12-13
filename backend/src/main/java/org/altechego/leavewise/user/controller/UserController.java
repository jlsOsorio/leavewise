package org.altechego.leavewise.user.controller;

import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.common.web.ApiMediaType;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.common.web.SortRestriction;
import org.altechego.leavewise.user.constants.UserConstants;
import org.altechego.leavewise.user.dto.UserDetailsResponse;
import org.altechego.leavewise.user.dto.UserFilter;
import org.altechego.leavewise.user.service.UserService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.SortDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(UserConstants.BASE_PATH)
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;


    @GetMapping(version = "1", produces = ApiMediaType.JSON)
    public ResponseEntity<PageResponse<UserDetailsResponse>> findAll(
            @RequestParam(required = false) @Size(max = UserConstants.EMAIL_MAX_LENGTH) String q,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active,
            @SortDefault(UserConstants.DEFAULT_SORT) Pageable pageable) {

        SortRestriction.requireAllowed(pageable, UserConstants.SORTABLE_FIELDS);
        return ResponseEntity.ok(userService.findAll(new UserFilter(q, companyId, role, active), pageable));
    }

    @GetMapping(path = "/{id}", version = "1", produces = ApiMediaType.JSON)
    public ResponseEntity<UserDetailsResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.findById(id));
    }
}
