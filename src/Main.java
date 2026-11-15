import domain.Friendship;
import domain.User;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import repository.Repository;
import repository.RepositoryFactory;
import service.CommunityService;
import service.FriendshipService;
import service.UserService;
import ui.Console;
import validation.FriendshipValidation;
import validation.UserValidation;
import validation.Validation;

import java.util.List;

/** Creates and connects all the components of the application. */
public class Main {
    private static final String CONFIG_FILE = "src/main/resources/config.properties";
    /**
     * Starts the application.
     * @param args not used
     */
    public static void main(String[] args) {
        try {
            // The factory decides which repositories are created (MEMORY, FILE or DATABASE)
            RepositoryFactory factory = new RepositoryFactory(CONFIG_FILE);

            // Lambda rule added to the first validation
            Validation<User> maxLengthRule = user -> {
                if (user.getFirstName().length() > 50 || user.getLastName().length() > 50) {
                    throw new ValidationException("Names cannot be longer than 50 characters.");
                }
            };
            Repository<Integer, User> userRepository = factory.createUserRepository(new UserValidation().andThen(maxLengthRule));

            Repository<Integer, Friendship> friendshipRepository =
                    factory.createFriendshipRepository(new FriendshipValidation());

            // Show the lines that were skipped at load
            printWarnings(factory.getLoadWarnings());

            UserService userService = new UserService(userRepository, friendshipRepository);
            FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository);
            CommunityService communityService = new CommunityService(userRepository, friendshipRepository);

            System.out.println("TEST 1: " + userRepository.findAll(service.UserCriteria.lastNameStartsWith("M")));
            System.out.println("TEST 2: " + userRepository.findAll(service.UserCriteria.lastNameStartsWith("M").negate()));

            new Console(userService, friendshipService, communityService).run();

        } catch (RepositoryException e) {
            System.out.print("Application error: " + e.getMessage() + "\n");
        }
    }

    /** Prints each load warning on its own line. */
    private static void printWarnings(List<String> warnings) {
        for (String warning : warnings) {
            System.out.print("WARNING: " + warning + "\n");
        }
    }
}