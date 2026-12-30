package io.github.dennnn1ss.modmath.cli;

import io.github.dennnn1ss.modmath.core.ModInt;
import io.github.dennnn1ss.modmath.core.ModIntException;
import io.github.dennnn1ss.modmath.core.LinearSystems;
import io.github.dennnn1ss.modmath.core.NumberTheory;
import java.io.PrintStream;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Command-line access to the modular arithmetic library. */
public final class ModMathCli {
    private static final String HELP = """
            Usage: modmath <command> <arguments>

              normalize|inverse value mod
              add|sub|mul|div|pow op1 op2 mod
              gcd|egcd a b
              linear a b mod
              linear-system coefficients constants mod
              crt remainders moduli
              crt-generalized remainders moduli
              help

            CRT arguments are comma-separated integers, for example
            crt-generalized 2,5 6,9
            Separate matrix rows with semicolons, for example
            linear-system '1,2;3,4' '5,6' 7
            """;

    private ModMathCli() {}

    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    /** Returns zero on success and two for invalid input. */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 0 || (args.length == 1
                && (args[0].equals("help") || args[0].equals("--help") || args[0].equals("-h")))) {
            out.print(HELP);
            return 0;
        }
        try {
            String result = switch (args[0]) {
                case "normalize", "inverse" -> unary(args);
                case "add", "sub", "mul", "div", "pow" -> binary(args);
                case "gcd", "egcd" -> gcd(args);
                case "linear" -> linear(args);
                case "linear-system" -> linearSystem(args);
                case "crt", "crt-generalized" -> crt(args);
                default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
            };
            out.println(result);
            return 0;
        } catch (IllegalArgumentException | ModIntException exception) {
            err.println("Error: " + exception.getMessage());
            err.print(HELP);
            return 2;
        }
    }

    private static String unary(String[] args) {
        requireArguments(args, 2);
        ModInt value = new ModInt(number(args[1]), number(args[2]));
        return (args[0].equals("inverse") ? value.inverse() : value).value().toString();
    }

    private static String binary(String[] args) {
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
        return result.value().toString();
    }

    private static String gcd(String[] args) {
        requireArguments(args, 2);
        BigInteger a = number(args[1]);
        BigInteger b = number(args[2]);
        if (args[0].equals("gcd")) {
            return ModInt.gcd(a, b).toString();
        }
        var result = ModInt.egcd(a, b);
        return "gcd=" + result.gcd() + " x=" + result.x() + " y=" + result.y();
    }

    private static String linear(String[] args) {
        requireArguments(args, 3);
        return formatSolution(NumberTheory.solveLinearCongruence(
                number(args[1]), number(args[2]), number(args[3])));
    }

    private static String linearSystem(String[] args) {
        requireArguments(args, 3);
        List<List<BigInteger>> coefficients = Arrays.stream(args[1].split(";", -1))
                .map(ModMathCli::numbers).toList();
        var solution = LinearSystems.solve(coefficients, numbers(args[2]), number(args[3]));
        return switch (solution.status()) {
            case UNIQUE -> "unique solution: " + solution.particular();
            case MULTIPLE -> "multiple solutions: particular=" + solution.particular() + " basis=" + solution.basis();
            case INCONSISTENT -> "no solution";
        };
    }

    private static String crt(String[] args) {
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

    private static String formatSolution(Optional<NumberTheory.CongruenceSolution> solution) {
        return solution.map(value -> "x = " + value.remainder() + " (mod " + value.period() + ")")
                .orElse("no solution");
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
