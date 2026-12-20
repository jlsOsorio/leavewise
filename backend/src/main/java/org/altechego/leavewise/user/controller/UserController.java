package org.altechego.leavewise.user.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.altechego.leavewise.common.security.AuthenticatedUser;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.common.web.ApiMediaType;
import org.altechego.leavewise.common.web.PageResponse;
import org.altechego.leavewise.common.web.SortRestriction;
import org.altechego.leavewise.user.constants.UserConstants;
import org.altechego.leavewise.user.dto.PasswordResetRequest;
import org.altechego.leavewise.user.dto.UserCreateRequest;
import org.altechego.leavewise.user.dto.UserDetailsResponse;
import org.altechego.leavewise.user.dto.UserFilter;
import org.altechego.leavewise.user.dto.UserUpdateRequest;
import org.altechego.leavewise.user.service.UserService;
import org.springframework.data.domain.Pageable;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

    @PostMapping(version = "1", consumes = ApiMediaType.JSON, produces = ApiMediaType.JSON)
    public ResponseEntity<UserDetailsResponse> create(@Valid @RequestBody UserCreateRequest request) {
        var created = userService.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(UserConstants.BASE_PATH + "/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping(path = "/{id}", version = "1", consumes = ApiMediaType.JSON, produces = ApiMediaType.JSON)
    public ResponseEntity<UserDetailsResponse> update(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest request) {

        return ResponseEntity.ok(userService.update(actor, id, request));
    }

    @PutMapping(path = "/{id}/password", version = "1", consumes = ApiMediaType.JSON)
    public ResponseEntity<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordResetRequest request) {
        userService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(path = "/{id}", version = "1")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable Long id) {
        userService.delete(actor, id);
        return ResponseEntity.noContent().build();
    }
}
