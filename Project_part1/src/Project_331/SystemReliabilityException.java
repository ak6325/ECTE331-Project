package Project_331;

/**
 * Exception thrown when the drone navigation system enters SAFE MODE
 * due to critical reliability failures or consecutive errors.
 */
public class SystemReliabilityException extends Exception {
    
    /**
     * Constructs a new SystemReliabilityException with the specified detail message.
     * @param message The detail message explaining the reason for the reliability failure.
     */
    public SystemReliabilityException(String message) {
        super(message);
    }
}