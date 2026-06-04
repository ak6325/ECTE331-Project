package project_331;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

public class DroneNavigationSystem {
    private static final int VALID_MIN = 0;   // Min valid altitude range [cite: 12]
    private static final int VALID_MAX = 200; // Max valid altitude range [cite: 12]
    private static String logFileName;
    
    private int previousAltitude = 100; // Default baseline fallback altitude [cite: 46]
    private int consecutiveFailures = 0; // Tracks back-to-back system failures [cite: 51]
    private final Random random = new Random();

    public static void main(String[] args) {
        // Requirement 7: Dynamically generate a log file name with a random suffix 
        logFileName = "log_" + new Random().nextInt(1000) + ".txt";
        
        DroneNavigationSystem system = new DroneNavigationSystem();
        System.out.println("=== Drone Navigation System Initialized (Log File: " + logFileName + ") ===");
        
        try {
            // Requirement 6: Run a loop inside a try block to process readings [cite: 55]
            for (int step = 1; step <= 20; step++) {
                System.out.println("\n--- Time Step " + step + " ---");
                system.processNavigationStep();
                Thread.sleep(400); // Small delay to make the console simulation readable
            }
        } catch (SystemReliabilityException e) {
            // Requirement 6: Catch block logs transition to SAFE mode and terminates application [cite: 56]
            System.out.println("\n[CRITICAL] " + e.getMessage());
            System.out.println("APPLICATION TERMINATED.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Executes a single navigation cycle.
     */
    public void processNavigationStep() throws SystemReliabilityException {
        Integer[] readings = new Integer[3]; // Stores Sensor A, B, and C values [cite: 8]
        boolean[] isValid = new boolean[3];
        String[] sensorIds = {"Sensor A", "Sensor B", "Sensor C"};
        int validCount = 0;

        // 1. Gather sensor readings individually and catch sensor exceptions [cite: 11]
        for (int i = 0; i < 3; i++) {
            try {
                readings[i] = readSensor(sensorIds[i]);
                isValid[i] = true;
                validCount++;
            } catch (SensorReadException e) {
                readings[i] = null;
                isValid[i] = false;
                String msg = sensorIds[i] + " Failure: " + e.getMessage();
                System.out.println("[ERROR] " + msg); // Console requirement [cite: 69]
                logEvent(msg); // Logging requirement [cite: 62]
            }
        }

        // Display raw readings on console [cite: 68]
        System.out.printf("Console Output -> Raw Readings: A=%s, B=%s, C=%s\n", 
                readings[0], readings[1], readings[2]);

        // 2. Evaluate Reliability Rule: Less than 2 valid readings means failure [cite: 49]
        if (validCount < 2) {
            System.out.println("Reliability Status: FAILED (Insufficient valid sensors)"); // Console [cite: 71]
            handleFailure("Fewer than 2 valid sensors available");
            return;
        }

        // 3. Triple Modular Redundancy (TMR) Majority Voting Logic [cite: 9, 43]
        Integer votedAltitude = null;
        String outlierMsg = "";

        if (isValid[0] && isValid[1] && readings[0].equals(readings[1])) {
            votedAltitude = readings[0]; // Majority rule [cite: 45]
            if (isValid[2] && !readings[2].equals(votedAltitude)) outlierMsg = "Outlier: Sensor C";
        } else if (isValid[0] && isValid[2] && readings[0].equals(readings[2])) {
            votedAltitude = readings[0]; // Majority rule [cite: 45]
            if (isValid[1] && !readings[1].equals(votedAltitude)) outlierMsg = "Outlier: Sensor B";
        } else if (isValid[1] && isValid[2] && readings[1].equals(readings[2])) {
            votedAltitude = readings[1]; // Majority rule [cite: 45]
            if (isValid[0] && !readings[0].equals(votedAltitude)) outlierMsg = "Outlier: Sensor A";
        }

        // 4. Handle final decision outcomes [cite: 44]
        if (votedAltitude != null) {
            previousAltitude = votedAltitude;
            consecutiveFailures = 0; // Reset consecutive counter on a healthy step
            String decisionMsg = "Majority decision reached. Final Altitude: " + votedAltitude + "m";
            if (!outlierMsg.isEmpty()) {
                decisionMsg += " | " + outlierMsg;
                logEvent("Outlier detected. " + outlierMsg); // Logging requirement [cite: 63]
            }
            System.out.println("Voting Decision: " + decisionMsg); // Console [cite: 70]
            System.out.println("Reliability Status: HEALTHY"); // Console [cite: 71]
            logEvent(decisionMsg); // Logging requirement [cite: 64]
        } else {
            // No majority found: Fallback to previous value [cite: 46, 50]
            String fallbackMsg = "No majority among valid readings. Fallback to previous altitude: " + previousAltitude + "m";
            System.out.println("Voting Decision: " + fallbackMsg); // Console [cite: 70]
            System.out.println("Reliability Status: FAILED (No majority)"); // Console [cite: 71]
            logEvent("Fallback decision triggered. " + fallbackMsg); // Logging requirement [cite: 64]
            handleFailure("No majority found among sensor readings");
        }
    }

    /**
     * Simulates random sensor behaviour based on prompt requirements[cite: 14, 15, 16].
     */
    private int readSensor(String sensorId) throws SensorReadException {
        int chance = random.nextInt(100); // Variable chance between 0 and 99 inclusive [cite: 18]
        int baselineValue = 120;

        if (chance < 15) {
            // 0-14: Sensor failure [cite: 16, 19]
            throw new SensorReadException("Hardware fault encountered on " + sensorId);
        } else if (chance < 30) {
            // 15-29: Corrupted reading outside of [0:200] [cite: 16, 20, 22]
            int corruptedValue = random.nextBoolean() ? (VALID_MAX + 15) : (-15);
            String msg = sensorId + " Corrupted reading generated: " + corruptedValue;
            System.out.println("[WARN] " + msg); // Console [cite: 69]
            logEvent(msg); // Logging [cite: 63]
            return corruptedValue;
        } else {
            // 30-99: Valid reading [cite: 16, 20]
            return baselineValue + (random.nextInt(11) - 5); // Generates valid variations around baseline
        }
    }

    /**
     * Checks if consecutive failure thresholds are breached to step into SAFE MODE[cite: 51].
     */
    private void handleFailure(String reason) throws SystemReliabilityException {
        consecutiveFailures++;
        if (consecutiveFailures >= 2) {
            String safeModeMsg = "SAFE MODE ACTIVATED: Consecutive reliability constraints breached. Reason: " + reason;
            logEvent(safeModeMsg); // Logging [cite: 65]
            System.out.println("Console Output -> " + safeModeMsg); // Console [cite: 72]
            throw new SystemReliabilityException(safeModeMsg); // Throw requirement [cite: 52]
        }
    }

    /**
     * Appends a timestamped log entry to the current run's log file[cite: 58, 59].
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