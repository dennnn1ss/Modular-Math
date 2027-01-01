package io.github.dennnn1ss.modmath.cipher;

/** A Vigenère substitution cipher over a configurable alphabet. */
public final class VigenereCipher {
    private final Alphabet alphabet;
    private final int[] shifts;

    public VigenereCipher(String keyword) {
        this(keyword, Alphabet.DEFAULT);
    }

    public VigenereCipher(String keyword, String alphabet) {
        this.alphabet = new Alphabet(alphabet);
        if (keyword == null || keyword.isEmpty()) {
            throw new IllegalArgumentException("Keyword cannot be empty");
        }
        Alphabet.requireValidUnicode(keyword, "Keyword");
        int[] symbols = keyword.codePoints().toArray();
        shifts = new int[symbols.length];
        for (int i = 0; i < symbols.length; i++) {
            Integer index = this.alphabet.indexOf(symbols[i]);
            if (index == null) {
                throw new IllegalArgumentException("Keyword character '" + new String(Character.toChars(symbols[i])) + "' not in alphabet");
            }
            shifts[i] = index;
        }
    }

    public String encrypt(String text) {
        return transform(text, true);
    }

    public String decrypt(String text) {
        return transform(text, false);
    }

    private String transform(String text, boolean encrypt) {
        int[] position = {0};
        return alphabet.transform(text, index -> {
            int shift = shifts[position[0] % shifts.length];
            position[0]++;
            return Math.floorMod((long) index + (encrypt ? shift : -shift), alphabet.size());
        });
    }
}
