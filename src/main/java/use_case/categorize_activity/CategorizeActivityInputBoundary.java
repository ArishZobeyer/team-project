package use_case.categorize_activity;

/**
 * Input boundary called by CategorizeActivityController to run the use case.
 */
public interface CategorizeActivityInputBoundary {

    void execute(CategorizeActivityRequestData request);
}