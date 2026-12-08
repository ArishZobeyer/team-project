package interface_adapter.delete_activity;

import interface_adapter.DashboardState;
import interface_adapter.DashboardViewModel;
import use_case.delete_activity.DeleteActivityOutputBoundary;
import use_case.delete_activity.DeleteActivityUserData;

/*
 * DeleteActivityPresenter
 * -----------------------
 * Reports the result of Delete Activity to the dashboard's view model.
 * On success it clears any old error; on failure it stores the message so the
 * dashboard can show it. The dashboard then reloads its data either way.
 */
public class DeleteActivityPresenter implements DeleteActivityOutputBoundary {
    private final DashboardViewModel dashboardViewModel;

    public DeleteActivityPresenter(DashboardViewModel dashboardViewModel) {
        this.dashboardViewModel = dashboardViewModel;
    }

    @Override
    public void success(DeleteActivityUserData userData) {
        DashboardState state = dashboardViewModel.getState();
        state.setErrorMessage(null);
        dashboardViewModel.setState(state);
        dashboardViewModel.firePropertyChanged();
    }

    @Override
    public void failure(String message) {
        DashboardState state = dashboardViewModel.getState();
        state.setErrorMessage(message);
        dashboardViewModel.setState(state);
        dashboardViewModel.firePropertyChanged();
    }
}
