package io.github.dennnn1ss.modmath.api;

import jakarta.validation.Validation;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.validation.DataBinder;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {
    static class Input {
        @NotNull String required;
        @NotBlank String blank = " ";
        @DecimalMin(value = "10", inclusive = false) BigDecimal decimal = BigDecimal.TEN;
        @Min(3) int min = 2;
        @Max(9) int max = 10;
        @Size(min = 2, max = 4) String size = "";
        @Pattern(regexp = "A") String pattern = "B";
    }

    void endpoint(Input input) {}

    @Test
    void mapsConstraintTypesAndBoundsWithFallback() throws Exception {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var binder = new DataBinder(new Input(), "input");
            binder.initDirectFieldAccess();
            new SpringValidatorAdapter(factory.getValidator()).validate(binder.getTarget(), binder.getBindingResult());
            var parameter = new MethodParameter(getClass().getDeclaredMethod("endpoint", Input.class), 0);
            var response = new ApiExceptionHandler().invalidFields(
                    new MethodArgumentNotValidException(parameter, binder.getBindingResult()));
            assertEquals(422, response.getStatusCode().value());
            var issues = response.getBody().detail().stream().collect(Collectors.toMap(
                    issue -> issue.loc().get(1), Function.identity()));
            assertEquals("missing", issues.get("required").type());
            assertEquals("not_blank", issues.get("blank").type());
            assertEquals("greater_than", issues.get("decimal").type());
            assertEquals("Input should be greater than 10", issues.get("decimal").msg());
            assertEquals("greater_than_equal", issues.get("min").type());
            assertEquals("Input should be greater than or equal to 3", issues.get("min").msg());
            assertEquals("less_than_equal", issues.get("max").type());
            assertEquals("Input should be less than or equal to 9", issues.get("max").msg());
            assertEquals("size", issues.get("size").type());
            assertEquals("Input size must be between 2 and 4", issues.get("size").msg());
            assertEquals("validation_error", issues.get("pattern").type());
        }
    }
}
