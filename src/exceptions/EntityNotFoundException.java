package exceptions;

/** Thrown when the searched entity does not exist. Unchecked. */
public class EntityNotFoundException extends RuntimeException {

    /** @param message the error description */
    public EntityNotFoundException(String message) { super(message); }
}