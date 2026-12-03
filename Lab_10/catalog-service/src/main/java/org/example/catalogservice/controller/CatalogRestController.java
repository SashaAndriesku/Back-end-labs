package org.example.catalogservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.catalogservice.exception.ResourceNotFoundException;
import org.example.catalogservice.exception.TemporaryCatalogFailureException;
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
    public ProductPriceDto getPrice(@PathVariable String productId) {
        return catalogDataService.getPrice(productId);
    }

    @GetMapping("/stocks/{productId}")
    public StockAvailabilityDto getStock(@PathVariable String productId) {
        return catalogDataService.getStock(productId);
    }

    @GetMapping("/discounts/{customerId}")
    public CustomerDiscountDto getDiscount(@PathVariable String customerId) {
        return catalogDataService.getDiscount(customerId);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(TemporaryCatalogFailureException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ProblemDetail handleTemporaryFailure(TemporaryCatalogFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }
}