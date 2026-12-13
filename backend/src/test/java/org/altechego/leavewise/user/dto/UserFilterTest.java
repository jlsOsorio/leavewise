package org.altechego.leavewise.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserFilterTest {

    @Test
    void constructor_paddedQuery_shouldTrimIt() {
        assertThat(new UserFilter("  ana ", null, null, null).q()).isEqualTo("ana");
    }

    @Test
    void constructor_blankQuery_shouldDropIt() {
        assertThat(new UserFilter("   ", null, null, null).q()).isNull();
    }
}
