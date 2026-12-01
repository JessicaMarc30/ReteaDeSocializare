package repository;

import domain.Entity;
import validation.Validation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository that keeps the entities in memory, in a map from ID to entity.
 * The data is lost when the application closes.
 *
 * @param <ID> the type of the identifier
 * @param <E>  the type of the entity
 */
public class InMemoryRepository<ID, E extends Entity<ID>> implements Repository<ID, E> {
    private final Validation<E> validator;
    protected final Map<ID, E> entities = new HashMap<>();

    /** @param validator the validation strategy used by save and update */
    public InMemoryRepository(Validation<E> validator) {
        this.validator = validator;
    }

    @Override
    public E findOne(ID id) {
        if (id == null) throw new IllegalArgumentException("ID cannot be null");
        return entities.get(id);
    }

    /** @return a copy of the list of entities */
    @Override
    public List<E> findAll() {
        return new ArrayList<>(entities.values());
    }

    @Override
    public E save(E entity) {
        if (entity == null) throw new IllegalArgumentException("Entity cannot be null");
        validator.validate(entity);
        if (entities.containsKey(entity.getID())) return entity; // ID already exists
        entities.put(entity.getID(), entity);
        return null;
    }

    @Override
    public E delete(ID id) {
        if (id == null) throw new IllegalArgumentException("ID cannot be null");
        return entities.remove(id); // null if it did not exist
    }

    @Override
    public E update(E entity) {
        if (entity == null) throw new IllegalArgumentException("Entity cannot be null");
        validator.validate(entity);
        if (!entities.containsKey(entity.getID())) return entity; // ID does not exist
        entities.put(entity.getID(), entity);
        return null;
    }
}