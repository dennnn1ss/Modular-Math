package io.github.dennnn1ss.modmath.core;

/** Indicates an invalid modulus. */
public class InvalidModError extends ModIntException {
    /**
     * Creates an exception with a diagnostic message.
     * @param message diagnostic message
     */
    public InvalidModError(String message) {
        super(message);
    }
}
