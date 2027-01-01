package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Solves linear systems over a prime field. */
public final class LinearSystems {
    private LinearSystems() {}

    public enum Status {
        UNIQUE, MULTIPLE, INCONSISTENT
    }

    /** A particular solution and a basis for the homogeneous system. */
    public record Solution(Status status, List<BigInteger> particular, List<List<BigInteger>> basis) {
        public Solution {
            particular = List.copyOf(particular);
            basis = basis.stream().map(List::copyOf).toList();
        }
    }

    /**
     * Solves coefficients * x = constants modulo a prime. The coefficient matrix
     * must have at least one row and one column.
     */
    public static Solution solve(List<List<BigInteger>> coefficients, List<BigInteger> constants,
                                 BigInteger mod) {
        if (mod == null || mod.signum() <= 0 || !mod.isProbablePrime(100)) {
            throw new IllegalArgumentException("Modulus must be prime");
        }
        if (coefficients == null || constants == null || coefficients.isEmpty()
                || coefficients.size() != constants.size() || coefficients.get(0) == null
                || coefficients.get(0).isEmpty()) {
            throw new IllegalArgumentException("Expected a nonempty matrix and one constant per row");
        }
        int rows = coefficients.size();
        int columns = coefficients.get(0).size();
        boolean small = mod.bitLength() <= 31;
        BigInteger[][] matrix = small ? null : new BigInteger[rows][columns + 1];
        long[][] smallMatrix = small ? new long[rows][columns + 1] : null;
        var constantIterator = constants.iterator();
        int row = 0;
        for (List<BigInteger> values : coefficients) {
            BigInteger constant = constantIterator.next();
            if (values == null || values.size() != columns || constant == null) {
                throw new IllegalArgumentException("Matrix must be rectangular and entries must be nonnull");
            }
            int column = 0;
            for (BigInteger value : values) {
                if (value == null) {
                    throw new IllegalArgumentException("Matrix entries must be nonnull");
                }
                BigInteger normalized = value.mod(mod);
                if (small) smallMatrix[row][column] = normalized.longValueExact();
                else matrix[row][column] = normalized;
                column++;
            }
            BigInteger normalized = constant.mod(mod);
            if (small) smallMatrix[row][columns] = normalized.longValueExact();
            else matrix[row][columns] = normalized;
            row++;
        }

        List<Integer> pivots = small
                ? reduceSmall(smallMatrix, mod) : reduceBig(matrix, mod);
        MatrixEntry entry = small
                ? (r, c) -> BigInteger.valueOf(smallMatrix[r][c])
                : (r, c) -> matrix[r][c];

        for (int r = pivots.size(); r < rows; r++) {
            if (entry.get(r, columns).signum() != 0) {
                return new Solution(Status.INCONSISTENT, List.of(), List.of());
            }
        }
        BigInteger[] particular = new BigInteger[columns];
        Arrays.fill(particular, BigInteger.ZERO);
        boolean[] pivotColumns = new boolean[columns];
        for (int r = 0; r < pivots.size(); r++) {
            int pivot = pivots.get(r);
            pivotColumns[pivot] = true;
            particular[pivot] = entry.get(r, columns);
        }
        List<List<BigInteger>> basis = new ArrayList<>();
        for (int column = 0; column < columns; column++) {
            if (pivotColumns[column]) {
                continue;
            }
            BigInteger[] direction = new BigInteger[columns];
            Arrays.fill(direction, BigInteger.ZERO);
            direction[column] = BigInteger.ONE;
            for (int r = 0; r < pivots.size(); r++) {
                direction[pivots.get(r)] = entry.get(r, column).negate().mod(mod);
            }
            basis.add(List.of(direction));
        }
        return new Solution(basis.isEmpty() ? Status.UNIQUE : Status.MULTIPLE, List.of(particular), basis);
    }

    // Every value is canonical. With p <= Integer.MAX_VALUE, a*b and
    // a-b*c fit in a signed long, including during elimination.
    private interface MatrixEntry {
        BigInteger get(int row, int column);
    }

    private static List<Integer> reduceSmall(long[][] values, BigInteger mod) {
        int rows = values.length;
        int columns = values[0].length - 1;
        long p = mod.longValueExact();
        List<Integer> pivots = new ArrayList<>();
        for (int column = 0; column < columns && pivots.size() < rows; column++) {
            int pivotRow = pivots.size();
            int selected = pivotRow;
            while (selected < rows && values[selected][column] == 0) {
                selected++;
            }
            if (selected == rows) {
                continue;
            }
            long[] swapped = values[pivotRow];
            values[pivotRow] = values[selected];
            values[selected] = swapped;
            long pivot = values[pivotRow][column];
            long inverse = pivot == 1 ? 1 : BigInteger.valueOf(pivot).modInverse(mod).longValueExact();
            values[pivotRow][column] = 1;
            if (inverse != 1) {
                for (int j = column + 1; j <= columns; j++) {
                    values[pivotRow][j] = values[pivotRow][j] * inverse % p;
                }
            }
            for (int r = 0; r < rows; r++) {
                if (r == pivotRow || values[r][column] == 0) {
                    continue;
                }
                long factor = values[r][column];
                values[r][column] = 0;
                for (int j = column + 1; j <= columns; j++) {
                    long value = (values[r][j] - factor * values[pivotRow][j]) % p;
                    values[r][j] = value < 0 ? value + p : value;
                }
            }
            pivots.add(column);
        }
        return pivots;
    }

    private static List<Integer> reduceBig(BigInteger[][] matrix, BigInteger mod) {
        int rows = matrix.length;
        int columns = matrix[0].length - 1;
        List<Integer> pivots = new ArrayList<>();
        for (int column = 0; column < columns && pivots.size() < rows; column++) {
            int pivotRow = pivots.size();
            int selected = pivotRow;
            while (selected < rows && matrix[selected][column].signum() == 0) {
                selected++;
            }
            if (selected == rows) {
                continue;
            }
            BigInteger[] swapped = matrix[pivotRow];
            matrix[pivotRow] = matrix[selected];
            matrix[selected] = swapped;
            BigInteger inverse = matrix[pivotRow][column].modInverse(mod);
            matrix[pivotRow][column] = BigInteger.ONE;
            for (int j = column + 1; j <= columns; j++) {
                matrix[pivotRow][j] = matrix[pivotRow][j].multiply(inverse).mod(mod);
            }
            for (int row = 0; row < rows; row++) {
                if (row == pivotRow || matrix[row][column].signum() == 0) {
                    continue;
                }
                BigInteger factor = matrix[row][column];
                matrix[row][column] = BigInteger.ZERO;
                for (int j = column + 1; j <= columns; j++) {
                    matrix[row][j] = matrix[row][j].subtract(factor.multiply(matrix[pivotRow][j])).mod(mod);
                }
            }
            pivots.add(column);
        }

        return pivots;
    }
}
