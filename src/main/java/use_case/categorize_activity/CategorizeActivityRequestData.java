package use_case.categorize_activity;

/**
 * Input data carrying the signed-in user's username so we know whose activities to categorize.
 */
public class CategorizeActivityRequestData {

    private final String username;

    public CategorizeActivityRequestData(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}