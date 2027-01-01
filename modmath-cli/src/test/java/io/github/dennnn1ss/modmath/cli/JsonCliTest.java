package io.github.dennnn1ss.modmath.cli;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonCliTest {
    private static final JsonMapper JSON = JsonMapper.shared();

    private record Result(int exitCode, String output, String error) {}

    private static Result run(String input, String... args) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        var stdin = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8);
             var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            int code = ModMathCli.run(args, stdin, out, err);
            return new Result(code, stdout.toString(StandardCharsets.UTF_8).trim(),
                    stderr.toString(StandardCharsets.UTF_8).trim());
        }
    }

    private static void assertJson(String expected, Result actual, int exitCode) {
        assertEquals(exitCode, actual.exitCode());
        assertEquals("", actual.error());
        assertEquals(JSON.readTree(expected), JSON.readTree(actual.output()));
    }

    @Test
    void jsonUsesUtf8BytesRegardlessOfPrintStreamEncoding() {
        for (Charset charset : new Charset[]{Charset.forName("windows-1252"), StandardCharsets.UTF_16LE}) {
            var bytes = new ByteArrayOutputStream();
            try (var out = new PrintStream(bytes, true, charset)) {
                assertEquals(2, ModMathCli.run(new String[]{"--json", "café 東京"}, out, out));
                assertEquals("{\"error\":\"Unknown command: café 東京\"}" + System.lineSeparator(),
                        bytes.toString(StandardCharsets.UTF_8));
                bytes.reset();
                assertEquals(0, ModMathCli.run(new String[]{"--json", "gcd", "12", "8"}, out, out));
                assertEquals("{\"result\":4}" + System.lineSeparator(), bytes.toString(StandardCharsets.UTF_8));
                bytes.reset();
                var input = new ByteArrayInputStream("[{\"command\":\"café 東京\",\"args\":[]}]"
                        .getBytes(StandardCharsets.UTF_8));
                assertEquals(2, ModMathCli.run(new String[]{"batch", "-"}, input, out, out));
                assertEquals("[{\"error\":\"Unknown command: café 東京\"}]" + System.lineSeparator(),
                        bytes.toString(StandardCharsets.UTF_8));
                bytes.reset();
                assertEquals(2, ModMathCli.run(new String[]{"batch", "-"},
                        new ByteArrayInputStream(new byte[]{'['}), out, out));
                assertEquals("{\"error\":\"Could not read batch JSON\"}" + System.lineSeparator(),
                        bytes.toString(StandardCharsets.UTF_8));
            }
        }
    }

    @Test
    void outputFailuresReturnOneWithoutAppendingAnError() {
        for (String[] args : new String[][]{
                {"--json", "gcd", "12", "8"}, {"--json", "unknown"}, {"gcd", "12", "8"}, {},
                {"batch", "-"}}) {
            class FailingOutput extends OutputStream {
                int writes;
                @Override public void write(int value) throws IOException {
                    writes++;
                    throw new IOException("output failed");
                }
            }
            var failing = new FailingOutput();
            var input = new ByteArrayInputStream("[{\"command\":\"gcd\",\"args\":[\"12\",\"8\"]}]"
                    .getBytes(StandardCharsets.UTF_8));
            try (var out = new PrintStream(failing, true, StandardCharsets.UTF_8)) {
                assertEquals(1, ModMathCli.run(args, input, out, out));
                assertTrue(out.checkError());
            }
            assertTrue(failing.writes > 0);
        }
        try (var out = new PrintStream(new OutputStream() {
            @Override public void write(int value) throws IOException { throw new IOException("output failed"); }
        })) {
            assertEquals(1, ModMathCli.run(new String[]{"batch", "-"},
                    new ByteArrayInputStream(new byte[]{'['}), out, out));
        }
    }

    @Test
    void jsonCommandsReturnStructuredValues() {
        assertJson("{\"result\":2}", run("", "--json", "normalize",
                "1000000000000000000000000000001", "7"), 0);
        assertJson("{\"result\":1000000000000000000000000000001}",
                run("", "--json", "gcd", "1000000000000000000000000000001", "0"), 0);
        assertJson("{\"result\":{\"gcd\":4,\"x\":1,\"y\":-1}}",
                run("", "--json", "egcd", "12", "8"), 0);
        assertJson("{\"result\":{\"remainder\":14,\"period\":18}}",
                run("", "--json", "crt-generalized", "2,5", "6,9"), 0);
        assertJson("{\"result\":null}", run("", "--json", "linear", "2", "1", "4"), 0);
        assertJson("{\"result\":{\"status\":\"multiple\",\"particular\":[3,0],\"basis\":[[5,1]]}}",
                run("", "--json", "linear-system", "1,2", "3", "7"), 0);
        Result invalid = run("", "--json", "inverse", "2", "4");
        assertEquals(2, invalid.exitCode());
        assertEquals("", invalid.error());
        assertTrue(JSON.readTree(invalid.output()).get("error").isTextual());
        assertJson("{\"error\":\"Expected a command\"}", run("", "--json"), 2);
    }

    @Test
    void batchContinuesAfterInvalidOperations() {
        String input = """
                [
                  {"command":"add","args":["5","3","7"]},
                  {"command":"linear","args":["2","1","4"]},
                  {"command":"inverse","args":["2","4"]},
                  {"command":"batch","args":["-"]},
                  {"command":"add","args":[1,"2","7"]},
                  {"command":"gcd","args":["12","8"],"extra":true},
                  null,
                  {"command":"gcd","args":["12","8"]}
                ]
                """;
        Result result = run(input, "batch", "-");
        assertEquals(2, result.exitCode());
        assertEquals("", result.error());
        var array = JSON.readTree(result.output());
        assertEquals(8, array.size());
        assertEquals(1, array.get(0).get("result").intValue());
        assertTrue(array.get(1).get("result").isNull());
        for (int index = 2; index < 7; index++) {
            assertTrue(array.get(index).get("error").isTextual());
        }
        assertEquals(4, array.get(7).get("result").intValue());
    }

    @Test
    void parsesFieldsInEitherOrderAndConsumesInvalidItems() {
        String input = """
                [
                  {"args":["12","8"],"command":"gcd"},
                  [{"nested":[1,2]}],
                  {"command":"gcd","args":[{"nested":[1,2]},"8"]},
                  {"args":[1],"command":42},
                  {"args":["12","8"],"unknown":{"a":[{}]},"command":"gcd"},
                  {"command":"batch","args":["-"]},
                  {"command":"gcd","args":["12","8"]}
                ]
                """;
        assertJson("""
                [
                  {"result":4},
                  {"error":"Each batch item must contain a command string and an args array"},
                  {"error":"Batch arguments must be strings"},
                  {"error":"Each batch item must contain a command string and an args array"},
                  {"error":"Each batch item must contain a command string and an args array"},
                  {"error":"Unknown command: batch"},
                  {"result":4}
                ]
                """, run(input, "batch", "-"), 2);
    }

    @Test
    void rejectsDuplicateKeysAndMalformedSyntaxEvenInsideSkippedItems() {
        for (String input : new String[]{
                "[{\"command\":\"gcd\",\"args\":[\"12\",\"8\"]},[{\"x\":1,\"x\":2}]]",
                "[{\"command\":\"gcd\",\"args\":[{\"x\":1,\"x\":2}]}]",
                "[{\"command\":\"gcd\",\"args\":[],\"extra\":{\"x\":1,\"x\":2}}]",
                "[{\"command\":\"gcd\",\"args\":[{\"x\":1,}]}]",
                "[[1,2],{\"command\":\"gcd\",\"args\":[\"12\",\"8\"]}] true"
        }) {
            assertJson("{\"error\":\"Could not read batch JSON\"}", run(input, "batch", "-"), 2);
        }
    }

    @Test
    void readsUtf8FilesAndLeavesStdinOpen(@TempDir Path temp) throws IOException {
        String batch = "[{\"command\":\"gcd\",\"args\":[\"12\",\"8\"]}]";
        Path file = temp.resolve("batch.json");
        Files.writeString(file, "\uFEFF" + batch, StandardCharsets.UTF_8);
        assertJson("[{\"result\":4}]", run("", "batch", file.toString()), 0);
        assertJson("[{\"result\":4}]", run("\uFEFF" + batch, "batch", "-"), 0);

        class TrackingInput extends ByteArrayInputStream {
            boolean closed;
            TrackingInput() { super(batch.getBytes(StandardCharsets.UTF_8)); }
            @Override public void close() { closed = true; }
        }
        var input = new TrackingInput();
        try (var output = new PrintStream(new ByteArrayOutputStream())) {
            assertEquals(0, ModMathCli.run(new String[]{"batch", "-"}, input, output, output));
        }
        assertFalse(input.closed);
    }

    @Test
    void rejectsInvalidBatchDocuments(@TempDir Path temp) {
        for (String input : new String[]{"", "{}", "[", "[] []",
                "[{\"command\":\"gcd\",\"command\":\"add\",\"args\":[]}]"} ) {
            Result result = run(input, "batch", "-");
            assertEquals(2, result.exitCode());
            assertEquals("", result.error());
            assertTrue(JSON.readTree(result.output()).get("error").isTextual());
        }
        assertJson("[ ]", run("[]", "batch", "-"), 0);
        Result missing = run("", "batch", temp.resolve("missing.json").toString());
        assertEquals(2, missing.exitCode());
        assertTrue(JSON.readTree(missing.output()).get("error").isTextual());
        Result missingArg = run("", "batch");
        assertEquals(2, missingArg.exitCode());
        assertTrue(JSON.readTree(missingArg.output()).get("error").isTextual());
    }

    @Test
    void rejectsLateMalformedInputWithoutPublishingPartialResults() {
        String prefix = "[" + "{\"command\":\"gcd\",\"args\":[\"12\",\"8\"]},".repeat(1_000);
        for (String suffix : new String[]{"", "{", "{\"command\":\"gcd\",\"command\":\"add\",\"args\":[]}]",
                "{\"command\":\"gcd\",\"args\":[]}] []"}) {
            assertJson("{\"error\":\"Could not read batch JSON\"}", run(prefix + suffix, "batch", "-"), 2);
        }

        byte[] validPrefix = prefix.getBytes(StandardCharsets.UTF_8);
        byte[] invalidUtf8 = java.util.Arrays.copyOf(validPrefix, validPrefix.length + 2);
        invalidUtf8[validPrefix.length] = (byte) 0xc3;
        invalidUtf8[validPrefix.length + 1] = (byte) 0x28;
        var stdout = new ByteArrayOutputStream();
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8)) {
            assertEquals(2, ModMathCli.run(new String[]{"batch", "-"},
                    new ByteArrayInputStream(invalidUtf8), out, out));
        }
        assertEquals("{\"error\":\"Could not read batch JSON\"}", stdout.toString(StandardCharsets.UTF_8).trim());
    }

    @Test
    void distinguishesSpoolFailuresFromInvalidInputAndCleansUp() {
        for (String stage : new String[]{"create", "open", "write", "close", "read-open", "read", "late-read", "read-close"}) {
            class FailingSpool implements ModMathCli.SpoolFiles {
                boolean deleted;
                final ByteArrayOutputStream data = new ByteArrayOutputStream();
                @Override public Path create() throws IOException {
                    if (stage.equals("create")) throw new IOException(stage);
                    return Path.of("unused");
                }
                @Override public OutputStream output(Path path) throws IOException {
                    if (stage.equals("open")) throw new IOException(stage);
                    return new OutputStream() {
                        @Override public void write(int value) throws IOException {
                            if (stage.equals("write")) throw new IOException(stage);
                            data.write(value);
                        }
                        @Override public void close() throws IOException {
                            if (stage.equals("close")) throw new IOException(stage);
                        }
                    };
                }
                @Override public InputStream input(Path path) throws IOException {
                    if (stage.equals("read-open")) throw new IOException(stage);
                    return new InputStream() {
                        int position;
                        @Override public int read() throws IOException {
                            if (stage.equals("read") || (stage.equals("late-read") && position > 0)) {
                                throw new IOException(stage);
                            }
                            byte[] bytes = data.toByteArray();
                            return position == bytes.length ? -1 : bytes[position++] & 0xff;
                        }
                        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
                            int first = read();
                            if (first < 0) return -1;
                            bytes[offset] = (byte) first;
                            return 1;
                        }
                        @Override public void close() throws IOException {
                            if (stage.equals("read-close")) throw new IOException(stage);
                        }
                    };
                }
                @Override public void delete(Path path) { deleted = true; }
            }
            var files = new FailingSpool();
            var bytes = new ByteArrayOutputStream();
            try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
                assertEquals(1, ModMathCli.batch(new String[]{"batch", "-"},
                        new ByteArrayInputStream("[]".getBytes(StandardCharsets.UTF_8)), out, files), stage);
            }
            String output = bytes.toString(StandardCharsets.UTF_8);
            if (stage.equals("late-read")) {
                assertEquals("[", output);
            } else if (stage.equals("read-close")) {
                assertEquals("[]" + System.lineSeparator(), output);
            } else {
                assertEquals("{\"error\":\"Could not write or read batch temporary file\"}" + System.lineSeparator(), output, stage);
            }
            assertEquals(!stage.equals("create"), files.deleted, stage);
        }
    }

    @Test
    void streamsManyBatchItemsWithoutReadingAllBytesOrClosingCallerStreams() throws NoSuchAlgorithmException {
        int count = 20_000;
        byte[] item = "{\"command\":\"gcd\",\"args\":[\"12\",\"8\"]},".getBytes(StandardCharsets.UTF_8);
        class GeneratedInput extends InputStream {
            int position;
            boolean closed;

            @Override
            public int read() {
                if (position == 0) {
                    position++;
                    return '[';
                }
                int offset = position - 1;
                if (offset < count * item.length) {
                    position++;
                    if (offset == count * item.length - 1) {
                        return ']';
                    }
                    return item[offset % item.length] & 0xff;
                }
                return -1;
            }

            @Override
            public byte[] readAllBytes() {
                throw new AssertionError("Batch must read incrementally");
            }

            @Override
            public void close() {
                closed = true;
            }
        }
        class TrackingOutput extends PrintStream {
            boolean closed;
            TrackingOutput(OutputStream output) {
                super(output, true, StandardCharsets.UTF_8);
            }

            @Override
            public void close() {
                closed = true;
                super.close();
            }
        }
        var input = new GeneratedInput();
        var actual = MessageDigest.getInstance("SHA-256");
        var output = new TrackingOutput(new DigestOutputStream(OutputStream.nullOutputStream(), actual));
        assertEquals(0, ModMathCli.run(new String[]{"batch", "-"}, input, output, output));
        assertFalse(input.closed);
        assertFalse(output.closed);

        var expected = MessageDigest.getInstance("SHA-256");
        expected.update((byte) '[');
        byte[] result = "{\"result\":4}".getBytes(StandardCharsets.UTF_8);
        for (int index = 0; index < count; index++) {
            expected.update(result);
            expected.update((byte) (index == count - 1 ? ']' : ','));
        }
        expected.update(System.lineSeparator().getBytes(StandardCharsets.UTF_8));
        assertArrayEquals(expected.digest(), actual.digest());
    }
}
