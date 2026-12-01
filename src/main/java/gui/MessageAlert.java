package gui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/** The dialogs shown to the user. */
public final class MessageAlert {

    private MessageAlert() {
    }

    /**
     * Shows a dialog and waits until the user closes it.
     *
     * @param owner  the window that owns the dialog, may be null
     * @param type   the kind of dialog
     * @param header the title
     * @param text   the message
     */
    public static void showMessage(Stage owner, Alert.AlertType type, String header, String text) {
        Alert message = new Alert(type);
        message.initOwner(owner);
        message.setHeaderText(header);
        message.setContentText(text);
        message.showAndWait();
    }

    /**
     * Shows an error message.
     *
     * @param owner the window that owns the dialog, may be null
     * @param text  what went wrong
     */
    public static void showErrorMessage(Stage owner, String text) {
        showMessage(owner, Alert.AlertType.ERROR, "Error", text);
    }

    /**
     * Asks the user to confirm an action.
     *
     * @param owner the window that owns the dialog
     * @param text  the question
     * @return true if the user pressed OK
     */
    public static boolean confirm(Stage owner, String text) {
        Alert message = new Alert(Alert.AlertType.CONFIRMATION);
        message.initOwner(owner);
        message.setHeaderText("Confirmation");
        message.setContentText(text);
        return message.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}