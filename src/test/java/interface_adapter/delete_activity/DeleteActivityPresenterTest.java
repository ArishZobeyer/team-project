package interface_adapter.delete_activity;

import interface_adapter.DashboardViewModel;
import org.junit.jupiter.api.Test;
import use_case.delete_activity.DeleteActivityUserData;

import static org.junit.jupiter.api.Assertions.*;

class DeleteActivityPresenterTest {

    @Test
    void failureStoresMessageAndSuccessClearsIt() {
        DashboardViewModel viewModel = new DashboardViewModel();
        final int[] events = {0};
        viewModel.addPropertyChangeListener(e -> events[0]++);
        DeleteActivityPresenter presenter = new DeleteActivityPresenter(viewModel);

        presenter.failure("Activity id cannot be blank.");
        assertEquals("Activity id cannot be blank.", viewModel.getState().getErrorMessage());

        presenter.success(new DeleteActivityUserData("a1"));
        assertNull(viewModel.getState().getErrorMessage());
        assertEquals(2, events[0]);   // the view was told about both changes
    }
}
