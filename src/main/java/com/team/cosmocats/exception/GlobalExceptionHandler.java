package com.team.cosmocats.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleMissingResource(ResourceNotFoundException exception) {
        return createProblem(HttpStatus.NOT_FOUND, "Resource not found", exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataConflict(DataIntegrityViolationException exception) {
        return createProblem(HttpStatus.CONFLICT, "Data conflict", "A unique value or referenced resource conflicts with this operation");
    }

    @ExceptionHandler({IllegalStateException.class, IllegalArgumentException.class})
    public ProblemDetail handleInvalidState(RuntimeException exception) {
        return createProblem(HttpStatus.CONFLICT, "Invalid operation", exception.getMessage());
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException e) {
        return createProblem(
                HttpStatus.NOT_FOUND,
                "Product Not Found",
                e.getMessage());
    }
    
    @ExceptionHandler(CategoryNotFoundException.class)
    public ProblemDetail handleCategoryNotFound(CategoryNotFoundException e) {
        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid category",
                e.getMessage()
        );
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleInvalidRequestBody(MethodArgumentNotValidException e) {
        var detail = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::validationMessage)
                .collect(Collectors.joining("; "));
        
        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                detail
        );
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleInvalidMethodArguments(
            HandlerMethodValidationException exception
    ) {
        var detail = exception.getAllErrors()
                .stream()
                .map(this::validationMessage)
                .collect(Collectors.joining("; "));

        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                detail
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableRequestBody(
            HttpMessageNotReadableException exception
    ) {
        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid request body",
                "Request body is missing or contains malformed JSON"
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(
            MethodArgumentTypeMismatchException exception
    ) {
        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid parameter",
                "Parameter '%s' has an invalid value"
                        .formatted(exception.getName())
        );
    }
    
    private String validationMessage(MessageSourceResolvable error) {
        var message = Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value");
        return error instanceof FieldError fieldError
                ? fieldError.getField() + ": " + message
                : message;
    }

    private ProblemDetail createProblem(HttpStatus status, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
