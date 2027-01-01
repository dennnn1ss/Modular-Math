package io.github.dennnn1ss.modmath.cipher;

import io.github.dennnn1ss.modmath.core.InvalidModError;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

final class Alphabet {
    static final String DEFAULT = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final Alphabet DEFAULT_ALPHABET = new Alphabet(DEFAULT);

    private final int[] symbols;
    private final Map<Integer, Integer> indices;

    Alphabet(String alphabet) {
        if (alphabet == null || alphabet.isEmpty()) {
            throw new IllegalArgumentException("Alphabet cannot be empty");
        }
        requireValidUnicode(alphabet, "Alphabet");
        symbols = alphabet.codePoints().toArray();
        Map<Integer, Integer> indices = new HashMap<>();
        for (int i = 0; i < symbols.length; i++) {
            if (indices.putIfAbsent(symbols[i], i) != null) {
                throw new IllegalArgumentException("Alphabet contains duplicate code point U+"
                        + String.format(java.util.Locale.ROOT, "%04X", symbols[i]));
            }
        }
        this.indices = Map.copyOf(indices);
    }

    static Alphabet of(String alphabet) {
        return DEFAULT.equals(alphabet) ? DEFAULT_ALPHABET : new Alphabet(alphabet);
    }

    int size() {
        return symbols.length;
    }

    Integer indexOf(int symbol) {
        return indices.get(symbol);
    }

    String transform(String text, IntUnaryOperator operation) {
        requireValidUnicode(text, "Text");
        StringBuilder result = new StringBuilder();
        text.codePoints().forEach(symbol -> {
            Integer index = indices.get(symbol);
            if (index != null && symbols.length == 1) {
                throw new InvalidModError("Modulus must be greater than 1, got 1");
            }
            result.appendCodePoint(index == null ? symbol : symbols[operation.applyAsInt(index)]);
        });
        return result.toString();
    }

    static void requireValidUnicode(String value, String name) {
        if (value.codePoints().anyMatch(symbol -> symbol >= Character.MIN_SURROGATE
                && symbol <= Character.MAX_SURROGATE)) {
            throw new IllegalArgumentException(name + " contains an isolated surrogate");
        }
    }
}
