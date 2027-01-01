package io.github.dennnn1ss.modmath.cipher;

/** A Vigenère substitution cipher over a configurable alphabet. */
public final class VigenereCipher {
    private final Alphabet alphabet;
    private final int[] shifts;

    /**
     * Creates a cipher using the uppercase Latin alphabet.
     *
     * @param keyword nonempty sequence of alphabet symbols
     * @throws IllegalArgumentException if the keyword is invalid
     */
    public VigenereCipher(String keyword) {
        this(keyword, Alphabet.DEFAULT);
    }

    /**
     * Creates a cipher over the given alphabet.
     *
     * @param keyword nonempty sequence of alphabet symbols
     * @param alphabet nonempty sequence of distinct Unicode code points
     * @throws IllegalArgumentException if the alphabet or keyword is invalid
     */
    public VigenereCipher(String keyword, String alphabet) {
        this.alphabet = Alphabet.of(alphabet);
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

    /**
     * Encrypts text, leaving symbols outside the alphabet unchanged. Only alphabet symbols advance the keyword.
     *
     * @param text text containing valid Unicode code points
     * @return transformed text
     * @throws IllegalArgumentException if the text contains an isolated surrogate
     * @throws io.github.dennnn1ss.modmath.core.InvalidModError if a symbol is processed with a singleton alphabet
     */
    public String encrypt(String text) {
        return transform(text, true);
    }

    /**
     * Decrypts text, leaving symbols outside the alphabet unchanged. Only alphabet symbols advance the keyword.
     *
     * @param text text containing valid Unicode code points
     * @return transformed text
     * @throws IllegalArgumentException if the text contains an isolated surrogate
     * @throws io.github.dennnn1ss.modmath.core.InvalidModError if a symbol is processed with a singleton alphabet
     */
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
