package repository;

import domain.Friendship;
import validation.Validation;

import java.util.List;

/**
 * Database repository for friendships. Skeleton only: the JDBC code is written in lab 4,
 * so every method throws {@link UnsupportedOperationException} for now.
 */
public class FriendshipDbRepository implements Repository<Integer, Friendship> {
    private static final String NOT_IMPLEMENTED = "Database persistence is implemented in lab 4";

    private final Validation<Friendship> validator;
    private final String url;
    private final String username;
    private final String password;

    /**
     * @param validator the friendship validator
     * @param url the database URL (db.url)
     * @param username the database user (db.user)
     * @param password the database password (db.password)
     */
    public FriendshipDbRepository(Validation<Friendship> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public Friendship findOne(Integer id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public List<Friendship> findAll() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public Friendship save(Friendship entity) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public Friendship delete(Integer id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public Friendship update(Friendship entity) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }
}