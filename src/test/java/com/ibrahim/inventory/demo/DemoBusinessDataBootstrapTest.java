package com.ibrahim.inventory.demo;

import com.ibrahim.inventory.repository.CategoryRepository;
import com.ibrahim.inventory.repository.InventoryRepository;
import com.ibrahim.inventory.repository.ProductRepository;
import com.ibrahim.inventory.repository.SalesInvoiceItemRepository;
import com.ibrahim.inventory.repository.SalesInvoiceRepository;
import com.ibrahim.inventory.repository.ShopRepository;
import com.ibrahim.inventory.repository.StockMovementRepository;
import com.ibrahim.inventory.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoBusinessDataBootstrapTest {

    @Mock
    private ShopRepository
            shopRepository;

    @Mock
    private CategoryRepository
            categoryRepository;

    @Mock
    private SupplierRepository
            supplierRepository;

    @Mock
    private ProductRepository
            productRepository;

    @Mock
    private InventoryRepository
            inventoryRepository;

    @Mock
    private StockMovementRepository
            stockMovementRepository;

    @Mock
    private SalesInvoiceRepository
            salesInvoiceRepository;

    @Mock
    private SalesInvoiceItemRepository
            salesInvoiceItemRepository;

    @Mock
    private ApplicationArguments
            applicationArguments;

    private DemoBusinessDataBootstrap
            bootstrap;

    @BeforeEach
    void setUp() {
        bootstrap =
                new DemoBusinessDataBootstrap(
                        shopRepository,
                        categoryRepository,
                        supplierRepository,
                        productRepository,
                        inventoryRepository,
                        stockMovementRepository,
                        salesInvoiceRepository,
                        salesInvoiceItemRepository
                );
    }

    @Test
    void publicDemoDisabledSkipsBootstrapWithoutRepositoryAccess() {
        setDemoFlags(
                false,
                true
        );

        bootstrap.run(
                applicationArguments
        );

        verifyNoRepositoryInteractions();
    }

    @Test
    void bootstrapDisabledSkipsExistingDemoDataWithoutRepositoryAccess() {
        setDemoFlags(
                true,
                false
        );

        bootstrap.run(
                applicationArguments
        );

        verifyNoRepositoryInteractions();
    }

    @Test
    void enabledBootstrapFailsClosedWhenApprovedDemoShopIsMissing() {
        setDemoFlags(
                true,
                true
        );

        String demoCode =
                DemoShopCode
                        .NOVA_RETAIL
                        .getCode();

        when(
                shopRepository
                        .findDemoShopForUpdateByDemoCode(
                                demoCode
                        )
        ).thenReturn(
                Optional.empty()
        );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> bootstrap.run(
                                applicationArguments
                        )
                );

        assertTrue(
                exception
                        .getMessage()
                        .contains(
                                demoCode
                        )
        );

        assertTrue(
                exception
                        .getMessage()
                        .contains(
                                "Approved demo Shop was not found"
                        )
        );

        verify(
                shopRepository
        ).findDemoShopForUpdateByDemoCode(
                demoCode
        );

        verifyNoMoreInteractions(
                shopRepository
        );

        verifyNoInteractions(
                categoryRepository,
                supplierRepository,
                productRepository,
                inventoryRepository,
                stockMovementRepository,
                salesInvoiceRepository,
                salesInvoiceItemRepository
        );
    }

    private void setDemoFlags(
            boolean demoEnabled,
            boolean bootstrapEnabled
    ) {
        ReflectionTestUtils.setField(
                bootstrap,
                "demoEnabled",
                demoEnabled
        );

        ReflectionTestUtils.setField(
                bootstrap,
                "bootstrapEnabled",
                bootstrapEnabled
        );
    }

    private void verifyNoRepositoryInteractions() {
        verifyNoInteractions(
                shopRepository,
                categoryRepository,
                supplierRepository,
                productRepository,
                inventoryRepository,
                stockMovementRepository,
                salesInvoiceRepository,
                salesInvoiceItemRepository
        );
    }
}