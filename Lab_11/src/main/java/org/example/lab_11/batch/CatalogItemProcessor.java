package org.example.lab_11.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.lab_11.domain.Category;
import org.example.lab_11.domain.Product;
import org.example.lab_11.domain.Supplier;
import org.example.lab_11.repository.CategoryRepository;
import org.example.lab_11.repository.ProductRepository;
import org.example.lab_11.repository.SupplierRepository;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogItemProcessor implements ItemProcessor<CatalogCsvRow, Product> {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;

    @Override
    public Product process(CatalogCsvRow row) {
        if (row.getSku() == null || row.getSku().isBlank()) {
            throw new InvalidCatalogRowException("SKU must not be blank");
        }
        if (row.getName() == null || row.getName().isBlank()) {
            throw new InvalidCatalogRowException("Product name must not be blank for SKU=" + row.getSku());
        }

        BigDecimal price;
        int stock;
        try {
            price = new BigDecimal(row.getPrice().trim());
            stock = Integer.parseInt(row.getStock().trim());
        } catch (Exception e) {
            throw new InvalidCatalogRowException("Invalid numeric price or stock for SKU=" + row.getSku());
        }

        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidCatalogRowException("Price must be > 0 for SKU=" + row.getSku() + ", got " + price);
        }
        if (stock < 0) {
            throw new InvalidCatalogRowException("Stock must be >= 0 for SKU=" + row.getSku() + ", got " + stock);
        }

        Category category = null;
        if (row.getCategoryCode() != null && !row.getCategoryCode().isBlank()) {
            category = categoryRepository.findByCode(row.getCategoryCode().trim())
                    .orElseThrow(() -> new InvalidCatalogRowException(
                            "Unknown category code '" + row.getCategoryCode() + "' for SKU=" + row.getSku()));
        }

        Supplier supplier = null;
        if (row.getSupplierCode() != null && !row.getSupplierCode().isBlank()) {
            supplier = supplierRepository.findByCode(row.getSupplierCode().trim())
                    .orElseThrow(() -> new InvalidCatalogRowException(
                            "Unknown supplier code '" + row.getSupplierCode() + "' for SKU=" + row.getSku()));
        }

        String sku = row.getSku().trim();
        String name = row.getName().trim();

        Optional<Product> existingOpt = productRepository.findBySku(sku);
        if (existingOpt.isEmpty()) {
            Product created = new Product();
            created.setSku(sku);
            created.setName(name);
            created.setPrice(price);
            created.setStock(stock);
            created.setCategory(category);
            created.setSupplier(supplier);
            return created;
        }

        Product existing = existingOpt.get();
        boolean unchanged = Objects.equals(existing.getName(), name)
                && existing.getPrice().compareTo(price) == 0
                && Objects.equals(existing.getStock(), stock)
                && Objects.equals(existing.getCategory() != null ? existing.getCategory().getId() : null,
                category != null ? category.getId() : null)
                && Objects.equals(existing.getSupplier() != null ? existing.getSupplier().getId() : null,
                supplier != null ? supplier.getId() : null);

        if (unchanged) {
            log.debug("[BATCH-FILTER] SKU='{}' unchanged -> returning null", sku);
            return null;
        }

        existing.setName(name);
        existing.setPrice(price);
        existing.setStock(stock);
        existing.setCategory(category);
        existing.setSupplier(supplier);
        return existing;
    }
}