package io.github.dennnn1ss.modmath.api;

import com.jayway.jsonpath.JsonPath;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NullableSolutionSchemaTest {
    @Autowired private MockMvc mvc;

    @Test
    void documentsNullableSolutionForBothEndpoints() throws Exception {
        String document = mvc.perform(get("/openapi.json"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> alternatives = JsonPath.read(document,
                "$.components.schemas.LinearCongruenceResponse.properties.solution.anyOf");
        assertTrue(alternatives.contains(Map.of("$ref", "#/components/schemas/CongruenceSolution")));
        assertTrue(alternatives.contains(Map.of("type", "null")));
        for (String endpoint : List.of("/op/linear-congruence", "/op/crt/generalized")) {
            String reference = JsonPath.read(document, "$.paths['" + endpoint
                    + "'].post.responses['200'].content['application/json'].schema['$ref']");
            assertEquals("#/components/schemas/LinearCongruenceResponse", reference);
        }
    }

    @Test
    void toleratesFilteredSchemas() {
        var customize = new OpenApiConfiguration().documentApiContracts();
        assertDoesNotThrow(() -> customize.customise(new OpenAPI()));
        assertDoesNotThrow(() -> customize.customise(new OpenAPI().components(new Components())));
        var components = new Components().addSchemas("Other", new Schema<>());
        assertDoesNotThrow(() -> customize.customise(new OpenAPI().components(components)));
        components.addSchemas("LinearCongruenceResponse", new Schema<>());
        assertDoesNotThrow(() -> customize.customise(new OpenAPI().components(components)));
    }
}
