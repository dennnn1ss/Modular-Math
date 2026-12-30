package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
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
