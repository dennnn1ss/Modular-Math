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
            boolean missing = "NotNull".equals(field.getCode());
            String type = missing ? "missing" : "greater_than";
            String message = missing ? "Field required" : "Input should be greater than 1";
            issues.add(new ValidationIssue(type, List.of("body", field.getField()), message, field.getRejectedValue()));
        }
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ValidationResponse(issues));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ValidationResponse> unreadableBody(HttpMessageNotReadableException exception) {
        var issue = new ValidationIssue("json_invalid", List.of("body"), "Invalid request body", null);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ValidationResponse(List.of(issue)));
    }
}
