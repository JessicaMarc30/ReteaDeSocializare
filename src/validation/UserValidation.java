package validation;

import domain.User;
import exceptions.ValidationException;

/**
 * Validates users: the ID is not null, and the names start with a capital letter
 * and contain only letters or hyphens.
 */
public class UserValidation implements Validation<User> {

    /** Regex: a capital letter, followed by any number of letters or hyphens. */
    private static final String NAME_PATTERN = "[A-Z][a-zA-Z-]*";

    /**
     * Checks all the rules and reports all the errors at once.
     * @param user the user to validate
     * @throws ValidationException if at least one rule is not respected
     */
    @Override
    public void validate(User user) {
        if (user == null) throw new ValidationException("User cannot be null.");
        String errors = "";
        if (user.getID() == null)
            errors += "ID cannot be null. ";
        if (user.getFirstName() == null || !user.getFirstName().matches(NAME_PATTERN))
            errors += "First name must start with a capital letter and contain only letters. ";
        if (user.getLastName() == null || !user.getLastName().matches(NAME_PATTERN))
            errors += "Last name must start with a capital letter and contain only letters. ";
        if (!errors.isEmpty()) throw new ValidationException(errors.trim());
    }
}