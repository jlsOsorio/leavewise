package org.altechego.leavewise.policy.constants;

import java.util.Set;

import lombok.experimental.UtilityClass;

@UtilityClass
public class VacationPolicyConstants {

    public static final int MIN_YEAR = 2021;

    public static final String UNIQUE_CONSTRAINT = "uk_vacation_policy_company_year";

    public static final String BASE_PATH = "/api/vacation-policies";
    public static final String COMPANY_POLICIES_PATH = "/api/companies/{companyId}/vacation-policies";
    public static final String DEFAULT_SORT = "year";
    public static final Set<String> SORTABLE_FIELDS = Set.of(DEFAULT_SORT);
}
