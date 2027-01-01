package io.github.dennnn1ss.modmath.cli;

import io.github.dennnn1ss.modmath.core.ModIntException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;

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
            return JsonOutput.outputStatus(out, 0);
        }
        if (args[0].equals("batch")) {
            return BatchProcessor.run(args, in, out);
        }
        boolean json = args[0].equals("--json");
        String[] command = json ? Arrays.copyOfRange(args, 1, args.length) : args;
        try {
            CommandExecutor.Calculation result = CommandExecutor.calculate(command);
            if (json) {
                return JsonOutput.writeJsonLine(out, new JsonOutput.ResultEnvelope(result.value()), 0);
            }
            out.println(result.display());
            return JsonOutput.outputStatus(out, 0);
        } catch (IllegalArgumentException | ModIntException exception) {
            if (json) {
                return JsonOutput.writeJsonLine(out, new JsonOutput.ErrorEnvelope(exception.getMessage()), 2);
            } else {
                err.println("Error: " + exception.getMessage());
                err.print(HELP);
            }
            return 2;
        }
    }

    interface SpoolFiles {
        Path create() throws IOException;
        OutputStream output(Path path) throws IOException;
        InputStream input(Path path) throws IOException;
        void delete(Path path) throws IOException;
    }

    static int batch(String[] args, InputStream in, PrintStream out, SpoolFiles files) {
        return BatchProcessor.batch(args, in, out, files);
    }
}
