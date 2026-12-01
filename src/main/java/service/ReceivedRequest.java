package service;

import domain.CererePrietenie;
import domain.User;

/**
 * A received friend request together with the user who sent it, ready to be shown.
 *
 * @param cerere the request
 * @param sender the user who sent it
 */
public record ReceivedRequest(CererePrietenie cerere, User sender) {
}