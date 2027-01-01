package io.github.dennnn1ss.modmath.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CipherUnicodeValidationTest {
    @Autowired private MockMvc mvc;

    @Test
    void rejectsEscapedIsolatedSurrogatesInRequests() throws Exception {
        String[] ciphers = {"caesar", "affine", "vigenere"};
        String[] keys = {"\"key\":1", "\"a\":1,\"b\":0", "\"keyword\":\"A\""};
        for (String invalid : new String[] {"\\ud800", "\\udc00", "A\\ud800B\\udc00"}) {
            for (int i = 0; i < ciphers.length; i++) {
                for (String action : new String[] {"encrypt", "decrypt"}) {
                    for (String field : new String[] {"alphabet", "text"}) {
                        String body = "{\"text\":\"" + (field.equals("text") ? invalid : "A")
                                + "\",\"alphabet\":\"" + (field.equals("alphabet") ? invalid : "AB")
                                + "\"," + keys[i] + "}";
                        mvc.perform(post("/crypto/" + ciphers[i] + "/" + action)
                                        .contentType(MediaType.APPLICATION_JSON).content(body))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("ValidationError"));
                    }
                }
            }
            mvc.perform(post("/crypto/vigenere/encrypt").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\":\"A\",\"alphabet\":\"AB\",\"keyword\":\"" + invalid + "\"}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("ValidationError"));
        }
    }
}
