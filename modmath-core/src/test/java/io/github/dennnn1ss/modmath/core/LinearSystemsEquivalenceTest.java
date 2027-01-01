package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LinearSystemsEquivalenceTest {
    @Test
    void matchesBigIntegerReductionAcrossSizesAndModuli() {
        Random random = new Random(79243);
        for (String prime : List.of("2", "7", "65521", "2147483647", "4294967291",
                "170141183460469231731687303715884105727")) {
            BigInteger mod = new BigInteger(prime);
            for (int rows = 1; rows <= 6; rows++) {
                for (int columns = 1; columns <= 6; columns++) {
                    for (int sample = 0; sample < 5; sample++) {
                        List<List<BigInteger>> matrix = new LinkedList<>();
                        List<BigInteger> constants = new LinkedList<>();
                        for (int r = 0; r < rows; r++) {
                            List<BigInteger> values = new LinkedList<>();
                            for (int c = 0; c < columns; c++) {
                                BigInteger value = new BigInteger(180, random);
                                if (random.nextBoolean()) value = value.negate();
                                if (sample == 0 || (sample == 1 && c % 2 == 0)) value = BigInteger.ZERO;
                                values.add(value);
                            }
                            matrix.add(values);
                            constants.add(sample == 0 ? BigInteger.ZERO : new BigInteger(180, random).negate());
                        }
                        assertEquals(reference(matrix, constants, mod), LinearSystems.solve(matrix, constants, mod),
                                "mod=" + mod + ", rows=" + rows + ", columns=" + columns + ", sample=" + sample);
                    }
                }
            }
        }
    }

    // Independent straightforward BigInteger Gauss-Jordan reference.
    private static LinearSystems.Solution reference(List<List<BigInteger>> a, List<BigInteger> b, BigInteger p) {
        int rows = a.size(), columns = a.get(0).size();
        BigInteger[][] m = new BigInteger[rows][columns + 1];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) m[r][c] = a.get(r).get(c).mod(p);
            m[r][columns] = b.get(r).mod(p);
        }
        List<Integer> pivots = new ArrayList<>();
        for (int c = 0; c < columns && pivots.size() < rows; c++) {
            int r = pivots.size(), s = r;
            while (s < rows && m[s][c].signum() == 0) s++;
            if (s == rows) continue;
            BigInteger[] temp = m[r]; m[r] = m[s]; m[s] = temp;
            BigInteger inv = m[r][c].modInverse(p);
            for (int j = 0; j <= columns; j++) m[r][j] = m[r][j].multiply(inv).mod(p);
            for (int i = 0; i < rows; i++) {
                if (i == r) continue;
                BigInteger factor = m[i][c];
                for (int j = 0; j <= columns; j++) {
                    m[i][j] = m[i][j].subtract(factor.multiply(m[r][j])).mod(p);
                }
            }
            pivots.add(c);
        }
        for (int r = pivots.size(); r < rows; r++) {
            if (m[r][columns].signum() != 0) {
                return new LinearSystems.Solution(LinearSystems.Status.INCONSISTENT, List.of(), List.of());
            }
        }
        BigInteger[] particular = new BigInteger[columns];
        Arrays.fill(particular, BigInteger.ZERO);
        for (int r = 0; r < pivots.size(); r++) particular[pivots.get(r)] = m[r][columns];
        List<List<BigInteger>> basis = new ArrayList<>();
        for (int c = 0; c < columns; c++) {
            if (pivots.contains(c)) continue;
            BigInteger[] v = new BigInteger[columns];
            Arrays.fill(v, BigInteger.ZERO);
            v[c] = BigInteger.ONE;
            for (int r = 0; r < pivots.size(); r++) v[pivots.get(r)] = m[r][c].negate().mod(p);
            basis.add(List.of(v));
        }
        return new LinearSystems.Solution(basis.isEmpty() ? LinearSystems.Status.UNIQUE : LinearSystems.Status.MULTIPLE,
                List.of(particular), basis);
    }
}
