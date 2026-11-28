package app;

import data_access.SqliteActivityDataAccessObject;
import data_access.SqliteDatabase;
import data_access.SqliteUserDataAccessObject;
import data_access.UserDataAccessObject;
import entity.UserFactory;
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

            JFrame application = new AppBuilder(userDataAccess, activityDataAccess)
                    .addLoginView()
                    .addSignupView()
                    .addLoggedInView()
                    .addSignupUseCase()
                    .addLoginUseCase()
                    .addLogoutUseCase()
                    .build();

            application.pack();
            application.setLocationRelativeTo(null);
            application.setVisible(true);
        });
    }
}
