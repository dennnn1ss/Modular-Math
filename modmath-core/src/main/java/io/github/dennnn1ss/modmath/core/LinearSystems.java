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
        BigInteger[][] matrix = new BigInteger[rows][columns + 1];
        for (int row = 0; row < rows; row++) {
            List<BigInteger> values = coefficients.get(row);
            if (values == null || values.size() != columns || constants.get(row) == null) {
                throw new IllegalArgumentException("Matrix must be rectangular and entries must be nonnull");
            }
            for (int column = 0; column < columns; column++) {
                if (values.get(column) == null) {
                    throw new IllegalArgumentException("Matrix entries must be nonnull");
                }
                matrix[row][column] = values.get(column).mod(mod);
            }
            matrix[row][columns] = constants.get(row).mod(mod);
        }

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
            for (int j = column; j <= columns; j++) {
                matrix[pivotRow][j] = matrix[pivotRow][j].multiply(inverse).mod(mod);
            }
            for (int row = 0; row < rows; row++) {
                if (row == pivotRow || matrix[row][column].signum() == 0) {
                    continue;
                }
                BigInteger factor = matrix[row][column];
                for (int j = column; j <= columns; j++) {
                    matrix[row][j] = matrix[row][j].subtract(factor.multiply(matrix[pivotRow][j])).mod(mod);
                }
            }
            pivots.add(column);
        }

        for (int row = pivots.size(); row < rows; row++) {
            if (matrix[row][columns].signum() != 0) {
                return new Solution(Status.INCONSISTENT, List.of(), List.of());
            }
        }
        BigInteger[] particular = new BigInteger[columns];
        Arrays.fill(particular, BigInteger.ZERO);
        for (int row = 0; row < pivots.size(); row++) {
            particular[pivots.get(row)] = matrix[row][columns];
        }
        List<List<BigInteger>> basis = new ArrayList<>();
        for (int column = 0; column < columns; column++) {
            if (pivots.contains(column)) {
                continue;
            }
            BigInteger[] direction = new BigInteger[columns];
            Arrays.fill(direction, BigInteger.ZERO);
            direction[column] = BigInteger.ONE;
            for (int row = 0; row < pivots.size(); row++) {
                direction[pivots.get(row)] = matrix[row][column].negate().mod(mod);
            }
            basis.add(List.of(direction));
        }
        return new Solution(basis.isEmpty() ? Status.UNIQUE : Status.MULTIPLE, List.of(particular), basis);
    }
}
