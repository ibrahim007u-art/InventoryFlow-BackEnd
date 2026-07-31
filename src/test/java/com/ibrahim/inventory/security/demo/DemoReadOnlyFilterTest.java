package com.ibrahim.inventory.security.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoReadOnlyFilterTest {

    private static final String USER_EMAIL =
            "demo.admin@example.com";

    private static final String READ_ONLY_MESSAGE =
            "Public demo access is read-only. Changes are not allowed.";

    @Mock
    private AppUserRepository
            appUserRepository;

    @Mock
    private FilterChain
            filterChain;

    private DemoReadOnlyFilter
            filter;

    private ObjectMapper
            objectMapper;

    @BeforeEach
    void setUp() {
        filter =
                new DemoReadOnlyFilter(
                        appUserRepository
                );

        objectMapper =
                new ObjectMapper()
                        .registerModule(
                                new JavaTimeModule()
                        )
                        .disable(
                                SerializationFeature
                                        .WRITE_DATES_AS_TIMESTAMPS
                        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder
                .clearContext();
    }

    @Test
    void demoUserGetRequestPassesWithoutRepositoryLookup()
            throws Exception {

        authenticate(
                USER_EMAIL
        );

        MockHttpServletRequest request =
                request(
                        "GET",
                        "/api/products"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain).doFilter(
                request,
                response
        );

        verifyNoInteractions(
                appUserRepository
        );
    }

    @Test
    void demoUserHeadRequestPassesWithoutRepositoryLookup()
            throws Exception {

        authenticate(
                USER_EMAIL
        );

        MockHttpServletRequest request =
                request(
                        "HEAD",
                        "/api/products"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain).doFilter(
                request,
                response
        );

        verifyNoInteractions(
                appUserRepository
        );
    }

    @Test
    void optionsRequestPassesWithoutRepositoryLookup()
            throws Exception {

        MockHttpServletRequest request =
                request(
                        "OPTIONS",
                        "/api/products"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain).doFilter(
                request,
                response
        );

        verifyNoInteractions(
                appUserRepository
        );
    }

    @Test
    void anonymousMutationContinuesToNormalSecurityRules()
            throws Exception {

        MockHttpServletRequest request =
                request(
                        "POST",
                        "/api/public/owner-onboarding/requests"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain).doFilter(
                request,
                response
        );

        verifyNoInteractions(
                appUserRepository
        );
    }

    @Test
    void normalCustomerMutationPassesThrough()
            throws Exception {

        authenticate(
                USER_EMAIL
        );

        AppUser normalUser =
                user(
                        false,
                        false
                );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(
                        normalUser
                )
        );

        MockHttpServletRequest request =
                request(
                        "POST",
                        "/api/categories"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain).doFilter(
                request,
                response
        );

        assertEquals(
                200,
                response.getStatus()
        );
    }

    @Test
    void demoUserMutationIsBlocked()
            throws Exception {

        authenticate(
                USER_EMAIL
        );

        AppUser demoUser =
                user(
                        true,
                        false
                );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(
                        demoUser
                )
        );

        MockHttpServletRequest request =
                request(
                        "POST",
                        "/api/categories"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(
                filterChain,
                never()
        ).doFilter(
                any(),
                any()
        );

        assertReadOnlyResponse(
                response,
                "/api/categories"
        );
    }

    @Test
    void demoShopMutationIsBlockedEvenWhenUserFlagIsFalse()
            throws Exception {

        authenticate(
                USER_EMAIL
        );

        AppUser demoShopUser =
                user(
                        false,
                        true
                );

        when(
                appUserRepository
                        .findWithShopByEmail(
                                USER_EMAIL
                        )
        ).thenReturn(
                Optional.of(
                        demoShopUser
                )
        );

        MockHttpServletRequest request =
                request(
                        "DELETE",
                        "/api/products/100"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(
                filterChain,
                never()
        ).doFilter(
                any(),
                any()
        );

        assertReadOnlyResponse(
                response,
                "/api/products/100"
        );
    }

    @Test
    void demoUserLogoutIsAllowed()
            throws Exception {

        authenticate(
                USER_EMAIL
        );

        MockHttpServletRequest request =
                request(
                        "POST",
                        "/api/auth/logout"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain).doFilter(
                request,
                response
        );

        verifyNoInteractions(
                appUserRepository
        );
    }

    private MockHttpServletRequest request(
            String method,
            String path
    ) {
        return new MockHttpServletRequest(
                method,
                path
        );
    }

    private void authenticate(
            String email
    ) {
        UsernamePasswordAuthenticationToken
                authentication =
                new UsernamePasswordAuthenticationToken(
                        email,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_ADMIN"
                                )
                        )
                );

        SecurityContextHolder
                .getContext()
                .setAuthentication(
                        authentication
                );
    }

    private AppUser user(
            boolean userDemo,
            boolean shopDemo
    ) {
        Shop shop =
                new Shop();

        shop.setDemo(
                shopDemo
        );

        AppUser user =
                new AppUser();

        user.setEmail(
                USER_EMAIL
        );

        user.setDemo(
                userDemo
        );

        user.setShop(
                shop
        );

        return user;
    }

    private void assertReadOnlyResponse(
            MockHttpServletResponse response,
            String expectedPath
    ) throws Exception {

        assertEquals(
                403,
                response.getStatus()
        );

        assertTrue(
                response
                        .getContentType()
                        .startsWith(
                                MediaType
                                        .APPLICATION_JSON_VALUE
                        )
        );

        JsonNode body =
                objectMapper.readTree(
                        response.getContentAsString()
                );

        assertEquals(
                403,
                body.path(
                        "status"
                ).asInt()
        );

        assertEquals(
                "Forbidden",
                body.path(
                        "error"
                ).asText()
        );

        assertEquals(
                READ_ONLY_MESSAGE,
                body.path(
                        "message"
                ).asText()
        );

        assertEquals(
                expectedPath,
                body.path(
                        "path"
                ).asText()
        );
    }
}