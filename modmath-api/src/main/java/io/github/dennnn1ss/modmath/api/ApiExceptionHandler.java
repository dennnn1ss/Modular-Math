package io.github.dennnn1ss.modmath.api;

import io.github.dennnn1ss.modmath.core.ModIntException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import static io.github.dennnn1ss.modmath.api.ApiModels.ErrorResponse;

@RestControllerAdvice
public class ApiExceptionHandler {
    public record ValidationIssue(String type, List<String> loc, String msg, Object input) {}
    public record ValidationResponse(List<ValidationIssue> detail) {}

    @ExceptionHandler(ModIntException.class)
    public ResponseEntity<ErrorResponse> mathError(ModIntException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse(
                exception.getClass().getSimpleName(), exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> valueError(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse("ValidationError", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationResponse> invalidFields(MethodArgumentNotValidException exception) {
        List<ValidationIssue> issues = new ArrayList<>();
        for (var field : exception.getBindingResult().getFieldErrors()) {
            var constraint = constraintAttributes(field);
            String bound = String.valueOf(constraint.getOrDefault("value", "the limit"));
            boolean inclusive = Boolean.TRUE.equals(constraint.get("inclusive"));
            String type;
            String message;
            switch (String.valueOf(field.getCode())) {
                case "NotNull" -> { type = "missing"; message = "Field required"; }
                case "NotBlank" -> { type = "not_blank"; message = "Input must not be blank"; }
                case "NotEmpty" -> { type = "not_empty"; message = "Input must not be empty"; }
                case "Min", "DecimalMin" -> {
                    boolean greaterOrEqual = "Min".equals(field.getCode()) || inclusive;
                    type = greaterOrEqual ? "greater_than_equal" : "greater_than";
                    message = "Input should be greater than " + (greaterOrEqual ? "or equal to " : "") + bound;
                }
                case "Max", "DecimalMax" -> {
                    boolean lessOrEqual = "Max".equals(field.getCode()) || inclusive;
                    type = lessOrEqual ? "less_than_equal" : "less_than";
                    message = "Input should be less than " + (lessOrEqual ? "or equal to " : "") + bound;
                }
                case "Size" -> {
                    type = "size";
                    message = "Input size must be between " + constraint.getOrDefault("min", "the minimum")
                            + " and " + constraint.getOrDefault("max", "the maximum");
                }
                default -> {
                    type = "validation_error";
                    message = field.getDefaultMessage() == null ? "Invalid value" : field.getDefaultMessage();
                }
            }
            issues.add(new ValidationIssue(type, List.of("body", field.getField()), message, field.getRejectedValue()));
        }
        for (var error : exception.getBindingResult().getGlobalErrors()) {
            issues.add(new ValidationIssue("validation_error", List.of("body"),
                    error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage(), null));
        }
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ValidationResponse(issues));
    }

    private static java.util.Map<String, Object> constraintAttributes(org.springframework.validation.FieldError field) {
        if (field.contains(jakarta.validation.ConstraintViolation.class)) {
            jakarta.validation.ConstraintViolation<?> violation = field.unwrap(jakarta.validation.ConstraintViolation.class);
            return violation.getConstraintDescriptor().getAttributes();
        }
        return java.util.Map.of();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ValidationResponse> unreadableBody(HttpMessageNotReadableException exception) {
        var issue = new ValidationIssue("json_invalid", List.of("body"), "Invalid request body", null);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ValidationResponse(List.of(issue)));
    }
}
