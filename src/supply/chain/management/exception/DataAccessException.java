package supply.chain.management.exception;

/**
 * Wraps SQL/JDBC errors with user-friendly messages.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
