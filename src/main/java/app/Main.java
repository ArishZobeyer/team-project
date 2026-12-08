package app;

import data_access.FallbackActivityCategorizer;
import data_access.GeminiActivityCategorizer;
import data_access.SqliteActivityDataAccessObject;
import data_access.SqliteDatabase;
import data_access.SqliteUserDataAccessObject;
import data_access.UserDataAccessObject;
import entity.UserFactory;
import use_case.categorize_activity.ActivityCategorizer;
import use_case.dao_interfaces.ActivityDataAccessInterface;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Entry point. Storage is chosen here and nowhere else:
 *  - SQLite (default): new SqliteUserDataAccessObject(db, ...) / new SqliteActivityDataAccessObject(db)
 *  - JSON files:       new FileUserDataAccessObject("users.json", ...) / new FileActivityDataAccessObject("activities.json")
 *  - In memory:        new InMemoryUserDataAccessObject() / new InMemoryActivityDataAccessObject()
 * Swapping these needs no changes anywhere else (Dependency Inversion).
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SqliteDatabase database = new SqliteDatabase("timetracker.db");
            UserDataAccessObject userDataAccess = new SqliteUserDataAccessObject(database, new UserFactory());
            ActivityDataAccessInterface activityDataAccess = new SqliteActivityDataAccessObject(database);

            String geminiApiKey = ApiKeyPrompt.resolveOrPrompt();
            ActivityCategorizer activityCategorizer = new FallbackActivityCategorizer(
                    new GeminiActivityCategorizer(geminiApiKey, GeminiActivityCategorizer.DEFAULT_MODEL),
                    new GeminiActivityCategorizer(geminiApiKey, GeminiActivityCategorizer.LITE_MODEL)
            );

            JFrame application = new AppBuilder(userDataAccess, activityDataAccess, activityCategorizer)
                    .addLoginView()
                    .addSignupView()
                    .addLoggedInView()
                    .addSignupUseCase()
                    .addLoginUseCase()
                    .addLogoutUseCase()
                    .addCategorizeActivityUseCase()
                    .addDeleteActivityUseCase()
                    .build();

            application.pack();
            application.setLocationRelativeTo(null);
            application.setVisible(true);
        });
    }
}