package com.ibrahim.inventory.security.demo;

import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class DemoReadOnlyFilterDemoSessionTest {

    @Test
    void shouldSkipExactPublicDemoSessionPost() {
        DemoReadOnlyFilter filter =
                mock(
                        DemoReadOnlyFilter.class,
                        Answers.CALLS_REAL_METHODS
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/api/public/demo/session"
                );

        assertTrue(
                filter.shouldNotFilter(
                        request
                )
        );
    }

    @Test
    void shouldSupportApplicationContextPath() {
        DemoReadOnlyFilter filter =
                mock(
                        DemoReadOnlyFilter.class,
                        Answers.CALLS_REAL_METHODS
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setMethod("POST");
        request.setContextPath(
                "/inventoryflow"
        );
        request.setRequestURI(
                "/inventoryflow/api/public/demo/session"
        );

        assertTrue(
                filter.shouldNotFilter(
                        request
                )
        );
    }

    @Test
    void shouldNotSkipDifferentMutationPath() {
        DemoReadOnlyFilter filter =
                mock(
                        DemoReadOnlyFilter.class,
                        Answers.CALLS_REAL_METHODS
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/api/categories"
                );

        assertFalse(
                filter.shouldNotFilter(
                        request
                )
        );
    }
}