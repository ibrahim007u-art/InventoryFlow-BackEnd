package com.ibrahim.inventory.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ShopSummaryResponse {

    private Long id;
    private String name;
    private String status;
}