package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;

/** Solves linear systems over a prime field. */
public final class LinearSystems {
    private LinearSystems() {}

    /** The number of solutions over the field. */
    public enum Status {
        /** Exactly one solution. */
        UNIQUE,
        /** More than one solution. */
        MULTIPLE,
        /** No solution. */
        INCONSISTENT
    }

    /**
     * A particular solution and a basis for the homogeneous system. For a
     * consistent system, all solutions are the particular vector plus any
     * linear combination of the basis vectors. For an inconsistent system,
     * both lists are empty.
     *
     * <p>The basis returned by {@link #solve} is an immutable lazy list.
     * Its vectors are ordered by increasing free column and support constant-time
     * indexed access. Iterating or serializing every coordinate still takes
     * time proportional to the number of basis entries.
     * @param status consistency and uniqueness of the system
     * @param particular canonical particular vector, or empty if inconsistent
     * @param basis homogeneous basis vectors, or empty if unique or inconsistent
     */
    public record Solution(Status status, List<BigInteger> particular, List<List<BigInteger>> basis) {
        /**
         * Creates a solution with immutable lists.
         * @param status solution status
         * @param particular particular vector
         * @param basis homogeneous basis vectors
         */
        public Solution {
            particular = List.copyOf(particular);
            // The private lazy basis owns its data and is already immutable.
            if (!(basis instanceof LazyBasis)) {
                basis = basis.stream().map(List::copyOf).toList();
            }
        }
    }

    /**
     * A solution summary without the homogeneous basis.
     * @param status consistency and uniqueness of the system
     * @param particular canonical particular vector, or empty if inconsistent
     */
    public record ParticularSolution(Status status, List<BigInteger> particular) {
        /**
         * Creates a summary with an immutable particular vector.
         * @param status solution status
         * @param particular particular vector
         */
        public ParticularSolution {
            particular = List.copyOf(particular);
        }
    }

    /**
     * Solves coefficients * x = constants modulo a prime. The coefficient matrix
     * must have at least one row and one column.
     * Entries may be signed and are reduced modulo the prime. The modulus is
     * tested for probable primality with certainty 100.
     * @param coefficients rectangular matrix with one row per equation
     * @param constants one right-hand side per row
     * @param mod prime modulus
     * @return the status, particular vector and lazy homogeneous basis
     * @throws IllegalArgumentException if the input is null, empty, ragged,
     *         contains null entries, or the modulus is not a positive probable prime
     */
    public static Solution solve(List<List<BigInteger>> coefficients, List<BigInteger> constants,
                                 BigInteger mod) {
        return solve(coefficients, constants, mod, true);
    }

    /**
     * Solves the system without constructing a homogeneous basis. The input
     * contract and status values are the same as for {@link #solve}.
     * @param coefficients rectangular, nonempty matrix
     * @param constants one right-hand side per row
     * @param mod prime modulus
     * @return the status and canonical particular vector
     * @throws IllegalArgumentException if the input is invalid
     */
    public static ParticularSolution solveParticular(List<List<BigInteger>> coefficients,
                                                     List<BigInteger> constants, BigInteger mod) {
        Solution solution = solve(coefficients, constants, mod, false);
        return new ParticularSolution(solution.status(), solution.particular());
    }

