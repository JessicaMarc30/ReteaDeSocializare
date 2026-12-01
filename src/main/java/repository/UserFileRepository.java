package repository;

import domain.User;
import exceptions.RepositoryException;
import validation.Validation;

/** File repository for users. Line format: {@code id;firstName;lastName} */
public final class UserFileRepository extends AbstractFileRepository<Integer, User> {

    /**
     * Creates the repository and loads the users from the file.
     * @param validator the user validator
     * @param fileName the path of the file
     * @throws RepositoryException if the file exists but cannot be read
     */
    public UserFileRepository(Validation<User> validator, String fileName) {
        super(validator, fileName);
        load();
    }

    /**
     * @param line a line like "1;Jessica;Marc"
     * @return the user
     * @throws RepositoryException if the line does not have 3 fields or the ID is not a number
     */
    @Override
    protected User extractEntity(String line) {
        String[] fields = line.split(";", -1); // -1 keeps empty fields at the end
        if (fields.length != 3) {
            throw new RepositoryException("expected 3 fields (id;firstName;lastName) but found " + fields.length);
        }
        int id;
        try {
            id = Integer.parseInt(fields[0].trim());
        } catch (NumberFormatException e) {
            throw new RepositoryException("invalid ID '" + fields[0] + "'", e);
        }
        User user = new User(fields[1].trim(), fields[2].trim());
        user.setID(id);
        return user; // names are checked later by the validator
    }

    /**
     * @param user the user
     * @return a line like "1;Jessica;Marc"
     */
    @Override
    protected String createEntityAsString(User user) {
        return user.getID() + ";" + user.getFirstName() + ";" + user.getLastName();
    }
}