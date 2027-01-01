package io.github.dennnn1ss.modmath.cli;

import io.github.dennnn1ss.modmath.core.LinearSystems;
import io.github.dennnn1ss.modmath.core.ModInt;
import io.github.dennnn1ss.modmath.core.ModIntException;
import io.github.dennnn1ss.modmath.core.NumberTheory;
import java.io.FilterInputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PushbackReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonToken;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Command-line access to the modular arithmetic library. */
public final class ModMathCli {
    private static final String HELP = """
            Usage: modmath [--json] <command> <arguments>

              normalize|inverse value mod
              add|sub|mul|div|pow op1 op2 mod
              gcd|egcd a b
              linear a b mod
              linear-system coefficients constants mod
              crt remainders moduli
              crt-generalized remainders moduli
              batch file|-
              help

            CRT arguments are comma-separated integers, for example
            crt-generalized 2,5 6,9
            Separate matrix rows with semicolons, for example
            linear-system '1,2;3,4' '5,6' 7

            Batch reads a JSON array of {"command":"add","args":["1","2","7"]}
            operations from a UTF-8 file or stdin. Batch output is always JSON.
            """;

    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final ObjectWriter BATCH_RESULT_WRITER = JSON.writer()
            .without(SerializationFeature.FLUSH_AFTER_WRITE_VALUE);

    private record Calculation(Object value, Supplier<String> formatter) {
        String display() { return formatter.get(); }
    }
    private record ResultEnvelope(Object result) {}
    private record ErrorEnvelope(String error) {}
    private record SystemResult(String status, List<BigInteger> particular, List<List<BigInteger>> basis) {}

