package gui;

import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.stage.Stage;

/** One place where the exceptions of the application become messages on screen. */
final class ErrorHandling {

    private ErrorHandling() {
    }

    /**
     * Runs an action and shows a message if it fails with one of the application's exceptions.
     *
     * @param owner  the window that owns the error dialog
     * @param action what to run
     * @return true if the action succeeded
     */
    static boolean run(Stage owner, Runnable action) {
        try {
            action.run();
            return true;
        } catch (ValidationException | RepositoryException | IllegalArgumentException
                 | EntityNotFoundException | DuplicateEntityException | UnsupportedOperationException e) {
            MessageAlert.showErrorMessage(owner, e.getMessage()); // doar mesajul, fara stack trace
            return false;
        }
    }
}