    private static Solution solve(List<List<BigInteger>> coefficients, List<BigInteger> constants,
                                  BigInteger mod, boolean includeBasis) {
        if (mod == null || mod.signum() <= 0) {
            throw new IllegalArgumentException("Modulus must be prime");
        }
        if (coefficients == null || constants == null || coefficients.isEmpty()
                || coefficients.size() != constants.size() || coefficients.get(0) == null
                || coefficients.get(0).isEmpty()) {
            throw new IllegalArgumentException("Expected a nonempty matrix and one constant per row");
        }
        int rows = coefficients.size();
        int columns = coefficients.get(0).size();
        if (columns == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Matrix is too wide for an augmented column");
        }
        // Validate the entire shape before traversing entries or allocating a dense matrix.
        for (List<BigInteger> values : coefficients) {
            if (values == null || values.size() != columns) {
                throw new IllegalArgumentException("Matrix must be rectangular and entries must be nonnull");
            }
        }
        for (List<BigInteger> values : coefficients) {
            for (BigInteger value : values) {
                if (value == null) {
                    throw new IllegalArgumentException("Matrix entries must be nonnull");
                }
            }
        }
        for (BigInteger constant : constants) {
            if (constant == null) {
                throw new IllegalArgumentException("Matrix must be rectangular and entries must be nonnull");
            }
        }
        if (!mod.isProbablePrime(100)) {
            throw new IllegalArgumentException("Modulus must be prime");
        }
        boolean small = mod.bitLength() <= 31;
        BigInteger[][] matrix = small ? null : new BigInteger[rows][columns + 1];
        long[][] smallMatrix = small ? new long[rows][columns + 1] : null;
        var constantIterator = constants.iterator();
        int row = 0;
        for (List<BigInteger> values : coefficients) {
            BigInteger constant = constantIterator.next();
            int column = 0;
            for (BigInteger value : values) {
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
        for (int r = 0; r < pivots.size(); r++) {
            int pivot = pivots.get(r);
            particular[pivot] = entry.get(r, columns);
        }
        Status status = pivots.size() == columns ? Status.UNIQUE : Status.MULTIPLE;
        List<List<BigInteger>> basis = includeBasis && status == Status.MULTIPLE
                ? new LazyBasis(columns, pivots, smallMatrix, matrix, mod)
                : List.of();
        return new Solution(status, List.of(particular), basis);
    }

    // Owns only the pivot/free coefficients needed for the basis. The reduced
    // matrix is not retained after solving.
    private static final class LazyBasis extends AbstractList<List<BigInteger>> implements RandomAccess {
        private final int[] pivotRows;
        private final int[] freeColumns;
        private final long[][] smallRows;
        private final BigInteger[][] bigRows;
        private final BigInteger mod;
        private final long smallMod;

        private LazyBasis(int columns, List<Integer> pivots, long[][] smallMatrix,
                          BigInteger[][] matrix, BigInteger mod) {
            this.mod = mod;
            this.smallMod = smallMatrix == null ? 0 : mod.longValueExact();
            pivotRows = new int[columns];
            Arrays.fill(pivotRows, -1);
            for (int row = 0; row < pivots.size(); row++) {
                pivotRows[pivots.get(row)] = row;
            }
            freeColumns = new int[columns - pivots.size()];
            int index = 0;
            for (int column = 0; column < columns; column++) {
                if (pivotRows[column] < 0) {
                    freeColumns[index++] = column;
                }
            }
            smallRows = smallMatrix == null ? null : new long[pivots.size()][freeColumns.length];
            bigRows = matrix == null ? null : new BigInteger[pivots.size()][freeColumns.length];
            for (int row = 0; row < pivots.size(); row++) {
                for (int free = 0; free < freeColumns.length; free++) {
                    int column = freeColumns[free];
                    if (smallRows != null) smallRows[row][free] = smallMatrix[row][column];
                    else bigRows[row][free] = matrix[row][column];
                }
            }
        }

        @Override
        public int size() {
            return freeColumns.length;
        }

        @Override
        public List<BigInteger> get(int index) {
            return new LazyDirection(this, Objects.checkIndex(index, size()));
        }

        private BigInteger coordinate(int free, int column) {
            int row = pivotRows[Objects.checkIndex(column, pivotRows.length)];
            if (row < 0) {
                return column == freeColumns[free] ? BigInteger.ONE : BigInteger.ZERO;
            }
            if (smallRows != null) {
                long value = smallRows[row][free];
                return value == 0 ? BigInteger.ZERO : BigInteger.valueOf(smallMod - value);
            }
            BigInteger value = bigRows[row][free];
            return value.signum() == 0 ? BigInteger.ZERO : mod.subtract(value);
        }
    }

    private static final class LazyDirection extends AbstractList<BigInteger> implements RandomAccess {
        private final LazyBasis basis;
        private final int free;

        private LazyDirection(LazyBasis basis, int free) {
            this.basis = basis;
            this.free = free;
        }

        @Override
        public int size() {
            return basis.pivotRows.length;
        }

        @Override
        public BigInteger get(int index) {
            return basis.coordinate(free, index);
        }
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
            if (!matrix[pivotRow][column].equals(BigInteger.ONE)) {
                BigInteger inverse = matrix[pivotRow][column].modInverse(mod);
                matrix[pivotRow][column] = BigInteger.ONE;
                for (int j = column + 1; j <= columns; j++) {
                    matrix[pivotRow][j] = matrix[pivotRow][j].multiply(inverse).mod(mod);
                }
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
