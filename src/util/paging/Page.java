package util.paging;

import java.util.Collection;

/**
 * The content of one page: its elements and the total number of elements in the whole list.
 * @param elementsOnPage        the elements of this page (empty if the page is after the last one)
 * @param totalNumberOfElements  how many elements the whole list has, not only this page
 * @param <E>                   the type of the elements
 */

public record Page<E>(Collection<E> elementsOnPage, int totalNumberOfElements) {
    /**
     * Calculates how many pages are needed to show the whole list.
     *
     * @param pageSize the number of elements on a page (must be greater than 0)
     * @return the number of pages, 0 if the list is empty
     * @throws IllegalArgumentException if pageSize is not positive
     */
    public int totalPages(int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("The page size must be greater than 0.");
        }
        return (totalNumberOfElements + pageSize - 1) / pageSize;
    }
}