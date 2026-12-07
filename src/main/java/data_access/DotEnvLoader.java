package data_access;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes key=value entries from OS environment variables and a local .env file.
 */
public final class DotEnvLoader {

    private DotEnvLoader() {
    }

    /** Returns the value for keyName from OS environment variables first, then .env. */
    public static String get(String keyName) {
        String envValue = System.getenv(keyName);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }

        Path envPath = Paths.get(".env");
        if (!Files.exists(envPath)) {
            return "";
        }

        try {
            for (String line : Files.readAllLines(envPath)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (trimmed.startsWith(keyName + "=")) {
                    String value = trimmed.substring((keyName + "=").length()).trim();
                    return value.replaceAll("^[\"']|[\"']$", "");
                }
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not read .env file: " + e.getMessage());
        }
        return "";
    }

    /** Saves or updates keyName=value in the local .env file. */
    public static void save(String keyName, String value) {
        Path envPath = Paths.get(".env");
        List<String> lines = new ArrayList<>();
        boolean updated = false;

        try {
            if (Files.exists(envPath)) {
                for (String line : Files.readAllLines(envPath)) {
                    if (line.trim().startsWith(keyName + "=")) {
                        lines.add(keyName + "=" + value);
                        updated = true;
                    } else {
                        lines.add(line);
                    }
                }
            }
            if (!updated) {
                lines.add(keyName + "=" + value);
            }
            Files.write(envPath, lines);
        } catch (IOException e) {
            System.err.println("Warning: Could not write .env file: " + e.getMessage());
        }
    }
}