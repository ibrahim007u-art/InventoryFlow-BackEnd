package com.ibrahim.inventory.auth.refresh;

import com.ibrahim.inventory.user.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshSessionRepository
        extends JpaRepository<RefreshSession, Long> {

    @EntityGraph(attributePaths = {
            "user",
            "user.shop"
    })
    Optional<RefreshSession> findByTokenHash(
            String tokenHash
    );

    List<RefreshSession>
    findAllByUserAndRevokedAtIsNull(
            AppUser user
    );

    /**
     * Loads every currently active refresh session
     * belonging to users under one Shop.
     */
    List<RefreshSession>
    findAllByUser_Shop_IdAndRevokedAtIsNull(
            Long shopId
    );

    long countByUserAndRevokedAtIsNullAndExpiresAtAfter(
            AppUser user,
            LocalDateTime currentTime
    );
}