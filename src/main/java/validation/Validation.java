package validation;

import exceptions.ValidationException;

/**
 * Validation strategy for an entity (Strategy pattern).
 * Functional interface: a validation rule can also be written as a lambda
 * @param <T> the type of the validated entity
 */
@FunctionalInterface
public interface Validation<T> {

    /**
     * Checks whether the entity respects the validation rules.
     * @param entity the entity to validate
     * @throws ValidationException if the entity is not valid
     */
    void validate(T entity) throws ValidationException;

    /**
     * Combines this validation with another one: both must pass, in order.
     * Nothing is validated here; the method only builds and returns a new
     * validator.
     * @param other the validation applied after this one
     * @return a new validation that applies this one, then the other one
     */
    default Validation<T> andThen(Validation<T> other) {
        return entity -> {
            this.validate(entity);
            other.validate(entity);
        };
    }
}