package io.github.dennnn1ss.modmath.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {
    @Autowired private MockMvc mvc;

    @Test
    void modularOperations() throws Exception {
        check("/op/add", """
                {"op1":5,"op2":3,"mod":7}
                """, "1", "7");
        check("/op/sub", "{\"op1\":1,\"op2\":3,\"mod\":7}", "5", "7");
        check("/op/mul", "{\"op1\":5,\"op2\":3,\"mod\":7}", "1", "7");
        check("/op/div", "{\"op1\":5,\"op2\":3,\"mod\":7}", "4", "7");
        check("/op/pow", "{\"op1\":3,\"op2\":-1,\"mod\":7}", "5", "7");
        check("/op/normalize", "{\"op1\":-1,\"mod\":7}", "6", "7");
        check("/op/inverse", "{\"op1\":3,\"mod\":7}", "5", "7");
        check("/op/normalize", "{\"op1\":1000000000000000000000000000001,\"mod\":7}", "2", "7");
    }

    @Test
    void numberTheory() throws Exception {
        mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"op1\":12,\"op2\":8}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result").value(4));
        mvc.perform(post("/op/egcd").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"op1\":12,\"op2\":8}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.gcd").value(4))
                .andExpect(jsonPath("$.x").value(1)).andExpect(jsonPath("$.y").value(-1));
        mvc.perform(post("/op/crt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remainders\":[2,3,2],\"moduli\":[3,5,7]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result").value(23))
                .andExpect(jsonPath("$.modulus").value(105));
    }

    @Test
    void solvesLinearCongruences() throws Exception {
        String path = "/op/linear-congruence";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"a\":6,\"b\":8,\"mod\":14}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solution.remainder").value(6))
                .andExpect(jsonPath("$.solution.period").value(7));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"a\":2,\"b\":1,\"mod\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solution").value(nullValue()));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"a\":2,\"b\":1,\"mod\":1}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void solvesGeneralizedCrt() throws Exception {
        String path = "/op/crt/generalized";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remainders\":[2,5],\"moduli\":[6,9]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solution.remainder").value(14))
                .andExpect(jsonPath("$.solution.period").value(18));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remainders\":[1,2],\"moduli\":[6,9]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solution").value(nullValue()));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remainders\":[1,2,3],\"moduli\":[6,9,1]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("InvalidModError"));
    }

    @Test
    void solvesLinearSystems() throws Exception {
        String path = "/op/linear-system";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1,1],[1,2]],\"constants\":[4,6],\"mod\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("unique"))
                .andExpect(jsonPath("$.particular[0]").value(2))
                .andExpect(jsonPath("$.particular[1]").value(2))
                .andExpect(jsonPath("$.basis").isEmpty());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1,1],[2,2]],\"constants\":[4,1],\"mod\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("multiple"))
                .andExpect(jsonPath("$.particular[0]").value(4))
                .andExpect(jsonPath("$.particular[1]").value(0))
                .andExpect(jsonPath("$.basis[0][0]").value(6))
                .andExpect(jsonPath("$.basis[0][1]").value(1));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1,1],[2,2]],\"constants\":[4,2],\"mod\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("inconsistent"))
                .andExpect(jsonPath("$.particular").isEmpty())
                .andExpect(jsonPath("$.basis").isEmpty());
    }

    @Test
    void validatesLinearSystemRequests() throws Exception {
        String path = "/op/linear-system";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1]],\"constants\":[1],\"mod\":6}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ValidationError"));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1,2],[3]],\"constants\":[1,2],\"mod\":7}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1]],\"constants\":[1,2],\"mod\":7}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[null]],\"constants\":[1],\"mod\":7}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coefficients\":[[1.5]],\"constants\":[1],\"mod\":7}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void ciphers() throws Exception {
        checkCipher("/crypto/caesar/encrypt", "{\"text\":\"HELLO\",\"key\":3}", "KHOOR");
        checkCipher("/crypto/caesar/decrypt", "{\"text\":\"KHOOR\",\"key\":3}", "HELLO");
        checkCipher("/crypto/affine/encrypt", "{\"text\":\"ABC\",\"a\":5,\"b\":8}", "INS");
        checkCipher("/crypto/affine/decrypt", "{\"text\":\"INS\",\"a\":5,\"b\":8}", "ABC");
        checkCipher("/crypto/vigenere/encrypt", "{\"text\":\"HELLO\",\"keyword\":\"KEY\"}", "RIJVS");
        checkCipher("/crypto/vigenere/decrypt", "{\"text\":\"RIJVS\",\"keyword\":\"KEY\"}", "HELLO");
        checkCipher("/crypto/caesar/encrypt", "{\"text\":\"AB!C\",\"key\":1,\"alphabet\":\"ABC\"}", "BC!A");
    }

    @Test
    void errorsAndValidation() throws Exception {
        mvc.perform(post("/op/div").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"op1\":5,\"op2\":2,\"mod\":4}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("InvalidInverseError"));
        mvc.perform(post("/crypto/affine/encrypt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"ABC\",\"a\":2,\"b\":3}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("ValidationError"));
        mvc.perform(post("/op/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"op1\":5,\"op2\":2,\"mod\":1}"))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.detail[0].loc[1]").value("mod"));
        mvc.perform(post("/op/add").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/op/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"op1\":5.5,\"op2\":2,\"mod\":7}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/crypto/caesar/encrypt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":123,\"key\":3}"))
                .andExpect(status().isUnprocessableContent());
        check("/op/add", "{\"op1\":5.0,\"op2\":2,\"mod\":7}", "0", "7");
        mvc.perform(post("/op/crt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remainders\":[1,2],\"moduli\":[4,6]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("ValidationError"));
    }

    @Test
    void openApiDescribesEndpoints() throws Exception {
        mvc.perform(get("/docs")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/openapi.json")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/crypto/vigenere/encrypt")))
                .andExpect(content().string(containsString("/op/linear-system")))
                .andExpect(jsonPath("$.info.title").value("Modular Math API"));
    }

    private void check(String path, String body, String result, String modulus) throws Exception {
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result").value(Integer.parseInt(result)))
                .andExpect(jsonPath("$.mod").value(Integer.parseInt(modulus)));
    }

    private void checkCipher(String path, String body, String result) throws Exception {
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result").value(result));
    }
}
