package data_access;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Reads key=value entries from a local .env file in the project root.
 */
final class DotEnvLoader {

    private DotEnvLoader() {
    }

    static String get(String keyName) {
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
}