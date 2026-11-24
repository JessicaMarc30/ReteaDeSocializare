
package util.paging;

/**
 *  The specification of one page: which page (counted from 0) and how many elements it holds.
 * @param pageNumber the index of the page, starting from 0 (must not be negative)
 * @param pageSize the maximum number of elements on a page (must be greater than 0)
 */
public record Pageable(int pageNumber, int pageSize) {
    /**
     * Creates the specification of one page.
     *
     * @throws IllegalArgumentException if pageNumber < 0(negative) or if pageSize <= 0
     */
    public Pageable{
        if (pageNumber < 0 )
            throw new IllegalArgumentException("The page number can not be negative");
        if ( pageSize <= 0)
            throw new IllegalArgumentException("The page size must be strictly positvie ( > 0)");
    }

    /**
     * @return the number of elements that come before this page (the value used in SQL OFFSET)
     */
    public int offset(){
        return pageNumber * pageSize;
    }

}