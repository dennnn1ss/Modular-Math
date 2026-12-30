package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;

/** An affine substitution cipher over a configurable alphabet. */
public final class AffineCipher {
    private final Alphabet alphabet;
    private final BigInteger modulus;
    private final BigInteger multiplier;
    private final BigInteger offset;
    private final BigInteger inverse;

    public AffineCipher(BigInteger a, BigInteger b) {
        this(a, b, Alphabet.DEFAULT);
    }

    public AffineCipher(BigInteger a, BigInteger b, String alphabet) {
        this.alphabet = new Alphabet(alphabet);
        modulus = BigInteger.valueOf(this.alphabet.size());
        if (!a.gcd(modulus).equals(BigInteger.ONE)) {
            throw new IllegalArgumentException("Key 'a' (" + a + ") must be coprime to the alphabet length (" + modulus + ").");
        }
        multiplier = a.mod(modulus);
        offset = b.mod(modulus);
        inverse = multiplier.modInverse(modulus);
    }

    public String encrypt(String text) {
        return alphabet.transform(text, index -> multiplier.multiply(BigInteger.valueOf(index))
                .add(offset).mod(modulus).intValueExact());
    }

    public String decrypt(String text) {
        return alphabet.transform(text, index -> BigInteger.valueOf(index).subtract(offset)
                .multiply(inverse).mod(modulus).intValueExact());
    }
}
