package exceptions;

/** Thrown when adding an entity that already exists. Unchecked. */
public class DuplicateEntityException extends RuntimeException {

    /** @param message the error description */
    public DuplicateEntityException(String message) { super(message); }
}