package validation;

import exceptions.ValidationException;

/**
 * Strategie de validare pt o entitate (Strategy pattern)
 * @param <T> tipul entitatii validate
 */
public interface Validation<T> {
    /**
     * Verifica daca entitatea respecta regulile
     * @param entity entitatea de validat
     * @throws ValidationException daca entitatea nu este valida
     */
    void validate(T entity) throws ValidationException;
}