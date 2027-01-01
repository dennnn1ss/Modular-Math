package io.github.dennnn1ss.modmath.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "modmath.limits.integer-digits=1200")
@AutoConfigureMockMvc
class IncreasedIntegerLimitTest {
    @Autowired MockMvc mvc;

    @Test
    void parserHonorsConfiguredLimitAboveJacksonDefault() throws Exception {
        String value = "9".repeat(1100);
        for (String input : new String[] {value, "\"" + value + "\""}) {
            mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"op1\":" + input + ",\"op2\":0}")).andExpect(status().isOk());
        }
    }
}
