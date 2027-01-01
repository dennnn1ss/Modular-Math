package io.github.dennnn1ss.modmath.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "modmath.limits.body-bytes=256",
        "modmath.limits.integer-digits=3",
        "modmath.limits.linear-dimension=2",
        "modmath.limits.linear-modulus-digits=2",
        "modmath.limits.crt-count=2",
        "modmath.limits.text-length=3",
        "modmath.limits.alphabet-length=4",
        "modmath.limits.keyword-length=2"
})
@AutoConfigureMockMvc
class ConfiguredLimitsTest {
    @Autowired MockMvc mvc;

    @Test
    void appliesConfiguredLimitsAndDocumentsThem() throws Exception {
        mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON)
                .content("{\"op1\":\"1e2\",\"op2\":0}")).andExpect(status().isOk());
        mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON)
                .content("{\"op1\":\"1e3\",\"op2\":0}")).andExpect(status().isUnprocessableContent());
        mvc.perform(post("/op/crt").contentType(MediaType.APPLICATION_JSON)
                .content("{\"remainders\":[0,0,0],\"moduli\":[2,3,5]}")).andExpect(status().isBadRequest());
        mvc.perform(post("/op/linear-system").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coefficients\":[[1]],\"constants\":[1],\"mod\":97}")).andExpect(status().isOk());
        mvc.perform(post("/op/linear-system").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coefficients\":[[1]],\"constants\":[1],\"mod\":101}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Linear system modulus must have at most 2 digits"));
        mvc.perform(post("/op/linear-system").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coefficients\":[[1]],\"constants\":[1],\"mod\":1000}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/op/linear-system").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coefficients\":[[0,0,0]],\"constants\":[0],\"mod\":7}")).andExpect(status().isBadRequest());
        mvc.perform(post("/crypto/vigenere/encrypt").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"ABCD\",\"alphabet\":\"AB\",\"keyword\":\"A\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/crypto/vigenere/encrypt").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"A\",\"alphabet\":\"AB\",\"keyword\":\"AAA\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON)
                .content(" ".repeat(257))).andExpect(status().isPayloadTooLarge());
        mvc.perform(get("/openapi.json")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.CRTRequest.properties.moduli.maxItems").value(2))
                .andExpect(jsonPath("$.components.schemas.LinearSystemRequest.properties.mod.description").value(
                        org.hamcrest.Matchers.containsString("At most 2")))
                .andExpect(jsonPath("$.components.schemas.LinearSystemRequest.properties.coefficients.maxItems").value(2))
                .andExpect(jsonPath("$.components.schemas.VigenereRequest.properties.text.maxLength").value(3))
                .andExpect(jsonPath("$.components.schemas.VigenereRequest.properties.alphabet.maxLength").value(4))
                .andExpect(jsonPath("$.components.schemas.VigenereRequest.properties.keyword.maxLength").value(2))
                .andExpect(jsonPath("$.paths['/op/gcd'].post.responses['413']").exists());
    }
}
