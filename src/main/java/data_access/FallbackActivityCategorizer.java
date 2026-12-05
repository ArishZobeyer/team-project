package data_access;

import use_case.categorize_activity.ActivityCategorizer;

import java.util.List;

/**
 * Tries a list of ActivityCategorizer providers in order until one returns a non-blank label.
 */
public class FallbackActivityCategorizer implements ActivityCategorizer {

    private final List<ActivityCategorizer> categorizers;

    public FallbackActivityCategorizer(ActivityCategorizer... categorizers) {
        this.categorizers = List.of(categorizers);
    }

    @Override
    public String categorize(String activityName) {
        for (ActivityCategorizer categorizer : categorizers) {
            String label = categorizer.categorize(activityName);
            if (label != null && !label.isBlank()) {
                return label;
            }
        }
        return "";
    }
}