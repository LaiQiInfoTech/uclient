package dev.w0fv1.uclient.value;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserverTokenAudienceTest {
    @Test
    void platformAudienceDoesNotDependOnAnyWebsite() {
        assertEquals("userver:platform", UserverTokenAudience.platform());
        assertNotEquals(UserverTokenAudience.platform(), UserverTokenAudience.website("site"));
    }

    @Test
    void websiteAudienceRejectsBlankIdentifier() {
        assertThrows(IllegalArgumentException.class, () -> UserverTokenAudience.website(" "));
    }
}
