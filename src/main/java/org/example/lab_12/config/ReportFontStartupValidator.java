package org.example.lab_12.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class ReportFontStartupValidator {

    private final ReportProperties properties;

    public ReportFontStartupValidator(ReportProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void validateFontsAndStorage() {
        verifyFont(properties.regularFontPath(), "Regular font");
        verifyFont(properties.boldFontPath(), "Bold font");

        try {
            Files.createDirectories(Path.of(properties.storageDir()));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create reports storage directory: " + properties.storageDir(), e);
        }
    }

    private void verifyFont(String classpathLocation, String label) {
        String normalized = classpathLocation.startsWith("/") ? classpathLocation.substring(1) : classpathLocation;
        ClassPathResource resource = new ClassPathResource(normalized);
        if (!resource.exists()) {
            throw new IllegalStateException(label + " not found in classpath: " + classpathLocation);
        }
        try (InputStream in = resource.getInputStream()) {
            if (in.read() == -1) {
                throw new IllegalStateException(label + " is empty: " + classpathLocation);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read font: " + classpathLocation, e);
        }
    }
}