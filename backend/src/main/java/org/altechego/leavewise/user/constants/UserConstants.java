package org.altechego.leavewise.user.constants;

import java.util.Set;

import lombok.experimental.UtilityClass;

@UtilityClass
public class UserConstants {

    public static final int NAME_MAX_LENGTH = 200;
    public static final int NIF_LENGTH = 9;
    public static final int EMAIL_MAX_LENGTH = 320;
    public static final int ROLE_MAX_LENGTH = 30;
    public static final int CONTACT_MAX_LENGTH = 50;
    public static final String EMAIL_UNIQUE_CONSTRAINT = "uk_lw_user_email";
    public static final String NIF_UNIQUE_CONSTRAINT = "uk_lw_user_nif";

    public static final String ME_PATH = "/api/me";
    public static final String BASE_PATH = "/api/users";
    public static final String DEFAULT_SORT = "name";
    public static final Set<String> SORTABLE_FIELDS = Set.of(DEFAULT_SORT, "email", "createdAt");
}
