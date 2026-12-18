package service;

import domain.User;

/**
 * A suggested friend and the number of friends in common with the current user.
 *
 * @param user          the suggested user
 * @param commonFriends the number of common friends
 */
public record FriendSuggestion(User user, long commonFriends) {
}