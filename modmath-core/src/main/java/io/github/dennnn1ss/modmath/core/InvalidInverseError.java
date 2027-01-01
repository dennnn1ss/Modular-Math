package io.github.dennnn1ss.modmath.core;

/** Indicates that a residue has no multiplicative inverse. */
public class InvalidInverseError extends ModIntException {
    /**
     * Creates an exception with a diagnostic message.
     * @param message diagnostic message
     */
    public InvalidInverseError(String message) {
        super(message);
    }
}
