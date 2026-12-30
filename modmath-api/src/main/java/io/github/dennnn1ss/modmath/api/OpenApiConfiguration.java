package io.github.dennnn1ss.modmath.api;

import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    OpenApiCustomizer nullableCongruenceSolution() {
        return api -> {
            if (api.getComponents() == null || api.getComponents().getSchemas() == null) {
                return;
            }
            Schema<?> response = api.getComponents().getSchemas().get("LinearCongruenceResponse");
            if (response == null || response.getProperties() == null) {
                return;
            }
            Schema<?> existing = (Schema<?>) response.getProperties().get("solution");
            if (existing == null) {
                return;
            }
            Schema<?> solution = new JsonSchema().anyOf(List.of(
                    existing,
                    new JsonSchema().types(Set.of("null"))));
            response.addProperty("solution", solution);
        };
    }
}
