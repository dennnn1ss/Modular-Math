package io.github.dennnn1ss.modmath.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CipherAlphabetValidationTest {
    @Autowired private MockMvc mvc;

    @Test
    void rejectsDuplicateUnicodeSymbolsForAllCipherEndpoints() throws Exception {
        String[] ciphers = {"caesar", "affine", "vigenere"};
        String[] keys = {"\"key\":1", "\"a\":1,\"b\":0", "\"keyword\":\"A\""};
        for (int i = 0; i < ciphers.length; i++) {
            for (String action : new String[] {"encrypt", "decrypt"}) {
                String body = "{\"text\":\"A\",\"alphabet\":\"A😀B😀\"," + keys[i] + "}";
                mvc.perform(post("/crypto/" + ciphers[i] + "/" + action)
                                .contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.error").value("ValidationError"))
                        .andExpect(jsonPath("$.detail").value(containsString("U+1F600")));
            }
        }
    }
}
