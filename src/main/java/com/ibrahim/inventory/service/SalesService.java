package com.ibrahim.inventory.service;

import com.ibrahim.inventory.dto.CreateSaleRequest;
import com.ibrahim.inventory.dto.SaleItemRequest;
import com.ibrahim.inventory.dto.SalesInvoiceItemResponse;
import com.ibrahim.inventory.dto.SalesInvoiceResponse;
import com.ibrahim.inventory.entity.Inventory;
import com.ibrahim.inventory.entity.Product;
import com.ibrahim.inventory.entity.SalesInvoice;
import com.ibrahim.inventory.entity.SalesInvoiceItem;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.entity.StockMovement;
import com.ibrahim.inventory.exception.InsufficientStockException;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.exception.ResourceNotFoundException;
import com.ibrahim.inventory.repository.InventoryRepository;
import com.ibrahim.inventory.repository.ProductRepository;
import com.ibrahim.inventory.repository.SalesInvoiceItemRepository;
import com.ibrahim.inventory.repository.SalesInvoiceRepository;
import com.ibrahim.inventory.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SalesService {

    private static final String PRODUCT_NOT_FOUND =
            "Product Not Found";

    private static final String INVENTORY_NOT_FOUND =
            "Inventory Not Found";

    private static final String INVOICE_NOT_FOUND =
            "Invoice Not Found";

    private static final String INSUFFICIENT_STOCK =
            "Insufficient Stock";

    private static final String DEFAULT_CUSTOMER_NAME =
            "Walk-in Customer";

    private static final String MOVEMENT_TYPE_OUT =
            "OUT";

    private static final int CUSTOMER_NAME_MAX_LENGTH =
            255;

    private static final BigDecimal MAXIMUM_MONEY_AMOUNT =
            new BigDecimal("99999999.99");

    private final SalesInvoiceRepository
            salesInvoiceRepository;

    private final SalesInvoiceItemRepository
            salesInvoiceItemRepository;

    private final ProductRepository
            productRepository;

    private final InventoryRepository
            inventoryRepository;

    private final StockMovementRepository
            stockMovementRepository;

    private final CurrentShopService
            currentShopService;

    public SalesService(
            SalesInvoiceRepository salesInvoiceRepository,
            SalesInvoiceItemRepository salesInvoiceItemRepository,
            ProductRepository productRepository,
            InventoryRepository inventoryRepository,
            StockMovementRepository stockMovementRepository,
            CurrentShopService currentShopService
    ) {
        this.salesInvoiceRepository =
                salesInvoiceRepository;

        this.salesInvoiceItemRepository =
                salesInvoiceItemRepository;

        this.productRepository =
                productRepository;

        this.inventoryRepository =
                inventoryRepository;

        this.stockMovementRepository =
                stockMovementRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Creates the Invoice, Invoice Items, Inventory
     * reductions and Stock Movements in one transaction.
     */
    @Transactional
    public SalesInvoiceResponse createSale(
            CreateSaleRequest request
    ) {
        validateSaleRequest(
                request
        );

        CurrentShopService.CurrentShopContext currentContext =
                currentShopService
                        .requireCurrentContext();

        Shop currentShop =
                currentContext.shop();

        Long currentShopId =
                currentShop.getId();

        LinkedHashMap<Long, Integer> requestedQuantities =
                aggregateRequestedItems(
                        request.getItems()
                );

        Map<Long, Inventory> lockedInventories =
                lockRequestedInventories(
                        requestedQuantities,
                        currentShopId
                );

        List<PreparedSaleLine> preparedLines =
                prepareSaleLines(
                        requestedQuantities,
                        lockedInventories,
                        currentShopId
                );

        BigDecimal totalAmount =
                calculateInvoiceTotal(
                        preparedLines
                );

        String customerName =
                normalizeCustomerName(
                        request.getCustomerName()
                );

        LocalDateTime now =
                LocalDateTime.now();

        SalesInvoice invoice =
                new SalesInvoice();

        invoice.setShop(
                currentShop
        );

        invoice.setInvoiceNumber(
                createTemporaryInvoiceNumber()
        );

        invoice.setCustomerName(
                customerName
        );

        invoice.setTotalAmount(
                totalAmount
        );

        invoice.setCreatedAt(
                now
        );

        SalesInvoice savedInvoice =
                salesInvoiceRepository
                        .saveAndFlush(
                                invoice
                        );

        savedInvoice.setInvoiceNumber(
                buildFinalInvoiceNumber(
                        savedInvoice.getId()
                )
        );

        savedInvoice =
                salesInvoiceRepository
                        .saveAndFlush(
                                savedInvoice
                        );

        List<SalesInvoiceItem> invoiceItems =
                new ArrayList<>(
                        preparedLines.size()
                );

        List<Inventory> updatedInventories =
                new ArrayList<>(
                        preparedLines.size()
                );

        List<StockMovement> stockMovements =
                new ArrayList<>(
                        preparedLines.size()
                );

        List<SalesInvoiceItemResponse> responseItems =
                new ArrayList<>(
                        preparedLines.size()
                );

        for (PreparedSaleLine line : preparedLines) {

            SalesInvoiceItem invoiceItem =
                    new SalesInvoiceItem();

            invoiceItem.setInvoice(
                    savedInvoice
            );

            invoiceItem.setProduct(
                    line.product()
            );

            invoiceItem.setQuantity(
                    line.quantity()
            );

            invoiceItem.setUnitPrice(
                    line.unitPrice()
            );

            invoiceItem.setLineTotal(
                    line.lineTotal()
            );

            invoiceItems.add(
                    invoiceItem
            );

            Inventory inventory =
                    line.inventory();

            inventory.setQuantity(
                    inventory.getQuantity()
                            - line.quantity()
            );

            inventory.setUpdatedAt(
                    now
            );

            updatedInventories.add(
                    inventory
            );

            StockMovement movement =
                    new StockMovement();

            movement.setShop(
                    currentShop
            );

            movement.setProduct(
                    line.product()
            );

            movement.setType(
                    MOVEMENT_TYPE_OUT
            );

            movement.setQuantity(
                    line.quantity()
            );

            movement.setNote(
                    "Product Sold - "
                            + savedInvoice
                            .getInvoiceNumber()
            );

            movement.setMovementDate(
                    now
            );

            movement.setCreatedAt(
                    now
            );

            stockMovements.add(
                    movement
            );

            responseItems.add(
                    toInvoiceItemResponse(
                            line
                    )
            );
        }

        salesInvoiceItemRepository
                .saveAll(
                        invoiceItems
                );

        inventoryRepository
                .saveAll(
                        updatedInventories
                );

        stockMovementRepository
                .saveAll(
                        stockMovements
                );

        /*
         * Flushes all pending persistence-context changes.
         * Any failure rolls back the complete Sale.
         */
        stockMovementRepository.flush();

        return toInvoiceResponse(
                savedInvoice,
                responseItems
        );
    }

    /**
     * Returns only Invoices belonging to the
     * authenticated Shop.
     */
    public List<SalesInvoiceResponse> getAllInvoices() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        List<SalesInvoice> invoices =
                salesInvoiceRepository
                        .findAllByShop_IdOrderByCreatedAtDescIdDesc(
                                currentShopId
                        );

        if (invoices.isEmpty()) {
            return List.of();
        }

        List<SalesInvoiceItem> allItems =
                salesInvoiceItemRepository
                        .findAllByInvoiceShopId(
                                currentShopId
                        );

        Map<Long, List<SalesInvoiceItem>> itemsByInvoiceId =
                allItems.stream()
                        .collect(
                                Collectors.groupingBy(
                                        item ->
                                                item.getInvoice()
                                                        .getId(),
                                        LinkedHashMap::new,
                                        Collectors.toList()
                                )
                        );

        return invoices.stream()
                .map(invoice ->
                        toInvoiceResponseFromEntities(
                                invoice,
                                itemsByInvoiceId
                                        .getOrDefault(
                                                invoice.getId(),
                                                List.of()
                                        )
                        )
                )
                .collect(
                        Collectors.toList()
                );
    }

    /**
     * Returns an Invoice only when it belongs to the
     * authenticated Shop.
     */
    public SalesInvoiceResponse getInvoiceById(
            Long invoiceId
    ) {
        validatePositiveId(
                invoiceId,
                "Invoice ID"
        );

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        SalesInvoice invoice =
                salesInvoiceRepository
                        .findByIdAndShop_Id(
                                invoiceId,
                                currentShopId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        INVOICE_NOT_FOUND
                                )
                        );

        List<SalesInvoiceItem> items =
                salesInvoiceItemRepository
                        .findAllByInvoice_IdAndInvoice_Shop_IdOrderByIdAsc(
                                invoiceId,
                                currentShopId
                        );

        return toInvoiceResponseFromEntities(
                invoice,
                items
        );
    }

    /**
     * Combines duplicate Product lines in the incoming
     * Sale request.
     */
    private LinkedHashMap<Long, Integer>
    aggregateRequestedItems(
            List<SaleItemRequest> requestedItems
    ) {
        LinkedHashMap<Long, Integer> aggregatedItems =
                new LinkedHashMap<>();

        for (
                int index = 0;
                index < requestedItems.size();
                index++
        ) {
            SaleItemRequest item =
                    requestedItems.get(
                            index
                    );

            if (item == null) {
                throw new InvalidRequestException(
                        "Sale item at position "
                                + (index + 1)
                                + " is required"
                );
            }

            Long productId =
                    item.getProductId();

            Integer quantity =
                    item.getQuantity();

            validatePositiveId(
                    productId,
                    "Product ID"
            );

            validatePositiveQuantity(
                    quantity
            );

            Integer existingQuantity =
                    aggregatedItems.get(
                            productId
                    );

            long combinedQuantity =
                    (long) (
                            existingQuantity == null
                                    ? 0
                                    : existingQuantity
                    ) + quantity;

            if (combinedQuantity > Integer.MAX_VALUE) {
                throw new InvalidRequestException(
                        "Combined sale quantity exceeds the supported limit"
                );
            }

            aggregatedItems.put(
                    productId,
                    (int) combinedQuantity
            );
        }

        return aggregatedItems;
    }

    /**
     * Locks Inventory records in Product-ID order to
     * protect stock and reduce deadlock risk.
     */
    private Map<Long, Inventory>
    lockRequestedInventories(
            Map<Long, Integer> requestedQuantities,
            Long shopId
    ) {
        List<Long> sortedProductIds =
                requestedQuantities
                        .keySet()
                        .stream()
                        .sorted(
                                Comparator.naturalOrder()
                        )
                        .toList();

        Map<Long, Inventory> lockedInventories =
                new LinkedHashMap<>();

        for (Long productId : sortedProductIds) {

            productRepository
                    .findByIdAndShop_Id(
                            productId,
                            shopId
                    )
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    PRODUCT_NOT_FOUND
                            )
                    );

            Inventory inventory =
                    inventoryRepository
                            .findForUpdateByProductIdAndShopId(
                                    productId,
                                    shopId
                            )
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            INVENTORY_NOT_FOUND
                                    )
                            );

            validateInventoryOwnership(
                    inventory,
                    productId,
                    shopId
            );

            lockedInventories.put(
                    productId,
                    inventory
            );
        }

        return lockedInventories;
    }

    private List<PreparedSaleLine>
    prepareSaleLines(
            LinkedHashMap<Long, Integer> requestedQuantities,
            Map<Long, Inventory> lockedInventories,
            Long shopId
    ) {
        List<PreparedSaleLine> preparedLines =
                new ArrayList<>(
                        requestedQuantities.size()
                );

        for (
                Map.Entry<Long, Integer> entry :
                requestedQuantities.entrySet()
        ) {
            Long productId =
                    entry.getKey();

            Integer requestedQuantity =
                    entry.getValue();

            Inventory inventory =
                    lockedInventories.get(
                            productId
                    );

            validateInventoryOwnership(
                    inventory,
                    productId,
                    shopId
            );

            if (
                    inventory.getQuantity()
                            < requestedQuantity
            ) {
                throw new InsufficientStockException(
                        INSUFFICIENT_STOCK
                );
            }

            Product product =
                    inventory.getProduct();

            BigDecimal unitPrice =
                    validateAndReturnUnitPrice(
                            product
                    );

            BigDecimal lineTotal =
                    unitPrice.multiply(
                            BigDecimal.valueOf(
                                    requestedQuantity
                            )
                    );

            validateMoneyAmount(
                    lineTotal,
                    "Sale line total"
            );

            preparedLines.add(
                    new PreparedSaleLine(
                            product,
                            inventory,
                            requestedQuantity,
                            unitPrice,
                            lineTotal
                    )
            );
        }

        return preparedLines;
    }

    private BigDecimal calculateInvoiceTotal(
            List<PreparedSaleLine> lines
    ) {
        BigDecimal total =
                BigDecimal.ZERO;

        for (PreparedSaleLine line : lines) {
            total =
                    total.add(
                            line.lineTotal()
                    );

            validateMoneyAmount(
                    total,
                    "Invoice total"
            );
        }

        return total;
    }

    /**
     * Defence-in-depth ownership validation.
     */
    private void validateInventoryOwnership(
            Inventory inventory,
            Long expectedProductId,
            Long expectedShopId
    ) {
        if (
                inventory == null
                        || inventory.getId() == null
                        || inventory.getShop() == null
                        || inventory.getShop().getId() == null
                        || !expectedShopId.equals(
                        inventory.getShop()
                                .getId()
                )
        ) {
            throw new IllegalStateException(
                    "Inventory Shop ownership is inconsistent"
            );
        }

        Product product =
                inventory.getProduct();

        if (
                product == null
                        || product.getId() == null
                        || !expectedProductId.equals(
                        product.getId()
                )
                        || product.getShop() == null
                        || product.getShop().getId() == null
                        || !expectedShopId.equals(
                        product.getShop()
                                .getId()
                )
        ) {
            throw new IllegalStateException(
                    "Inventory Product ownership is inconsistent"
            );
        }

        if (
                inventory.getQuantity() == null
                        || inventory.getQuantity() < 0
        ) {
            throw new IllegalStateException(
                    "Inventory quantity is inconsistent"
            );
        }
    }

    private BigDecimal validateAndReturnUnitPrice(
            Product product
    ) {
        BigDecimal price =
                product.getPrice();

        if (
                price == null
                        || price.signum() < 0
        ) {
            throw new IllegalStateException(
                    "Product price is inconsistent"
            );
        }

        validateMoneyAmount(
                price,
                "Product price"
        );

        return price;
    }

    private void validateMoneyAmount(
            BigDecimal value,
            String fieldName
    ) {
        if (value == null) {
            throw new InvalidRequestException(
                    fieldName + " is required"
            );
        }

        if (value.signum() < 0) {
            throw new InvalidRequestException(
                    fieldName
                            + " must not be negative"
            );
        }

        if (
                value.compareTo(
                        MAXIMUM_MONEY_AMOUNT
                ) > 0
        ) {
            throw new InvalidRequestException(
                    fieldName
                            + " exceeds the supported amount"
            );
        }

        if (
                value.stripTrailingZeros()
                        .scale() > 2
        ) {
            throw new InvalidRequestException(
                    fieldName
                            + " must not contain more than 2 decimal places"
            );
        }
    }

    private void validateSaleRequest(
            CreateSaleRequest request
    ) {
        if (request == null) {
            throw new InvalidRequestException(
                    "Sale request is required"
            );
        }

        if (
                request.getItems() == null
                        || request.getItems()
                        .isEmpty()
        ) {
            throw new InvalidRequestException(
                    "At least one sale item is required"
            );
        }
    }

    private void validatePositiveQuantity(
            Integer quantity
    ) {
        if (quantity == null) {
            throw new InvalidRequestException(
                    "Sale quantity is required"
            );
        }

        if (quantity <= 0) {
            throw new InvalidRequestException(
                    "Sale quantity must be greater than zero"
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
                    fieldName
                            + " must be greater than zero"
            );
        }
    }

    private String normalizeCustomerName(
            String customerName
    ) {
        if (
                customerName == null
                        || customerName.isBlank()
        ) {
            return DEFAULT_CUSTOMER_NAME;
        }

        String normalizedName =
                customerName.trim();

        if (
                normalizedName.length()
                        > CUSTOMER_NAME_MAX_LENGTH
        ) {
            throw new InvalidRequestException(
                    "Customer name must not exceed "
                            + CUSTOMER_NAME_MAX_LENGTH
                            + " characters"
            );
        }

        return normalizedName;
    }

    private String createTemporaryInvoiceNumber() {
        return "TMP-"
                + UUID.randomUUID();
    }

    private String buildFinalInvoiceNumber(
            Long invoiceId
    ) {
        if (invoiceId == null) {
            throw new IllegalStateException(
                    "Generated Invoice ID is missing"
            );
        }

        return "INV-" + invoiceId;
    }

    private SalesInvoiceItemResponse
    toInvoiceItemResponse(
            PreparedSaleLine line
    ) {
        SalesInvoiceItemResponse response =
                new SalesInvoiceItemResponse();

        response.setProductName(
                line.product()
                        .getName()
        );

        response.setQuantity(
                line.quantity()
        );

        response.setUnitPrice(
                line.unitPrice()
        );

        response.setLineTotal(
                line.lineTotal()
        );

        return response;
    }

    private SalesInvoiceItemResponse
    toInvoiceItemResponse(
            SalesInvoiceItem item
    ) {
        SalesInvoiceItemResponse response =
                new SalesInvoiceItemResponse();

        response.setProductName(
                item.getProduct()
                        .getName()
        );

        response.setQuantity(
                item.getQuantity()
        );

        response.setUnitPrice(
                item.getUnitPrice()
        );

        response.setLineTotal(
                item.getLineTotal()
        );

        return response;
    }

    /**
     * Builds the API response when Invoice Items have
     * already been converted into response DTOs.
     */
    private SalesInvoiceResponse toInvoiceResponse(
            SalesInvoice invoice,
            List<SalesInvoiceItemResponse> items
    ) {
        SalesInvoiceResponse response =
                new SalesInvoiceResponse();

        response.setInvoiceId(
                invoice.getId()
        );

        response.setInvoiceNumber(
                invoice.getInvoiceNumber()
        );

        response.setCustomerName(
                invoice.getCustomerName()
        );

        response.setCreatedAt(
                invoice.getCreatedAt()
        );

        response.setItems(
                items
        );

        response.setTotalAmount(
                invoice.getTotalAmount()
        );

        return response;
    }

    /**
     * Converts persisted Invoice Item entities into API
     * response DTOs before building the Invoice response.
     */
    private SalesInvoiceResponse
    toInvoiceResponseFromEntities(
            SalesInvoice invoice,
            List<SalesInvoiceItem> items
    ) {
        List<SalesInvoiceItemResponse> itemResponses =
                items.stream()
                        .map(
                                this::toInvoiceItemResponse
                        )
                        .collect(
                                Collectors.toList()
                        );

        return toInvoiceResponse(
                invoice,
                itemResponses
        );
    }

    private record PreparedSaleLine(
            Product product,
            Inventory inventory,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {
    }
}