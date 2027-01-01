package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.AbstractList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LinearSystemsValidationTest {
    @Test
    void rejectsRaggedMatrixBeforeTraversingOrCheckingPrimality() {
        List<BigInteger> wideRow = new AbstractList<>() {
            @Override
            public BigInteger get(int index) {
                throw new AssertionError("Ragged matrix entries must not be traversed");
            }

            @Override
            public int size() {
                return 3_000;
            }
        };
        assertThrows(IllegalArgumentException.class, () -> LinearSystems.solve(
                List.of(wideRow, List.of(BigInteger.ONE)),
                List.of(BigInteger.ZERO, BigInteger.ZERO), uncheckedModulus()));
    }

    @Test
    void rejectsNullEntriesAndConstantsBeforeCheckingPrimality() {
        assertThrows(IllegalArgumentException.class, () -> LinearSystems.solve(
                List.of(Arrays.asList(BigInteger.ONE, null)), List.of(BigInteger.ZERO), uncheckedModulus()));
        assertThrows(IllegalArgumentException.class, () -> LinearSystems.solve(
                List.of(List.of(BigInteger.ONE)), Arrays.asList((BigInteger) null), uncheckedModulus()));
        assertThrows(IllegalArgumentException.class, () -> LinearSystems.solve(
                Arrays.asList(List.of(BigInteger.ONE), null), List.of(BigInteger.ZERO, BigInteger.ZERO),
                uncheckedModulus()));
    }

    @Test
    void acceptsLinkedLists() {
        var row = new LinkedList<>(List.of(BigInteger.ONE, BigInteger.ZERO));
        var matrix = new LinkedList<List<BigInteger>>(List.of(row));
        var constants = new LinkedList<>(List.of(BigInteger.ONE));
        var solution = LinearSystems.solve(matrix, constants, BigInteger.TWO);
        assertEquals(LinearSystems.Status.MULTIPLE, solution.status());
        assertEquals(List.of(BigInteger.ONE, BigInteger.ZERO), solution.particular());
    }

    private static BigInteger uncheckedModulus() {
        return new BigInteger("7") {
            @Override
            public boolean isProbablePrime(int certainty) {
                throw new AssertionError("Invalid inputs must be rejected before primality testing");
            }
        };
    }
}
