package io.github.dennnn1ss.modmath.core;

/** Indicates an unsupported operation on operand types. */
public class InvalidTypeOperationError extends ModIntException {
    /**
     * Creates an exception with a diagnostic message.
     * @param message diagnostic message
     */
    public InvalidTypeOperationError(String message) {
        super(message);
    }
}
