package use_case.login;

import data_access.InMemoryUserDataAccessObject;
import entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoginInteractorTest {
    private InMemoryUserDataAccessObject dao;

    @BeforeEach
    void setUp() {
        dao = new InMemoryUserDataAccessObject();
        dao.save(new User("arish", "pw123"));
    }

    private LoginOutputBoundary expectFailure(String expectedError) {
        return new LoginOutputBoundary() {
            public void prepareSuccessView(LoginOutputData d) { fail("Expected failure"); }
            public void prepareFailView(String error) { assertEquals(expectedError, error); }
            public void switchToSignupView() { fail("Unexpected switch"); }
        };
    }

    @Test
    void successSetsCurrentUser() {
        LoginOutputBoundary presenter = new LoginOutputBoundary() {
            public void prepareSuccessView(LoginOutputData d) { assertEquals("arish", d.getUsername()); }
            public void prepareFailView(String error) { fail("Unexpected failure: " + error); }
            public void switchToSignupView() { fail("Unexpected switch"); }
        };
        new LoginInteractor(dao, presenter).execute(new LoginInputData("arish", "pw123"));
        assertEquals("arish", dao.getCurrentUsername());
    }

    @Test
    void wrongPasswordFails() {
        new LoginInteractor(dao, expectFailure("Incorrect password for \"arish\"."))
                .execute(new LoginInputData("arish", "wrong"));
        assertNull(dao.getCurrentUsername());
    }

    @Test
    void unknownUserFails() {
        new LoginInteractor(dao, expectFailure("ghost: Account does not exist."))
                .execute(new LoginInputData("ghost", "pw"));
    }

    @Test
    void blankInputFails() {
        new LoginInteractor(dao, expectFailure("Username and password can't be empty."))
                .execute(new LoginInputData("", "pw"));
        new LoginInteractor(dao, expectFailure("Username and password can't be empty."))
                .execute(new LoginInputData("arish", " "));
        new LoginInteractor(dao, expectFailure("Username and password can't be empty."))
                .execute(new LoginInputData(null, null));
        new LoginInteractor(dao, expectFailure("Username and password can't be empty."))
                .execute(new LoginInputData("arish", null));
    }

    @Test
    void switchToSignupViewCallsPresenter() {
        final boolean[] called = {false};
        LoginOutputBoundary presenter = new LoginOutputBoundary() {
            public void prepareSuccessView(LoginOutputData d) { fail(); }
            public void prepareFailView(String error) { fail(); }
            public void switchToSignupView() { called[0] = true; }
        };
        new LoginInteractor(dao, presenter).switchToSignupView();
        assertTrue(called[0]);
    }
}
