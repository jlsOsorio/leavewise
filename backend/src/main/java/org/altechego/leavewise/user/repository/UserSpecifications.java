package org.altechego.leavewise.user.repository;

import java.util.ArrayList;
import java.util.Locale;

import lombok.experimental.UtilityClass;
import org.altechego.leavewise.common.security.Role;
import org.altechego.leavewise.user.dto.UserFilter;
import org.altechego.leavewise.user.entity.LwUser;
import org.springframework.data.jpa.domain.Specification;

@UtilityClass
public class UserSpecifications {

    private static final char LIKE_ESCAPE = '\\';


    public static Specification<LwUser> matching(UserFilter filter) {
        var specifications = new ArrayList<Specification<LwUser>>();
        if (filter.q() != null) {
            specifications.add(nameOrEmailContains(filter.q()));
        }
        if (filter.companyId() != null) {
            specifications.add(inCompany(filter.companyId()));
        }
        if (filter.role() != null) {
            specifications.add(hasRole(filter.role()));
        }
        if (filter.active() != null) {
            specifications.add(isActive(filter.active()));
        }
        return Specification.allOf(specifications);
    }


    private static Specification<LwUser> nameOrEmailContains(String query) {
        var pattern = "%" + escapeLike(query.toLowerCase(Locale.ROOT)) + "%";
        return (user, _, builder) -> builder.or(
                builder.like(builder.lower(user.get("name")), pattern, LIKE_ESCAPE),
                builder.like(user.get("email"), pattern, LIKE_ESCAPE));
    }

    private static Specification<LwUser> inCompany(Long companyId) {
        return (user, _, builder) -> builder.equal(user.get("company").get("id"), companyId);
    }

    private static Specification<LwUser> hasRole(Role role) {
        return (user, _, builder) -> builder.equal(user.get("role"), role);
    }

    private static Specification<LwUser> isActive(boolean active) {
        return (user, _, builder) -> builder.equal(user.get("active"), active);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
