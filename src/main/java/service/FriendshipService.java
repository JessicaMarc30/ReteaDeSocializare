package service;

import domain.Friendship;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import repository.Repository;

import java.util.List;
import java.util.Optional;

import utils.events.ChangeEventType;
import utils.events.EntityChangeEvent;
import utils.observer.Observable;


/**
 * Business logic for friendships.
 */
public class FriendshipService extends Observable<EntityChangeEvent> {
    private final Repository<Integer, Friendship> friendshipRepository;
    private final Repository<Integer, User> userRepository;

    /**
     * @param friendshipRepository the friendship repository
     * @param userRepository       the user repository (to check that users exist)
     */
    public FriendshipService (Repository<Integer, Friendship> friendshipRepository, Repository<Integer, User> userRepository) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
    }

    /**
     * Creates a friendship between two existing users.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @return the added friendship
     * @throws EntityNotFoundException  if one of the users does not exist
     * @throws DuplicateEntityException if the friendship already exists
     */
    public Friendship addFriendship(Integer id1, Integer id2) {
        checkUserExists(id1);
        checkUserExists(id2);
        Friendship friendship = new Friendship(id1, id2);
        find(friendship).ifPresent(existing -> {
            throw new DuplicateEntityException("Users " + id1 + " and " + id2 + " are already friends");
        });
        friendship.setID(generateId());
        friendshipRepository.save(friendship);
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD));

        return friendship;
    }

    /**
     * Deletes the friendship between two users.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @return the deleted friendship
     * @throws EntityNotFoundException if the friendship does not exist
     */
    public Friendship removeFriendship(Integer id1, Integer id2) {
        Friendship existing = find(new Friendship(id1, id2))
                .orElseThrow(() -> new EntityNotFoundException("Users " + id1 + " and " + id2 + " are not friends"));
        Friendship removed = friendshipRepository.delete(existing.getID());
        notifyObservers(new EntityChangeEvent(ChangeEventType.DELETE));
        return removed;
    }

    /**
     * @return all the friendships
     */
    public List<Friendship> findAll() {
        return friendshipRepository.findAll();
    }

    /**
     * Finds the friendship between the same two users, if it exists.
     *
     * @param searched a friendship with the two searched users
     * @return the stored friendship, or an empty Optional if the users are not friends
     */
    private Optional<Friendship> find(Friendship searched) {
        return friendshipRepository.findAll().stream()
                .filter(f -> f.sameUsers(searched))
                .findFirst();
    }

    /**
     * Throws an exception if the user with the given ID does not exist.
     *
     * @param id the ID to check
     * @throws EntityNotFoundException if the user does not exist
     */
    private void checkUserExists(Integer id) {
        Optional.ofNullable(userRepository.findOne(id))
                .orElseThrow(() -> new EntityNotFoundException("There is no user with ID " + id));
    }

    /**
     * @return a new ID: the largest existing ID + 1 (or 1 for an empty repository)
     */
    private Integer generateId() {
        return friendshipRepository.findAll().stream()
                .mapToInt(Friendship::getID)
                .max().orElse(0) + 1;
    }


    /**
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @return true if the two users are friends
     */
    public boolean areFriends(Integer id1, Integer id2) {
        return find(new Friendship(id1, id2)).isPresent();
    }
}