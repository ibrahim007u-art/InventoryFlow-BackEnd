package com.ibrahim.inventory.service;

import com.ibrahim.inventory.dto.ProductDto;
import com.ibrahim.inventory.dto.UpdateProductRequest;
import com.ibrahim.inventory.entity.Category;
import com.ibrahim.inventory.entity.Inventory;
import com.ibrahim.inventory.entity.Product;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.entity.StockMovement;
import com.ibrahim.inventory.entity.Supplier;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.exception.ResourceConflictException;
import com.ibrahim.inventory.exception.ResourceNotFoundException;
import com.ibrahim.inventory.repository.CategoryRepository;
import com.ibrahim.inventory.repository.InventoryRepository;
import com.ibrahim.inventory.repository.ProductRepository;
import com.ibrahim.inventory.repository.StockMovementRepository;
import com.ibrahim.inventory.repository.SupplierRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final String PRODUCT_NOT_FOUND =
            "Product Not Found";

    private static final String CATEGORY_NOT_FOUND =
            "Category Not Found";

    private static final String SUPPLIER_NOT_FOUND =
            "Supplier Not Found";

    private static final String PRODUCT_SKU_CONFLICT =
            "A Product with this SKU already exists";

    private static final String PRODUCT_SKU_CONSTRAINT =
            "uk_product_shop_sku";

    /*
     * Product.name and Product.sku use the current
     * MySQL VARCHAR default length.
     */
    private static final int PRODUCT_NAME_MAX_LENGTH =
            255;

    private static final int PRODUCT_SKU_MAX_LENGTH =
            255;

    /*
     * product.price is DECIMAL(10, 2):
     * eight integer digits and two decimal digits.
     */
    private static final BigDecimal MAXIMUM_PRODUCT_PRICE =
            new BigDecimal("99999999.99");

    private final ProductRepository
            productRepository;

    private final CategoryRepository
            categoryRepository;

    private final SupplierRepository
            supplierRepository;

    private final InventoryRepository
            inventoryRepository;

    private final StockMovementRepository
            stockMovementRepository;

    private final CurrentShopService
            currentShopService;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            InventoryRepository inventoryRepository,
            StockMovementRepository stockMovementRepository,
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

        this.stockMovementRepository =
                stockMovementRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns only Products owned by the authenticated
     * user's authoritative Shop.
     */
    public List<Product> getAllProducts() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return productRepository
                .findAllByShop_IdOrderByNameAsc(
                        currentShopId
                );
    }

    /**
     * Searches Product name and SKU only inside the
     * authenticated user's Shop.
     *
     * A blank keyword behaves like the normal Product
     * list operation.
     */
    public List<Product> searchProducts(
            String keyword
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        String normalizedKeyword =
                normalizeSearchKeyword(
                        keyword
                );

        if (normalizedKeyword.isEmpty()) {
            return productRepository
                    .findAllByShop_IdOrderByNameAsc(
                            currentShopId
                    );
        }

        List<Product> products =
                productRepository
                        .searchByShopIdAndKeyword(
                                currentShopId,
                                normalizedKeyword
                        );

        if (products.isEmpty()) {
            throw new ResourceNotFoundException(
                    PRODUCT_NOT_FOUND
            );
        }

        return products;
    }

    /**
     * Returns one Product only when it belongs to the
     * authenticated user's Shop.
     */
    public Product getProductById(
            Long productId
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return requireProduct(
                productId,
                currentShopId
        );
    }

    /**
     * Creates the Product, its initial Inventory row and
     * its initial Stock Movement in one transaction.
     *
     * Any failure rolls back all three records.
     */
    @Transactional
    public ProductDto createProduct(
            ProductDto request
    ) {
        validateCreateRequest(
                request
        );

        CurrentShopService.CurrentShopContext
                currentContext =
                currentShopService
                        .requireCurrentContext();

        Shop currentShop =
                currentContext.shop();

        Long currentShopId =
                currentShop.getId();

        String normalizedName =
                normalizeRequiredText(
                        request.getName(),
                        "Product name",
                        PRODUCT_NAME_MAX_LENGTH
                );

        String normalizedDescription =
                normalizeRequiredDescription(
                        request.getDescription()
                );

        String normalizedSku =
                normalizeRequiredText(
                        request.getSku(),
                        "Product SKU",
                        PRODUCT_SKU_MAX_LENGTH
                );

        validateCreateSkuIsAvailable(
                currentShopId,
                normalizedSku
        );

        Category category =
                requireCategory(
                        request.getCategoryId(),
                        currentShopId
                );

        Supplier supplier =
                requireSupplier(
                        request.getSupplierId(),
                        currentShopId
                );

        LocalDateTime now =
                LocalDateTime.now();

        Product product =
                new Product();

        product.setShop(
                currentShop
        );

        product.setName(
                normalizedName
        );

        product.setDescription(
                normalizedDescription
        );

        product.setSku(
                normalizedSku
        );

        product.setPrice(
                request.getPrice()
        );

        product.setMinimumStock(
                request.getMinimumStock()
        );

        product.setCategory(
                category
        );

        product.setSupplier(
                supplier
        );

        product.setCreatedAt(
                now
        );

        product.setUpdatedAt(
                now
        );

        Product savedProduct =
                saveProduct(
                        product
                );

        /*
         * Inventory ownership must exactly match the
         * Product's authoritative Shop.
         */
        Inventory inventory =
                new Inventory();

        inventory.setShop(
                currentShop
        );

        inventory.setProduct(
                savedProduct
        );

        inventory.setQuantity(
                request.getQuantity()
        );

        inventory.setCreatedAt(
                now
        );

        inventory.setUpdatedAt(
                now
        );

        Inventory savedInventory =
                inventoryRepository
                        .saveAndFlush(
                                inventory
                        );

        /*
         * Preserve the existing initial-stock movement
         * behaviour, including when initial quantity is zero.
         */
        StockMovement movement =
                new StockMovement();

        movement.setShop(
                currentShop
        );

        movement.setProduct(
                savedProduct
        );

        movement.setType(
                "IN"
        );

        movement.setQuantity(
                request.getQuantity()
        );

        movement.setNote(
                "Initial Stock"
        );

        movement.setMovementDate(
                now
        );

        movement.setCreatedAt(
                now
        );

        stockMovementRepository
                .saveAndFlush(
                        movement
                );

        return toProductDto(
                savedProduct,
                savedInventory.getQuantity()
        );
    }

    /**
     * Updates a Product only when the Product, selected
     * Category and selected Supplier all belong to the
     * authenticated user's Shop.
     *
     * Stock quantity is deliberately not edited here.
     */
    @Transactional
    public Product updateProduct(
            Long productId,
            UpdateProductRequest request
    ) {
        validateUpdateRequest(
                request
        );

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Product product =
                requireProduct(
                        productId,
                        currentShopId
                );

        Category category =
                requireCategory(
                        request.getCategoryId(),
                        currentShopId
                );

        Supplier supplier =
                requireSupplier(
                        request.getSupplierId(),
                        currentShopId
                );

        String normalizedName =
                normalizeRequiredText(
                        request.getName(),
                        "Product name",
                        PRODUCT_NAME_MAX_LENGTH
                );

        String normalizedDescription =
                normalizeRequiredDescription(
                        request.getDescription()
                );

        String normalizedSku =
                normalizeRequiredText(
                        request.getSku(),
                        "Product SKU",
                        PRODUCT_SKU_MAX_LENGTH
                );

        validateUpdateSkuIsAvailable(
                currentShopId,
                normalizedSku,
                productId
        );

        product.setName(
                normalizedName
        );

        product.setDescription(
                normalizedDescription
        );

        product.setSku(
                normalizedSku
        );

        product.setPrice(
                request.getPrice()
        );

        product.setMinimumStock(
                request.getMinimumStock()
        );

        product.setCategory(
                category
        );

        product.setSupplier(
                supplier
        );

        product.setUpdatedAt(
                LocalDateTime.now()
        );

        return saveProduct(
                product
        );
    }

    /**
     * Deletes only a Product owned by the authenticated
     * user's Shop.
     *
     * Existing Inventory, Stock Movement or invoice data
     * may intentionally block deletion with 409 Conflict
     * to preserve referential and sales-history integrity.
     */
    @Transactional
    public void deleteProduct(
            Long productId
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Product product =
                requireProduct(
                        productId,
                        currentShopId
                );

        productRepository.delete(
                product
        );

        /*
         * Force database foreign-key validation before
         * the service method completes.
         */
        productRepository.flush();
    }

    /**
     * Central authenticated-Shop Product lookup.
     */
    private Product requireProduct(
            Long productId,
            Long shopId
    ) {
        validatePositiveId(
                productId,
                "Product ID"
        );

        return productRepository
                .findByIdAndShop_Id(
                        productId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                PRODUCT_NOT_FOUND
                        )
                );
    }

    /**
     * Prevents assigning a Category belonging to another
     * Shop to the current Shop's Product.
     */
    private Category requireCategory(
            Long categoryId,
            Long shopId
    ) {
        validatePositiveId(
                categoryId,
                "Category ID"
        );

        return categoryRepository
                .findByIdAndShop_Id(
                        categoryId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                CATEGORY_NOT_FOUND
                        )
                );
    }

    /**
     * Prevents assigning a Supplier belonging to another
     * Shop to the current Shop's Product.
     */
    private Supplier requireSupplier(
            Long supplierId,
            Long shopId
    ) {
        validatePositiveId(
                supplierId,
                "Supplier ID"
        );

        return supplierRepository
                .findByIdAndShop_Id(
                        supplierId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                SUPPLIER_NOT_FOUND
                        )
                );
    }

    private void validateCreateSkuIsAvailable(
            Long shopId,
            String sku
    ) {
        boolean duplicateExists =
                productRepository
                        .existsByShop_IdAndSkuIgnoreCase(
                                shopId,
                                sku
                        );

        if (duplicateExists) {
            throw new ResourceConflictException(
                    PRODUCT_SKU_CONFLICT
            );
        }
    }

    private void validateUpdateSkuIsAvailable(
            Long shopId,
            String sku,
            Long productId
    ) {
        boolean duplicateExists =
                productRepository
                        .existsByShop_IdAndSkuIgnoreCaseAndIdNot(
                                shopId,
                                sku,
                                productId
                        );

        if (duplicateExists) {
            throw new ResourceConflictException(
                    PRODUCT_SKU_CONFLICT
            );
        }
    }

    /**
     * saveAndFlush performs database constraint checking
     * inside this service transaction.
     *
     * The repository pre-check provides the normal friendly
     * response. The database composite unique constraint
     * protects against simultaneous duplicate requests.
     */
    private Product saveProduct(
            Product product
    ) {
        try {
            return productRepository
                    .saveAndFlush(
                            product
                    );

        } catch (
                DataIntegrityViolationException exception
        ) {
            if (containsConstraintName(
                    exception,
                    PRODUCT_SKU_CONSTRAINT
            )) {
                throw new ResourceConflictException(
                        PRODUCT_SKU_CONFLICT
                );
            }

            throw exception;
        }
    }

    private ProductDto toProductDto(
            Product product,
            Integer quantity
    ) {
        return ProductDto.builder()
                .name(
                        product.getName()
                )
                .description(
                        product.getDescription()
                )
                .price(
                        product.getPrice()
                )
                .sku(
                        product.getSku()
                )
                .categoryId(
                        product.getCategory()
                                .getId()
                )
                .supplierId(
                        product.getSupplier()
                                .getId()
                )
                .minimumStock(
                        product.getMinimumStock()
                )
                .quantity(
                        quantity
                )
                .build();
    }

    private void validateCreateRequest(
            ProductDto request
    ) {
        if (request == null) {
            throw new InvalidRequestException(
                    "Product request is required"
            );
        }

        validatePrice(
                request.getPrice()
        );

        validateNonNegativeInteger(
                request.getMinimumStock(),
                "Minimum stock"
        );

        validateNonNegativeInteger(
                request.getQuantity(),
                "Initial quantity"
        );

        validatePositiveId(
                request.getCategoryId(),
                "Category ID"
        );

        validatePositiveId(
                request.getSupplierId(),
                "Supplier ID"
        );
    }

    private void validateUpdateRequest(
            UpdateProductRequest request
    ) {
        if (request == null) {
            throw new InvalidRequestException(
                    "Product update request is required"
            );
        }

        validatePrice(
                request.getPrice()
        );

        validateNonNegativeInteger(
                request.getMinimumStock(),
                "Minimum stock"
        );

        validatePositiveId(
                request.getCategoryId(),
                "Category ID"
        );

        validatePositiveId(
                request.getSupplierId(),
                "Supplier ID"
        );
    }

    private void validatePrice(
            BigDecimal price
    ) {
        if (price == null) {
            throw new InvalidRequestException(
                    "Product price is required"
            );
        }

        if (price.signum() < 0) {
            throw new InvalidRequestException(
                    "Product price must not be negative"
            );
        }

        if (price.compareTo(
                MAXIMUM_PRODUCT_PRICE
        ) > 0) {
            throw new InvalidRequestException(
                    "Product price must not exceed 99999999.99"
            );
        }

        BigDecimal normalizedPrice =
                price.stripTrailingZeros();

        if (normalizedPrice.scale() > 2) {
            throw new InvalidRequestException(
                    "Product price must not contain more than 2 decimal places"
            );
        }
    }

    private void validateNonNegativeInteger(
            Integer value,
            String fieldName
    ) {
        if (value == null) {
            throw new InvalidRequestException(
                    fieldName + " is required"
            );
        }

        if (value < 0) {
            throw new InvalidRequestException(
                    fieldName + " must not be negative"
            );
        }
    }

    private void validatePositiveId(
            Long value,
            String fieldName
    ) {
        if (value == null) {
            throw new InvalidRequestException(
                    fieldName + " is required"
            );
        }

        if (value <= 0) {
            throw new InvalidRequestException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private String normalizeRequiredText(
            String value,
            String fieldName,
            int maximumLength
    ) {
        if (value == null
                || value.isBlank()) {

            throw new InvalidRequestException(
                    fieldName + " is required"
            );
        }

        String normalizedValue =
                value.trim();

        if (normalizedValue.length()
                > maximumLength) {

            throw new InvalidRequestException(
                    fieldName
                            + " must not exceed "
                            + maximumLength
                            + " characters"
            );
        }

        return normalizedValue;
    }

    private String normalizeRequiredDescription(
            String description
    ) {
        if (description == null
                || description.isBlank()) {

            throw new InvalidRequestException(
                    "Product description is required"
            );
        }

        return description.trim();
    }

    private String normalizeSearchKeyword(
            String keyword
    ) {
        if (keyword == null
                || keyword.isBlank()) {

            return "";
        }

        return keyword.trim();
    }

    /**
     * Searches the complete exception cause chain because
     * JDBC providers may place the constraint name at
     * different nesting levels.
     */
    private boolean containsConstraintName(
            Throwable exception,
            String constraintName
    ) {
        String normalizedConstraintName =
                constraintName.toLowerCase(
                        Locale.ROOT
                );

        Throwable currentCause =
                exception;

        while (currentCause != null) {

            String message =
                    currentCause.getMessage();

            if (message != null
                    && message
                    .toLowerCase(
                            Locale.ROOT
                    )
                    .contains(
                            normalizedConstraintName
                    )) {

                return true;
            }

            if (currentCause.getCause()
                    == currentCause) {

                break;
            }

            currentCause =
                    currentCause.getCause();
        }

        return false;
    }
}