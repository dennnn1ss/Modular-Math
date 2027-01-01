package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;

/** A Caesar substitution cipher over a configurable alphabet. */
public final class CaesarCipher {
    private final Alphabet alphabet;
    private final int shift;

    /**
     * Creates a cipher using the uppercase Latin alphabet.
     *
     * @param key shift applied to alphabet indices
     */
    public CaesarCipher(BigInteger key) {
        this(key, Alphabet.DEFAULT);
    }

    /**
     * Creates a cipher over the given alphabet.
     *
     * @param key shift applied to alphabet indices
     * @param alphabet nonempty sequence of distinct Unicode code points
     * @throws IllegalArgumentException if the alphabet is invalid
     */
    public CaesarCipher(BigInteger key, String alphabet) {
        this.alphabet = Alphabet.of(alphabet);
        shift = key.mod(BigInteger.valueOf(this.alphabet.size())).intValueExact();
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
        return alphabet.transform(text, index -> (int) (((long) index + shift) % alphabet.size()));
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
        return alphabet.transform(text, index -> Math.floorMod((long) index - shift, alphabet.size()));
    }
}
