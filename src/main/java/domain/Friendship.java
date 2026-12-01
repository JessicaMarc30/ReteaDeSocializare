package domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * An undirected friendship between two users, stored by their IDs.
 * IDs are normalized (smaller first), so (1,2) and (2,1) are the same friendship.
 */
public class Friendship extends Entity<Integer> {
    private final Integer user1Id;
    private final Integer user2Id;
    private final LocalDateTime friendsFrom;

    /**
     * Creates a new friendship dated now (used when adding from the menu).
     * @param a the ID of the first user
     * @param b the ID of the second user
     */
    public Friendship(Integer a, Integer b) {
        this(a, b, LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)); // drop seconds: 10:30
    }

    /**
     * Creates a friendship with a known date (used when reading from the file).
     * @param a the ID of the first user
     * @param b the ID of the second user
     * @param friendsFrom the date the friendship started
     */
    public Friendship(Integer a, Integer b, LocalDateTime friendsFrom) {
        if (a != null && b != null && a > b) { // smaller ID first
            Integer tmp = a; a = b; b = tmp;
        }
        this.user1Id = a;
        this.user2Id = b;
        this.friendsFrom = friendsFrom;
    }

    /** @return the ID of the first user (the smaller one) */
    public Integer getUser1Id() { return user1Id; }

    /** @return the ID of the second user (the larger one) */
    public Integer getUser2Id() { return user2Id; }

    /** @return the date the friendship started */
    public LocalDateTime getFriendsFrom() { return friendsFrom; }

    /**
     * @param userId the user to check
     * @return true if the user is part of this friendship
     */
    public boolean involves(Integer userId) {
        return userId.equals(user1Id) || userId.equals(user2Id);
    }

    /**
     * @param userId one of the two users
     * @return the ID of the other user
     */
    public Integer otherUser(Integer userId) {
        return userId.equals(user1Id) ? user2Id : user1Id;
    }

    /**
     * @param other another friendship
     * @return true if both friendships connect the same two users
     */
    public boolean sameUsers(Friendship other) {
        return user1Id.equals(other.user1Id) && user2Id.equals(other.user2Id);
    }

    /** @return text of the form "id: user1 &lt;-&gt; user2" */
    @Override
    public String toString() { return getID() + ": " + user1Id + " <-> " + user2Id; }
}