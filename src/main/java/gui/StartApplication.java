package gui;

import domain.Friendship;
import domain.User;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryFactory;
import service.CererePrietenieService;
import service.FriendshipService;
import service.UserService;
import validation.CererePrietenieValidation;
import validation.FriendshipValidation;
import validation.UserValidation;
import validation.Validation;

import java.io.IOException;

/** Creates the repositories and services, then opens the main window. */
public class StartApplication extends Application {
    private static final String CONFIG_FILE = "src/main/resources/config.properties";

    /**
     * Builds the application and shows the main window.
     *
     * @param stage the main window
     * @throws IOException if the FXML file cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        try {
            RepositoryFactory factory = new RepositoryFactory(CONFIG_FILE);

            Validation<User> maxLengthRule = user -> {
                if (user.getFirstName().length() > 50 || user.getLastName().length() > 50) {
                    throw new ValidationException("Names cannot be longer than 50 characters.");
                }
            };
            Repository<Integer, User> userRepository =
                    factory.createUserRepository(new UserValidation().andThen(maxLengthRule));
            Repository<Integer, Friendship> friendshipRepository =
                    factory.createFriendshipRepository(new FriendshipValidation());

            UserService userService = new UserService(userRepository, friendshipRepository);
            FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository);
            CererePrietenieService requestService = new CererePrietenieService(
                    factory.createCererePrietenieRepository(new CererePrietenieValidation()),
                    userRepository, friendshipService);

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/views/main-view.fxml"));
            stage.setScene(new Scene(loader.load()));
            MainController controller = loader.getController();
            controller.setPageSize(factory.getPageSize());
            controller.setServices(userService, friendshipService, requestService); // injectare prin setter

            stage.setTitle("Social Network");
            stage.show();
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(null, e.getMessage()); // ex. config gresit
        }
    }

    /** @param args the command line arguments */
    public static void main(String[] args) {
        launch(args);
    }
}