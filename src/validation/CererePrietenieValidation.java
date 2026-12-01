package validation;

import domain.CererePrietenie;
import exceptions.ValidationException;

/** Validates the data of a friend request. */
public class CererePrietenieValidation implements Validation<CererePrietenie> {

    /**
     * Checks the rules one by one and stops at the first error.
     *
     * @param cerere the request to validate
     * @throws ValidationException if a field is missing or the sender is also the receiver
     */
    @Override
    public void validate(CererePrietenie cerere) {
        if (cerere == null)
            throw new ValidationException("The friend request cannot be null.");
        if (cerere.getFrom() == null || cerere.getTo() == null)
            throw new ValidationException("The sender and the receiver are required.");
        if (cerere.getFrom().equals(cerere.getTo()))
            throw new ValidationException("You cannot send a friend request to yourself.");
        if (cerere.getStatus() == null || cerere.getDate() == null)
            throw new ValidationException("The status and the date are required.");
    }
}