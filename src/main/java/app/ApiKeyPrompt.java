package app;

import data_access.DotEnvLoader;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.GridLayout;

/**
 * Prompts the user for their personal GEMINI_API_KEY on startup if none is configured
 * in the environment or local .env file.
 */
public final class ApiKeyPrompt {

    private static final String ENV_KEY_NAME = "GEMINI_API_KEY";
    private static final String PLACEHOLDER_KEY = "your_gemini_api_key_here";

    private ApiKeyPrompt() {
    }

    /**
     * Returns an existing GEMINI_API_KEY from environment/.env, or prompts the user to enter one.
     * Returns an empty string if the user skips (activities will remain Uncategorized).
     */
    public static String resolveOrPrompt() {
        String existing = DotEnvLoader.get(ENV_KEY_NAME);
        if (!existing.isBlank() && !existing.equals(PLACEHOLDER_KEY)) {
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
            DotEnvLoader.save(ENV_KEY_NAME, enteredKey);
        }
        return enteredKey;
    }
}