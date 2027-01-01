package io.github.dennnn1ss.modmath.core;

/** Indicates an operation on residues with different moduli. */
public class InvalidModOperationError extends ModIntException {
    /**
     * Creates an exception with a diagnostic message.
     * @param message diagnostic message
     */
    public InvalidModOperationError(String message) {
        super(message);
    }
}
