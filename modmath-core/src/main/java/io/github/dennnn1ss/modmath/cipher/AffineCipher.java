package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;

/** An affine substitution cipher over a configurable alphabet. */
public final class AffineCipher {
    private final Alphabet alphabet;
    private final int[] encryptionIndices;
    private final int[] decryptionIndices;

    public AffineCipher(BigInteger a, BigInteger b) {
        this(a, b, Alphabet.DEFAULT);
    }

    public AffineCipher(BigInteger a, BigInteger b, String alphabet) {
        this.alphabet = new Alphabet(alphabet);
        int size = this.alphabet.size();
        BigInteger modulus = BigInteger.valueOf(size);
        if (!a.gcd(modulus).equals(BigInteger.ONE)) {
            throw new IllegalArgumentException("Key 'a' (" + a + ") must be coprime to the alphabet length (" + modulus + ").");
        }
        long multiplier = a.mod(modulus).longValueExact();
        long offset = b.mod(modulus).longValueExact();
        encryptionIndices = new int[size];
        decryptionIndices = new int[size];
        // Normalized indices fit in an int, so their product and sum fit in a long.
        for (int index = 0; index < size; index++) {
            int encrypted = (int) ((multiplier * index + offset) % size);
            encryptionIndices[index] = encrypted;
            decryptionIndices[encrypted] = index;
        }
    }

    public String encrypt(String text) {
        return alphabet.transform(text, index -> encryptionIndices[index]);
    }

    public String decrypt(String text) {
        return alphabet.transform(text, index -> decryptionIndices[index]);
    }
}
