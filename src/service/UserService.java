package service;

import domain.Friendship;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;
import repository.FriendsPagingRepository;
import repository.PagingRepository;
import util.paging.Page;
import util.paging.Pageable;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import utils.events.ChangeEventType;
import utils.events.EntityChangeEvent;
import utils.observer.Observable;

/** Business logic for users. */
public class UserService extends Observable<EntityChangeEvent> {
    private final Repository<Integer, User> userRepository;
    private final Repository<Integer, Friendship> friendshipRepository;

    private static final String PAGING_UNSUPPORTED = "Paging is available only for repository.type=DATABASE.";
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
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD));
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
        User removed = userRepository.delete(id);
        notifyObservers(new EntityChangeEvent(ChangeEventType.DELETE));
        return removed;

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
        notifyObservers(new EntityChangeEvent(ChangeEventType.UPDATE));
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



    /**
     * @return true if the repositories can return pages (repository.type=DATABASE)
     */
    public boolean isPagingSupported() {
        return userRepository instanceof PagingRepository
                && friendshipRepository instanceof FriendsPagingRepository;
    }

    /**
     * Returns one page of users, ordered by ID.
     *
     * @param pageNumber the index of the page, starting from 0
     * @param pageSize   the number of users on a page
     * @return the users on the page and the total number of users;
     * a page after the last one is empty
     * @throws IllegalArgumentException      if pageNumber is negative or pageSize is not positive
     * @throws UnsupportedOperationException if the repositories do not support paging
     */
    public Page<User> findAllOnPage(int pageNumber, int pageSize) {
        Pageable pageable = new Pageable(pageNumber, pageSize);              // arunca IllegalArgumentException daca e invalid
        if (!(userRepository instanceof PagingRepository<Integer, User> pagingRepository)) {
            throw new UnsupportedOperationException(PAGING_UNSUPPORTED);     // MEMORY sau FILE: nu pot pagina
        }
        return pagingRepository.findAllOnPage(pageable);
    }

    /**
     * Returns one page of the friends of a user, ordered by the friend's ID.
     *
     * @param userId     the ID of the user
     * @param pageNumber the index of the page, starting from 0
     * @param pageSize   the number of friends on a page
     * @return the friends on the page and the total number of friends of the user
     * @throws IllegalArgumentException      if pageNumber is negative or pageSize is not positive
     * @throws EntityNotFoundException       if the user does not exist
     * @throws UnsupportedOperationException if the repositories do not support paging
     */
    public Page<User> getFriendsOnPage(Integer userId, int pageNumber, int pageSize) {
        Pageable pageable = new Pageable(pageNumber, pageSize);              // validarea se face in constructor
        if (!(friendshipRepository instanceof FriendsPagingRepository pagingRepository)) {
            throw new UnsupportedOperationException(PAGING_UNSUPPORTED);
        }
        findExisting(userId);                                                // utilizator inexistent -> EntityNotFoundException
        return pagingRepository.findFriendsOnPage(userId, pageable);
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