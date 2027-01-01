package io.github.dennnn1ss.modmath.core;

import io.github.dennnn1ss.modmath.cipher.AffineCipher;
import io.github.dennnn1ss.modmath.cipher.CaesarCipher;
import io.github.dennnn1ss.modmath.cipher.VigenereCipher;
import java.math.BigInteger;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArithmeticPropertiesTest {
    private static BigInteger n(long value) {
        return BigInteger.valueOf(value);
    }

    @Property(tries = 500)
    void modularArithmeticMatchesIntegerOracle(@ForAll @IntRange(min = -1000, max = 1000) int a,
                                               @ForAll @IntRange(min = -1000, max = 1000) int b,
                                               @ForAll @IntRange(min = 2, max = 100) int modulus) {
        var x = new ModInt(a, modulus);
        var y = new ModInt(b, modulus);
        assertEquals(n(Math.floorMod(a, modulus)), x.value());
        assertEquals(n(Math.floorMod(a + b, modulus)), x.add(y).value());
        assertEquals(n(Math.floorMod(a - b, modulus)), x.subtract(y).value());
        assertEquals(n(Math.floorMod(a * b, modulus)), x.multiply(y).value());
        int inverse = -1;
        for (int i = 0; i < modulus; i++) {
            if (Math.floorMod(a * i, modulus) == 1) {
                inverse = i;
                break;
            }
        }
        if (inverse < 0) assertThrows(InvalidInverseError.class, x::inverse);
        else assertEquals(n(inverse), x.inverse().value());
    }

    @Property(tries = 500)
    void bezoutIdentityAndGcd(@ForAll @IntRange(min = -10000, max = 10000) int a,
                              @ForAll @IntRange(min = -10000, max = 10000) int b) {
        var result = ModInt.egcd(n(a), n(b));
        assertEquals(result.gcd(), n(a).multiply(result.x()).add(n(b).multiply(result.y())));
        assertEquals(n(a).gcd(n(b)), result.gcd().abs());
    }

    @Property(tries = 500)
    void linearCongruenceMatchesEnumeration(@ForAll @IntRange(min = -80, max = 80) int a,
                                            @ForAll @IntRange(min = -80, max = 80) int b,
                                            @ForAll @IntRange(min = 2, max = 50) int modulus) {
        Set<Integer> expected = new HashSet<>();
        for (int x = 0; x < modulus; x++) {
            if (Math.floorMod(a * x - b, modulus) == 0) expected.add(x);
        }
        var result = NumberTheory.solveLinearCongruence(n(a), n(b), n(modulus));
        Set<Integer> actual = new HashSet<>();
        if (result.isPresent()) {
            var solution = result.get();
            int period = solution.period().intValueExact();
            int remainder = solution.remainder().intValueExact();
            if (period <= 0 || remainder < 0 || remainder >= period) throw new AssertionError("Invalid period");
            for (int x = 0; x < modulus; x++) if (x % period == remainder) actual.add(x);
        }
        assertEquals(expected, actual);
    }

    @Property(tries = 500)
    void crtMatchesEnumeration(@ForAll @IntRange(min = -20, max = 20) int a,
                               @ForAll @IntRange(min = -20, max = 20) int b,
                               @ForAll @IntRange(min = 2, max = 15) int m,
                               @ForAll @IntRange(min = 2, max = 15) int n) {
        int period = m;
        while (period % n != 0) period += m;
        int expected = -1;
        for (int x = 0; x < period; x++) {
            if (Math.floorMod(x - a, m) == 0 && Math.floorMod(x - b, n) == 0) {
                expected = x;
                break;
            }
        }
        var result = NumberTheory.solveChineseRemainder(List.of(n(a), n(b)), List.of(n(m), n(n)));
        assertEquals(expected >= 0, result.isPresent());
        if (expected >= 0) {
            assertEquals(n(expected), result.orElseThrow().remainder());
            assertEquals(n(period), result.orElseThrow().period());
        }
        if (n(m).gcd(n(n)).equals(BigInteger.ONE)) {
            var coprime = NumberTheory.solveCoprimeChineseRemainder(List.of(n(a), n(b)), List.of(n(m), n(n)));
            assertEquals(n(expected), coprime.remainder());
            assertEquals(n(period), coprime.period());
        }
    }

    @Property(tries = 250)
    void linearSystemAndBasisMatchExhaustiveEnumeration(
            @ForAll @IntRange(min = 0, max = 4) int a, @ForAll @IntRange(min = 0, max = 4) int b,
            @ForAll @IntRange(min = 0, max = 4) int c, @ForAll @IntRange(min = 0, max = 4) int d,
            @ForAll @IntRange(min = 0, max = 4) int e, @ForAll @IntRange(min = 0, max = 4) int f,
            @ForAll @IntRange(min = 0, max = 4) int g, @ForAll @IntRange(min = 0, max = 4) int h) {
        var matrix = List.of(List.of(n(a), n(b), n(c)), List.of(n(d), n(e), n(f)));
        var solution = LinearSystems.solve(matrix, List.of(n(g), n(h)), n(5));
        Set<Integer> expected = new HashSet<>();
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) for (int z = 0; z < 5; z++) {
            if ((a*x + b*y + c*z) % 5 == g && (d*x + e*y + f*z) % 5 == h) {
                expected.add(x * 25 + y * 5 + z);
            }
        }
        assertEquals(expected.isEmpty() ? LinearSystems.Status.INCONSISTENT
                : expected.size() == 1 ? LinearSystems.Status.UNIQUE : LinearSystems.Status.MULTIPLE, solution.status());
        Set<Integer> actual = new HashSet<>();
        if (solution.status() != LinearSystems.Status.INCONSISTENT) {
            int[] vector = solution.particular().stream().mapToInt(BigInteger::intValueExact).toArray();
            span(solution.basis(), 0, vector, actual);
            int count = 1;
            for (int i = 0; i < solution.basis().size(); i++) count *= 5;
            assertEquals(count, actual.size(), "Basis vectors must be independent");
        }
        assertEquals(expected, actual);
    }

    private static void span(List<List<BigInteger>> basis, int index, int[] vector, Set<Integer> result) {
        if (index == basis.size()) {
            result.add(vector[0] * 25 + vector[1] * 5 + vector[2]);
            return;
        }
        var direction = basis.get(index);
        int[] next = vector.clone();
        for (int i = 0; i < 5; i++) {
            span(basis, index + 1, next, result);
            for (int j = 0; j < 3; j++) next[j] = (next[j] + direction.get(j).intValueExact()) % 5;
        }
    }

    @Property(tries = 300)
    void cipherRoundTrips(@ForAll @Size(max = 40) List<@IntRange(min = 0, max = 28) Integer> symbols,
                          @ForAll @IntRange(min = -100, max = 100) int shift,
                          @ForAll @IntRange(min = 0, max = 10) int keyIndex) {
        int[] alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ !😀".codePoints().toArray();
        StringBuilder text = new StringBuilder();
        for (int symbol : symbols) text.appendCodePoint(alphabet[symbol]);
        String plain = text.toString();
        int[] multipliers = {1, 3, 5, 7, 9, 11, 15, 17, 19, 21, 23, 25};
        var caesar = new CaesarCipher(n(shift));
        var affine = new AffineCipher(n(multipliers[keyIndex]), n(shift));
        var vigenere = new VigenereCipher("KEY");
        assertEquals(plain, caesar.decrypt(caesar.encrypt(plain)));
        assertEquals(plain, affine.decrypt(affine.encrypt(plain)));
        assertEquals(plain, vigenere.decrypt(vigenere.encrypt(plain)));
    }
}
