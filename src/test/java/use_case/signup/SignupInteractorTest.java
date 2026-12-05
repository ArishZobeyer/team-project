package use_case.signup;

import data_access.InMemoryUserDataAccessObject;
import entity.User;
import entity.UserFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SignupInteractorTest {
    private InMemoryUserDataAccessObject dao;

    @BeforeEach
    void setUp() {
        dao = new InMemoryUserDataAccessObject();
    }

    /** Presenter that fails the test if the wrong outcome happens. */
    private SignupOutputBoundary expectFailure(String expectedError) {
        return new SignupOutputBoundary() {
            public void prepareSuccessView(SignupOutputData d) { fail("Expected failure"); }
            public void prepareFailView(String error) { assertEquals(expectedError, error); }
            public void switchToLoginView() { fail("Unexpected switch"); }
        };
    }

    @Test
    void successSavesUser() {
        SignupOutputBoundary presenter = new SignupOutputBoundary() {
            public void prepareSuccessView(SignupOutputData d) { assertEquals("arish", d.getUsername()); }
            public void prepareFailView(String error) { fail("Unexpected failure: " + error); }
            public void switchToLoginView() { fail("Unexpected switch"); }
        };
        new SignupInteractor(dao, presenter, new UserFactory())
                .execute(new SignupInputData("arish", "pw123", "pw123"));

        assertTrue(dao.existsByName("arish"));
        assertEquals("pw123", dao.get("arish").getPassword());
    }

    @Test
    void duplicateUsernameFails() {
        dao.save(new User("arish", "old"));
        new SignupInteractor(dao, expectFailure("User already exists."), new UserFactory())
                .execute(new SignupInputData("arish", "pw", "pw"));
    }

    @Test
    void mismatchedPasswordsFail() {
        new SignupInteractor(dao, expectFailure("Passwords don't match."), new UserFactory())
                .execute(new SignupInputData("arish", "pw1", "pw2"));
        assertFalse(dao.existsByName("arish"));
    }

    @Test
    void blankUsernameFails() {
        new SignupInteractor(dao, expectFailure("Username and password can't be empty."), new UserFactory())
                .execute(new SignupInputData("  ", "pw", "pw"));
    }

    @Test
    void blankPasswordFails() {
        new SignupInteractor(dao, expectFailure("Username and password can't be empty."), new UserFactory())
                .execute(new SignupInputData("arish", "", ""));
    }

    @Test
    void nullInputFails() {
        new SignupInteractor(dao, expectFailure("Username and password can't be empty."), new UserFactory())
                .execute(new SignupInputData(null, null, null));
        new SignupInteractor(dao, expectFailure("Username and password can't be empty."), new UserFactory())
                .execute(new SignupInputData("arish", null, null));
    }

    @Test
    void switchToLoginViewCallsPresenter() {
        final boolean[] called = {false};
        SignupOutputBoundary presenter = new SignupOutputBoundary() {
            public void prepareSuccessView(SignupOutputData d) { fail(); }
            public void prepareFailView(String error) { fail(); }
            public void switchToLoginView() { called[0] = true; }
        };
        new SignupInteractor(dao, presenter, new UserFactory()).switchToLoginView();
        assertTrue(called[0]);
    }
}