    private ModMathCli() {}

    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    /** Returns zero on success, one on output failure, and two for invalid input. */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        return run(args, System.in, out, err);
    }

    /** Runs a command using the supplied input stream for batch input. */
    public static int run(String[] args, InputStream in, PrintStream out, PrintStream err) {
        if (args.length == 0 || (args.length == 1
                && (args[0].equals("help") || args[0].equals("--help") || args[0].equals("-h")))) {
            out.print(HELP);
            return outputStatus(out, 0);
        }
        if (args[0].equals("batch")) {
            return batch(args, in, out);
        }
        boolean json = args[0].equals("--json");
        String[] command = json ? Arrays.copyOfRange(args, 1, args.length) : args;
        try {
            Calculation result = calculate(command);
            if (json) {
                return writeJsonLine(out, new ResultEnvelope(result.value()), 0);
            }
            out.println(result.display());
            return outputStatus(out, 0);
        } catch (IllegalArgumentException | ModIntException exception) {
            if (json) {
                return writeJsonLine(out, new ErrorEnvelope(exception.getMessage()), 2);
            } else {
                err.println("Error: " + exception.getMessage());
                err.print(HELP);
            }
            return 2;
        }
    }

    private static int writeJsonLine(PrintStream out, Object value, int status) {
        byte[] bytes = (JSON.writeValueAsString(value) + System.lineSeparator()).getBytes(StandardCharsets.UTF_8);
        out.write(bytes, 0, bytes.length);
        return outputStatus(out, status);
    }

    private static int outputStatus(PrintStream out, int status) {
        return out.checkError() ? 1 : status;
    }

    private static Calculation calculate(String[] args) {
        if (args.length == 0) {
            throw new IllegalArgumentException("Expected a command");
        }
        return switch (args[0]) {
            case "normalize", "inverse" -> unary(args);
            case "add", "sub", "mul", "div", "pow" -> binary(args);
            case "gcd", "egcd" -> gcd(args);
            case "linear" -> linear(args);
            case "linear-system" -> linearSystem(args);
            case "crt", "crt-generalized" -> crt(args);
            default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
        };
    }

    interface SpoolFiles {
        Path create() throws IOException;
        OutputStream output(Path path) throws IOException;
        InputStream input(Path path) throws IOException;
        void delete(Path path) throws IOException;
    }

    private static final SpoolFiles SPOOL_FILES = new SpoolFiles() {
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
        return writeJsonLine(out, new ErrorEnvelope("Could not write or read batch temporary file"), 1);
    }

    private static int batch(String[] args, InputStream in, PrintStream out) {
        return batch(args, in, out, SPOOL_FILES);
    }

    static int batch(String[] args, InputStream in, PrintStream out, SpoolFiles files) {
        Path spool = null;
        SpoolOutput spoolOutput = null;
        try {
            requireArguments(args, 1);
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
                     JsonGenerator generator = JSON.createGenerator(output)) {
                    int first = reader.read();
                    if (first != -1 && first != '\uFEFF') {
                        reader.unread(first);
                    }
                    try (var parser = JSON.createParser(reader)) {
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
                return outputStatus(out, exitCode);
            } catch (IOException exception) {
                return published ? 1 : spoolError(out);
            }
        } catch (IOException | JacksonException exception) {
            if (spoolOutput != null && spoolOutput.failed) return spoolError(out);
            return writeJsonLine(out, new ErrorEnvelope("Could not read batch JSON"), 2);
        } catch (IllegalArgumentException exception) {
            if (spoolOutput != null && spoolOutput.failed) return spoolError(out);
            return writeJsonLine(out, new ErrorEnvelope(exception.getMessage()), 2);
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
                Calculation calculation = calculate(batchCommand(parser, token));
                result = new ResultEnvelope(calculation.value());
            } catch (IllegalArgumentException | ModIntException exception) {
                result = new ErrorEnvelope(exception.getMessage());
                exitCode = 2;
            }
            BATCH_RESULT_WRITER.writeValue(generator, result);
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

    private static Calculation unary(String[] args) {
        requireArguments(args, 2);
        ModInt value = new ModInt(number(args[1]), number(args[2]));
        BigInteger result = (args[0].equals("inverse") ? value.inverse() : value).value();
        return new Calculation(result, result::toString);
    }

    private static Calculation binary(String[] args) {
        requireArguments(args, 3);
        ModInt value = new ModInt(number(args[1]), number(args[3]));
        BigInteger operand = number(args[2]);
        ModInt result = switch (args[0]) {
            case "add" -> value.add(operand);
            case "sub" -> value.subtract(operand);
            case "mul" -> value.multiply(operand);
            case "div" -> value.divide(operand);
            case "pow" -> value.pow(operand);
            default -> throw new IllegalArgumentException("Unknown operation");
        };
        return new Calculation(result.value(), () -> result.value().toString());
    }

    private static Calculation gcd(String[] args) {
        requireArguments(args, 2);
        BigInteger a = number(args[1]);
        BigInteger b = number(args[2]);
        if (args[0].equals("gcd")) {
            BigInteger result = ModInt.gcd(a, b);
            return new Calculation(result, result::toString);
        }
        var result = ModInt.egcd(a, b);
        return new Calculation(result, () -> "gcd=" + result.gcd() + " x=" + result.x() + " y=" + result.y());
    }

    private static Calculation linear(String[] args) {
        requireArguments(args, 3);
        return formatSolution(NumberTheory.solveLinearCongruence(
                number(args[1]), number(args[2]), number(args[3])));
    }

    private static Calculation linearSystem(String[] args) {
        requireArguments(args, 3);
        List<List<BigInteger>> coefficients = Arrays.stream(args[1].split(";", -1))
                .map(ModMathCli::numbers).toList();
        var solution = LinearSystems.solve(coefficients, numbers(args[2]), number(args[3]));
        var value = new SystemResult(solution.status().name().toLowerCase(Locale.ROOT),
                solution.particular(), solution.basis());
        return new Calculation(value, () -> switch (solution.status()) {
            case UNIQUE -> "unique solution: " + solution.particular();
            case MULTIPLE -> "multiple solutions: particular=" + solution.particular() + " basis=" + solution.basis();
            case INCONSISTENT -> "no solution";
        });
    }

    private static Calculation crt(String[] args) {
        requireArguments(args, 2);
        List<BigInteger> remainders = numbers(args[1]);
        List<BigInteger> moduli = numbers(args[2]);
        if (args[0].equals("crt-generalized")) {
            return formatSolution(NumberTheory.solveChineseRemainder(remainders, moduli));
        }
        BigInteger remainder = NumberTheory.chineseRemainderTheorem(remainders, moduli);
        BigInteger period = moduli.stream().reduce(BigInteger.ONE, BigInteger::multiply);
        return formatSolution(Optional.of(new NumberTheory.CongruenceSolution(remainder, period)));
    }

    private static Calculation formatSolution(Optional<NumberTheory.CongruenceSolution> solution) {
        return new Calculation(solution.orElse(null), () -> solution
                .map(value -> "x = " + value.remainder() + " (mod " + value.period() + ")")
                .orElse("no solution"));
    }

    private static void requireArguments(String[] args, int count) {
        if (args.length != count + 1) {
            throw new IllegalArgumentException(args[0] + " expects " + count + " arguments");
        }
    }

    private static BigInteger number(String value) {
        try {
            return new BigInteger(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid integer: " + value);
        }
    }

    private static List<BigInteger> numbers(String values) {
        return Arrays.stream(values.split(",", -1)).map(ModMathCli::number).toList();
    }
}
