package app;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Prompts the user for their personal GEMINI_API_KEY on startup if none is configured
 * in the environment or local .env file.
 */
public final class ApiKeyPrompt {

    private static final String ENV_KEY_NAME = "GEMINI_API_KEY";

    private ApiKeyPrompt() {
    }

    /**
     * Returns an existing GEMINI_API_KEY from environment/.env, or prompts the user to enter one.
     * Returns an empty string if the user skips (activities will remain Uncategorized).
     */
    public static String resolveOrPrompt() {
        String existing = readExistingKey();
        if (!existing.isBlank() && !existing.equals("your_gemini_api_key_here")) {
            return existing;
        }

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        JPanel textPanel = new JPanel(new GridLayout(0, 1, 0, 4));
        textPanel.add(new JLabel("No GEMINI_API_KEY found."));
        textPanel.add(new JLabel("Enter your personal Google AI Studio API key to enable auto-categorization:"));

        JPasswordField keyField = new JPasswordField(28);
        JCheckBox saveCheckbox = new JCheckBox("Save to local .env file (git-ignored)", true);

        panel.add(textPanel, BorderLayout.NORTH);
        panel.add(keyField, BorderLayout.CENTER);
        panel.add(saveCheckbox, BorderLayout.SOUTH);

        int choice = JOptionPane.showConfirmDialog(
                null,
                panel,
                "Gemini API Key Setup",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) {
            return "";
        }

        String enteredKey = new String(keyField.getPassword()).trim();
        if (!enteredKey.isBlank() && saveCheckbox.isSelected()) {
            saveToDotEnv(enteredKey);
        }
        return enteredKey;
    }

    private static String readExistingKey() {
        String envVal = System.getenv(ENV_KEY_NAME);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        Path envPath = Paths.get(".env");
        if (!Files.exists(envPath)) {
            return "";
        }
        try {
            for (String line : Files.readAllLines(envPath)) {
                String trimmed = line.trim();
                if (trimmed.startsWith(ENV_KEY_NAME + "=")) {
                    return trimmed.substring((ENV_KEY_NAME + "=").length())
                            .trim()
                            .replaceAll("^[\"']|[\"']$", "");
                }
            }
        } catch (IOException ignored) {
        }
        return "";
    }

    private static void saveToDotEnv(String apiKey) {
        Path envPath = Paths.get(".env");
        List<String> lines = new ArrayList<>();
        boolean updated = false;

        try {
            if (Files.exists(envPath)) {
                for (String line : Files.readAllLines(envPath)) {
                    if (line.trim().startsWith(ENV_KEY_NAME + "=")) {
                        lines.add(ENV_KEY_NAME + "=" + apiKey);
                        updated = true;
                    } else {
                        lines.add(line);
                    }
                }
            }
            if (!updated) {
                lines.add(ENV_KEY_NAME + "=" + apiKey);
            }
            Files.write(envPath, lines);
        } catch (IOException e) {
            System.err.println("Warning: Could not write .env file: " + e.getMessage());
        }
    }
}