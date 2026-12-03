package org.example.lab_11.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.example.lab_11.domain.Category;
import org.example.lab_11.domain.Product;
import org.example.lab_11.domain.Supplier;
import org.example.lab_11.repository.CategoryRepository;
import org.example.lab_11.repository.ProductRepository;
import org.example.lab_11.repository.SupplierRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogCrudController {

    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final JdbcTemplate jdbcTemplate;

    public record CategoryRequest(
            @NotBlank String code,
            @NotBlank String name,
            String description
    ) {
    }

    public record SupplierRequest(
            @NotBlank String code,
            @NotBlank String name,
            String contactEmail
    ) {
    }

    public record ProductRequest(
            @NotBlank String sku,
            @NotBlank String name,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            @NotNull @Min(0) Integer stock,
            String categoryCode,
            String supplierCode
    ) {
    }

    public record ProductResponse(
            Long id,
            String sku,
            String name,
            BigDecimal price,
            Integer stock,
            Long categoryId,
            Long supplierId,
            Instant createdAt,
            String createdBy,
            Instant updatedAt,
            String updatedBy
    ) {
        public static ProductResponse from(Product p) {
            return new ProductResponse(
                    p.getId(),
                    p.getSku(),
                    p.getName(),
                    p.getPrice(),
                    p.getStock(),
                    p.getCategory() != null ? p.getCategory().getId() : null,
                    p.getSupplier() != null ? p.getSupplier().getId() : null,
                    p.getCreatedAt(),
                    p.getCreatedBy(),
                    p.getUpdatedAt(),
                    p.getUpdatedBy()
            );
        }
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Category createCategory(@Valid @RequestBody CategoryRequest req) {
        Category c = new Category();
        c.setCode(req.code().trim());
        c.setName(req.name().trim());
        c.setDescription(req.description());
        return categoryRepository.save(c);
    }

    @GetMapping("/categories")
    @Transactional(readOnly = true)
    public List<Category> listCategories() {
        return categoryRepository.findAll();
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Supplier createSupplier(@Valid @RequestBody SupplierRequest req) {
        Supplier s = new Supplier();
        s.setCode(req.code().trim());
        s.setName(req.name().trim());
        s.setContactEmail(req.contactEmail());
        return supplierRepository.save(s);
    }

    @GetMapping("/suppliers")
    @Transactional(readOnly = true)
    public List<Supplier> listSuppliers() {
        return supplierRepository.findAll();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest req) {
        Product p = new Product();
        p.setSku(req.sku().trim());
        p.setName(req.name().trim());
        p.setPrice(req.price());
        p.setStock(req.stock());

        if (req.categoryCode() != null && !req.categoryCode().isBlank()) {
            Category category = categoryRepository.findByCode(req.categoryCode().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown categoryCode"));
            p.setCategory(category);
        }

        if (req.supplierCode() != null && !req.supplierCode().isBlank()) {
            Supplier supplier = supplierRepository.findByCode(req.supplierCode().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown supplierCode"));
            p.setSupplier(supplier);
        }

        return ProductResponse.from(productRepository.save(p));
    }

    @PutMapping("/products/{id}")
    @Transactional
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));

        p.setSku(req.sku().trim());
        p.setName(req.name().trim());
        p.setPrice(req.price());
        p.setStock(req.stock());

        if (req.categoryCode() != null && !req.categoryCode().isBlank()) {
            Category category = categoryRepository.findByCode(req.categoryCode().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown categoryCode"));
            p.setCategory(category);
        }

        if (req.supplierCode() != null && !req.supplierCode().isBlank()) {
            Supplier supplier = supplierRepository.findByCode(req.supplierCode().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown supplierCode"));
            p.setSupplier(supplier);
        }

        return ProductResponse.from(productRepository.save(p));
    }

    @PatchMapping("/products/{id}/stock")
    @Transactional
    public ProductResponse updateStock(@PathVariable Long id, @RequestParam Integer stock) {
        if (stock < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock must be >= 0");
        }
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));
        p.setStock(stock);
        return ProductResponse.from(productRepository.save(p));
    }

    @GetMapping("/products")
    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts() {
        return productRepository.findAll().stream().map(ProductResponse::from).toList();
    }

    @PostMapping("/demo/unauthenticated")
    @Transactional
    public Category createWithoutAuthentication() {
        Category c = new Category();
        c.setCode("UNAUTH-" + System.currentTimeMillis());
        c.setName("Unauthenticated Test");
        return categoryRepository.save(c);
    }

    @PostMapping("/demo/direct-sql-price")
    @Transactional
    public Map<String, Object> updatePriceViaDirectSql(@RequestParam String sku,
                                                       @RequestParam BigDecimal newPrice) {
        int updated = jdbcTemplate.update(
                "UPDATE products SET price = ? WHERE sku = ?",
                newPrice,
                sku
        );
        return Map.of("sku", sku, "newPrice", newPrice, "updatedRows", updated);
    }
}