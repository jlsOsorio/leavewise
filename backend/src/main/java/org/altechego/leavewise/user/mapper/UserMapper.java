package org.altechego.leavewise.user.mapper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.altechego.leavewise.user.dto.MeResponse;
import org.altechego.leavewise.user.dto.UserDetailsResponse;
import org.altechego.leavewise.user.dto.UserResponse;
import org.altechego.leavewise.user.entity.LwUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "companyId", source = "company.id")
    @Mapping(target = "companyLocationId", source = "companyLocation.id")
    UserResponse toResponse(LwUser user);

    MeResponse toMeResponse(LwUser user);

    @Mapping(target = "isActive", source = "active")
    UserDetailsResponse toDetailsResponse(LwUser user);

    default Instant toInstant(LocalDateTime utcTimestamp) {
        return utcTimestamp == null ? null : utcTimestamp.toInstant(ZoneOffset.UTC);
    }
}
