package exceptions;

/**
 * Thrown when data cannot be read from or written to storage
 * (unreadable file, line with a wrong format).
 * Unchecked, like {@link ValidationException}.
 */
public class RepositoryException extends RuntimeException {

    /**
     * Used when we detect the error ourselves (e.g. a line has 2 fields instead of 3).
     * @param message the error description
     */
    public RepositoryException(String message) {
        super(message);
    }

    /**
     * Used to wrap a Java exception (IOException, NumberFormatException,
     * DateTimeParseException) into ours, keeping the original as the cause (exception chaining).
     * @param message the error description
     * @param cause the original exception
     */
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}