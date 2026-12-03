package org.example.lab_12;

import org.example.lab_12.config.ReportProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ReportProperties.class)
public class Lab12Application {
    public static void main(String[] args) {
        SpringApplication.run(Lab12Application.class, args);
    }
}