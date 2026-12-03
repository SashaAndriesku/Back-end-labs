package org.example.lab_11.batch;

import lombok.extern.slf4j.Slf4j;
import org.example.lab_11.domain.Product;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class CatalogBatchListeners implements JobExecutionListener, SkipListener<CatalogCsvRow, Product> {

    @Override
    public void beforeJob(JobExecution jobExecution) {
        SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "batch:catalogImport", null, List.of()
                )
        );
        log.info("[BATCH-IDENTITY] Set SecurityContext identity to 'batch:catalogImport' for executionId={}",
                jobExecution.getId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        SecurityContextHolder.clearContext();
        log.info("[BATCH-IDENTITY] Cleared SecurityContext after executionId={}, status={}",
                jobExecution.getId(), jobExecution.getStatus());
    }

    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException parseEx) {
            log.warn("[BATCH-SKIP-READ] Line #{}: failed to parse CSV row -> {}",
                    parseEx.getLineNumber(), parseEx.getMessage());
        } else {
            log.warn("[BATCH-SKIP-READ] Read error -> {}", t.getMessage());
        }
    }

    @Override
    public void onSkipInProcess(CatalogCsvRow item, Throwable t) {
        log.warn("[BATCH-SKIP-PROCESS] SKU='{}' (row={}): skipped due to rule violation -> {}",
                item.getSku(), item, t.getMessage());
    }

    @Override
    public void onSkipInWrite(Product item, Throwable t) {
        log.warn("[BATCH-SKIP-WRITE] SKU='{}': skipped on write -> {}",
                item.getSku(), t.getMessage());
    }
}