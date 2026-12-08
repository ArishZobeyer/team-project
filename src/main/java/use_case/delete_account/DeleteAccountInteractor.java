package use_case.delete_account;

/*
 * DeleteAccountInteractor
 * ------------------------
 * Contains the business logic for the Delete Account use case.
 * It verifies the user exists and deletes the account and all associated
 * data (activities and time entries).
 *
 * On success it notifies the presenter via the output boundary.
 * On failure it returns a failure message so the presenter can display it.
 *
 * Main flow:
 *  1. Validate that the username is provided.
 *  2. Verify the account exists.
 *  3. Delete the user and all associated data.
 *  4. Notify the presenter.
 *
 * Alternative flows:
 *  - Missing username → failure message
 *  - Account not found → failure message
 */
public class DeleteAccountInteractor implements DeleteAccountInputBoundary {

    private static final String BLANK_USERNAME_MESSAGE = "Username cannot be blank.";
    private static final String UNKNOWN_ACCOUNT_MESSAGE = "Account does not exist.";

    private final DeleteAccountDataAccessInterface dataAccessInterface;
    private final DeleteAccountOutputBoundary outputBoundary;

    /**
     * Creates the interactor with its dependencies injected.
     *
     * @param dataAccessInterface the storage interface for users
     * @param outputBoundary      the presenter that receives the result
     */
    public DeleteAccountInteractor(
            DeleteAccountDataAccessInterface dataAccessInterface,
            DeleteAccountOutputBoundary outputBoundary) {
        this.dataAccessInterface = dataAccessInterface;
        this.outputBoundary = outputBoundary;
    }

    @Override
    public void execute(DeleteAccountRequestData request) {
        String username = request.getUsername();

        // Validate username.
        if (isBlank(username)) {
            outputBoundary.failure(BLANK_USERNAME_MESSAGE);
            return;
        }

        // Verify the account exists.
        if (dataAccessInterface.retrieve(username).isEmpty()) {
            outputBoundary.failure(UNKNOWN_ACCOUNT_MESSAGE);
            return;
        }

        // Delete the user and all associated data.
        dataAccessInterface.deleteUser(username);

        // Success — notify presenter.
        outputBoundary.success(new DeleteAccountUserData(username));
    }

    /** Returns true if the text is null or only whitespace. */
    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
