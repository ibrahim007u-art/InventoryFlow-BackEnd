package com.ibrahim.inventory.dto;

import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ShopLifecycleResponse {

    private Long shopId;
    private String shopName;

    private ShopStatus previousShopStatus;
    private ShopStatus currentShopStatus;

    private Long ownerId;
    private String ownerName;
    private String ownerEmail;
    private UserStatus ownerStatus;

    private String action;
    private String message;
}