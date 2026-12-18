package service;

import domain.FriendRequestStatus;

/**
 * The number of friend requests that have a given status.
 *
 * @param status the status
 * @param count  how many requests have it
 */
public record RequestStatusStat(FriendRequestStatus status, long count) {
}