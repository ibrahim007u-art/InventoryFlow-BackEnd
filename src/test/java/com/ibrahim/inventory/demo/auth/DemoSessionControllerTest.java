package com.ibrahim.inventory.demo.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DemoSessionControllerTest {

    @Test
    void shouldReturnNoStoreResponseWithoutCookie() {
        DemoSessionService service =
                mock(DemoSessionService.class);

        DemoSessionController controller =
                new DemoSessionController(
                        service
                );

        DemoSessionRequest request =
                new DemoSessionRequest(
                        "NOVA_RETAIL",
                        "ADMIN"
                );

        Instant issuedAt =
                Instant.parse(
                        "2026-07-29T10:00:00Z"
                );

        DemoSessionResponse body =
                new DemoSessionResponse(
                        "safe-test-token",
                        "Bearer",
                        "DEMO",
                        2_700_000L,
                        issuedAt,
                        issuedAt.plusSeconds(2700),
                        45L,
                        "Nova Demo Admin",
                        "nova.admin@demo.inventoryflow.invalid",
                        "ADMIN",
                        9L,
                        "Nova Retail Mart",
                        "NOVA_RETAIL",
                        true,
                        true,
                        false
                );

        when(
                service.createSession(request)
        ).thenReturn(body);

        ResponseEntity<DemoSessionResponse>
                response =
                controller.createSession(
                        request
                );

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertEquals(
                body,
                response.getBody()
        );

        String cacheControl =
                response.getHeaders()
                        .getFirst(
                                HttpHeaders
                                        .CACHE_CONTROL
                        );

        assertTrue(
                cacheControl != null
                        && cacheControl
                        .contains(
                                "no-store"
                        )
        );

        assertEquals(
                "no-cache",
                response.getHeaders()
                        .getFirst(
                                HttpHeaders.PRAGMA
                        )
        );

        assertNull(
                response.getHeaders()
                        .getFirst(
                                HttpHeaders.SET_COOKIE
                        )
        );
    }
}