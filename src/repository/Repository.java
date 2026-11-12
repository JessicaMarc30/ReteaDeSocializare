package repository;

import domain.Entity;
import exceptions.ValidationException;

import java.util.List;

/**
 * Generic repository with CRUD operations.
 *
 * @param <ID> the type of the identifier
 * @param <E>  the type of the entity
 */
public interface Repository<ID, E extends Entity<ID>> {

    /**
     * Finds the entity with the given ID.
     * @param id the ID of the entity
     * @return the entity, or null if there is no entity with this ID
     * @throws IllegalArgumentException if id is null
     */
    E findOne(ID id);

    /**
     * @return all the entities (an empty list if there are none)
     */
    List<E> findAll();

    /**
     * Saves a new entity.
     * @param entity the entity to save
     * @return null if the entity was saved, or the entity if its ID already exists
     * @throws IllegalArgumentException if entity is null
     * @throws ValidationException if the entity is not valid
     */
    E save(E entity);

    /**
     * Deletes the entity with the given ID.
     * @param id the ID of the entity
     * @return the deleted entity, or null if there is no entity with this ID
     * @throws IllegalArgumentException if id is null
     */
    E delete(ID id);

    /**
     * Replaces an existing entity with the given one (same ID).
     * @param entity the new version of the entity
     * @return null if the entity was updated, or the entity if its ID does not exist
     * @throws IllegalArgumentException if entity is null
     * @throws ValidationException if the entity is not valid
     */
    E update(E entity);
}