package exceptions;

/** Thrown when an entity does not respect the validation rules. Unchecked. */
public class ValidationException extends RuntimeException {

    /** @param message the error description */
    public ValidationException(String message) { super(message); }
}