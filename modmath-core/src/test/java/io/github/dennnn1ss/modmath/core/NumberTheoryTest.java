package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NumberTheoryTest {
    private static List<BigInteger> numbers(long... values) {
        return java.util.Arrays.stream(values).mapToObj(BigInteger::valueOf).toList();
    }

    @Test
    void solvesSystemsOfCongruences() {
        assertEquals(BigInteger.valueOf(23),
                NumberTheory.chineseRemainderTheorem(numbers(2, 3, 2), numbers(3, 5, 7)));
        assertEquals(BigInteger.valueOf(39),
                NumberTheory.chineseRemainderTheorem(numbers(0, 3, 4), numbers(3, 4, 5)));
        assertEquals(BigInteger.valueOf(4),
                NumberTheory.chineseRemainderTheorem(numbers(-1), numbers(5)));
    }

    @Test
    void returnsTheStrictCrtPeriodAlongsideTheCanonicalRemainder() {
        var result = NumberTheory.solveCoprimeChineseRemainder(
                new LinkedList<>(numbers(-1, 3, 2)), new LinkedList<>(numbers(3, 5, 7)));
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(23), BigInteger.valueOf(105)), result);
        assertEquals(result.remainder(), NumberTheory.chineseRemainderTheorem(numbers(-1, 3, 2), numbers(3, 5, 7)));
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(4), BigInteger.valueOf(5)),
                NumberTheory.solveCoprimeChineseRemainder(numbers(-1), numbers(5)));
    }

    @Test
    void preservesStrictCrtValidationOrder() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.solveCoprimeChineseRemainder(numbers(1, 2, 3), numbers(6, 9, 1)));
        assertEquals("Moduli must be pairwise coprime, but gcd(6, 9) != 1", error.getMessage());
        var original = assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.chineseRemainderTheorem(numbers(1, 2, 3), numbers(6, 9, 1)));
        assertEquals(error.getMessage(), original.getMessage());
    }

    @Test
    void solvesLinearCongruencesWithSignedAndUnboundedCoefficients() {
        BigInteger scale = BigInteger.TEN.pow(35);
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(6), BigInteger.valueOf(7)),
                NumberTheory.solveLinearCongruence(scale.multiply(BigInteger.valueOf(-6)),
                        scale.multiply(BigInteger.valueOf(-8)),
                        scale.multiply(BigInteger.valueOf(14))).orElseThrow());
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.ZERO, BigInteger.ONE),
                NumberTheory.solveLinearCongruence(BigInteger.ZERO, BigInteger.TWO, BigInteger.TWO).orElseThrow());
        assertTrue(NumberTheory.solveLinearCongruence(BigInteger.TWO, BigInteger.ONE,
                BigInteger.valueOf(4)).isEmpty());
        assertThrows(InvalidModError.class,
                () -> NumberTheory.solveLinearCongruence(BigInteger.ONE, BigInteger.ONE, BigInteger.ONE));
    }

    @Test
    void solvesGeneralizedChineseRemainder() {
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(14), BigInteger.valueOf(18)),
                NumberTheory.solveChineseRemainder(numbers(2, 5), numbers(6, 9)).orElseThrow());
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(14), BigInteger.valueOf(18)),
                NumberTheory.solveChineseRemainder(numbers(-4, 14, -4), numbers(6, 9, 6)).orElseThrow());
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(23), BigInteger.valueOf(105)),
                NumberTheory.solveChineseRemainder(numbers(2, 3, 2), numbers(3, 5, 7)).orElseThrow());
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(4), BigInteger.valueOf(5)),
                NumberTheory.solveChineseRemainder(numbers(-1), numbers(5)).orElseThrow());
        assertTrue(NumberTheory.solveChineseRemainder(numbers(1, 2), numbers(6, 9)).isEmpty());
        assertTrue(NumberTheory.solveChineseRemainder(numbers(1, 2), numbers(5, 5)).isEmpty());
    }

    @Test
    void validatesAllGeneralizedCrtInputsBeforeSolving() {
        assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.solveChineseRemainder(numbers(1), numbers(2, 3)));
        assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.solveChineseRemainder(numbers(), numbers()));
        assertThrows(InvalidModError.class,
                () -> NumberTheory.solveChineseRemainder(numbers(1, 2, 3), numbers(6, 9, 1)));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.solveChineseRemainder(
                new LinkedList<>(Arrays.asList(BigInteger.ONE, BigInteger.TWO, null)),
                new LinkedList<>(numbers(6, 9, 5))));
    }

    @Test
    void supportsLinkedListsForBothCrtVariants() {
        var remainders = new LinkedList<>(numbers(-1, 3, 2));
        var coprime = new LinkedList<>(numbers(3, 5, 7));
        assertEquals(NumberTheory.chineseRemainderTheorem(List.copyOf(remainders), List.copyOf(coprime)),
                NumberTheory.chineseRemainderTheorem(remainders, coprime));
        assertEquals(NumberTheory.solveChineseRemainder(List.copyOf(remainders), List.copyOf(coprime)),
                NumberTheory.solveChineseRemainder(remainders, coprime));
        assertEquals(new NumberTheory.CongruenceSolution(BigInteger.valueOf(14), BigInteger.valueOf(18)),
                NumberTheory.solveChineseRemainder(new LinkedList<>(numbers(2, 5, 14)),
                        new LinkedList<>(numbers(6, 9, 18))).orElseThrow());
    }

    @Test
    void validatesInput() {
        assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.chineseRemainderTheorem(numbers(1, 2), numbers(3, 4, 5)));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.chineseRemainderTheorem(numbers(1, 2), numbers(10, 20)));
        assertTrue(error.getMessage().contains("pairwise coprime"));
        assertThrows(IllegalArgumentException.class,
                () -> NumberTheory.chineseRemainderTheorem(numbers(), numbers()));
        assertThrows(InvalidModError.class,
                () -> NumberTheory.chineseRemainderTheorem(numbers(1), numbers(0)));
    }
}
