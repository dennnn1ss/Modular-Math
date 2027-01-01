package io.github.dennnn1ss.modmath.api;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Autowired;

@Configuration
public class OpenApiConfiguration {
    private final ApiLimits limits;

    public OpenApiConfiguration() {
        this(new ApiLimits(1048576, 1000, 128, 128, 128, 16384, 4096, 4096));
    }

    @Autowired
    public OpenApiConfiguration(ApiLimits limits) {
        this.limits = limits;
    }
    @Bean
    OpenApiCustomizer documentApiContracts() {
        return api -> {
            if (api.getComponents() == null || api.getComponents().getSchemas() == null) {
                return;
            }
            var schemas = api.getComponents().getSchemas();
            Schema<?> response = schemas.get("LinearCongruenceResponse");
            if (response != null && response.getProperties() != null) {
                Schema<?> existing = (Schema<?>) response.getProperties().get("solution");
                if (existing != null && existing.getAnyOf() == null) {
                    response.addProperty("solution", new JsonSchema().anyOf(List.of(
                            existing, new JsonSchema().types(Set.of("null")))));
                }
            }
            Schema<?> request = schemas.get("LinearSystemRequest");
            if (request != null && request.getProperties() != null) {
                Schema<?> coefficients = (Schema<?>) request.getProperties().get("coefficients");
                if (coefficients != null) {
                    coefficients.setMaxItems(limits.linearDimension());
                    if (coefficients.getItems() != null) {
                        coefficients.getItems().setMaxItems(limits.linearDimension());
                    }
                }
                Schema<?> constants = (Schema<?>) request.getProperties().get("constants");
                if (constants != null) {
                    constants.setMaxItems(limits.linearDimension());
                }
            }
            Schema<?> crt = schemas.get("CRTRequest");
            if (crt != null && crt.getProperties() != null) {
                for (String field : List.of("remainders", "moduli")) {
                    Schema<?> array = (Schema<?>) crt.getProperties().get(field);
                    if (array != null) array.setMaxItems(limits.crtCount());
                }
            }
            documentCipherLengths(schemas.get("CaesarRequest"));
            documentCipherLengths(schemas.get("AffineRequest"));
            documentCipherLengths(schemas.get("VigenereRequest"));
            for (String name : List.of("Operation", "UnaryOperation", "IntOperation", "CRTRequest",
                    "LinearCongruenceRequest", "LinearSystemRequest", "CaesarRequest", "AffineRequest")) {
                documentIntegerInputs(schemas.get(name));
            }
            if (request != null && request.getProperties() != null) {
                Schema<?> mod = (Schema<?>) request.getProperties().get("mod");
                if (mod != null) {
                    mod.setDescription("Prime modulus. At most " + limits.linearModulusDigits()
                            + " decimal digits, also subject to the general integer limit of "
                            + limits.integerDigits() + ".");
                }
            }
            documentErrors(api);
            documentBodyLimit(api);
        };
    }

    private void documentCipherLengths(Schema<?> schema) {
        if (schema == null || schema.getProperties() == null) return;
        for (String field : List.of("text", "alphabet", "keyword")) {
            Schema<?> property = (Schema<?>) schema.getProperties().get(field);
            if (property == null) continue;
            int max = switch (field) {
                case "text" -> limits.textLength();
                case "alphabet" -> limits.alphabetLength();
                default -> limits.keywordLength();
            };
            property.setMaxLength(max);
            property.setDescription("At most " + max + " UTF-16 code units.");
        }
    }

    private void documentIntegerInputs(Schema<?> schema) {
        if (schema == null) return;
        if ("integer".equals(schema.getType()) || schema.getTypes() != null && schema.getTypes().contains("integer")) {
            schema.setDescription("Canonical input is a JSON integer. The JSON mapper also accepts numeric strings, "
                    + "integral numbers and booleans (true = 1, false = 0). At most " + limits.integerDigits()
                    + " mantissa and expanded integer digits, with exponent magnitude at most " + limits.integerDigits() + ".");
        }
        if (schema.getProperties() != null) {
            schema.getProperties().values().forEach(value -> documentIntegerInputs((Schema<?>) value));
        }
        documentIntegerInputs(schema.getItems());
    }

    private void documentBodyLimit(OpenAPI api) {
        if (api.getPaths() == null) return;
        api.getPaths().forEach((path, item) -> {
            if (!isMathOrCipherPath(path) || item.getPost() == null) return;
            var operation = item.getPost();
            String description = operation.getDescription();
            String limit = "Request bodies are limited to " + limits.bodyBytes()
                    + " bytes. Duplicate JSON field names are rejected with HTTP 422.";
            operation.setDescription(description == null ? limit : description + "\n\n" + limit);
        });
    }

    private static void documentErrors(OpenAPI api) {
        if (api.getPaths() == null || api.getComponents() == null) {
            return;
        }
        boolean found = api.getPaths().entrySet().stream().anyMatch(entry ->
                isMathOrCipherPath(entry.getKey()) && entry.getValue().getPost() != null);
        if (!found) {
            return;
        }
        Components components = api.getComponents();
        var converters = ModelConverters.getInstance(true);
        converters.readAll(ApiModels.ErrorResponse.class).forEach((name, schema) -> {
            if (!components.getSchemas().containsKey(name)) components.addSchemas(name, schema);
        });
        converters.readAll(ApiExceptionHandler.ValidationResponse.class).forEach((name, schema) -> {
            if (!components.getSchemas().containsKey(name)) components.addSchemas(name, schema);
        });
        api.getPaths().forEach((path, item) -> {
            if (!isMathOrCipherPath(path) || item.getPost() == null) {
                return;
            }
            var operation = item.getPost();
            if (operation.getResponses() == null) {
                operation.setResponses(new ApiResponses());
            }
            ApiResponse success = operation.getResponses().get("200");
            if (success != null && success.getContent() != null) {
                Content content = success.getContent();
                MediaType generated = content.remove("*/*");
                if (generated != null && !content.containsKey("application/json")) {
                    content.addMediaType("application/json", generated);
                }
            }
            operation.getResponses().addApiResponse("400", errorResponse(
                    "Invalid mathematical operation or request values", "ErrorResponse"));
            operation.getResponses().addApiResponse("413", errorResponse(
                    "Request body exceeds the configured byte limit", "ErrorResponse"));
            operation.getResponses().addApiResponse("422", errorResponse(
                    "Request field validation failed or the JSON body could not be read", "ValidationResponse"));
        });
    }

    private static boolean isMathOrCipherPath(String path) {
        return path.startsWith("/op/") || path.startsWith("/crypto/");
    }

    private static ApiResponse errorResponse(String description, String schema) {
        return new ApiResponse().description(description).content(new Content().addMediaType(
                "application/json", new MediaType().schema(ref(schema))));
    }

    private static Schema<?> ref(String name) {
        return new Schema<>().$ref("#/components/schemas/" + name);
    }

}
