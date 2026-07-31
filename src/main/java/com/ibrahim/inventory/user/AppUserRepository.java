package com.ibrahim.inventory.user;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository
        extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(
            String email
    );

    /**
     * Loads one user and their Shop by email.
     *
     * Used by authentication and Module 34 permission
     * resolution.
     */
    @EntityGraph(attributePaths = "shop")
    Optional<AppUser> findWithShopByEmail(
            String email
    );

    /**
     * Loads a target team member only when that user
     * belongs to the authenticated manager's Shop.
     *
     * Required by TeamInvitationPermissionService.
     */
    @EntityGraph(attributePaths = "shop")
    Optional<AppUser> findWithShopByIdAndShop_Id(
            Long userId,
            Long shopId
    );

    boolean existsByEmail(
            String email
    );

    /**
     * Loads approved permanent public-demo accounts for
     * one authoritative demo Shop and requested role.
     *
     * Security conditions:
     * - the user belongs to the supplied Shop
     * - the Shop is marked as a demo Shop
     * - the user is marked as a demo account
     * - the user's role matches the requested role
     *
     * A List is returned deliberately so the service can
     * reject duplicate demo-account configuration instead
     * of silently selecting one account.
     */
    @EntityGraph(attributePaths = "shop")
    @Query("""
            SELECT user
            FROM AppUser user
            WHERE user.shop.id = :shopId
              AND user.shop.demo = true
              AND user.demo = true
              AND user.role = :role
            ORDER BY user.id ASC
            """)
    List<AppUser> findApprovedDemoAccounts(
            @Param("shopId")
            Long shopId,

            @Param("role")
            Role role
    );

    /**
     * Checks whether one demo account already exists for
     * a Shop-role combination.
     *
     * Used by the later idempotent demo-data bootstrap.
     */
    boolean existsByShop_IdAndRoleAndDemoTrue(
            Long shopId,
            Role role
    );

    /**
     * Loads every user assigned to one Shop.
     *
     * Used for Shop suspension, Shop closure,
     * tenant-wide token revocation, and other
     * account lifecycle operations.
     */
    @EntityGraph(attributePaths = "shop")
    List<AppUser> findAllByShop_Id(
            Long shopId
    );

    /**
     * Existing OWNER team-member listing.
     *
     * Returns ADMIN and STAFF users belonging to
     * one Shop.
     */
    @EntityGraph(attributePaths = "shop")
    List<AppUser>
    findAllByShop_IdAndRoleInOrderByCreatedAtDesc(
            Long shopId,
            List<Role> roles
    );

    /**
     * Existing ADMIN staff-member listing.
     *
     * Returns STAFF users belonging to one Shop.
     */
    @EntityGraph(attributePaths = "shop")
    List<AppUser>
    findAllByShop_IdAndRoleOrderByCreatedAtDesc(
            Long shopId,
            Role role
    );

    /**
     * OWNER team-member listing with optional
     * role and status filters.
     *
     * The Shop restriction is always applied.
     */
    @EntityGraph(attributePaths = "shop")
    @Query("""
            SELECT user
            FROM AppUser user
            WHERE user.shop.id = :shopId
              AND user.role IN :manageableRoles
              AND (
                    :roleFilter IS NULL
                    OR user.role = :roleFilter
                  )
              AND (
                    :statusFilter IS NULL
                    OR user.status = :statusFilter
                  )
            ORDER BY user.createdAt DESC, user.id DESC
            """)
    List<AppUser> findOwnerManageableMembers(
            @Param("shopId")
            Long shopId,

            @Param("manageableRoles")
            List<Role> manageableRoles,

            @Param("roleFilter")
            Role roleFilter,

            @Param("statusFilter")
            UserStatus statusFilter
    );

    /**
     * Loads one ADMIN or STAFF account only when
     * it belongs to the authenticated OWNER's Shop.
     */
    @EntityGraph(attributePaths = "shop")
    @Query("""
            SELECT user
            FROM AppUser user
            WHERE user.id = :userId
              AND user.shop.id = :shopId
              AND user.role IN :manageableRoles
            """)
    Optional<AppUser> findOwnerManageableMemberById(
            @Param("userId")
            Long userId,

            @Param("shopId")
            Long shopId,

            @Param("manageableRoles")
            List<Role> manageableRoles
    );

    /**
     * ADMIN STAFF-member listing with an optional
     * account-status filter.
     *
     * The role is supplied by the backend as STAFF.
     * The Shop restriction is always applied.
     */
    @EntityGraph(attributePaths = "shop")
    @Query("""
            SELECT user
            FROM AppUser user
            WHERE user.shop.id = :shopId
              AND user.role = :staffRole
              AND (
                    :statusFilter IS NULL
                    OR user.status = :statusFilter
                  )
            ORDER BY user.createdAt DESC, user.id DESC
            """)
    List<AppUser> findAdminManageableStaffMembers(
            @Param("shopId")
            Long shopId,

            @Param("staffRole")
            Role staffRole,

            @Param("statusFilter")
            UserStatus statusFilter
    );

    /**
     * Loads one STAFF account only when it belongs to
     * the authenticated ADMIN's Shop.
     *
     * ADMIN, OWNER, PLATFORM_ADMIN and foreign-Shop users
     * do not match this query and therefore appear as
     * not found.
     */
    @EntityGraph(attributePaths = "shop")
    @Query("""
            SELECT user
            FROM AppUser user
            WHERE user.id = :userId
              AND user.shop.id = :shopId
              AND user.role = :staffRole
            """)
    Optional<AppUser> findAdminManageableStaffMemberById(
            @Param("userId")
            Long userId,

            @Param("shopId")
            Long shopId,

            @Param("staffRole")
            Role staffRole
    );
}