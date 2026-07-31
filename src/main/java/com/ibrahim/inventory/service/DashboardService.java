package com.ibrahim.inventory.service;

import com.ibrahim.inventory.dto.DashboardResponse;
import com.ibrahim.inventory.repository.CategoryRepository;
import com.ibrahim.inventory.repository.InventoryRepository;
import com.ibrahim.inventory.repository.ProductRepository;
import com.ibrahim.inventory.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryRepository inventoryRepository;
    private final CurrentShopService currentShopService;

    public DashboardService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            InventoryRepository inventoryRepository,
            CurrentShopService currentShopService
    ) {
        this.productRepository =
                productRepository;

        this.categoryRepository =
                categoryRepository;

        this.supplierRepository =
                supplierRepository;

        this.inventoryRepository =
                inventoryRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns Dashboard counts belonging only to the
     * authenticated user's authoritative Shop.
     *
     * No Shop identifier is accepted from the browser.
     */
    public DashboardResponse getDashboard() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        long totalProducts =
                productRepository
                        .countByShop_Id(
                                currentShopId
                        );

        long totalCategories =
                categoryRepository
                        .countByShop_Id(
                                currentShopId
                        );

        long totalSuppliers =
                supplierRepository
                        .countByShop_Id(
                                currentShopId
                        );

        long totalInventories =
                inventoryRepository
                        .countByShop_Id(
                                currentShopId
                        );

        DashboardResponse response =
                new DashboardResponse();

        response.setTotalProducts(
                totalProducts
        );

        response.setTotalCategories(
                totalCategories
        );

        response.setTotalSuppliers(
                totalSuppliers
        );

        response.setTotalInventories(
                totalInventories
        );

        return response;
    }
}