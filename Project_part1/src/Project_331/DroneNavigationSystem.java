package Project_331;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

public class DroneNavigationSystem {
    private static final int VALID_MIN = 0;
    private static final int VALID_MAX = 200;
    private static String logFileName;
    
    private int previousAltitude = 100;
    private int consecutiveFailures = 0;
    private final Random random = new Random();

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

        // TMR Logic: Now uses a smaller tolerance to increase matching probability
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

    private int readSensor(String sensorId) throws SensorReadException {
        int chance = random.nextInt(100);
        int baselineValue = 120;

        // UPDATED: Reduced failure probability (0-4) and corruption (5-9) 
        // to keep the system running longer for your report.
        if (chance < 5) { 
            throw new SensorReadException("Hardware fault on " + sensorId);
        } else if (chance < 10) {
            int corruptedValue = random.nextBoolean() ? (VALID_MAX + 15) : (-15);
            String msg = sensorId + " Corrupted: " + corruptedValue;
            System.out.println("[WARN] " + msg);
            logEvent(msg);
            return corruptedValue;
        } else {
            // UPDATED: Tighter range to ensure sensors "match" more often
            return baselineValue + (random.nextInt(3) - 1); 
        }
    }

    private void handleFailure(String reason) throws SystemReliabilityException {
        consecutiveFailures++;
        if (consecutiveFailures >= 2) {
            String safeModeMsg = "SAFE MODE ACTIVATED: " + reason;
            logEvent(safeModeMsg);
            System.out.println("Console Output -> " + safeModeMsg);
            throw new SystemReliabilityException(safeModeMsg);
        }
    }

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