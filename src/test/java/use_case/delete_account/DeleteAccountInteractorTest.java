package use_case.delete_account;

import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.RecordingPresenter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DeleteAccountInteractorTest {
    private FakeUserStore store;
    private RecordingPresenter presenter;
    private DeleteAccountInteractor interactor;

    /** In-memory users that remember which accounts were deleted. */
    private static class FakeUserStore implements DeleteAccountDataAccessInterface {
        final Map<String, User> users = new HashMap<>();
        final List<String> deleted = new ArrayList<>();

        @Override
        public Optional<User> retrieve(String username) {
            return Optional.ofNullable(users.get(username));
        }

        @Override
        public void deleteUser(String username) {
            users.remove(username);
            deleted.add(username);
        }
    }

    @BeforeEach
    void setUp() {
        store = new FakeUserStore();
        store.users.put("arish", new User("arish", "pw123"));
        presenter = new RecordingPresenter();
        interactor = new DeleteAccountInteractor(store, presenter);
    }

    @Test
    void nullUsernameFails() {
        interactor.execute(new DeleteAccountRequestData(null));

        assertEquals("Username cannot be blank.", presenter.onlyFailure());
        assertTrue(store.deleted.isEmpty());
    }

    @Test
    void blankUsernameFails() {
        interactor.execute(new DeleteAccountRequestData("  "));

        assertEquals("Username cannot be blank.", presenter.onlyFailure());
        assertTrue(store.deleted.isEmpty());
    }

    @Test
    void unknownAccountFails() {
        interactor.execute(new DeleteAccountRequestData("ghost"));

        assertEquals("Account does not exist.", presenter.onlyFailure());
        assertTrue(store.deleted.isEmpty());
        assertTrue(store.users.containsKey("arish"));
    }

    @Test
    void existingAccountIsDeleted() {
        interactor.execute(new DeleteAccountRequestData("arish"));

        assertEquals("arish", presenter.onlySuccess(DeleteAccountUserData.class).getUsername());
        assertEquals(List.of("arish"), store.deleted);
        assertFalse(store.users.containsKey("arish"));
    }

    @Test
    void requestDataExposesUsername() {
        assertEquals("arish", new DeleteAccountRequestData("arish").getUsername());
    }
}
