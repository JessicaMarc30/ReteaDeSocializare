package repository;

import domain.Friendship;
import domain.User;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import validation.Validation;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * File repository for friendships. Line format: {@code userId1;userId2;date}
 * (ISO date, e.g. 2026-10-19T10:30).
 * <p>
 * A friendship can only be saved between existing users.
 */
public final class FriendshipFileRepository extends AbstractFileRepository<Integer, Friendship> {
    private final Repository<Integer, User> userRepository;
    private int nextId = 1;

    /**
     * Creates the repository and loads the friendships from the file.
     * @param validator the friendship validator
     * @param fileName the path of the file, e.g. "data/prietenii.txt"
     * @param userRepository the user repository (must be loaded first)
     * @throws RepositoryException if the file exists but cannot be read
     */
    public FriendshipFileRepository(Validation<Friendship> validator, String fileName,
                                    Repository<Integer, User> userRepository) {
        super(validator, fileName);
        this.userRepository = userRepository;
        load();
    }

    /**
     * @param line a line like "1;2;2026-10-19T10:30"
     * @return the friendship, with a new ID
     * @throws RepositoryException if the line does not have 3 fields, an ID is not a number or the date is invalid
     * @throws ValidationException if a user does not exist or the friendship is a duplicate
     */
    @Override
    protected Friendship extractEntity(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 3) {
            throw new RepositoryException("expected 3 fields (id1;id2;date) but found " + fields.length);
        }
        Integer id1 = parseUserId(fields[0]);
        Integer id2 = parseUserId(fields[1]);
        LocalDateTime date;
        try {
            date = LocalDateTime.parse(fields[2].trim());
        } catch (DateTimeParseException e) {
            throw new RepositoryException("invalid date '" + fields[2] + "'", e);
        }
        Friendship friendship = new Friendship(id1, id2, date);
        checkUsersExist(friendship);
        for (Friendship existing : findAll()) { // (1,2) and (2,1) acelasi lucru
            if (existing.sameUsers(friendship)) {
                throw new ValidationException("friendship between " + id1 + " and " + id2 + " already exists");
            }
        }
        friendship.setID(nextId);
        nextId++;
        return friendship;
    }

    /**
     * @param f the friendship
     * @return a line like "1;2;2026-10-19T10:30"
     */
    @Override
    protected String createEntityAsString(Friendship f) {
        return f.getUser1Id() + ";" + f.getUser2Id() + ";" + f.getFriendsFrom();
    }

    /**
     * Checks that both users exist, then saves the friendship and rewrites the file.
     * @throws ValidationException if one of the users does not exist
     */
    @Override
    public Friendship save(Friendship friendship) {
        checkUsersExist(friendship);
        return super.save(friendship);
    }

    /** Converts text to a user ID. */
    private Integer parseUserId(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new RepositoryException("invalid user ID '" + text + "'", e);
        }
    }

    /** Throws if one of the two users does not exist (null is handled by the validator). */
    private void checkUsersExist(Friendship friendship) {
        if (friendship == null) {
            return; // super.save throws IllegalArgumentException for null
        }
        checkUserExists(friendship.getUser1Id());
        checkUserExists(friendship.getUser2Id());
    }

    private void checkUserExists(Integer userId) {
        if (userId != null && userRepository.findOne(userId) == null) {
            throw new ValidationException("user with ID " + userId + " does not exist");
        }
    }
}