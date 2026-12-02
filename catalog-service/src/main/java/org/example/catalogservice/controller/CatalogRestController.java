package org.example.catalogservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.catalogservice.exception.ResourceNotFoundException;
import org.example.catalogservice.service.CatalogDataService;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/catalog")
@RequiredArgsConstructor
public class CatalogRestController {

    private final CatalogDataService catalogDataService;

    @GetMapping("/prices/{productId}")
    public ProductPriceDto getProductPrice(@PathVariable String productId) {
        return catalogDataService.getProductPrice(productId);
    }

    @GetMapping("/stocks/{productId}")
    public StockAvailabilityDto getStockAvailability(@PathVariable String productId) {
        return catalogDataService.getStockAvailability(productId);
    }

    @GetMapping("/discounts/{customerId}")
    public CustomerDiscountDto getCustomerDiscount(@PathVariable String customerId) {
        return catalogDataService.getCustomerDiscount(customerId);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}