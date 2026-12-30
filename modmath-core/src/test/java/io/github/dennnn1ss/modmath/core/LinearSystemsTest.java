package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LinearSystemsTest {
    private static List<BigInteger> numbers(long... values) {
        return Arrays.stream(values).mapToObj(BigInteger::valueOf).toList();
    }

    private static void assertSatisfies(List<List<BigInteger>> matrix, List<BigInteger> constants,
                                        List<BigInteger> vector, BigInteger mod) {
        for (int row = 0; row < matrix.size(); row++) {
            BigInteger sum = BigInteger.ZERO;
            for (int column = 0; column < vector.size(); column++) {
                sum = sum.add(matrix.get(row).get(column).multiply(vector.get(column)));
            }
            assertEquals(constants.get(row).mod(mod), sum.mod(mod));
        }
    }

    @Test
    void solvesUniqueAndOverdeterminedSystems() {
        var matrix = List.of(numbers(0, 1), numbers(2, 3), numbers(2, 4));
        var constants = numbers(2, 3, 5);
        var solution = LinearSystems.solve(matrix, constants, BigInteger.valueOf(7));
        assertEquals(LinearSystems.Status.UNIQUE, solution.status());
        assertEquals(numbers(2, 2), solution.particular());
        assertEquals(List.of(), solution.basis());
        assertSatisfies(matrix, constants, solution.particular(), BigInteger.valueOf(7));
    }

    @Test
    void returnsParticularAndOrderedKernelBasisForUnderdeterminedSystem() {
        var matrix = List.of(numbers(0, 2, 4, -1), numbers(0, 4, 8, -2));
        var constants = numbers(3, 6);
        var mod = BigInteger.valueOf(7);
        var solution = LinearSystems.solve(matrix, constants, mod);
        assertEquals(LinearSystems.Status.MULTIPLE, solution.status());
        assertEquals(numbers(0, 5, 0, 0), solution.particular());
        assertEquals(List.of(numbers(1, 0, 0, 0), numbers(0, 5, 1, 0), numbers(0, 4, 0, 1)),
                solution.basis());
        assertSatisfies(matrix, constants, solution.particular(), mod);
        for (var direction : solution.basis()) {
            assertSatisfies(matrix, numbers(0, 0), direction, mod);
        }
    }

    @Test
    void handlesBinaryFieldAndLargeSignedValues() {
        BigInteger huge = BigInteger.TEN.pow(80);
        var matrix = List.of(List.of(huge.negate().subtract(BigInteger.ONE), BigInteger.ONE),
                numbers(1, 1));
        var constants = numbers(1, 0);
        var solution = LinearSystems.solve(matrix, constants, BigInteger.TWO);
        assertEquals(LinearSystems.Status.INCONSISTENT, solution.status());
        assertEquals(List.of(), solution.particular());
        assertEquals(List.of(), solution.basis());
        var zero = LinearSystems.solve(List.of(numbers(0, 0)), numbers(0), BigInteger.TWO);
        assertEquals(LinearSystems.Status.MULTIPLE, zero.status());
        assertEquals(List.of(numbers(1, 0), numbers(0, 1)), zero.basis());
    }

    @Test
    void validatesInputsAndKeepsResultsImmutable() {
        assertThrows(IllegalArgumentException.class,
                () -> LinearSystems.solve(List.of(numbers(1)), numbers(1), BigInteger.valueOf(6)));
        assertThrows(IllegalArgumentException.class,
                () -> LinearSystems.solve(List.of(numbers(1)), numbers(1), BigInteger.valueOf(-7)));
        assertThrows(IllegalArgumentException.class,
                () -> LinearSystems.solve(List.of(numbers(1), numbers(1, 2)), numbers(1, 2), BigInteger.TWO));
        assertThrows(IllegalArgumentException.class,
                () -> LinearSystems.solve(List.of(numbers(1)), numbers(), BigInteger.TWO));
        assertThrows(IllegalArgumentException.class,
                () -> LinearSystems.solve(List.of(), numbers(), BigInteger.TWO));
        var row = new ArrayList<>(numbers(1, 1));
        var solution = LinearSystems.solve(List.of(row), numbers(1), BigInteger.TWO);
        row.set(0, BigInteger.ZERO);
        assertEquals(numbers(1, 0), solution.particular());
        assertThrows(UnsupportedOperationException.class, () -> solution.particular().set(0, BigInteger.ZERO));
        assertThrows(UnsupportedOperationException.class, () -> solution.basis().get(0).set(0, BigInteger.ZERO));
    }
}
