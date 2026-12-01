package domain;

import java.util.Objects;

/**
 * Base class for all entities. Two entities are equal if they have the same class and the same ID.
 * @param <ID> the type of the identifier
 */
public abstract class Entity<ID> {
    private ID id;

    /** @return the ID of the entity */
    public ID getID() { return id; }

    /** @param id the new ID */
    public void setID(ID id) { this.id = id; }

    /**
     * @param o the object to compare with
     * @return true if o is an entity of the same class with the same ID
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false; // handles null and other types
        Entity<?> other = (Entity<?>) o; // safe: same class checked above
        return Objects.equals(id, other.id);
    }

    /** @return a hash code computed only from the ID, consistent with equals */
    @Override
    public int hashCode() { return Objects.hashCode(id); }
}