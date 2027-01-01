package io.github.dennnn1ss.modmath.cipher;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CipherAlphabetTest {
    @Test
    void rejectsDuplicateCodePointsForEveryCipher() {
        for (String alphabet : new String[] {"ABA", "A😀B😀"}) {
            IllegalArgumentException caesar = assertThrows(IllegalArgumentException.class,
                    () -> new CaesarCipher(BigInteger.ONE, alphabet));
            IllegalArgumentException affine = assertThrows(IllegalArgumentException.class,
                    () -> new AffineCipher(BigInteger.ONE, BigInteger.ZERO, alphabet));
            IllegalArgumentException vigenere = assertThrows(IllegalArgumentException.class,
                    () -> new VigenereCipher("A", alphabet));
            String codePoint = alphabet.equals("ABA") ? "U+0041" : "U+1F600";
            for (IllegalArgumentException error : new IllegalArgumentException[] {caesar, affine, vigenere}) {
                assertTrue(error.getMessage().contains(codePoint));
                assertTrue(error.getMessage().contains("duplicate"));
            }
        }
    }

    @Test
    void distinctSupplementarySymbolsRoundTripWithAllCiphers() {
        String alphabet = "A😀β𝄞Z";
        String text = "😀A!𝄞βZ😀 ?";
        CaesarCipher caesar = new CaesarCipher(BigInteger.valueOf(-2), alphabet);
        AffineCipher affine = new AffineCipher(BigInteger.valueOf(-2), BigInteger.valueOf(3), alphabet);
        VigenereCipher vigenere = new VigenereCipher("😀𝄞", alphabet);
        assertEquals(text, caesar.decrypt(caesar.encrypt(text)));
        assertEquals(text, affine.decrypt(affine.encrypt(text)));
        assertEquals(text, vigenere.decrypt(vigenere.encrypt(text)));
    }

    @Test
    void affineMatchesIndependentBigIntegerFormulaForLargeSignedKeys() {
        String alphabet = "A😀β𝄞Z";
        String text = "Zβ😀!A𝄞Z😀? A";
        BigInteger huge = BigInteger.TEN.pow(120);
        BigInteger modulus = BigInteger.valueOf(alphabet.codePointCount(0, alphabet.length()));
        for (int a : new int[] {-4, -3, -2, -1, 1, 2, 3, 4}) {
            BigInteger multiplier = huge.multiply(BigInteger.valueOf(7)).add(BigInteger.valueOf(a));
            for (int b : new int[] {-7, 0, 9}) {
                BigInteger offset = huge.negate().multiply(BigInteger.valueOf(5)).add(BigInteger.valueOf(b));
                AffineCipher cipher = new AffineCipher(multiplier, offset, alphabet);
                assertEquals(reference(text, alphabet, multiplier, offset, modulus, true), cipher.encrypt(text));
                assertEquals(reference(text, alphabet, multiplier, offset, modulus, false), cipher.decrypt(text));
                assertEquals(text, cipher.decrypt(cipher.encrypt(text)));
            }
        }
    }

    private static String reference(String text, String alphabet, BigInteger a, BigInteger b,
                                    BigInteger modulus, boolean encrypt) {
        int[] symbols = alphabet.codePoints().toArray();
        BigInteger inverse = a.modInverse(modulus);
        StringBuilder result = new StringBuilder();
        text.codePoints().forEach(symbol -> {
            int index = 0;
            while (index < symbols.length && symbols[index] != symbol) {
                index++;
            }
            if (index == symbols.length) {
                result.appendCodePoint(symbol);
            } else {
                BigInteger value = BigInteger.valueOf(index);
                BigInteger mapped = encrypt ? a.multiply(value).add(b) : value.subtract(b).multiply(inverse);
                result.appendCodePoint(symbols[mapped.mod(modulus).intValueExact()]);
            }
        });
        return result.toString();
    }
}
