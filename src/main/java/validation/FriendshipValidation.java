package validation;

import domain.Friendship;
import exceptions.ValidationException;

/** Validates friendships: both user IDs exist (are not null) and are different. */
public class FriendshipValidation implements Validation<Friendship> {

    /**
     * Checks the rules one by one and stops at the first error.
     * @param f the friendship to validate
     * @throws ValidationException if a rule is not respected
     */
    @Override
    public void validate(Friendship f) {
        if (f == null)
            throw new ValidationException("Friendship cannot be null.");
        if (f.getUser1Id() == null || f.getUser2Id() == null)
            throw new ValidationException("The users of a friendship cannot be null.");
        if (f.getUser1Id().equals(f.getUser2Id()))
            throw new ValidationException("A user cannot be friends with themselves.");
    }
}