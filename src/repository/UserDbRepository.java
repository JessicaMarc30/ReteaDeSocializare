package repository;

import domain.User;
import validation.Validation;

import java.util.List;

/**
 * Database repository for users. Skeleton only: the JDBC code is written in lab 4,
 * so every method throws {@link UnsupportedOperationException} for now.
 */
public class UserDbRepository implements Repository<Integer, User> {
    private static final String NOT_IMPLEMENTED = "Database persistence is implemented in lab 4";

    private final Validation<User> validator;
    private final String url;
    private final String username;
    private final String password;

    /**
     * @param validator the user validator
     * @param url the database URL (db.url)
     * @param username the database user (db.user)
     * @param password the database password (db.password)
     */
    public UserDbRepository(Validation<User> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public User findOne(Integer id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public List<User> findAll() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public User save(User entity) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public User delete(Integer id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /** @throws UnsupportedOperationException always (lab 4) */
    @Override
    public User update(User entity) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }
}