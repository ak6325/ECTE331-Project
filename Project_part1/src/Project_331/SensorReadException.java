package Project_331;

import java.io.IOException;

/**
 * Exception thrown when a hardware fault occurs during sensor data acquisition.
 * This class represents a specific failure event within the drone navigation system.
 */
public class SensorReadException extends IOException {
    
    /**
     * Constructs a new SensorReadException with the specified detail message.
     * * @param message The detail message explaining the specific hardware fault 
     * that triggered this exception.
     */
    public SensorReadException(String message) {
        super(message);
    }
}