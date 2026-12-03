package org.example.lab_11.service;

import java.time.LocalDateTime;

public record BatchExecutionStatusDto(
        Long executionId,
        String jobName,
        String status,
        String exitCode,
        LocalDateTime startTime,
        LocalDateTime endTime,
        long readCount,
        long writeCount,
        long filterCount,
        long skipCount,
        long rollbackCount
) {
}