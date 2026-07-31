package com.ibrahim.inventory.user;

import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.service.CurrentShopService;
import com.ibrahim.inventory.user.dto.ChangePasswordRequest;
import com.ibrahim.inventory.user.dto.ChangePasswordResponse;
import com.ibrahim.inventory.user.dto.CurrentShopVerificationResponse;
import com.ibrahim.inventory.user.dto.CurrentUserResponse;
import com.ibrahim.inventory.user.dto.ShopSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AppUserRepository
            appUserRepository;

    private final UserService
            userService;

    private final CurrentShopService
            currentShopService;

    public UserController(
            AppUserRepository appUserRepository,
            UserService userService,
            CurrentShopService currentShopService
    ) {
        this.appUserRepository =
                appUserRepository;

        this.userService =
                userService;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns the currently authenticated user's account
     * information.
     *
     * This existing endpoint also supports PLATFORM_ADMIN,
     * whose Shop response may be null.
     */
    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse>
    getCurrentUser(
            Authentication authentication
    ) {
        String email =
                authentication
                        .getName()
                        .trim()
                        .toLowerCase();

        AppUser user =
                appUserRepository
                        .findWithShopByEmail(
                                email
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "User not found"
                                )
                        );

        ShopSummaryResponse shopResponse =
                createShopSummary(
                        user.getShop()
                );

        CurrentUserResponse response =
                new CurrentUserResponse(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole().name(),
                        user.getStatus().name(),
                        shopResponse
                );

        return ResponseEntity.ok(
                response
        );
    }

    /**
     * Verifies the authoritative tenant context resolved
     * from the authenticated database user.
     *
     * This endpoint:
     * - accepts no Shop ID
     * - accepts no user ID
     * - accepts no email parameter
     * - accepts no tenant-selection request body
     *
     * CurrentShopService resolves the Shop from the
     * authenticated principal and persisted AppUser.
     */
    @GetMapping("/current-shop")
    public ResponseEntity<CurrentShopVerificationResponse>
    getCurrentShop() {

        CurrentShopService.CurrentShopContext context =
                currentShopService
                        .requireCurrentContext();

        AppUser currentUser =
                context.user();

        Shop currentShop =
                context.shop();

        CurrentShopVerificationResponse response =
                new CurrentShopVerificationResponse(
                        currentUser.getId(),
                        currentUser.getName(),
                        currentUser.getEmail(),
                        currentUser.getRole(),
                        currentUser.getStatus(),
                        currentUser.isDemo(),
                        currentShop.getId(),
                        currentShop.getName(),
                        currentShop.getStatus(),
                        currentShop.isDemo(),
                        currentShop.getDemoCode()
                );

        return ResponseEntity.ok(
                response
        );
    }

    @PostMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse>
    changePassword(
            Authentication authentication,
            @Valid
            @RequestBody
            ChangePasswordRequest request
    ) {
        String email =
                authentication.getName();

        ChangePasswordResponse response =
                userService.changePassword(
                        email,
                        request
                );

        return ResponseEntity.ok(
                response
        );
    }

    private ShopSummaryResponse createShopSummary(
            Shop shop
    ) {
        if (shop == null) {
            return null;
        }

        return new ShopSummaryResponse(
                shop.getId(),
                shop.getName(),
                shop.getStatus().name()
        );
    }
}