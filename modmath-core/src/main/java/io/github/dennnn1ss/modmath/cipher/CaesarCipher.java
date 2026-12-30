package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;

/** A Caesar substitution cipher over a configurable alphabet. */
public final class CaesarCipher {
    private final Alphabet alphabet;
    private final int shift;

    public CaesarCipher(BigInteger key) {
        this(key, Alphabet.DEFAULT);
    }

    public CaesarCipher(BigInteger key, String alphabet) {
        this.alphabet = new Alphabet(alphabet);
        shift = key.mod(BigInteger.valueOf(this.alphabet.size())).intValueExact();
    }

    public String encrypt(String text) {
        return alphabet.transform(text, index -> (int) (((long) index + shift) % alphabet.size()));
    }

    public String decrypt(String text) {
        return alphabet.transform(text, index -> Math.floorMod((long) index - shift, alphabet.size()));
    }
}
