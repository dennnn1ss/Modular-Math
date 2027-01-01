package io.github.dennnn1ss.modmath.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DuplicateJsonFieldsTest {
    @Autowired MockMvc mvc;

    @Test
    void rejectsDuplicateModulusEvenWhenValuesAgree() throws Exception {
        for (String body : new String[] {
                "{\"op1\":1,\"mod\":7,\"mod\":11}",
                "{\"op1\":1,\"mod\":7,\"mod\":7}"}) {
            mvc.perform(post("/op/normalize").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.detail[0].type").value("json_invalid"));
        }
    }

    @Test
    void rejectsDuplicateCipherFields() throws Exception {
        mvc.perform(post("/crypto/caesar/encrypt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"A\",\"key\":1,\"key\":2}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/crypto/caesar/encrypt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"A\",\"key\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result").value("B"));
    }

    @Test
    void rejectsTrailingJsonDocuments() throws Exception {
        for (String trailing : new String[] {"{}", "true", "[]", "}"}) {
            mvc.perform(post("/op/normalize").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"op1\":1,\"mod\":7} " + trailing))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.detail[0].type").value("json_invalid"));
        }
    }
}
