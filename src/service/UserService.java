package service;

import domain.Friendship;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Business logic for users. */
public class UserService {
    private final Repository<Integer, User> userRepository;
    private final Repository<Integer, Friendship> friendshipRepository;

    /**
     * @param userRepository the user repository
     * @param friendshipRepository the friendship repository (needed when a user is deleted)
     */
    public UserService(Repository<Integer, User> userRepository, Repository<Integer, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }

    /**
     * Adds a new user with an automatically generated ID.
     * @param firstName the first name
     * @param lastName the last name
     * @return the added user
     * @throws ValidationException if the names are not valid
     */
    public User addUser(String firstName, String lastName) {
        User user = new User(firstName, lastName);
        user.setID(generateId());
        userRepository.save(user);
        return user;
    }

    /**
     * Deletes a user together with all their friendships.
     * @param id the ID of the user
     * @return the deleted user
     * @throws EntityNotFoundException if the user does not exist
     */

    @SuppressWarnings("SimplifyStreamApiCallChains")
    public User removeUser(Integer id) {
        friendshipRepository.findAll().stream()
                .filter(f -> f.involves(id))
                .map(Friendship::getID)
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList())
                .forEach(friendshipRepository::delete);
        return userRepository.delete(id);

    }

    /**
     * Changes the name of an existing user.
     * @param id the ID of the user
     * @param firstName the new first name
     * @param lastName the new last name
     * @return the updated user
     * @throws EntityNotFoundException if the user does not exist
     * @throws ValidationException if the new names are not valid
     */
    public User updateUser(Integer id, String firstName, String lastName) {
        findExisting(id);
        User user = new User(firstName, lastName);
        user.setID(id);
        userRepository.update(user);
        return user;
    }

    /** @return all the users */
    public List<User> findAll() { return userRepository.findAll(); }

    /**
     * Returns the user with the given ID.
     * @param id the ID of the user
     * @return the user
     * @throws EntityNotFoundException if the user does not exist
     */
    public User findExisting(Integer id) {
        return Optional.ofNullable(userRepository.findOne(id))
                .orElseThrow(() -> new EntityNotFoundException("There is no user with ID " + id));
    }

    /**
     * @param id the ID of the user
     * @return the friends of the given user
     */
    public List<User> getFriends(Integer id) {
       return friendshipRepository.findAll().stream()
               .filter(f -> f.involves(id))
               .map(f -> f.otherUser(id))
               .map(userRepository::findOne)
               .filter(Objects::nonNull)
               .collect(Collectors.toList());
    }

    /** Generates a new ID: the largest existing ID + 1. */
    private Integer generateId() {
        return userRepository.findAll().stream()
                .mapToInt(User::getID)
                .max()
                .orElse(0)
                + 1;
    }

}