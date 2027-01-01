package io.github.dennnn1ss.modmath.api;

import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RequestLimitsTest {
    @Autowired MockMvc mvc;
    @Autowired ApiLimits limits;

    @Test
    void boundsNumericTokensAndStringsBeforeExpansion() throws Exception {
        String boundary = "9".repeat(1000);
        String excessive = "9".repeat(1001);
        for (String value : new String[] {boundary, "\"" + boundary + "\"", "1e999", "true", "false", "3.0"}) {
            number(value).andExpect(status().isOk());
        }
        for (String value : new String[] {excessive, "\"" + excessive + "\"", "1e1000", "1e10000",
                "\"1e10000\"", "1e-10000", "\"1e2147483647\"", "1.5"}) {
            number(value).andExpect(status().isUnprocessableContent());
        }
    }

    private org.springframework.test.web.servlet.ResultActions number(String value) throws Exception {
        return mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON)
                .content("{\"op1\":" + value + ",\"op2\":0}"));
    }

    @Test
    void boundsLinearSystemModulusBeforeSolving() throws Exception {
        var boundary = java.math.BigInteger.TEN.pow(127).nextProbablePrime();
        linearSystem(boundary.toString()).andExpect(status().isOk());
        linearSystem("1" + "0".repeat(128)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Linear system modulus must have at most 128 digits"));
    }

    private org.springframework.test.web.servlet.ResultActions linearSystem(String modulus) throws Exception {
        return mvc.perform(post("/op/linear-system").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coefficients\":[[1]],\"constants\":[1],\"mod\":" + modulus + "}"));
    }

    @Test
    void boundsCrtLists() throws Exception {
        crt(128).andExpect(status().isOk());
        crt(129).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("ValidationError"));
    }

    private org.springframework.test.web.servlet.ResultActions crt(int count) throws Exception {
        String zeros = String.join(",", Collections.nCopies(count, "0"));
        String twos = String.join(",", Collections.nCopies(count, "2"));
        return mvc.perform(post("/op/crt/generalized").contentType(MediaType.APPLICATION_JSON)
                .content("{\"remainders\":[" + zeros + "],\"moduli\":[" + twos + "]}"));
    }

    @Test
    void boundsTextAlphabetAndKeyword() throws Exception {
        cipher("A".repeat(limits.textLength()), "AB", "A").andExpect(status().isOk());
        cipher("A".repeat(limits.textLength() + 1), "AB", "A").andExpect(status().isBadRequest());
        cipher("A", "A".repeat(limits.alphabetLength() + 1), "A").andExpect(status().isBadRequest());
        cipher("A", "AB", "A".repeat(limits.keywordLength() + 1)).andExpect(status().isBadRequest());
    }

    private org.springframework.test.web.servlet.ResultActions cipher(String text, String alphabet, String keyword)
            throws Exception {
        return mvc.perform(post("/crypto/vigenere/encrypt").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"" + text + "\",\"alphabet\":\"" + alphabet + "\",\"keyword\":\"" + keyword + "\"}"));
    }

    @Test
    void boundsBodyEvenWithoutContentLength() throws Exception {
        String valid = "{\"op1\":1,\"op2\":2}";
        String atLimit = valid + " ".repeat(limits.bodyBytes() - valid.length());
        mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON).content(atLimit))
                .andExpect(status().isOk());
        mvc.perform(post("/op/gcd").contentType(MediaType.APPLICATION_JSON).content(atLimit + " "))
                .andExpect(status().isPayloadTooLarge());
        var request = new MockHttpServletRequest("POST", "/op/gcd") {
            @Override public int getContentLength() { return -1; }
            @Override public long getContentLengthLong() { return -1; }
        };
        request.setContent((atLimit + " ").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        new RequestBodyLimitFilter(limits).doFilter(request, response, chain);
        assertEquals(413, response.getStatus());
        assertNull(chain.getRequest());
    }
}
