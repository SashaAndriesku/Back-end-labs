package org.example.lab_11.service;

import org.example.lab_11.batch.CatalogBatchConfig;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CatalogImportService {

    private final JobLauncher asyncJobLauncher;
    private final Job catalogImportJob;
    private final JobRepository jobRepository;
    private final Path importBaseDir;
    private final Set<String> importedFiles = ConcurrentHashMap.newKeySet();

    public CatalogImportService(
            @Qualifier("asyncJobLauncher") JobLauncher asyncJobLauncher,
            Job catalogImportJob,
            JobRepository jobRepository,
            @Value("${app.batch.import-dir:./imports}") String importDir) {
        this.asyncJobLauncher = asyncJobLauncher;
        this.catalogImportJob = catalogImportJob;
        this.jobRepository = jobRepository;
        this.importBaseDir = Paths.get(importDir).toAbsolutePath().normalize();
    }

    public Long startImport(String fileName, boolean rerun, String requestedBy) throws Exception {
        Path safeFilePath = resolveSafeImportPath(fileName);

        if (!Files.exists(safeFilePath) || !Files.isRegularFile(safeFilePath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CSV file not found: " + fileName);
        }

        String normalizedFileParam = safeFilePath.toString();

        if (!rerun && importedFiles.contains(normalizedFileParam) && hasAnyCompletedExecution()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "File '" + fileName + "' has already been imported. Pass rerun=true to force re-import."
            );
        }

        CatalogBatchConfig.CURRENT_IMPORT_FILE.set(normalizedFileParam);
        importedFiles.add(normalizedFileParam);

        JobParameters params = rerun
                ? new JobParametersBuilder().addString("rerunId", UUID.randomUUID().toString()).toJobParameters()
                : new JobParameters();
        System.out.println("Launching catalogImportJob | rerun=" + rerun + " | identifying=" + params.getIdentifyingParameters());

        JobExecution execution = asyncJobLauncher.run(catalogImportJob, params);
        return execution.getId();
    }

    public BatchExecutionStatusDto getExecutionStatus(Long executionId) {
        JobExecution execution = jobRepository.getJobExecution(executionId);
        if (execution == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job execution not found: " + executionId);
        }

        long readCount = 0;
        long writeCount = 0;
        long filterCount = 0;
        long skipCount = 0;
        long rollbackCount = 0;

        for (StepExecution step : execution.getStepExecutions()) {
            readCount += step.getReadCount();
            writeCount += step.getWriteCount();
            filterCount += step.getFilterCount();
            skipCount += step.getSkipCount();
            rollbackCount += step.getRollbackCount();
        }

        return new BatchExecutionStatusDto(
                execution.getId(),
                execution.getJobInstance().getJobName(),
                execution.getStatus().name(),
                execution.getExitStatus().getExitCode(),
                execution.getStartTime(),
                execution.getEndTime(),
                readCount,
                writeCount,
                filterCount,
                skipCount,
                rollbackCount
        );
    }

    private Path resolveSafeImportPath(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fileName must not be blank");
        }
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid file name (path traversal attempt detected): " + fileName
            );
        }
        Path resolved = importBaseDir.resolve(fileName).normalize();
        if (!resolved.startsWith(importBaseDir)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Resolved path escapes allowed import directory"
            );
        }
        return resolved;
    }

    private boolean hasAnyCompletedExecution() {
        List<JobInstance> instances = jobRepository.findJobInstances("catalogImportJob");
        for (JobInstance instance : instances) {
            List<JobExecution> executions = jobRepository.getJobExecutions(instance);
            for (JobExecution exec : executions) {
                if (exec.getStatus() == BatchStatus.COMPLETED
                        || exec.getStatus() == BatchStatus.STARTED
                        || exec.getStatus() == BatchStatus.STARTING) {
                    return true;
                }
            }
        }
        return false;
    }
}