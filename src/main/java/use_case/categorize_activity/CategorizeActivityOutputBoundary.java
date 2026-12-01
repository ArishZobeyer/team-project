package use_case.categorize_activity;

/**
 * Output boundary implemented by CategorizeActivityPresenter to update the UI state.
 */
public interface CategorizeActivityOutputBoundary {

    void success(CategorizeActivityUserData userData);

    void failure(String errorMessage);
}