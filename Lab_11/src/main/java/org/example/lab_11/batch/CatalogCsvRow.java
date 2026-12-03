package org.example.lab_11.batch;

import lombok.Data;

@Data
public class CatalogCsvRow {
    private String sku;
    private String name;
    private String categoryCode;
    private String supplierCode;
    private String price;
    private String stock;
}