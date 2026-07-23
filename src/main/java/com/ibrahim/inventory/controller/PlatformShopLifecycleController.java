package com.ibrahim.inventory.controller;

import com.ibrahim.inventory.dto.ShopLifecycleResponse;
import com.ibrahim.inventory.service.ShopService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/platform/shops")
public class PlatformShopLifecycleController {

    private final ShopService shopService;

    public PlatformShopLifecycleController(
            ShopService shopService
    ) {
        this.shopService =
                shopService;
    }

    @PostMapping(
            "/{shopId}/start-trial"
    )
    public ResponseEntity<ShopLifecycleResponse>
    startTrial(
            @PathVariable Long shopId
    ) {
        return ResponseEntity.ok(
                shopService.startTrial(
                        shopId
                )
        );
    }

    @PostMapping(
            "/{shopId}/activate"
    )
    public ResponseEntity<ShopLifecycleResponse>
    activateShop(
            @PathVariable Long shopId
    ) {
        return ResponseEntity.ok(
                shopService.activateShop(
                        shopId
                )
        );
    }

    @PostMapping(
            "/{shopId}/suspend"
    )
    public ResponseEntity<ShopLifecycleResponse>
    suspendShop(
            @PathVariable Long shopId
    ) {
        return ResponseEntity.ok(
                shopService.suspendShop(
                        shopId
                )
        );
    }

    @PostMapping(
            "/{shopId}/reactivate"
    )
    public ResponseEntity<ShopLifecycleResponse>
    reactivateShop(
            @PathVariable Long shopId
    ) {
        return ResponseEntity.ok(
                shopService
                        .reactivateSuspendedShop(
                                shopId
                        )
        );
    }

    @PostMapping(
            "/{shopId}/close"
    )
    public ResponseEntity<ShopLifecycleResponse>
    closeShop(
            @PathVariable Long shopId
    ) {
        return ResponseEntity.ok(
                shopService.closeShop(
                        shopId
                )
        );
    }
}