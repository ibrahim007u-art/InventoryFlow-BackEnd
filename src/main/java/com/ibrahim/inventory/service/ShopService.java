package com.ibrahim.inventory.service;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.dto.ShopLifecycleResponse;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.ShopLifecycleException;
import com.ibrahim.inventory.onboarding.owner.OwnerInvitation;
import com.ibrahim.inventory.onboarding.owner.OwnerInvitationRepository;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.security.service.SecurityRevocationService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShopService {

    private final ShopRepository shopRepository;

    private final AppUserRepository appUserRepository;

    private final OwnerInvitationRepository
            ownerInvitationRepository;

    private final SecurityRevocationService
            securityRevocationService;

    public ShopService(
            ShopRepository shopRepository,
            AppUserRepository appUserRepository,
            OwnerInvitationRepository ownerInvitationRepository,
            SecurityRevocationService securityRevocationService
    ) {
        this.shopRepository =
                shopRepository;

        this.appUserRepository =
                appUserRepository;

        this.ownerInvitationRepository =
                ownerInvitationRepository;

        this.securityRevocationService =
                securityRevocationService;
    }

    @Transactional(readOnly = true)
    public List<Shop> getAllShops() {
        return shopRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Shop getShopById(
            Long id
    ) {
        return findShopById(id);
    }

    /**
     * Starts the manual trial for a newly onboarded Shop.
     *
     * Required state:
     * - Shop is PENDING_ACTIVATION
     * - OWNER invitation is ACCEPTED
     * - OWNER account is PENDING_ACTIVATION
     *
     * Result:
     * - Shop becomes TRIAL
     * - OWNER becomes ACTIVE
     */
    @Transactional
    public ShopLifecycleResponse startTrial(
            Long shopId
    ) {
        Shop shop =
                findShopById(shopId);

        if (shop.getStatus()
                != ShopStatus.PENDING_ACTIVATION) {

            throw ShopLifecycleException.conflict(
                    "Only a Shop waiting for activation can start a trial"
            );
        }

        OwnerInvitation invitation =
                findAcceptedOwnerInvitation(
                        shop
                );

        AppUser owner =
                validatePendingOwner(
                        invitation,
                        shop
                );

        ShopStatus previousStatus =
                shop.getStatus();

        owner.setStatus(
                UserStatus.ACTIVE
        );

        owner.setFailedLoginAttempts(0);
        owner.setLockedUntil(null);

        shop.setStatus(
                ShopStatus.TRIAL
        );

        appUserRepository.save(owner);
        shopRepository.save(shop);

        return buildResponse(
                shop,
                previousStatus,
                owner,
                "START_TRIAL",
                "Shop trial started and OWNER account activated successfully."
        );
    }

    /**
     * Activates a Shop directly or converts
     * an existing trial to ACTIVE.
     *
     * Supported transitions:
     * - PENDING_ACTIVATION -> ACTIVE
     * - TRIAL -> ACTIVE
     * - ACTIVE -> ACTIVE, idempotent
     */
    @Transactional
    public ShopLifecycleResponse activateShop(
            Long shopId
    ) {
        Shop shop =
                findShopById(shopId);

        ShopStatus previousStatus =
                shop.getStatus();

        if (previousStatus
                == ShopStatus.CLOSED) {

            throw ShopLifecycleException.conflict(
                    "Closed Shop cannot be activated"
            );
        }

        if (previousStatus
                == ShopStatus.SUSPENDED) {

            throw ShopLifecycleException.conflict(
                    "Suspended Shop must be reactivated through the reactivate operation"
            );
        }

        AppUser owner;

        if (previousStatus
                == ShopStatus.PENDING_ACTIVATION) {

            OwnerInvitation invitation =
                    findAcceptedOwnerInvitation(
                            shop
                    );

            owner =
                    validatePendingOwner(
                            invitation,
                            shop
                    );

            owner.setStatus(
                    UserStatus.ACTIVE
            );

            owner.setFailedLoginAttempts(0);
            owner.setLockedUntil(null);

            appUserRepository.save(owner);

        } else {
            owner =
                    findOwnerForShop(
                            shop
                    );

            validateActiveOwner(owner);
        }

        if (previousStatus
                != ShopStatus.ACTIVE) {

            shop.setStatus(
                    ShopStatus.ACTIVE
            );

            shopRepository.save(shop);
        }

        return buildResponse(
                shop,
                previousStatus,
                owner,
                "ACTIVATE",
                previousStatus
                        == ShopStatus.ACTIVE
                        ? "Shop is already active."
                        : "Shop and OWNER access activated successfully."
        );
    }

    /**
     * Temporarily suspends an active or trial Shop.
     *
     * All Shop users lose access immediately because:
     * - every user token version is incremented
     * - every refresh session is revoked
     * - authentication blocks SUSPENDED Shops
     */
    @Transactional
    public ShopLifecycleResponse suspendShop(
            Long shopId
    ) {
        Shop shop =
                findShopById(shopId);

        ShopStatus previousStatus =
                shop.getStatus();

        if (previousStatus
                == ShopStatus.SUSPENDED) {

            AppUser owner =
                    findOwnerForShop(shop);

            return buildResponse(
                    shop,
                    previousStatus,
                    owner,
                    "SUSPEND",
                    "Shop is already suspended."
            );
        }

        if (previousStatus
                != ShopStatus.TRIAL
                && previousStatus
                != ShopStatus.ACTIVE) {

            throw ShopLifecycleException.conflict(
                    "Only a trial or active Shop can be suspended"
            );
        }

        AppUser owner =
                findOwnerForShop(shop);

        securityRevocationService
                .revokeShopAccess(
                        shop,
                        ShopStatus.SUSPENDED
                );

        shopRepository.save(shop);

        return buildResponse(
                shop,
                previousStatus,
                owner,
                "SUSPEND",
                "Shop suspended and all Shop sessions revoked successfully."
        );
    }

    /**
     * Reactivates a suspended Shop.
     *
     * Existing sessions remain revoked.
     * Users must log in again.
     */
    @Transactional
    public ShopLifecycleResponse reactivateSuspendedShop(
            Long shopId
    ) {
        Shop shop =
                findShopById(shopId);

        ShopStatus previousStatus =
                shop.getStatus();

        if (previousStatus
                != ShopStatus.SUSPENDED) {

            throw ShopLifecycleException.conflict(
                    "Only a suspended Shop can be reactivated"
            );
        }

        AppUser owner =
                findOwnerForShop(shop);

        shop.setStatus(
                ShopStatus.ACTIVE
        );

        shopRepository.save(shop);

        return buildResponse(
                shop,
                previousStatus,
                owner,
                "REACTIVATE",
                "Shop reactivated successfully. Active users may log in again."
        );
    }

    /**
     * Permanently closes a Shop.
     *
     * CLOSED is terminal in the current lifecycle.
     */
    @Transactional
    public ShopLifecycleResponse closeShop(
            Long shopId
    ) {
        Shop shop =
                findShopById(shopId);

        ShopStatus previousStatus =
                shop.getStatus();

        AppUser owner =
                findOwnerForShop(shop);

        if (previousStatus
                == ShopStatus.CLOSED) {

            return buildResponse(
                    shop,
                    previousStatus,
                    owner,
                    "CLOSE",
                    "Shop is already closed."
            );
        }

        securityRevocationService
                .revokeShopAccess(
                        shop,
                        ShopStatus.CLOSED
                );

        shopRepository.save(shop);

        return buildResponse(
                shop,
                previousStatus,
                owner,
                "CLOSE",
                "Shop closed and all Shop sessions revoked successfully."
        );
    }

    private Shop findShopById(
            Long shopId
    ) {
        if (shopId == null) {
            throw ShopLifecycleException.badRequest(
                    "Shop ID is required"
            );
        }

        return shopRepository.findById(
                        shopId
                )
                .orElseThrow(() ->
                        ShopLifecycleException.notFound(
                                "Shop not found"
                        )
                );
    }

    private OwnerInvitation
    findAcceptedOwnerInvitation(
            Shop shop
    ) {
        return ownerInvitationRepository
                .findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                        shop.getId(),
                        OwnerInvitationStatus.ACCEPTED
                )
                .orElseThrow(() ->
                        ShopLifecycleException.conflict(
                                "OWNER must accept the invitation before the Shop can be activated"
                        )
                );
    }

    private AppUser validatePendingOwner(
            OwnerInvitation invitation,
            Shop shop
    ) {
        AppUser owner =
                invitation.getOwnerUser();

        if (owner == null) {
            throw ShopLifecycleException.conflict(
                    "Accepted invitation does not contain an OWNER account"
            );
        }

        validateOwnerRelationship(
                owner,
                shop
        );

        if (owner.getStatus()
                != UserStatus.PENDING_ACTIVATION) {

            throw ShopLifecycleException.conflict(
                    "OWNER account is not waiting for activation"
            );
        }

        return owner;
    }

    private AppUser findOwnerForShop(
            Shop shop
    ) {
        return appUserRepository
                .findAllByShop_Id(
                        shop.getId()
                )
                .stream()
                .filter(user ->
                        user.getRole()
                                == Role.OWNER
                )
                .findFirst()
                .orElseThrow(() ->
                        ShopLifecycleException.conflict(
                                "Shop does not have an OWNER account"
                        )
                );
    }

    private void validateOwnerRelationship(
            AppUser owner,
            Shop shop
    ) {
        if (owner.getRole()
                != Role.OWNER) {

            throw ShopLifecycleException.conflict(
                    "Invitation account is not an OWNER"
            );
        }

        if (owner.getShop() == null
                || owner.getShop().getId() == null
                || !owner.getShop().getId()
                .equals(shop.getId())) {

            throw ShopLifecycleException.conflict(
                    "OWNER account does not belong to the selected Shop"
            );
        }
    }

    private void validateActiveOwner(
            AppUser owner
    ) {
        if (owner.getStatus()
                != UserStatus.ACTIVE) {

            throw ShopLifecycleException.conflict(
                    "Shop OWNER account must be active"
            );
        }
    }

    private ShopLifecycleResponse buildResponse(
            Shop shop,
            ShopStatus previousStatus,
            AppUser owner,
            String action,
            String message
    ) {
        return new ShopLifecycleResponse(
                shop.getId(),
                shop.getName(),
                previousStatus,
                shop.getStatus(),
                owner == null
                        ? null
                        : owner.getId(),
                owner == null
                        ? null
                        : owner.getName(),
                owner == null
                        ? null
                        : owner.getEmail(),
                owner == null
                        ? null
                        : owner.getStatus(),
                action,
                message
        );
    }
}