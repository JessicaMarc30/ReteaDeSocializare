package gui;

import domain.FriendRequest;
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
import service.FriendRequestService;
import service.FriendshipService;
import service.ReportService;
import service.UserService;
import validation.FriendRequestValidation;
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
            // factory citeste config.properties (acolo scrie tipul: MEMORY, FILE sau DATABASE)
            RepositoryFactory factory = new RepositoryFactory(CONFIG_FILE);

            // regula in plus: numele au cel mult 50 de caractere
            Validation<User> maxLengthRule = user -> {
                if (user.getFirstName().length() > 50 || user.getLastName().length() > 50) {
                    throw new ValidationException("Names cannot be longer than 50 characters.");
                }
            };

            // repository-urile: salveaza si citesc datele
            Repository<Integer, User> userRepository =
                    factory.createUserRepository(new UserValidation().andThen(maxLengthRule));
            Repository<Integer, Friendship> friendshipRepository =
                    factory.createFriendshipRepository(new FriendshipValidation());
            Repository<Long, FriendRequest> requestRepository =
                    factory.createCererePrietenieRepository(new FriendRequestValidation());

            // service-urile: contin regulile
            UserService userService = new UserService(userRepository, friendshipRepository);
            FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository);
            FriendRequestService requestService =
                    new FriendRequestService(requestRepository, userRepository, friendshipService);

            // service-ul de rapoarte citeste datele din toate cele trei repository-uri, fara sa le modifice
            ReportService reportService =
                    new ReportService(userRepository, friendshipRepository, requestRepository);

            // fereastra se construieste din FXML
            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/views/main-view.fxml"));
            stage.setScene(new Scene(loader.load()));

            // controllerul primeste service-urile prin setter
            MainController controller = loader.getController();
            controller.setPageSize(factory.getPageSize());
            controller.setServices(userService, friendshipService, requestService);

            // si service-ul de rapoarte, folosit de butonul Reports
            controller.setReportService(reportService);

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