package gui;

import domain.User;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import service.UserService;

/** Controller of the window used both to add and to update a user. */
public class EditUserController {
    private UserService userService;
    private Stage stage;
    private User user; // null la adaugare

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;

    /**
     * @param userService the user service
     * @param stage       this window
     * @param user        the user to update, or null to add a new one
     */
    public void setService(UserService userService, Stage stage, User user) {
        this.userService = userService;
        this.stage = stage;
        this.user = user;
        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }

    /** Saves the user; the window stays open if the data is rejected. */
    @FXML
    private void onSave() {
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        boolean saved = ErrorHandling.run(stage, () -> {
            if (user == null) {
                userService.addUser(firstName, lastName);
            } else {
                userService.updateUser(user.getID(), firstName, lastName);
            }
        });
        if (saved) {
            stage.close();
        }
    }

    /** Closes the window without saving. */
    @FXML
    private void onCancel() {
        stage.close();
    }
}