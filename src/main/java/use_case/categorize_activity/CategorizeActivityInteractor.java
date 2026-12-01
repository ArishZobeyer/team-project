package use_case.categorize_activity;

import entity.Activity;
import entity.ActivityCategory;

import java.util.List;

/**
 * Loads the signed-in user's activities, asks the ActivityCategorizer to classify
 * any activity still marked UNCATEGORIZED, saves the updated categories, and notifies the presenter.
 */
public class CategorizeActivityInteractor implements CategorizeActivityInputBoundary {

    private final CategorizeActivityDataAccessInterface dataAccessInterface;
    private final ActivityCategorizer categorizer;
    private final CategorizeActivityOutputBoundary outputBoundary;

    public CategorizeActivityInteractor(
            CategorizeActivityDataAccessInterface dataAccessInterface,
            ActivityCategorizer categorizer,
            CategorizeActivityOutputBoundary outputBoundary) {
        this.dataAccessInterface = dataAccessInterface;
        this.categorizer = categorizer;
        this.outputBoundary = outputBoundary;
    }

    @Override
    public void execute(CategorizeActivityRequestData request) {
        if (request == null || request.getUsername() == null || request.getUsername().isBlank()) {
            outputBoundary.failure("No user is signed in.");
            return;
        }

        String username = request.getUsername();
        List<Activity> activities = dataAccessInterface.getActivities(username);

        for (Activity activity : activities) {
            // Skip activities that already have a category so we don't make redundant API calls.
            if (activity.getCategory() == ActivityCategory.UNCATEGORIZED) {
                String predictedLabel = categorizer.categorize(activity.getName());
                ActivityCategory category = ActivityCategory.fromLabel(predictedLabel);

                // Only overwrite and re-save if the API returned a usable category.
                if (category != ActivityCategory.UNCATEGORIZED) {
                    activity.setCategory(category);
                    dataAccessInterface.save(username, activity);
                }
            }
        }

        // Pass the updated list to the presenter so the dashboard sidebar and chart refresh.
        outputBoundary.success(new CategorizeActivityUserData(dataAccessInterface.getActivities(username)));
    }
}