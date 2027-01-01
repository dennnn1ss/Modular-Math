package io.github.dennnn1ss.modmath.cli;

import io.github.dennnn1ss.modmath.core.LinearSystems;
import io.github.dennnn1ss.modmath.core.ModInt;
import io.github.dennnn1ss.modmath.core.NumberTheory;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

final class CommandExecutor {
    private CommandExecutor() {}

    record Calculation(Object value, Supplier<String> formatter) {
        String display() { return formatter.get(); }
    }
    private record SystemResult(String status, List<BigInteger> particular, List<List<BigInteger>> basis) {}

    static Calculation calculate(String[] args) {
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
                .map(CommandExecutor::numbers).toList();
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
        return formatSolution(Optional.of(NumberTheory.solveCoprimeChineseRemainder(remainders, moduli)));
    }

    private static Calculation formatSolution(Optional<NumberTheory.CongruenceSolution> solution) {
        return new Calculation(solution.orElse(null), () -> solution
                .map(value -> "x = " + value.remainder() + " (mod " + value.period() + ")")
                .orElse("no solution"));
    }

    static void requireArguments(String[] args, int count) {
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
        return Arrays.stream(values.split(",", -1)).map(CommandExecutor::number).toList();
    }
}
