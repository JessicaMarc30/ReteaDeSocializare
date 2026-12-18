package service;

import domain.User;

/**
 * A user together with the number of friends he or she has.
 *
 * @param user        the user
 * @param friendCount the number of friends
 */
public record UserStat(User user, long friendCount) {
}