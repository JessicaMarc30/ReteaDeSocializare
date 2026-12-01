package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

/**
 * A {@link Repository} that can also return its entities one page at a time.
 *
 * @param <ID> the type of the identifier
 * @param <E>  the type of the entity
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {

    /**
     * Returns one page of entities, ordered by ID.
     *
     * @param pageable the specification of the page
     * @return the requested page and the total number of entities;
     * a page after the last one is empty, but still carries the total
     * @throws IllegalArgumentException if pageable is null
     */
    Page<E> findAllOnPage(Pageable pageable);
}