package service;

import domain.Friendship;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import repository.Repository;

import java.util.List;

/** Business logic for friendships. */
public class FriendshipService {
    private final Repository<Integer, Friendship> friendshipRepository;
    private final Repository<Integer, User> userRepository;

    /**
     * @param friendshipRepository the friendship repository
     * @param userRepository the user repository (to check that users exist)
     */
    public FriendshipService(Repository<Integer, Friendship> friendshipRepository, Repository<Integer, User> userRepository) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
    }

    /**
     * Creates a friendship between two existing users.
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @return the added friendship
     * @throws EntityNotFoundException if one of the users does not exist
     * @throws DuplicateEntityException if the friendship already exists
     */
    public Friendship addFriendship(Integer id1, Integer id2) {
        checkUserExists(id1);
        checkUserExists(id2);
        Friendship friendship = new Friendship(id1, id2);
        if (find(friendship) != null)
            throw new DuplicateEntityException("Users " + id1 + " and " + id2 + " are already friends");
        friendship.setID(generateId());
        friendshipRepository.save(friendship);
        return friendship;
    }

    /**
     * Deletes the friendship between two users.
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @return the deleted friendship
     * @throws EntityNotFoundException if the friendship does not exist
     */
    public Friendship removeFriendship(Integer id1, Integer id2) {
        Friendship existing = find(new Friendship(id1, id2));
        if (existing == null)
            throw new EntityNotFoundException("Users " + id1 + " and " + id2 + " are not friends");
        return friendshipRepository.delete(existing.getID());
    }

    /** @return all the friendships */
    public List<Friendship> findAll() { return friendshipRepository.findAll(); }

    /** Finds a friendship between the same two users; null if there is none. */
    private Friendship find(Friendship searched) {
        for (Friendship f : friendshipRepository.findAll()) {
            if (f.sameUsers(searched)) return f;
        }
        return null;
    }

    /** Throws an exception if the user with the given ID does not exist. */
    private void checkUserExists(Integer id) {
        if (userRepository.findOne(id) == null)
            throw new EntityNotFoundException("There is no user with ID " + id);
    }

    /** Generates a new ID: the largest existing ID + 1. */
    private Integer generateId() {
        int max = 0;
        for (Friendship f : friendshipRepository.findAll()) {
            if (f.getID() > max) max = f.getID();
        }
        return max + 1;
    }
}