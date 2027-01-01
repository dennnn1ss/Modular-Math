package io.github.dennnn1ss.modmath.cli;

import io.github.dennnn1ss.modmath.core.ModIntException;
import java.io.FilterInputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PushbackReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonToken;

final class BatchProcessor {
    private BatchProcessor() {}

    private static final ModMathCli.SpoolFiles SPOOL_FILES = new ModMathCli.SpoolFiles() {
        public Path create() throws IOException { return Files.createTempFile("modmath-batch-", ".json"); }
        public OutputStream output(Path path) throws IOException { return Files.newOutputStream(path); }
        public InputStream input(Path path) throws IOException { return Files.newInputStream(path); }
        public void delete(Path path) throws IOException { Files.deleteIfExists(path); }
    };

    private static final class SpoolOutput extends FilterOutputStream {
        boolean failed;
        boolean closed;
        SpoolOutput(OutputStream output) { super(output); }
        @Override public void write(int value) throws IOException {
            try { out.write(value); } catch (IOException e) { failed = true; throw e; }
        }
        @Override public void write(byte[] bytes, int offset, int length) throws IOException {
            try { out.write(bytes, offset, length); } catch (IOException e) { failed = true; throw e; }
        }
        @Override public void flush() throws IOException {
            try { out.flush(); } catch (IOException e) { failed = true; throw e; }
        }
        @Override public void close() throws IOException {
            if (closed) return;
            closed = true;
            try { out.close(); } catch (IOException e) { failed = true; throw e; }
        }
    }

    private static int spoolError(PrintStream out) {
        return JsonOutput.writeJsonLine(out, new JsonOutput.ErrorEnvelope("Could not write or read batch temporary file"), 1);
    }

    static int run(String[] args, InputStream in, PrintStream out) {
        return batch(args, in, out, SPOOL_FILES);
    }

    static int batch(String[] args, InputStream in, PrintStream out, ModMathCli.SpoolFiles files) {
        Path spool = null;
        SpoolOutput spoolOutput = null;
        try {
            CommandExecutor.requireArguments(args, 1);
            try {
                spool = files.create();
            } catch (IOException exception) {
                return spoolError(out);
            }
            InputStream source = args[1].equals("-") ? new FilterInputStream(in) {
                @Override
                public void close() {
                    // The caller owns stdin.
                }
            } : Files.newInputStream(Path.of(args[1]));
            int exitCode;
            try (var reader = new PushbackReader(new InputStreamReader(source, StandardCharsets.UTF_8.newDecoder()), 1)) {
                try {
                    spoolOutput = new SpoolOutput(files.output(spool));
                } catch (IOException exception) {
                    return spoolError(out);
                }
                try (SpoolOutput output = spoolOutput;
                     JsonGenerator generator = JsonOutput.JSON.createGenerator(output)) {
                    int first = reader.read();
                    if (first != -1 && first != '\uFEFF') {
                        reader.unread(first);
                    }
                    try (var parser = JsonOutput.JSON.createParser(reader)) {
                        if (parser.nextToken() != JsonToken.START_ARRAY) {
                            throw new IllegalArgumentException("Batch input must be a JSON array");
                        }
                        exitCode = writeBatchResults(parser, generator);
                        if (parser.nextToken() != null) {
                            throw new IllegalArgumentException("Could not read batch JSON");
                        }
                    }
                }
            }
            boolean published = false;
            try (InputStream input = files.input(spool)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (count == 0) continue;
                    published = true;
                    out.write(buffer, 0, count);
                    if (out.checkError()) return 1;
                }
                published = true;
                byte[] newline = System.lineSeparator().getBytes(StandardCharsets.UTF_8);
                out.write(newline, 0, newline.length);
                return JsonOutput.outputStatus(out, exitCode);
            } catch (IOException exception) {
                return published ? 1 : spoolError(out);
            }
        } catch (IOException | JacksonException exception) {
            if (spoolOutput != null && spoolOutput.failed) return spoolError(out);
            return JsonOutput.writeJsonLine(out, new JsonOutput.ErrorEnvelope("Could not read batch JSON"), 2);
        } catch (IllegalArgumentException exception) {
            if (spoolOutput != null && spoolOutput.failed) return spoolError(out);
            return JsonOutput.writeJsonLine(out, new JsonOutput.ErrorEnvelope(exception.getMessage()), 2);
        } finally {
            if (spool != null) {
                try {
                    files.delete(spool);
                } catch (IOException exception) {
                    spool.toFile().deleteOnExit();
                }
            }
        }
    }

    private static int writeBatchResults(tools.jackson.core.JsonParser parser, JsonGenerator generator) {
        int exitCode = 0;
        generator.writeStartArray();
        JsonToken token;
        while ((token = parser.nextToken()) != JsonToken.END_ARRAY) {
            if (token == null) {
                throw new IllegalArgumentException("Could not read batch JSON");
            }
            Object result;
            try {
                CommandExecutor.Calculation calculation = CommandExecutor.calculate(batchCommand(parser, token));
                result = new JsonOutput.ResultEnvelope(calculation.value());
            } catch (IllegalArgumentException | ModIntException exception) {
                result = new JsonOutput.ErrorEnvelope(exception.getMessage());
                exitCode = 2;
            }
            JsonOutput.BATCH_RESULT_WRITER.writeValue(generator, result);
        }
        generator.writeEndArray();
        return exitCode;
    }

    private static String[] batchCommand(tools.jackson.core.JsonParser parser, JsonToken token) {
        if (token != JsonToken.START_OBJECT) {
            parser.skipChildren();
            throw new IllegalArgumentException("Each batch item must contain a command string and an args array");
        }
        List<String> command = new ArrayList<>();
        command.add(null);
        boolean hasCommand = false;
        boolean hasArgs = false;
        boolean validArguments = true;
        boolean knownFields = true;
        int fields = 0;
        while ((token = parser.nextToken()) != JsonToken.END_OBJECT) {
            if (token != JsonToken.PROPERTY_NAME) {
                throw new IllegalArgumentException("Could not read batch JSON");
            }
            String name = parser.currentName();
            fields++;
            token = parser.nextToken();
            if (token == null) throw new IllegalArgumentException("Could not read batch JSON");
            if (name.equals("command") && token == JsonToken.VALUE_STRING) {
                hasCommand = true;
                command.set(0, parser.getText());
            } else if (name.equals("args") && token == JsonToken.START_ARRAY) {
                hasArgs = true;
                while ((token = parser.nextToken()) != JsonToken.END_ARRAY) {
                    if (token == null) throw new IllegalArgumentException("Could not read batch JSON");
                    if (token == JsonToken.VALUE_STRING) {
                        if (validArguments) command.add(parser.getText());
                    } else {
                        validArguments = false;
                        parser.skipChildren();
                    }
                }
            } else {
                knownFields = false;
                parser.skipChildren();
            }
        }
        if (!knownFields || fields != 2 || !hasCommand || !hasArgs) {
            throw new IllegalArgumentException("Each batch item must contain a command string and an args array");
        }
        if (!validArguments) throw new IllegalArgumentException("Batch arguments must be strings");
        return command.toArray(String[]::new);
    }

}
