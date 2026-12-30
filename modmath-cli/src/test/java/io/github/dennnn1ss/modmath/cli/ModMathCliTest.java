package io.github.dennnn1ss.modmath.cli;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModMathCliTest {
    private record Result(int exitCode, String output, String error) {}

    private static Result run(String... args) {
        var output = new ByteArrayOutputStream();
        var error = new ByteArrayOutputStream();
        try (var out = new PrintStream(output, true, StandardCharsets.UTF_8);
             var err = new PrintStream(error, true, StandardCharsets.UTF_8)) {
            int exitCode = ModMathCli.run(args, out, err);
            return new Result(exitCode, output.toString(StandardCharsets.UTF_8).trim(),
                    error.toString(StandardCharsets.UTF_8).trim());
        }
    }

    private static void assertOutput(String expected, String... args) {
        Result result = run(args);
        assertEquals(0, result.exitCode());
        assertEquals(expected, result.output());
        assertEquals("", result.error());
    }

    @Test
    void modularArithmetic() {
        assertOutput("6", "normalize", "-1", "7");
        assertOutput("5", "inverse", "3", "7");
        assertOutput("1", "add", "5", "3", "7");
        assertOutput("5", "sub", "1", "3", "7");
        assertOutput("1", "mul", "5", "3", "7");
        assertOutput("4", "div", "5", "3", "7");
        assertOutput("5", "pow", "3", "-1", "7");
        assertOutput("2", "normalize", "1000000000000000000000000000001", "7");
    }

    @Test
    void numberTheory() {
        assertOutput("4", "gcd", "12", "8");
        assertOutput("gcd=4 x=1 y=-1", "egcd", "12", "8");
        assertOutput("x = 6 (mod 7)", "linear", "6", "8", "14");
        assertOutput("no solution", "linear", "2", "1", "4");
        assertOutput("x = 23 (mod 105)", "crt", "2,3,2", "3,5,7");
        assertOutput("x = 14 (mod 18)", "crt-generalized", "2,5", "6,9");
        assertOutput("no solution", "crt-generalized", "1,2", "6,9");
    }

    @Test
    void linearSystems() {
        assertOutput("unique solution: [3, 1]", "linear-system", "1,2;3,4", "5,6", "7");
        assertOutput("multiple solutions: particular=[3, 0] basis=[[5, 1]]",
                "linear-system", "1,2", "3", "7");
        assertOutput("no solution", "linear-system", "1,1;1,1", "1,2", "7");
        for (String[] args : new String[][] {
                {"linear-system", "1,2;3", "1,2", "7"},
                {"linear-system", "1,2", "1", "6"},
                {"linear-system", "1,2", "1,2", "7"},
                {"linear-system", "1,;3,4", "1,2", "7"}
        }) {
            Result result = run(args);
            assertEquals(2, result.exitCode());
            assertEquals("", result.output());
            assertTrue(result.error().startsWith("Error:"));
        }
    }

    @Test
    void helpAndInvalidInputs() {
        assertTrue(run().output().contains("crt-generalized"));
        assertTrue(run("--help").output().contains("Usage:"));
        for (String[] args : new String[][] {
                {"unknown"}, {"add", "1"}, {"normalize", "x", "7"},
                {"inverse", "2", "4"}, {"normalize", "1", "1"},
                {"crt", "1,2", "6,9"}, {"crt-generalized", "1,", "3,5"}
        }) {
            Result result = run(args);
            assertEquals(2, result.exitCode());
            assertEquals("", result.output());
            assertTrue(result.error().startsWith("Error:"));
        }
    }
}
