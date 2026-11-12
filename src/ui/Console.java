package ui;

import domain.Friendship;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import service.CommunityService;
import service.FriendshipService;
import service.UserService;

import java.util.List;
import java.util.Scanner;


public class Console {
    private final UserService userService;
    private final FriendshipService friendshipService;
    private final CommunityService communityService;
    private final Scanner scanner = new Scanner(System.in);

    /**
     * @param userService the user service
     * @param friendshipService the friendship service
     * @param communityService the community service
     */
    public Console(UserService userService, FriendshipService friendshipService, CommunityService communityService) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.communityService = communityService;
    }


    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String option = read("Choose an option: ");
            try {
                switch (option) {
                    case "1": addUser(); break;
                    case "2": removeUser(); break;
                    case "3": updateUser(); break;
                    case "4": addFriendship(); break;
                    case "5": removeFriendship(); break;
                    case "6": showUsers(); break;
                    case "7": showFriends(); break;
                    case "8": showCommunities(); break;
                    case "9": showMostSociableCommunity(); break;
                    case "0": running = false; break;
                    default: System.out.print("Invalid option!\n");
                }
            } catch (ValidationException | EntityNotFoundException | DuplicateEntityException e) {
                System.out.print("Error: " + e.getMessage() + "\n");
            } catch (RepositoryException e) { // file could not be written
                System.out.print("Storage error: " + e.getMessage() + "\n");
            } catch (UnsupportedOperationException e) { // DATABASE repositories are skeletons (lab 4)
                System.out.print("Not available: " + e.getMessage() + "\n");
            } catch (NumberFormatException e) {
                System.out.print("Error: the ID must be a number.\n");
            }
        }
    }

    /** Prints the menu. */
    private void printMenu() {
        System.out.print("\n");
        System.out.print("1. Add user\n");
        System.out.print("2. Remove user\n");
        System.out.print("3. Update user\n");
        System.out.print("4. Add friendship\n");
        System.out.print("5. Remove friendship\n");
        System.out.print("6. Show users\n");
        System.out.print("7. Show friends\n");
        System.out.print("8. Show communities + Number of communities \n");
        System.out.print("9. Most sociable community\n");
        System.out.print("0. Exit\n");
    }

    /** Prints the message and reads a line (without spaces at the ends). */
    private String read(String message) {
        System.out.print(message);
        return scanner.nextLine().trim();
    }

    /** Reads a numeric ID; throws NumberFormatException if it is not a number. */
    private Integer readId(String message) {
        return Integer.parseInt(read(message));
    }

    private void addUser() {
        String firstName = read("First name: ");
        String lastName = read("Last name: ");
        System.out.print("Added: " + userService.addUser(firstName, lastName) + "\n");
    }

    private void removeUser() {
        System.out.print("Removed: " + userService.removeUser(readId("User ID: ")) + "\n");
    }

    private void updateUser() {
        Integer id = readId("User ID: ");
        String firstName = read("New first name: ");
        String lastName = read("New last name: ");
        System.out.print("Updated: " + userService.updateUser(id, firstName, lastName) + "\n");
    }

    private void addFriendship() {
        Integer id1 = readId("First user ID: ");
        Integer id2 = readId("Second user ID: ");
        Friendship f = friendshipService.addFriendship(id1, id2);
        System.out.print("Added friendship " + f + "\n");
    }

    private void removeFriendship() {
        Integer id1 = readId("First user ID: ");
        Integer id2 = readId("Second user ID: ");
        friendshipService.removeFriendship(id1, id2);
        System.out.print("Friendship removed.\n");
    }

    /** Prints all the users, or a message if there are none. */
    private void showUsers() {
        boolean empty = true;
        for (User u : userService.findAll()) {
            System.out.print(u + "\n");
            empty = false;
        }
        if (empty) {
            System.out.print("There are no users.\n");
        }
    }

    /** Prints each user with their list of friends. */
    private void showFriends() {
        for (User u : userService.findAll()) {
            StringBuilder line = new StringBuilder(u.getFirstName() + " " + u.getLastName() + ": ");
            List<User> friends = userService.getFriends(u.getID());
            for (int i = 0; i < friends.size(); i++) {
                if (i > 0) line.append(", ");
                line.append(friends.get(i).getFirstName()).append(" ").append(friends.get(i).getLastName());
            }
            System.out.print(line + "\n");
        }
    }

    /** Prints all the communities and their number. */
    private void showCommunities() {
        List<List<User>> communities = communityService.getCommunities();
        for (int i = 0; i < communities.size(); i++) {
            System.out.print("Community " + (i + 1) + ":\n");
            for (User u : communities.get(i)) {
                System.out.print("  " + u + "\n");
            }
        }
        System.out.print("Number of communities: " + communityService.numberOfCommunities() + "\n");
    }

    /** Prints the most sociable community and the length of its longest path. */
    private void showMostSociableCommunity() {
        List<User> community = communityService.mostSociableCommunity();
        if (community.isEmpty()) {
            System.out.print("There are no users.\n");
            return;
        }
        System.out.print("Most sociable community (longest path = "
                + communityService.longestPathLength() + "):\n");
        for (User u : community) {
            System.out.print("  " + u + "\n");
        }
    }
}