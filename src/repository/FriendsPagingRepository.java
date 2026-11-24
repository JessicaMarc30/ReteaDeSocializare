package repository;

import domain.User;
import util.paging.Page;
import util.paging.Pageable;

/**
 * A repository of friendships that can return the friends of a user one page at a time.
 */
public interface FriendsPagingRepository {

    /**
     * Returns one page of the friends of a user, ordered by the friend's ID.
     *
     * @param userId   the ID of the user whose friends are listed
     * @param pageable the specification of the page
     * @return the friends on the page and the total number of friends of the user;
     * a page after the last one, or a user without friends, gives an empty page
     * @throws IllegalArgumentException if userId or pageable is null
     */
    Page<User> findFriendsOnPage(Integer userId, Pageable pageable);
}