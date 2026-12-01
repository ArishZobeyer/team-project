package interface_adapter.categorize_activity;

import entity.Activity;
import interface_adapter.DashboardState;
import interface_adapter.DashboardViewModel;
import use_case.categorize_activity.CategorizeActivityOutputBoundary;
import use_case.categorize_activity.CategorizeActivityUserData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Updates DashboardState with each activity's assigned category name and notifies the view.
 */
public class CategorizeActivityPresenter implements CategorizeActivityOutputBoundary {

    private final DashboardViewModel dashboardViewModel;

    public CategorizeActivityPresenter(DashboardViewModel dashboardViewModel) {
        this.dashboardViewModel = dashboardViewModel;
    }

    @Override
    public void success(CategorizeActivityUserData userData) {
        DashboardState state = dashboardViewModel.getState();

        // Map activity name -> category name so the dashboard sidebar and chart can display it.
        Map<String, String> categoriesByName = new LinkedHashMap<>();
        for (Activity activity : userData.getActivities()) {
            categoriesByName.put(activity.getName(), activity.getCategory().getName());
        }
        state.setActivityCategories(categoriesByName);
        state.setErrorMessage(null);

        dashboardViewModel.setState(state);
        dashboardViewModel.firePropertyChanged();
    }

    @Override
    public void failure(String errorMessage) {
        DashboardState state = dashboardViewModel.getState();
        state.setErrorMessage(errorMessage);
        dashboardViewModel.setState(state);
        dashboardViewModel.firePropertyChanged();
    }
}