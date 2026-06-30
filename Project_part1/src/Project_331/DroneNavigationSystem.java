package Project_331;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Main navigation controller for the Fault-Tolerant Autonomous Drone system.
 * Implements Triple Modular Redundancy (TMR) and reliability monitoring.
 * * @author Student
 * @version 1.0
 */
public class DroneNavigationSystem {
    private static final int VALID_MIN = 0;
    private static final int VALID_MAX = 200;
    private static String logFileName;
    
    private int previousAltitude = 100;
    private int consecutiveFailures = 0;
    private final Random random = new Random();

    /**
     * Entry point for the simulation.
     * @param args Command line arguments.
     */
    public static void main(String[] args) {
        logFileName = "log_" + new Random().nextInt(1000) + ".txt";
        DroneNavigationSystem system = new DroneNavigationSystem();
        System.out.println("=== Drone Navigation System Initialized (Log File: " + logFileName + ") ===");
        
        try {
            for (int step = 1; step <= 20; step++) {
                System.out.println("\n--- Time Step " + step + " ---");
                system.processNavigationStep();
                Thread.sleep(400);
            }
        } catch (SystemReliabilityException e) {
            System.out.println("\n[CRITICAL] " + e.getMessage());
            System.out.println("APPLICATION TERMINATED.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Executes a single navigation cycle, processing sensor readings,
     * determining altitude via TMR, and handling reliability monitoring.
     * @throws SystemReliabilityException if consecutive failures exceed the safety threshold.
     */
    public void processNavigationStep() throws SystemReliabilityException {
        Integer[] readings = new Integer[3];
        boolean[] isValid = new boolean[3];
        String[] sensorIds = {"Sensor A", "Sensor B", "Sensor C"};
        int validCount = 0;

        for (int i = 0; i < 3; i++) {
            try {
                readings[i] = readSensor(sensorIds[i]);
                isValid[i] = true;
                validCount++;
            } catch (SensorReadException e) {
                readings[i] = null;
                isValid[i] = false;
                String msg = sensorIds[i] + " Failure: " + e.getMessage();
                System.out.println("[ERROR] " + msg);
                logEvent(msg);
            }
        }

        System.out.printf("Console Output -> Raw Readings: A=%s, B=%s, C=%s\n", 
                readings[0], readings[1], readings[2]);

        if (validCount < 2) {
            System.out.println("Reliability Status: FAILED (Insufficient valid sensors)");
            handleFailure("Fewer than 2 valid sensors available");
            return;
        }

        Integer votedAltitude = null;
        String outlierMsg = "";

        if (isValid[0] && isValid[1] && Math.abs(readings[0] - readings[1]) <= 1) {
            votedAltitude = readings[0];
            if (isValid[2] && Math.abs(readings[2] - votedAltitude) > 1) outlierMsg = "Outlier: Sensor C";
        } else if (isValid[0] && isValid[2] && Math.abs(readings[0] - readings[2]) <= 1) {
            votedAltitude = readings[0];
            if (isValid[1] && Math.abs(readings[1] - votedAltitude) > 1) outlierMsg = "Outlier: Sensor B";
        } else if (isValid[1] && isValid[2] && Math.abs(readings[1] - readings[2]) <= 1) {
            votedAltitude = readings[1];
            if (isValid[0] && Math.abs(readings[0] - votedAltitude) > 1) outlierMsg = "Outlier: Sensor A";
        }

        if (votedAltitude != null) {
            previousAltitude = votedAltitude;
            consecutiveFailures = 0;
            String decisionMsg = "Majority decision reached. Final Altitude: " + votedAltitude + "m";
            if (!outlierMsg.isEmpty()) {
                decisionMsg += " | " + outlierMsg;
                logEvent("Outlier detected. " + outlierMsg);
            }
            System.out.println("Voting Decision: " + decisionMsg);
            System.out.println("Reliability Status: HEALTHY");
            logEvent(decisionMsg);
        } else {
            String fallbackMsg = "No majority among valid readings. Fallback to: " + previousAltitude + "m";
            System.out.println("Voting Decision: " + fallbackMsg);
            System.out.println("Reliability Status: FAILED (No majority)");
            logEvent("Fallback decision triggered. " + fallbackMsg);
            handleFailure("No majority found among sensor readings");
        }
    }

    /**
     * Simulates random sensor behavior and fault injection.
     * @param sensorId The name of the sensor being read.
     * @return A valid altitude reading.
     * @throws SensorReadException if a hardware fault occurs.
     */
    private int readSensor(String sensorId) throws SensorReadException {
        int chance = random.nextInt(100);
        int baselineValue = 120;

        if (chance < 5) { 
            throw new SensorReadException("Hardware fault on " + sensorId);
        } else if (chance < 10) {
            int corruptedValue = random.nextBoolean() ? (VALID_MAX + 15) : (-15);
            String msg = sensorId + " Corrupted: " + corruptedValue;
            System.out.println("[WARN] " + msg);
            logEvent(msg);
            return corruptedValue;
        } else {
            return baselineValue + (random.nextInt(3) - 1); 
        }
    }

    /**
     * Manages failure counters and triggers SAFE MODE.
     * @param reason The reason for failure.
     * @throws SystemReliabilityException if thresholds are exceeded.
     */
    private void handleFailure(String reason) throws SystemReliabilityException {
        consecutiveFailures++;
        if (consecutiveFailures >= 2) {
            String safeModeMsg = "SAFE MODE ACTIVATED: " + reason;
            logEvent(safeModeMsg);
            System.out.println("Console Output -> " + safeModeMsg);
            throw new SystemReliabilityException(safeModeMsg);
        }
    }

    /**
     * Appends a timestamped log entry to the current run's log file.
     * @param message The event description to log.
     */
    private void logEvent(String message) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"));
        try (FileWriter fw = new FileWriter(logFileName, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {
            out.println("[" + timestamp + "] " + message);
        } catch (IOException e) {
            System.err.println("Logging error: " + e.getMessage());
        }
    }
}