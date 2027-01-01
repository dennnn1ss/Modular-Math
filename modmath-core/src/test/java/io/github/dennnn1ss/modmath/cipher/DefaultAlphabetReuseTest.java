package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DefaultAlphabetReuseTest {
    @Test
    void sharesTheDefaultForImplicitAndExplicitValues() throws Exception {
        Alphabet expected = Alphabet.of(Alphabet.DEFAULT);
        assertSame(expected, Alphabet.of(new String(Alphabet.DEFAULT)));
        assertSame(expected, alphabetOf(new CaesarCipher(BigInteger.ONE)));
        assertSame(expected, alphabetOf(new CaesarCipher(BigInteger.ONE, new String(Alphabet.DEFAULT))));
        assertSame(expected, alphabetOf(new AffineCipher(BigInteger.ONE, BigInteger.ZERO)));
        assertSame(expected, alphabetOf(new AffineCipher(BigInteger.ONE, BigInteger.ZERO, Alphabet.DEFAULT)));
        assertSame(expected, alphabetOf(new VigenereCipher("A")));
        assertSame(expected, alphabetOf(new VigenereCipher("A", Alphabet.DEFAULT)));
    }

    @Test
    void keepsCustomAlphabetsIndependentAndValidatesThem() {
        assertNotSame(Alphabet.of("A😀B"), Alphabet.of("A😀B"));
        assertThrows(IllegalArgumentException.class, () -> Alphabet.of(null));
        assertThrows(IllegalArgumentException.class, () -> Alphabet.of(""));
        assertThrows(IllegalArgumentException.class, () -> Alphabet.of("A😀😀"));
        assertThrows(IllegalArgumentException.class, () -> Alphabet.of(String.valueOf((char) 0xD800)));
    }

    private static Alphabet alphabetOf(Object cipher) throws Exception {
        var field = cipher.getClass().getDeclaredField("alphabet");
        field.setAccessible(true);
        return (Alphabet) field.get(cipher);
    }
}
