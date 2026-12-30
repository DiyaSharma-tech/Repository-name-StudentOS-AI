package com.studentos.opportunity;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpportunityUrlValidatorTest {

    @Test
    void acceptsHttpsUrlsOnlyByDefault() {
        OpportunityUrlValidator validator = new OpportunityUrlValidator("https");

        assertEquals("https://careers.example.com/apply",
                validator.requireSafe(" https://careers.example.com/apply "));
        assertNull(validator.validateOrNull(null));
        assertNull(validator.validateOrNull(" "));
    }

    @Test
    void rejectsUnsafeSchemes() {
        OpportunityUrlValidator validator = new OpportunityUrlValidator("https");

        assertThrows(ApiException.class, () -> validator.requireSafe("javascript:alert(1)"));
        assertThrows(ApiException.class, () -> validator.requireSafe("data:text/html,x"));
        assertThrows(ApiException.class, () -> validator.requireSafe("file:///tmp/apply"));
        assertThrows(ApiException.class, () -> validator.requireSafe("http://example.com/apply"));
    }

    @Test
    void rejectsMalformedUrlsMissingHostsCredentialsAndInvalidPorts() {
        OpportunityUrlValidator validator = new OpportunityUrlValidator("https");

        assertThrows(ApiException.class, () -> validator.requireSafe("https:///missing-host"));
        assertThrows(ApiException.class, () -> validator.requireSafe("https://user:pass@example.com/apply"));
        assertThrows(ApiException.class, () -> validator.requireSafe("https://example.com:70000/apply"));
        assertThrows(ApiException.class, () -> validator.requireSafe("https://exa mple.com/apply"));
    }

    @Test
    void trimsAndNormalizesConfiguredSchemes() {
        OpportunityUrlValidator validator = new OpportunityUrlValidator(" HTTPS , http ");

        assertEquals("HTTPS://careers.example.com/apply",
                validator.requireSafe("HTTPS://careers.example.com/apply"));
        assertEquals("http://careers.example.com/apply",
                validator.requireSafe("http://careers.example.com/apply"));
    }
}
