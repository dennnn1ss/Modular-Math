package io.github.dennnn1ss.modmath.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
class LinearSystemLimitsTest {
    @Autowired private MockMvc mvc;

    @Test
    void acceptsBoundaryDimensions() throws Exception {
        request(Collections.nCopies(128, Collections.nCopies(128, 0)), Collections.nCopies(128, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("multiple"));
    }

    @Test
    void rejectsTooManyRowsOrColumns() throws Exception {
        assertLimitError(Collections.nCopies(129, List.of(1)), Collections.nCopies(129, 1));
        assertLimitError(List.of(Collections.nCopies(129, 1)), List.of(1));
        List<List<Integer>> ragged = new ArrayList<>();
        ragged.add(List.of(1));
        ragged.add(Collections.nCopies(129, 1));
        assertLimitError(ragged, List.of(1, 1));
    }

    private org.springframework.test.web.servlet.ResultActions request(
            List<List<Integer>> coefficients, List<Integer> constants) throws Exception {
        String body = "{\"coefficients\":" + coefficients + ",\"constants\":" + constants + ",\"mod\":7}";
        return mvc.perform(post("/op/linear-system").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void assertLimitError(List<List<Integer>> coefficients, List<Integer> constants) throws Exception {
        request(coefficients, constants)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ValidationError"))
                .andExpect(jsonPath("$.detail").value("Linear system must have at most 128 rows and columns"));
    }
}
