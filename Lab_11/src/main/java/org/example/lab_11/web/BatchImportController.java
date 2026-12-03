package org.example.lab_11.web;

import lombok.RequiredArgsConstructor;
import org.example.lab_11.service.BatchExecutionStatusDto;
import org.example.lab_11.service.CatalogImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/imports")
@RequiredArgsConstructor
public class BatchImportController {

    private final CatalogImportService catalogImportService;

    public record BatchStartResponse(
            String status,
            Long executionId,
            String fileName,
            boolean rerun
    ) {
    }

    @PostMapping
    public ResponseEntity<BatchStartResponse> startCsvImport(
            @RequestParam String fileName,
            @RequestParam(defaultValue = "false") boolean rerun,
            Authentication authentication) throws Exception {

        String requestedBy = authentication != null ? authentication.getName() : "unknown";
        Long executionId = catalogImportService.startImport(fileName, rerun, requestedBy);

        return ResponseEntity.accepted().body(
                new BatchStartResponse("ACCEPTED", executionId, fileName, rerun)
        );
    }

    @GetMapping("/{executionId}")
    public BatchExecutionStatusDto getImportStatus(@PathVariable Long executionId) {
        return catalogImportService.getExecutionStatus(executionId);
    }
}