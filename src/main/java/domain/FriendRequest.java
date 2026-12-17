package domain;

import java.time.LocalDateTime;

/** A friend request sent by one user to another. The direction matters, unlike a friendship. */
public class FriendRequest extends Entity<Long> {
    private final Integer from;
    private final Integer to;
    private FriendRequestStatus status;
    private final LocalDateTime date;

    /**
     * @param from   the ID of the sender
     * @param to     the ID of the receiver
     * @param status the state of the request
     * @param date   when the request was sent
     */
    public FriendRequest(Integer from, Integer to, FriendRequestStatus status, LocalDateTime date) {
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /** @return the ID of the sender */
    public Integer getFrom() { return from; }

    /** @return the ID of the receiver */
    public Integer getTo() { return to; }

    /** @return the state of the request */
    public FriendRequestStatus getStatus() { return status; }

    /** @param status the new state */
    public void setStatus(FriendRequestStatus status) { this.status = status; }

    /** @return when the request was sent */
    public LocalDateTime getDate() { return date; }

    /**
     * @param a the ID of one user
     * @param b the ID of the other user
     * @return true if the request is between these two users, in any direction
     */
    public boolean isBetween(Integer a, Integer b) {
        return (from.equals(a) && to.equals(b)) || (from.equals(b) && to.equals(a));
    }

    /** @return text of the form "id: from -&gt; to (STATUS)" */
    @Override
    public String toString() { return getID() + ": " + from + " -> " + to + " (" + status + ")"; }
}