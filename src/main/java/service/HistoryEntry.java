package service;

import domain.FriendRequestStatus;
import domain.User;

import java.time.LocalDateTime;


/**
 * One line of the history report.
 *
 * @param date      when it happened
 * @param type      a friendship, a sent request or a received request
 * @param otherUser the other user involved
 * @param status    the request status, or null for a friendship
 */
public record HistoryEntry(LocalDateTime date, HistoryType type, User otherUser, FriendRequestStatus status) {
}
