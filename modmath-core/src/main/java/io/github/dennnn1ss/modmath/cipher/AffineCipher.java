package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;

/** An affine substitution cipher over a configurable alphabet. */
public final class AffineCipher {
    private final Alphabet alphabet;
    private final int[] encryptionIndices;
    private final int[] decryptionIndices;

    /**
     * Creates a cipher using the uppercase Latin alphabet.
     *
     * @param a multiplier, coprime to 26
     * @param b offset applied after multiplication
     * @throws IllegalArgumentException if the multiplier is not coprime to 26
     */
    public AffineCipher(BigInteger a, BigInteger b) {
        this(a, b, Alphabet.DEFAULT);
    }

    /**
     * Creates a cipher over the given alphabet.
     *
     * @param a multiplier, coprime to the alphabet size
     * @param b offset applied after multiplication
     * @param alphabet nonempty sequence of distinct Unicode code points
     * @throws IllegalArgumentException if the alphabet is invalid or the multiplier is not coprime to its size
     */
    public AffineCipher(BigInteger a, BigInteger b, String alphabet) {
        this.alphabet = Alphabet.of(alphabet);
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

    /**
     * Encrypts text, leaving symbols outside the alphabet unchanged.
     *
     * @param text text containing valid Unicode code points
     * @return transformed text
     * @throws IllegalArgumentException if the text contains an isolated surrogate
     * @throws io.github.dennnn1ss.modmath.core.InvalidModError if a symbol is processed with a singleton alphabet
     */
    public String encrypt(String text) {
        return alphabet.transform(text, index -> encryptionIndices[index]);
    }

    /**
     * Decrypts text, leaving symbols outside the alphabet unchanged.
     *
     * @param text text containing valid Unicode code points
     * @return transformed text
     * @throws IllegalArgumentException if the text contains an isolated surrogate
     * @throws io.github.dennnn1ss.modmath.core.InvalidModError if a symbol is processed with a singleton alphabet
     */
    public String decrypt(String text) {
        return alphabet.transform(text, index -> decryptionIndices[index]);
    }
}
