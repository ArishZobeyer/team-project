package interface_adapter.delete_activity;

import use_case.delete_activity.DeleteActivityInputBoundary;
import use_case.delete_activity.DeleteActivityRequestData;

/*
 * DeleteActivityController
 * ------------------------
 * Turns the dashboard's "Delete selected activity" click into a request for the
 * Delete Activity use case.
 */
public class DeleteActivityController {
    private final DeleteActivityInputBoundary interactor;

    public DeleteActivityController(DeleteActivityInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String username, String activityId) {
        interactor.execute(new DeleteActivityRequestData(username, activityId));
    }
}
