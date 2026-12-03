package org.example.lab_12.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.reports")
public record ReportProperties(
        String zoneId,
        int pdfMaxRows,
        int csvPageSize,
        String storageDir,
        String regularFontPath,
        String boldFontPath
) {
}