package util.paging;

/**
 * The specification of one page: which page (counted from 0) and how many elements it holds.
 *
 * @param pageNumber the index of the page, starting from 0 (must not be negative)
 * @param pageSize the maximum number of elements on a page (must be greater than 0)
 */
public record Pageable(int pageNumber, int pageSize) {
    /**
     * Creates the specification of one page.
     *
     * @throws IllegalArgumentException if {@code pageNumber < 0} or {@code pageSize <= 0}
     */
    public Pageable {
        if (pageNumber < 0)
            throw new IllegalArgumentException("The page number can not be negative");
        if (pageSize <= 0)
            throw new IllegalArgumentException("The page size must be strictly positive (greater than 0)");
    }

    /**
     * Computes the value used in SQL OFFSET.
     *
     * @return the number of elements that come before this page
     */
    public int offset() {
        return pageNumber * pageSize;
    }
}