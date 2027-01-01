package io.github.dennnn1ss.modmath.core;

/** Base exception for modular arithmetic domain errors. */
public class ModIntException extends RuntimeException {
    /**
     * Creates an exception with a diagnostic message.
     * @param message diagnostic message
     */
    public ModIntException(String message) {
        super(message);
    }
}
