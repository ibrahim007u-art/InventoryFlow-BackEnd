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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShopServiceTest {

    private static final Long SHOP_ID = 4L;
    private static final Long OWNER_ID = 25L;

    @Mock
    private ShopRepository shopRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private OwnerInvitationRepository
            ownerInvitationRepository;

    @Mock
    private SecurityRevocationService
            securityRevocationService;

    private ShopService shopService;

    @BeforeEach
    void setUp() {
        shopService = new ShopService(
                shopRepository,
                appUserRepository,
                ownerInvitationRepository,
                securityRevocationService
        );
    }

    @Test
    void getAllShopsShouldReturnRepositoryResults() {
        Shop firstShop =
                createShop(
                        SHOP_ID,
                        "Demo Shop",
                        ShopStatus.ACTIVE
                );

        Shop secondShop =
                createShop(
                        5L,
                        "Second Shop",
                        ShopStatus.TRIAL
                );

        List<Shop> expectedShops =
                List.of(
                        firstShop,
                        secondShop
                );

        when(shopRepository.findAll())
                .thenReturn(expectedShops);

        List<Shop> actualShops =
                shopService.getAllShops();

        assertSame(
                expectedShops,
                actualShops
        );

        verify(shopRepository)
                .findAll();
    }

    @Test
    void getShopByIdShouldReturnExistingShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Demo Shop",
                        ShopStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        Shop result =
                shopService.getShopById(
                        SHOP_ID
                );

        assertSame(
                shop,
                result
        );

        verify(shopRepository)
                .findById(SHOP_ID);
    }

    @Test
    void getShopByIdShouldRejectNullId() {
        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.getShopById(
                                        null
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Shop ID is required"
                        )
        );

        verify(
                shopRepository,
                never()
        ).findById(any());
    }

    @Test
    void getShopByIdShouldRejectUnknownShop() {
        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.empty()
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.getShopById(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Shop not found"
                        )
        );
    }

    @Test
    void startTrialShouldActivateOwnerAndSetShopToTrial() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Trial Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.PENDING_ACTIVATION
                );

        OwnerInvitation invitation =
                createAcceptedInvitation(
                        owner
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(ownerInvitationRepository
                .findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                        SHOP_ID,
                        OwnerInvitationStatus.ACCEPTED
                ))
                .thenReturn(
                        Optional.of(invitation)
                );

        when(appUserRepository.save(owner))
                .thenReturn(owner);

        when(shopRepository.save(shop))
                .thenReturn(shop);

        ShopLifecycleResponse response =
                shopService.startTrial(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.TRIAL,
                shop.getStatus()
        );

        assertEquals(
                UserStatus.ACTIVE,
                owner.getStatus()
        );

        assertEquals(
                0,
                owner.getFailedLoginAttempts()
        );

        assertEquals(
                null,
                owner.getLockedUntil()
        );

        assertEquals(
                ShopStatus.PENDING_ACTIVATION,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.TRIAL,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "START_TRIAL",
                response.getAction()
        );

        verify(appUserRepository)
                .save(owner);

        verify(shopRepository)
                .save(shop);
    }

    @Test
    void startTrialShouldRejectShopThatIsNotPendingActivation() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Active Shop",
                        ShopStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.startTrial(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Only a Shop waiting for activation can start a trial"
                        )
        );

        verify(
                ownerInvitationRepository,
                never()
        ).findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                any(),
                any()
        );
    }

    @Test
    void startTrialShouldRequireAcceptedOwnerInvitation() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Pending Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(ownerInvitationRepository
                .findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                        SHOP_ID,
                        OwnerInvitationStatus.ACCEPTED
                ))
                .thenReturn(
                        Optional.empty()
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.startTrial(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "OWNER must accept the invitation"
                        )
        );
    }

    @Test
    void startTrialShouldRequireInvitationOwnerAccount() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Pending Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        OwnerInvitation invitation =
                new OwnerInvitation();

        invitation.setOwnerUser(null);

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(ownerInvitationRepository
                .findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                        SHOP_ID,
                        OwnerInvitationStatus.ACCEPTED
                ))
                .thenReturn(
                        Optional.of(invitation)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.startTrial(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Accepted invitation does not contain an OWNER account"
                        )
        );
    }

    @Test
    void startTrialShouldRejectOwnerFromAnotherShop() {
        Shop selectedShop =
                createShop(
                        SHOP_ID,
                        "Selected Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        Shop differentShop =
                createShop(
                        99L,
                        "Different Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        AppUser owner =
                createOwner(
                        differentShop,
                        UserStatus.PENDING_ACTIVATION
                );

        OwnerInvitation invitation =
                createAcceptedInvitation(
                        owner
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(selectedShop)
                );

        when(ownerInvitationRepository
                .findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                        SHOP_ID,
                        OwnerInvitationStatus.ACCEPTED
                ))
                .thenReturn(
                        Optional.of(invitation)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.startTrial(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "OWNER account does not belong to the selected Shop"
                        )
        );
    }

    @Test
    void activatePendingShopShouldActivateOwnerAndShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Pending Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.PENDING_ACTIVATION
                );

        OwnerInvitation invitation =
                createAcceptedInvitation(
                        owner
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(ownerInvitationRepository
                .findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
                        SHOP_ID,
                        OwnerInvitationStatus.ACCEPTED
                ))
                .thenReturn(
                        Optional.of(invitation)
                );

        when(appUserRepository.save(owner))
                .thenReturn(owner);

        when(shopRepository.save(shop))
                .thenReturn(shop);

        ShopLifecycleResponse response =
                shopService.activateShop(
                        SHOP_ID
                );

        assertEquals(
                UserStatus.ACTIVE,
                owner.getStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                shop.getStatus()
        );

        assertEquals(
                ShopStatus.PENDING_ACTIVATION,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "ACTIVATE",
                response.getAction()
        );

        verify(appUserRepository)
                .save(owner);

        verify(shopRepository)
                .save(shop);
    }

    @Test
    void activateTrialShopShouldSetShopToActive() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Trial Shop",
                        ShopStatus.TRIAL
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        when(shopRepository.save(shop))
                .thenReturn(shop);

        ShopLifecycleResponse response =
                shopService.activateShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.ACTIVE,
                shop.getStatus()
        );

        assertEquals(
                ShopStatus.TRIAL,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getCurrentShopStatus()
        );

        verify(shopRepository)
                .save(shop);
    }

    @Test
    void activateAlreadyActiveShopShouldBeIdempotent() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Active Shop",
                        ShopStatus.ACTIVE
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        ShopLifecycleResponse response =
                shopService.activateShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "Shop is already active.",
                response.getMessage()
        );

        verify(
                shopRepository,
                never()
        ).save(any());
    }

    @Test
    void activateShopShouldRejectClosedShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Closed Shop",
                        ShopStatus.CLOSED
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.activateShop(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Closed Shop cannot be activated"
                        )
        );
    }

    @Test
    void activateShopShouldRejectSuspendedShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Suspended Shop",
                        ShopStatus.SUSPENDED
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.activateShop(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Suspended Shop must be reactivated"
                        )
        );
    }

    @Test
    void activateShopShouldRequireActiveOwnerForTrialShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Trial Shop",
                        ShopStatus.TRIAL
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.INACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.activateShop(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Shop OWNER account must be active"
                        )
        );
    }

    @Test
    void suspendActiveShopShouldRevokeAccessAndPersistShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Active Shop",
                        ShopStatus.ACTIVE
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        doAnswer(invocation -> {
            Shop targetShop =
                    invocation.getArgument(0);

            ShopStatus newStatus =
                    invocation.getArgument(1);

            targetShop.setStatus(
                    newStatus
            );

            return null;
        }).when(securityRevocationService)
                .revokeShopAccess(
                        eq(shop),
                        eq(ShopStatus.SUSPENDED)
                );

        when(shopRepository.save(shop))
                .thenReturn(shop);

        ShopLifecycleResponse response =
                shopService.suspendShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.SUSPENDED,
                shop.getStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.SUSPENDED,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "SUSPEND",
                response.getAction()
        );

        verify(securityRevocationService)
                .revokeShopAccess(
                        shop,
                        ShopStatus.SUSPENDED
                );

        verify(shopRepository)
                .save(shop);
    }

    @Test
    void suspendAlreadySuspendedShopShouldBeIdempotent() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Suspended Shop",
                        ShopStatus.SUSPENDED
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        ShopLifecycleResponse response =
                shopService.suspendShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.SUSPENDED,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.SUSPENDED,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "Shop is already suspended.",
                response.getMessage()
        );

        verify(
                securityRevocationService,
                never()
        ).revokeShopAccess(
                any(),
                any()
        );

        verify(
                shopRepository,
                never()
        ).save(any());
    }

    @Test
    void suspendShopShouldRejectPendingActivationShop() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Pending Shop",
                        ShopStatus.PENDING_ACTIVATION
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.suspendShop(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Only a trial or active Shop can be suspended"
                        )
        );
    }

    @Test
    void reactivateSuspendedShopShouldSetShopToActive() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Suspended Shop",
                        ShopStatus.SUSPENDED
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        when(shopRepository.save(shop))
                .thenReturn(shop);

        ShopLifecycleResponse response =
                shopService.reactivateSuspendedShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.ACTIVE,
                shop.getStatus()
        );

        assertEquals(
                ShopStatus.SUSPENDED,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "REACTIVATE",
                response.getAction()
        );

        verify(shopRepository)
                .save(shop);
    }

    @Test
    void reactivateShouldRejectShopThatIsNotSuspended() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Active Shop",
                        ShopStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService
                                        .reactivateSuspendedShop(
                                                SHOP_ID
                                        )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Only a suspended Shop can be reactivated"
                        )
        );
    }

    @Test
    void closeActiveShopShouldRevokeAccessAndPersistClosedStatus() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Active Shop",
                        ShopStatus.ACTIVE
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        doAnswer(invocation -> {
            Shop targetShop =
                    invocation.getArgument(0);

            ShopStatus newStatus =
                    invocation.getArgument(1);

            targetShop.setStatus(
                    newStatus
            );

            return null;
        }).when(securityRevocationService)
                .revokeShopAccess(
                        eq(shop),
                        eq(ShopStatus.CLOSED)
                );

        when(shopRepository.save(shop))
                .thenReturn(shop);

        ShopLifecycleResponse response =
                shopService.closeShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.CLOSED,
                shop.getStatus()
        );

        assertEquals(
                ShopStatus.ACTIVE,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.CLOSED,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "CLOSE",
                response.getAction()
        );

        verify(securityRevocationService)
                .revokeShopAccess(
                        shop,
                        ShopStatus.CLOSED
                );

        verify(shopRepository)
                .save(shop);
    }

    @Test
    void closeAlreadyClosedShopShouldBeIdempotent() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Closed Shop",
                        ShopStatus.CLOSED
                );

        AppUser owner =
                createOwner(
                        shop,
                        UserStatus.ACTIVE
                );

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(owner)
                );

        ShopLifecycleResponse response =
                shopService.closeShop(
                        SHOP_ID
                );

        assertEquals(
                ShopStatus.CLOSED,
                response.getPreviousShopStatus()
        );

        assertEquals(
                ShopStatus.CLOSED,
                response.getCurrentShopStatus()
        );

        assertEquals(
                "Shop is already closed.",
                response.getMessage()
        );

        verify(
                securityRevocationService,
                never()
        ).revokeShopAccess(
                any(),
                any()
        );

        verify(
                shopRepository,
                never()
        ).save(any());
    }

    @Test
    void lifecycleOperationShouldRejectShopWithoutOwner() {
        Shop shop =
                createShop(
                        SHOP_ID,
                        "Active Shop",
                        ShopStatus.ACTIVE
                );

        AppUser staff =
                new AppUser();

        staff.setId(55L);
        staff.setName("Staff User");
        staff.setEmail("staff@example.com");
        staff.setRole(Role.STAFF);
        staff.setStatus(UserStatus.ACTIVE);
        staff.setShop(shop);

        when(shopRepository.findById(SHOP_ID))
                .thenReturn(
                        Optional.of(shop)
                );

        when(appUserRepository
                .findAllByShop_Id(SHOP_ID))
                .thenReturn(
                        List.of(staff)
                );

        ShopLifecycleException exception =
                assertThrows(
                        ShopLifecycleException.class,
                        () ->
                                shopService.suspendShop(
                                        SHOP_ID
                                )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Shop does not have an OWNER account"
                        )
        );
    }

    private Shop createShop(
            Long id,
            String name,
            ShopStatus status
    ) {
        Shop shop =
                new Shop();

        shop.setId(id);
        shop.setName(name);
        shop.setStatus(status);

        return shop;
    }

    private AppUser createOwner(
            Shop shop,
            UserStatus status
    ) {
        AppUser owner =
                new AppUser();

        owner.setId(OWNER_ID);
        owner.setName("Shop Owner");
        owner.setEmail("owner@example.com");
        owner.setPassword("encoded-password");
        owner.setRole(Role.OWNER);
        owner.setStatus(status);
        owner.setShop(shop);
        owner.setFailedLoginAttempts(3);

        return owner;
    }

    private OwnerInvitation createAcceptedInvitation(
            AppUser owner
    ) {
        OwnerInvitation invitation =
                new OwnerInvitation();

        invitation.setOwnerUser(owner);
        invitation.setStatus(
                OwnerInvitationStatus.ACCEPTED
        );

        return invitation;
    }
}