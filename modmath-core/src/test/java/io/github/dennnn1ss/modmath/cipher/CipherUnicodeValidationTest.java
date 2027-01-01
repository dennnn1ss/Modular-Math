package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CipherUnicodeValidationTest {
    @Test
    void rejectsIsolatedSurrogatesInAlphabetsTextAndKeywords() {
        String high = String.valueOf((char) 0xD800);
        String low = String.valueOf((char) 0xDC00);
        for (String invalid : new String[] {high, low, "A" + high + "B" + low, low + high}) {
            assertThrows(IllegalArgumentException.class, () -> new CaesarCipher(BigInteger.ONE, invalid));
            assertThrows(IllegalArgumentException.class, () -> new AffineCipher(BigInteger.ONE, BigInteger.ZERO, invalid));
            assertThrows(IllegalArgumentException.class, () -> new VigenereCipher("A", invalid));
            var caesar = new CaesarCipher(BigInteger.ONE, "AB😀");
            var affine = new AffineCipher(BigInteger.ONE, BigInteger.ZERO, "AB😀");
            var vigenere = new VigenereCipher("😀", "AB😀");
            for (Runnable operation : new Runnable[] {() -> caesar.encrypt(invalid), () -> caesar.decrypt(invalid),
                    () -> affine.encrypt(invalid), () -> affine.decrypt(invalid),
                    () -> vigenere.encrypt(invalid), () -> vigenere.decrypt(invalid),
                    () -> new VigenereCipher(invalid, "AB😀")}) {
                assertTrue(assertThrows(IllegalArgumentException.class, operation::run)
                        .getMessage().contains("isolated surrogate"));
            }
        }
    }

    @Test
    void acceptsValidPairsAsDistinctCodePoints() {
        String alphabet = "A😀𝄞B";
        String text = "😀A𝄞!B";
        var caesar = new CaesarCipher(BigInteger.ONE, alphabet);
        var affine = new AffineCipher(BigInteger.ONE, BigInteger.ONE, alphabet);
        var vigenere = new VigenereCipher("😀𝄞", alphabet);
        assertEquals(text, caesar.decrypt(caesar.encrypt(text)));
        assertEquals(text, affine.decrypt(affine.encrypt(text)));
        assertEquals(text, vigenere.decrypt(vigenere.encrypt(text)));
    }
}
