package supply.chain.management.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Lightweight file + console logger using Java File Handling (BufferedWriter).
 */
public final class AppLogger {

    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = LOG_DIR + File.separator + "app.log";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AppLogger() {
    }

    public static void info(String message) {
        log("INFO", message, null);
    }

    public static void warn(String message) {
        log("WARN", message, null);
    }

    public static void error(String message, Throwable t) {
        log("ERROR", message, t);
    }

    private static synchronized void log(String level, String message, Throwable t) {
        String timestamp = LocalDateTime.now().format(FMT);
        String line = String.format("[%s] [%-5s] %s", timestamp, level, message);

        if ("ERROR".equals(level)) {
            System.err.println(line);
        } else {
            System.out.println(line);
        }

        File dir = new File(LOG_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
            writer.write(line);
            writer.newLine();
            if (t != null) {
                StringWriter sw = new StringWriter();
                t.printStackTrace(new PrintWriter(sw));
                writer.write(sw.toString());
                writer.newLine();
            }
        } catch (IOException ioEx) {
            System.err.println("Failed to write log file: " + ioEx.getMessage());
        }
    }
}
