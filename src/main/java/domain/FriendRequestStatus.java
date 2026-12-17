package domain;

/** The state of a friend request. */
public enum FriendRequestStatus {
    /** Sent, not answered yet. */
    PENDING,
    /** Accepted by the receiver: the two users became friends. */
    APPROVED,
    /** Refused by the receiver. */
    REJECTED
}