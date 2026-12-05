package use_case.logout;

import data_access.InMemoryUserDataAccessObject;
import entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogoutInteractorTest {

    @Test
    void successClearsCurrentUser() {
        InMemoryUserDataAccessObject dao = new InMemoryUserDataAccessObject();
        dao.save(new User("arish", "pw"));
        dao.setCurrentUsername("arish");

        LogoutOutputBoundary presenter = new LogoutOutputBoundary() {
            public void prepareSuccessView(LogoutOutputData d) { assertEquals("arish", d.getUsername()); }
            public void prepareFailView(String error) { fail("Unexpected failure: " + error); }
        };
        new LogoutInteractor(dao, presenter).execute();
        assertNull(dao.getCurrentUsername());
    }

    @Test
    void failsWhenNobodyLoggedIn() {
        InMemoryUserDataAccessObject dao = new InMemoryUserDataAccessObject();
        LogoutOutputBoundary presenter = new LogoutOutputBoundary() {
            public void prepareSuccessView(LogoutOutputData d) { fail("Expected failure"); }
            public void prepareFailView(String error) { assertEquals("No user is logged in.", error); }
        };
        new LogoutInteractor(dao, presenter).execute();
    }
}
