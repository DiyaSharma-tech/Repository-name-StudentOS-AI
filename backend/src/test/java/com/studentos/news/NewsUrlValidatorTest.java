package com.studentos.news;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NewsUrlValidatorTest {

    private final NewsUrlValidator validator = new NewsUrlValidator();

    @Test
    void acceptsHttpAndHttpsUrls() {
        assertEquals("https://news.example.com/article?id=1",
                validator.requireSafe("https://news.example.com/article?id=1"));
        assertEquals("http://news.example.com/article",
                validator.requireSafe("http://news.example.com/article"));
    }

    @Test
    void returnsNullForMissingOptionalUrl() {
        assertNull(validator.requireSafe(null));
        assertNull(validator.requireSafe("  "));
    }

    @Test
    void rejectsNonHttpSchemesAndMissingHosts() {
        assertThrows(ApiException.class, () -> validator.requireSafe("javascript:alert(1)"));
        assertThrows(ApiException.class, () -> validator.requireSafe("https:///missing-host"));
    }

    @Test
    void rejectsEmbeddedCredentialsAndOutOfRangePorts() {
        assertThrows(ApiException.class, () -> validator.requireSafe("https://user:pass@news.example.com/article"));
        assertThrows(ApiException.class, () -> validator.requireSafe("https://news.example.com:70000/article"));
    }
}
