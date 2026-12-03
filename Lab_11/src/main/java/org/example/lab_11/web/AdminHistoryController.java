package org.example.lab_11.web;

import lombok.RequiredArgsConstructor;
import org.example.lab_11.service.ProductHistoryService;
import org.example.lab_11.service.ProductHistoryService.DbAuditLogEntry;
import org.example.lab_11.service.ProductRevisionDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminHistoryController {

    private final ProductHistoryService historyService;

    @GetMapping("/products/{id}/history")
    public List<ProductRevisionDto> getProductHistory(@PathVariable Long id) {
        return historyService.getProductHistory(id);
    }

    @GetMapping("/db-audit-logs")
    public List<DbAuditLogEntry> getDbTriggerAuditLogs() {
        return historyService.getDatabaseTriggerLogs();
    }
}