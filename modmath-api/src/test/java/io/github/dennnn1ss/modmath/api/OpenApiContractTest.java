package io.github.dennnn1ss.modmath.api;

import com.jayway.jsonpath.JsonPath;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {
    @Autowired private MockMvc mvc;

    @Test
    void documentsErrorsAndRequestConstraints() throws Exception {
        String document = mvc.perform(get("/openapi.json"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String version = JsonPath.read(document, "$.openapi");
        assertTrue(version.startsWith("3.1."));
        Map<String, Object> paths = JsonPath.read(document, "$.paths");
        List<String> endpoints = paths.keySet().stream()
                .filter(path -> path.startsWith("/op/") || path.startsWith("/crypto/")).toList();
        assertEquals(19, endpoints.size());
        for (String endpoint : endpoints) {
            Map<String, Object> content = JsonPath.read(document, "$.paths['" + endpoint
                    + "'].post.responses['200'].content");
            assertEquals(java.util.Set.of("application/json"), content.keySet(), endpoint);
            String successReference = JsonPath.read(document, "$.paths['" + endpoint
                    + "'].post.responses['200'].content['application/json'].schema['$ref']");
            assertTrue(successReference.startsWith("#/components/schemas/"), endpoint);
            for (var response : Map.of("400", "ErrorResponse", "422", "ValidationResponse").entrySet()) {
                String reference = JsonPath.read(document, "$.paths['" + endpoint
                        + "'].post.responses['" + response.getKey() + "'].content['application/json'].schema['$ref']");
                assertEquals("#/components/schemas/" + response.getValue(), reference, endpoint);
            }
        }
        assertEquals(128, (int) JsonPath.read(document,
                "$.components.schemas.LinearSystemRequest.properties.coefficients.maxItems"));
        assertEquals(128, (int) JsonPath.read(document,
                "$.components.schemas.LinearSystemRequest.properties.coefficients.items.maxItems"));
        assertEquals(128, (int) JsonPath.read(document,
                "$.components.schemas.LinearSystemRequest.properties.constants.maxItems"));
        assertEquals(List.of("unique", "multiple", "inconsistent"), JsonPath.read(document,
                "$.components.schemas.LinearSystemResponse.properties.status.enum"));
        for (String request : List.of("CaesarRequest", "AffineRequest", "VigenereRequest")) {
            assertEquals("ABCDEFGHIJKLMNOPQRSTUVWXYZ", JsonPath.read(document,
                    "$.components.schemas." + request + ".properties.alphabet.default"));
        }
        assertEquals("#/components/schemas/ValidationIssue", JsonPath.read(document,
                "$.components.schemas.ValidationResponse.properties.detail.items['$ref']"));
        assertEquals("string", JsonPath.read(document,
                "$.components.schemas.ErrorResponse.properties.error.type"));
        Map<String, Object> inputSchema = JsonPath.read(document,
                "$.components.schemas.ValidationIssue.properties.input");
        assertFalse(inputSchema.containsKey("type"));
        assertEquals("integer", JsonPath.read(document,
                "$.components.schemas.Operation.properties.op1.type"));
        String integerDescription = JsonPath.read(document,
                "$.components.schemas.Operation.properties.op1.description");
        assertTrue(integerDescription.contains("booleans"));
        String egcd = JsonPath.read(document, "$.paths['/op/egcd'].post.description");
        assertTrue(egcd.contains("floor division"));
    }

    @Test
    void checksIntegerInputCoercion() throws Exception {
        for (var entry : Map.of("\"3\"", 3, "3.0", 3, "true", 1, "false", 6).entrySet()) {
            mvc.perform(post("/op/gcd").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content("{\"op1\":" + entry.getKey() + ",\"op2\":6}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.result").value(entry.getValue()));
        }
    }

    @Test
    void customizesOnlyVisibleMathAndCipherPaths() {
        var math = new Operation();
        var schema = new Schema<>().$ref("#/components/schemas/Other");
        var media = new MediaType().schema(schema);
        math.responses(new ApiResponses().addApiResponse("200", new ApiResponse()
                .content(new Content().addMediaType("*/*", media))));
        var other = new Operation().responses(new ApiResponses().addApiResponse("200", new ApiResponse()
                .content(new Content().addMediaType("*/*", new MediaType().schema(schema)))));
        var api = new OpenAPI().components(new Components().addSchemas("Other", new Schema<>()))
                .paths(new Paths().addPathItem("/op/gcd", new PathItem().post(math))
                        .addPathItem("/other", new PathItem().post(other)));
        var customize = new OpenApiConfiguration().documentApiContracts();
        customize.customise(api);
        assertEquals(2, api.getPaths().size());
        assertNotNull(math.getResponses().get("400"));
        assertNotNull(math.getResponses().get("422"));
        assertSame(media, math.getResponses().get("200").getContent().get("application/json"));
        assertSame(schema, media.getSchema());
        assertFalse(math.getResponses().get("200").getContent().containsKey("*/*"));
        assertTrue(other.getResponses().get("200").getContent().containsKey("*/*"));
        assertNull(other.getResponses().get("400"));
        assertTrue(api.getComponents().getSchemas().containsKey("ValidationIssue"));
    }

    @Test
    void documentingJsonDoesNotChangeRuntimeContentNegotiation() throws Exception {
        mvc.perform(post("/op/gcd").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .accept(org.springframework.http.MediaType.TEXT_PLAIN)
                        .content("{\"op1\":6,\"op2\":4}"))
                .andExpect(status().isNotAcceptable());
    }
}
