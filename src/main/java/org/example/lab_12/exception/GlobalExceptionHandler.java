package org.example.lab_12.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Документ або сутність не знайдено");
        return pd;
    }

    @ExceptionHandler(ReportLimitExceededException.class)
    public ProblemDetail handleLimit(ReportLimitExceededException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setTitle("Перевищено ліміт записів для PDF-звіту");
        return pd;
    }

    @ExceptionHandler(ReportGenerationException.class)
    public ProblemDetail handleReportError(ReportGenerationException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
        pd.setTitle("Помилка формування PDF-документа");
        return pd;
    }
}