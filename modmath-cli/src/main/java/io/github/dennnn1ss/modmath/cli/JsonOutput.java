package io.github.dennnn1ss.modmath.cli;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

final class JsonOutput {
    static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    static final ObjectWriter BATCH_RESULT_WRITER = JSON.writer()
            .without(SerializationFeature.FLUSH_AFTER_WRITE_VALUE);

    record ResultEnvelope(Object result) {}
    record ErrorEnvelope(String error) {}

    private JsonOutput() {}

    static int writeJsonLine(PrintStream out, Object value, int status) {
        // The generator owns its target. This adapter leaves the caller's stream open
        // and stops serialization promptly if PrintStream has swallowed an I/O error.
        var target = new OutputStream() {
            @Override public void write(int value) throws IOException {
                out.write(value);
                checkOutput();
            }

            @Override public void write(byte[] bytes, int offset, int length) throws IOException {
                out.write(bytes, offset, length);
                checkOutput();
            }

            @Override public void flush() throws IOException {
                checkOutput();
            }

            @Override public void close() throws IOException {
                flush();
            }

            private void checkOutput() throws IOException {
                if (out.checkError()) throw new IOException("Output failed");
            }
        };
        try (var generator = JSON.createGenerator(target)) {
            BATCH_RESULT_WRITER.writeValue(generator, value);
        } catch (JacksonException exception) {
            return 1;
        }
        byte[] newline = System.lineSeparator().getBytes(StandardCharsets.UTF_8);
        out.write(newline, 0, newline.length);
        return outputStatus(out, status);
    }

    static int outputStatus(PrintStream out, int status) {
        return out.checkError() ? 1 : status;
    }
}
