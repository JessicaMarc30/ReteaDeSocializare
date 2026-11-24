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
import util.paging.Page;

import java.util.List;
import java.util.Scanner;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class Console {
    private final UserService userService;
    private final FriendshipService friendshipService;
    private final CommunityService communityService;
    private final int pageSize;                 // page.size din config.properties
    private final Scanner scanner = new Scanner(System.in);

    /**
     * @param userService the user service
     * @param friendshipService the friendship service
     * @param communityService the community service
     * @param pageSize the number of elements on a page (page.size from config.properties)
     */
    public Console(UserService userService, FriendshipService friendshipService, CommunityService communityService,
                   int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.communityService = communityService;
        this.pageSize = pageSize;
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
            } catch (NumberFormatException e) {
                System.out.print("Error: the ID must be a number.\n");
            } catch (IllegalArgumentException | UnsupportedOperationException e) { // pagina invalida sau paginare nesuportata
                System.out.print("Error: " + e.getMessage() + "\n");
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

    /**
     * Prints the users. With a database repository they are shown on pages, otherwise all at once.
     */
    private void showUsers() {
        if (userService.isPagingSupported()) {                               // DATABASE: afisez pe pagini
            browsePages("Users", pageNumber -> userService.findAllOnPage(pageNumber, pageSize));
            return;
        }
        List<User> users = userService.findAll();                            // MEMORY sau FILE: ca inainte
        if (users.isEmpty()) {
            System.out.print("There are no users.\n");
            return;
        }
        users.forEach(u -> System.out.print(u + "\n"));
    }

    /**
     * Prints the friends of a user on pages (database repository), or every user with
     * all their friends (other repositories).
     */
    private void showFriends() {
        if (userService.isPagingSupported()) {                               // DATABASE: cer un utilizator si paginez prietenii
            Integer userId = readId("User ID: ");
            User user = userService.findExisting(userId);                    // inexistent -> EntityNotFoundException
            browsePages("Friends of " + user.getFirstName() + " " + user.getLastName(),
                    pageNumber -> userService.getFriendsOnPage(userId, pageNumber, pageSize));
            return;
        }
        userService.findAll().forEach(u -> {
            String friends = userService.getFriends(u.getID()).stream()
                    .map(friend -> friend.getFirstName() + " " + friend.getLastName())
                    .collect(Collectors.joining(", "));
            System.out.print(u.getFirstName() + " " + u.getLastName() + ": " + friends + "\n");
        });
    }

    /** Prints all the communities and their number. */
    private void showCommunities() {
        List<List<User>> communities = communityService.getCommunities();
        IntStream.range(0, communities.size())
                .forEach(i -> {
                    System.out.print("Community " + (i + 1) + ":\n");
                    communities.get(i).forEach(u -> System.out.print("  " + u + "\n"));
                });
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
        community.forEach(u -> System.out.print("  " + u + "\n"));
    }

    /**
     * Shows a list one page at a time, with "Page x of y" and forward / backward navigation.
     * The page is requested again at every step, so the number of pages stays up to date
     * after users or friendships are added or removed.
     *
     * @param title    what is listed, printed above each page
     * @param provider returns the page with the given number (counted from 0)
     */
    private void browsePages(String title, IntFunction<Page<User>> provider) {
        int pageNumber = 0;                                                  // incep de la prima pagina
        while (true) {
            Page<User> page = provider.apply(pageNumber);                    // cer pagina de la service
            int totalPages = page.totalPages(pageSize);                      // cate pagini sunt acum
            if (page.totalNumberOfElements() == 0) {                         // lista goala: nu am ce naviga
                System.out.print(title + ": there is nothing to show.\n");
                return;
            }
            if (pageNumber >= totalPages) {                                  // s-au sters elemente: ma mut pe ultima pagina
                pageNumber = totalPages - 1;
                continue;
            }
            System.out.print("\n" + title + " - Page " + (pageNumber + 1) + " of " + totalPages + "\n"); // afisez de la 1
            page.elementsOnPage().forEach(u -> System.out.print("  " + u + "\n"));
            String command = read("[n] next, [p] previous, [0] back: ").toLowerCase();
            switch (command) {
                case "n":
                    if (pageNumber + 1 < totalPages) pageNumber++;           // mai exista pagina urmatoare
                    else System.out.print("This is the last page.\n");
                    break;
                case "p":
                    if (pageNumber > 0) pageNumber--;                        // mai exista pagina anterioara
                    else System.out.print("This is the first page.\n");
                    break;
                case "0":
                    return;                                                  // inapoi la meniu
                default:
                    System.out.print("Invalid option!\n");
            }
        }
    }
}