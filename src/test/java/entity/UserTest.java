package entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void factoryCreatesUserWithGivenFields() {
        User user = new UserFactory().create("arish", "pw123");
        assertEquals("arish", user.getUsername());
        assertEquals("pw123", user.getPassword());
    }
}
