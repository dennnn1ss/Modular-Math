package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModIntTest {
    private static BigInteger n(long value) {
        return BigInteger.valueOf(value);
    }

    @Test
    void normalizesValuesAndValidatesModulus() {
        assertEquals(n(5), new ModInt(-2, 7).value());
        assertEquals(n(3), new ModInt(10, 7).value());
        assertEquals(n(7), new ModInt(5, 7).mod());
        assertEquals("(5 % 7)", new ModInt(5, 7).toString());
        for (long modulus : new long[] {-1, 0, 1}) {
            assertThrows(InvalidModError.class, () -> new ModInt(5, modulus));
        }
    }

    @Test
    void arithmeticSupportsIntegersAndModularValues() {
        ModInt five = new ModInt(5, 7);
        assertEquals(new ModInt(2, 7), five.add(new ModInt(4, 7)));
        assertEquals(new ModInt(1, 7), five.add(n(10)));
        assertEquals(new ModInt(4, 7), new ModInt(2, 7).subtract(five));
        assertEquals(new ModInt(6, 7), new ModInt(2, 7).subtract(n(10)));
        assertEquals(new ModInt(6, 7), five.multiply(new ModInt(4, 7)));
        assertEquals(new ModInt(1, 7), five.multiply(n(3)));
        assertEquals(new ModInt(2, 7), five.negate());
        assertEquals(new ModInt(0, 7), new ModInt(0, 7).negate());
        assertEquals(new ModInt(3, 7), new ModInt(6, 7).divide(new ModInt(2, 7)));
        assertEquals(new ModInt(2, 7), new ModInt(6, 7).divide(n(3)));
        assertThrows(InvalidModOperationError.class, () -> five.add(new ModInt(3, 8)));
        assertThrows(InvalidModOperationError.class, () -> five.compareTo(new ModInt(3, 8)));
        assertThrows(InvalidInverseError.class, () -> new ModInt(6, 8).divide(n(2)));
    }

    @Test
    void powersAndInverses() {
        ModInt two = new ModInt(2, 7);
        assertEquals(new ModInt(1, 7), two.pow(n(3)));
        assertEquals(new ModInt(1, 7), two.pow(n(0)));
        assertEquals(new ModInt(4, 7), two.pow(n(-1)));
        assertEquals(new ModInt(2, 7), two.pow(n(-2)));
        assertEquals(new ModInt(4, 11), new ModInt(3, 11).inverse());
        assertEquals("Value and modulus must be coprime, got 2 and 8",
                assertThrows(InvalidInverseError.class, () -> new ModInt(2, 8).inverse()).getMessage());
        assertThrows(InvalidInverseError.class, () -> new ModInt(2, 8).pow(n(-1)));
    }

    @Test
    void equalityComparisonAndHashing() {
        ModInt two = new ModInt(2, 7);
        ModInt equivalent = new ModInt(9, 7);
        assertEquals(two, equivalent);
        assertEquals(two.hashCode(), equivalent.hashCode());
        assertNotEquals(two, new ModInt(2, 8));
        assertNotEquals(two, "2");
        assertEquals(0, two.compareTo(n(9)));
        assertEquals(-1, two.compareTo(new ModInt(5, 7)));
        Map<ModInt, String> values = new HashMap<>();
        values.put(two, "value");
        assertEquals("value", values.get(equivalent));
    }

    @Test
    void gcdAndBezoutIdentityHandleSignedInputs() {
        assertEquals(n(6), ModInt.gcd(n(-48), n(18)));
        assertEquals(n(1), ModInt.gcd(n(101), n(103)));
        assertEquals(n(5), ModInt.gcd(n(0), n(5)));
        for (long[] inputs : new long[][] {{48, 18}, {101, 10}, {-48, 18}, {48, -18}, {0, 0}}) {
            BigInteger a = n(inputs[0]);
            BigInteger b = n(inputs[1]);
            ModInt.ExtendedGcd result = ModInt.egcd(a, b);
            BigInteger expectedGcd = b.signum() < 0 ? a.gcd(b).negate() : a.gcd(b);
            assertEquals(expectedGcd, result.gcd());
            assertEquals(result.gcd(), a.multiply(result.x()).add(b.multiply(result.y())));
        }
        assertEquals(new ModInt.ExtendedGcd(n(6), n(1), n(3)), ModInt.egcd(n(-48), n(18)));
        assertEquals(new ModInt.ExtendedGcd(n(-6), n(1), n(3)), ModInt.egcd(n(48), n(-18)));
        assertEquals(new ModInt.ExtendedGcd(n(-6), n(-1), n(3)), ModInt.egcd(n(-48), n(-18)));
        assertEquals(new ModInt.ExtendedGcd(n(-48), n(1), n(0)), ModInt.egcd(n(-48), n(0)));
    }

    @Test
    void computesTotients() {
        long[][] cases = {{1, 1}, {2, 1}, {3, 2}, {4, 2}, {5, 4}, {9, 6}, {10, 4},
                {21, 12}, {99, 60}, {100, 40}, {101, 100}};
        for (long[] pair : cases) {
            assertEquals(n(pair[1]), ModInt.totient(n(pair[0])));
        }
        assertThrows(IllegalArgumentException.class, () -> ModInt.totient(n(0)));
        assertThrows(IllegalArgumentException.class, () -> ModInt.totient(n(-5)));
    }
}
