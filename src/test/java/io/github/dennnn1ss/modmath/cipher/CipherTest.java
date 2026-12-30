package io.github.dennnn1ss.modmath.cipher;

import io.github.dennnn1ss.modmath.core.InvalidModError;
import java.math.BigInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CipherTest {
    @Test
    void caesarEncryptsAndDecrypts() {
        CaesarCipher cipher = new CaesarCipher(BigInteger.valueOf(3));
        assertEquals("DEF", cipher.encrypt("ABC"));
        assertEquals("ABC", cipher.encrypt("XYZ"));
        assertEquals("KHOOR ZRUOG", cipher.encrypt("HELLO WORLD"));
        assertEquals("HELLO WORLD", cipher.decrypt("KHOOR ZRUOG"));
        assertEquals("XYZ", cipher.decrypt("ABC"));
    }

    @Test
    void caesarSupportsCustomAlphabetsAndNegativeKeys() {
        CaesarCipher custom = new CaesarCipher(BigInteger.valueOf(5), "abcdefghijklmnopqrstuvwxyz");
        assertEquals("fgh", custom.encrypt("abc"));
        assertEquals("abc", custom.decrypt("fgh"));
        CaesarCipher negative = new CaesarCipher(BigInteger.valueOf(-3));
        assertEquals("ABC", negative.encrypt("DEF"));
        assertEquals("DEF", negative.decrypt("ABC"));
        assertThrows(IllegalArgumentException.class, () -> new CaesarCipher(BigInteger.ZERO, ""));
    }

    @Test
    void affineEncryptsAndDecrypts() {
        AffineCipher cipher = new AffineCipher(BigInteger.valueOf(5), BigInteger.valueOf(8));
        assertEquals("INS", cipher.encrypt("ABC"));
        assertEquals("RCLLA OAPLX", cipher.encrypt("HELLO WORLD"));
        assertEquals("ABC", cipher.decrypt("INS"));
        assertEquals("HELLO WORLD", cipher.decrypt("RCLLA OAPLX"));
        assertEquals("abc 123!", cipher.encrypt("abc 123!"));
    }

    @Test
    void affineValidatesKeysAndSupportsCustomAlphabets() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new AffineCipher(BigInteger.valueOf(2), BigInteger.valueOf(3)));
        assertTrue(error.getMessage().contains("must be coprime"));
        AffineCipher cipher = new AffineCipher(BigInteger.valueOf(3), BigInteger.ONE, "0123456789");
        assertEquals("470", cipher.encrypt("123"));
        assertEquals("123", cipher.decrypt("470"));
    }

    @Test
    void vigenereEncryptsAndDecrypts() {
        VigenereCipher cipher = new VigenereCipher("KEY");
        assertEquals("RIJVS", cipher.encrypt("HELLO"));
        assertEquals("HELLO", cipher.decrypt("RIJVS"));
        VigenereCipher alternating = new VigenereCipher("AB");
        assertEquals("HF LMO", alternating.encrypt("HE LLO"));
        assertEquals("HE LLO", alternating.decrypt("HF LMO"));
        VigenereCipher custom = new VigenereCipher("12", "0123456789");
        assertEquals("68", custom.encrypt("56"));
        assertEquals("56", custom.decrypt("68"));
    }

    @Test
    void vigenereValidatesKeyword() {
        assertThrows(IllegalArgumentException.class, () -> new VigenereCipher("", "ABC"));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new VigenereCipher("KEY1"));
        assertTrue(error.getMessage().contains("character '1' not in alphabet"));
    }

    @Test
    void alphabetsUseUnicodeCodePoints() {
        CaesarCipher cipher = new CaesarCipher(BigInteger.ONE, "A😀B");
        assertEquals("😀B!A", cipher.encrypt("A😀!B"));
        assertEquals("A😀!B", cipher.decrypt("😀B!A"));
        VigenereCipher vigenere = new VigenereCipher("😀", "A😀B");
        assertEquals("😀B", vigenere.encrypt("A😀"));
    }

    @Test
    void singletonAlphabetsOnlyFailWhenProcessingAMatchingSymbol() {
        CaesarCipher caesar = new CaesarCipher(BigInteger.ONE, "A");
        AffineCipher affine = new AffineCipher(BigInteger.ONE, BigInteger.ZERO, "A");
        VigenereCipher vigenere = new VigenereCipher("A", "A");
        assertEquals("xyz", caesar.encrypt("xyz"));
        assertEquals("xyz", affine.decrypt("xyz"));
        assertEquals("xyz", vigenere.encrypt("xyz"));
        assertThrows(InvalidModError.class, () -> caesar.encrypt("A"));
        assertThrows(InvalidModError.class, () -> caesar.decrypt("A"));
        assertThrows(InvalidModError.class, () -> affine.encrypt("A"));
        assertThrows(InvalidModError.class, () -> affine.decrypt("A"));
        assertThrows(InvalidModError.class, () -> vigenere.encrypt("A"));
        assertThrows(InvalidModError.class, () -> vigenere.decrypt("A"));
    }
}
