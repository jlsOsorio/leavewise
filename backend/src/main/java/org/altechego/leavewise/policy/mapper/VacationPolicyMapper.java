package org.altechego.leavewise.policy.mapper;

import org.altechego.leavewise.policy.dto.VacationPolicyRequest;
import org.altechego.leavewise.policy.dto.VacationPolicyResponse;
import org.altechego.leavewise.policy.entity.VacationPolicy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface VacationPolicyMapper {

    @Mapping(target = "companyId", source = "company.id")
    VacationPolicyResponse toResponse(VacationPolicy policy);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "company", ignore = true)
    VacationPolicy toEntity(VacationPolicyRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "company", ignore = true)
    void update(VacationPolicyRequest request, @MappingTarget VacationPolicy policy);
}
